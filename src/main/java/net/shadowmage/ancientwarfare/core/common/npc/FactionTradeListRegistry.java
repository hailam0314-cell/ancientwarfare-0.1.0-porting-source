package net.shadowmage.ancientwarfare.core.common.npc;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.shadowmage.ancientwarfare.core.AncientWarfareCore;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

public final class FactionTradeListRegistry {
    private static final String RESOURCE_PATH = "/data/ancientwarfare/npc/faction_trade_lists.json";
    private static final int MAX_VISIBLE_TRADES = 32;
    private static JsonObject root;

    private FactionTradeListRegistry() {}

    public static List<FactionTradeEntry> tradesFor(String faction) {
        List<FactionTradeEntry> trades = new ArrayList<>();
        JsonObject factionDefaults = object(root(), "faction_defaults");
        JsonArray factionLists = array(factionDefaults, faction);
        if (factionLists.size() > 0) {
            collectTrades(factionLists, trades);
        }
        if (trades.isEmpty()) {
            collectTrades(array(root(), "defaults"), trades);
        }
        return trades.stream().limit(MAX_VISIBLE_TRADES).toList();
    }

    public static boolean performTrade(String faction, int index, net.minecraft.world.entity.player.Player player) {
        List<FactionTradeEntry> trades = tradesFor(faction);
        if (index < 0 || index >= trades.size()) {
            return false;
        }
        FactionTradeEntry trade = trades.get(index);
        if (!hasInputs(player, trade.inputs())) {
            return false;
        }
        if (!canReceiveOutputs(player, trade.outputs())) {
            return false;
        }
        removeInputs(player, trade.inputs());
        addOutputs(player, trade.outputs());
        return true;
    }

    private static void collectTrades(JsonArray templates, List<FactionTradeEntry> trades) {
        for (JsonElement templateElement : templates) {
            if (!templateElement.isJsonObject()) {
                continue;
            }
            JsonArray entries = array(templateElement.getAsJsonObject(), "trades");
            for (JsonElement entryElement : entries) {
                parseTrade(entryElement).ifPresent(trades::add);
            }
        }
    }

    private static Optional<FactionTradeEntry> parseTrade(JsonElement element) {
        if (!element.isJsonObject()) {
            return Optional.empty();
        }
        JsonObject object = element.getAsJsonObject();
        List<ItemStack> inputs = parseStacks(array(object, "input"));
        List<ItemStack> outputs = parseStacks(array(object, "output"));
        if (inputs.isEmpty() || outputs.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(new FactionTradeEntry(inputs, outputs));
    }

    private static List<ItemStack> parseStacks(JsonArray array) {
        List<ItemStack> stacks = new ArrayList<>();
        for (JsonElement element : array) {
            if (!element.isJsonObject()) {
                return List.of();
            }
            ItemStack stack = parseStack(element.getAsJsonObject());
            if (stack.isEmpty()) {
                return List.of();
            }
            stacks.add(stack);
        }
        return stacks;
    }

    private static ItemStack parseStack(JsonObject object) {
        String rawName = getString(object, "name").orElse("");
        ResourceLocation id = ResourceLocation.tryParse(normalizeItemId(rawName, getInt(object, "data").orElse(0)));
        if (id == null) {
            return ItemStack.EMPTY;
        }
        Item item = BuiltInRegistries.ITEM.getOptional(id).orElse(Items.AIR);
        if (item == Items.AIR) {
            return ItemStack.EMPTY;
        }
        return new ItemStack(item, Math.max(1, getInt(object, "count").orElse(1)));
    }

    private static boolean hasInputs(net.minecraft.world.entity.player.Player player, List<ItemStack> inputs) {
        for (ItemStack input : inputs) {
            int found = 0;
            for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
                ItemStack stack = player.getInventory().getItem(slot);
                if (ItemStack.isSameItemSameTags(stack, input)) {
                    found += stack.getCount();
                    if (found >= input.getCount()) {
                        break;
                    }
                }
            }
            if (found < input.getCount()) {
                return false;
            }
        }
        return true;
    }

    private static boolean canReceiveOutputs(net.minecraft.world.entity.player.Player player, List<ItemStack> outputs) {
        List<ItemStack> simulation = new ArrayList<>();
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            simulation.add(player.getInventory().getItem(slot).copy());
        }
        for (ItemStack output : outputs) {
            if (!insertSimulated(simulation, output.copy())) {
                return false;
            }
        }
        return true;
    }

    private static boolean insertSimulated(List<ItemStack> inventory, ItemStack stack) {
        for (ItemStack existing : inventory) {
            if (ItemStack.isSameItemSameTags(existing, stack) && existing.getCount() < existing.getMaxStackSize()) {
                int moved = Math.min(stack.getCount(), existing.getMaxStackSize() - existing.getCount());
                existing.grow(moved);
                stack.shrink(moved);
                if (stack.isEmpty()) {
                    return true;
                }
            }
        }
        for (int i = 0; i < inventory.size(); i++) {
            if (inventory.get(i).isEmpty()) {
                inventory.set(i, stack.copy());
                return true;
            }
        }
        return false;
    }

    private static void removeInputs(net.minecraft.world.entity.player.Player player, List<ItemStack> inputs) {
        for (ItemStack input : inputs) {
            int remaining = input.getCount();
            for (int slot = 0; slot < player.getInventory().getContainerSize() && remaining > 0; slot++) {
                ItemStack stack = player.getInventory().getItem(slot);
                if (ItemStack.isSameItemSameTags(stack, input)) {
                    int removed = Math.min(remaining, stack.getCount());
                    stack.shrink(removed);
                    remaining -= removed;
                }
            }
        }
    }

    private static void addOutputs(net.minecraft.world.entity.player.Player player, List<ItemStack> outputs) {
        for (ItemStack output : outputs) {
            player.getInventory().add(output.copy());
        }
    }

    private static String normalizeItemId(String rawId, int data) {
        String id = rawId == null ? "" : rawId.trim().toLowerCase(Locale.ROOT);
        if (id.startsWith("ancientwarfarenpc:")) {
            id = "ancientwarfare:" + id.substring("ancientwarfarenpc:".length());
        }
        return switch (id) {
            case "minecraft:log" -> switch (data) {
                case 1 -> "minecraft:spruce_log";
                case 2 -> "minecraft:birch_log";
                case 3 -> "minecraft:jungle_log";
                default -> "minecraft:oak_log";
            };
            case "minecraft:log2" -> data == 1 ? "minecraft:dark_oak_log" : "minecraft:acacia_log";
            case "minecraft:fish" -> switch (data) {
                case 1 -> "minecraft:salmon";
                case 2 -> "minecraft:tropical_fish";
                case 3 -> "minecraft:pufferfish";
                default -> "minecraft:cod";
            };
            case "minecraft:bed" -> "minecraft:white_bed";
            case "minecraft:dye" -> dyeId(data);
            default -> id;
        };
    }

    private static String dyeId(int data) {
        return switch (data) {
            case 0 -> "minecraft:black_dye";
            case 1 -> "minecraft:red_dye";
            case 2 -> "minecraft:green_dye";
            case 3 -> "minecraft:brown_dye";
            case 4 -> "minecraft:blue_dye";
            case 15 -> "minecraft:white_dye";
            default -> "minecraft:white_dye";
        };
    }

    private static JsonArray array(JsonObject parent, String name) {
        JsonElement element = parent.get(name);
        return element != null && element.isJsonArray() ? element.getAsJsonArray() : new JsonArray();
    }

    private static JsonObject object(JsonObject parent, String name) {
        JsonElement element = parent.get(name);
        return element != null && element.isJsonObject() ? element.getAsJsonObject() : new JsonObject();
    }

    private static Optional<String> getString(JsonObject object, String name) {
        JsonElement element = object.get(name);
        return element != null && element.isJsonPrimitive() ? Optional.of(element.getAsString()) : Optional.empty();
    }

    private static Optional<Integer> getInt(JsonObject object, String name) {
        JsonElement element = object.get(name);
        return element != null && element.isJsonPrimitive() ? Optional.of(element.getAsInt()) : Optional.empty();
    }

    private static JsonObject root() {
        if (root == null) {
            try (InputStream stream = FactionTradeListRegistry.class.getResourceAsStream(RESOURCE_PATH)) {
                if (stream == null) {
                    AncientWarfareCore.LOG.warn("Missing faction trade list resource: {}", RESOURCE_PATH);
                    root = new JsonObject();
                } else {
                    root = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
                }
            } catch (Exception exception) {
                AncientWarfareCore.LOG.error("Failed to load faction trade lists", exception);
                root = new JsonObject();
            }
        }
        return root;
    }

    public record FactionTradeEntry(List<ItemStack> inputs, List<ItemStack> outputs) {}
}
