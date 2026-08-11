package net.shadowmage.ancientwarfare.core.menu;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.shadowmage.ancientwarfare.core.common.engineering.EngineeringRecipeLogic;
import net.shadowmage.ancientwarfare.core.common.engineering.EngineeringRecipeMatch;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreIds;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreRegistryAccess;
import net.shadowmage.ancientwarfare.core.item.ResearchBookItem;
import net.shadowmage.ancientwarfare.core.tile.AutoCraftingBlockEntity;

public class AutoCraftingMenu extends AbstractContainerMenu {
    public static final int CRAFT_BUTTON = 1;
    private static final int BOOK_SLOT = AutoCraftingBlockEntity.BOOK_SLOT;
    private static final int CRAFT_START = AutoCraftingBlockEntity.CRAFT_SLOT_START;
    private static final int RESOURCE_START = AutoCraftingBlockEntity.RESOURCE_SLOT_START;
    private static final int RESOURCE_COUNT = AutoCraftingBlockEntity.RESOURCE_SLOT_COUNT;
    private static final int OUTPUT_START = AutoCraftingBlockEntity.OUTPUT_SLOT_START;
    private static final int OUTPUT_COUNT = AutoCraftingBlockEntity.OUTPUT_SLOT_COUNT;
    private final BlockPos pos;
    private final Level level;
    private final AutoCraftingBlockEntity station;
    private final Container container;
    private final ResultContainer resultSlots = new ResultContainer();

    public AutoCraftingMenu(int id, Inventory inventory, BlockPos pos) {
        super(AWCoreRegistryAccess.menu(AWCoreIds.AUTO_CRAFTING), id);
        this.pos = pos;
        this.level = inventory.player.level();
        BlockEntity entity = level.getBlockEntity(pos);
        this.station = entity instanceof AutoCraftingBlockEntity auto ? auto : null;
        this.container = station == null ? new SimpleContainer(AutoCraftingBlockEntity.SLOT_COUNT) : station;
        addSlot(new Slot(resultSlots, 0, 134, 26) { @Override public boolean mayPlace(ItemStack stack) { return false; } @Override public boolean mayPickup(Player player) { return false; } });
        addSlot(new Slot(container, BOOK_SLOT, 8, 26) { @Override public boolean mayPlace(ItemStack stack) { return stack.getItem() instanceof ResearchBookItem; } });
        for (int row = 0; row < 3; row++) for (int col = 0; col < 3; col++) addSlot(new Slot(container, CRAFT_START + row * 3 + col, 62 + col * 18, 8 + row * 18));
        for (int col = 0; col < OUTPUT_COUNT; col++) addSlot(new Slot(container, OUTPUT_START + col, 8 + col * 18, 66));
        for (int row = 0; row < 2; row++) for (int col = 0; col < 9; col++) addSlot(new Slot(container, RESOURCE_START + row * 9 + col, 8 + col * 18, 84 + row * 18));
        addPlayerInventory(inventory);
        slotsChanged(container);
    }

    @Override public void slotsChanged(Container changedContainer) {
        if (level.isClientSide) return;
        CraftingContainer crafting = template(container);
        resultSlots.setItem(0, result(level, crafting));
        broadcastChanges();
    }

    private void addPlayerInventory(Inventory inventory) {
        for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 132 + row * 18));
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, 190));
    }

    public int getStoredEnergy() { return station == null ? 0 : station.getStoredEnergy(); }
    public int getMaxEnergy() { return station == null ? 0 : station.getMaxEnergy(); }
    public boolean hasStation() { return station != null; }

    @Override public boolean stillValid(Player player) { return stillValid(ContainerLevelAccess.create(player.level(), pos), player, AWCoreRegistryAccess.block(AWCoreIds.AUTO_CRAFTING)); }
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot source = slots.get(index);
        if (!source.hasItem()) return ItemStack.EMPTY;

        ItemStack original = source.getItem().copy();
        ItemStack moving = source.getItem();
        int storageStart = 2 + AutoCraftingBlockEntity.CRAFT_SLOT_COUNT;
        int outputStart = storageStart + RESOURCE_COUNT;
        int playerStart = outputStart + OUTPUT_COUNT;
        int playerEnd = playerStart + 36;

        boolean moved;
        if (index < 2) {
            moved = moveItemStackTo(moving, playerStart, playerEnd, false);
        } else if (index < storageStart) {
            moved = moveItemStackTo(moving, storageStart, outputStart, false);
        } else if (index < outputStart) {
            moved = moveItemStackTo(moving, playerStart, playerEnd, false);
        } else if (index < playerStart) {
            moved = moveItemStackTo(moving, playerStart, playerEnd, false);
        } else {
            moved = moving.getItem() instanceof ResearchBookItem
                    ? moveItemStackTo(moving, BOOK_SLOT + 1, BOOK_SLOT + 2, false)
                    : moveItemStackTo(moving, storageStart, outputStart, false);
        }
        if (!moved) return ItemStack.EMPTY;
        if (moving.isEmpty()) source.set(ItemStack.EMPTY);
        else source.setChanged();
        source.onTake(player, moving);
        return original;
    }

    @Override public boolean clickMenuButton(Player player, int id) {
        return id == CRAFT_BUTTON && station != null && !level.isClientSide && station.craftOnce();
    }

    public static boolean canCraft(Level level, AutoCraftingBlockEntity station) {
        if (level == null || station == null) return false;
        CraftingContainer template = template(station);
        ItemStack result = result(level, template);
        return !result.isEmpty() && researchUnlocked(station, template) && hasResources(station, template) && hasOutputSpace(station, result);
    }

    public static boolean craftOnce(Level level, AutoCraftingBlockEntity station) {
        if (!canCraft(level, station)) return false;
        CraftingContainer template = template(station);
        Map<StackKey, Integer> required = required(template);
        for (Map.Entry<StackKey, Integer> entry : required.entrySet()) removeResources(station, entry.getKey().stack, entry.getValue());
        ItemStack result = result(level, template);
        insertOutput(station, result);
        station.setChanged();
        return true;
    }

    private static CraftingContainer template(Container container) {
        CraftingContainer crafting = new TransientCraftingContainer(new AbstractContainerMenu(null, -1) {
            @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }
            @Override public boolean stillValid(Player player) { return true; }
        }, 3, 3);
        for (int i = 0; i < 9; i++) crafting.setItem(i, container.getItem(AutoCraftingBlockEntity.CRAFT_SLOT_START + i));
        return crafting;
    }

    private static ItemStack result(Level level, CraftingContainer crafting) {
        EngineeringRecipeMatch engineering = EngineeringRecipeLogic.match(items(crafting));
        if (engineering.isPresent()) return engineering.result();
        Optional<CraftingRecipe> recipe = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, crafting, level);
        return recipe.map(value -> value.assemble(crafting, level.registryAccess())).orElse(ItemStack.EMPTY);
    }

    private static boolean researchUnlocked(Container container, CraftingContainer crafting) {
        String required = EngineeringRecipeLogic.match(items(crafting)).requiredResearch();
        if (required == null) return true;
        ItemStack book = container.getItem(AutoCraftingBlockEntity.BOOK_SLOT);
        return !book.isEmpty() && EngineeringRecipeLogic.hasCompletedResearch(ResearchBookItem.getCompletedResearch(book), required);
    }

    private static boolean hasResources(Container container, CraftingContainer template) {
        for (Map.Entry<StackKey, Integer> entry : required(template).entrySet()) {
            int count = 0;
            for (int i = 0; i < AutoCraftingBlockEntity.RESOURCE_SLOT_COUNT; i++) {
                ItemStack stack = container.getItem(AutoCraftingBlockEntity.RESOURCE_SLOT_START + i);
                if (!stack.isEmpty() && ItemStack.isSameItemSameTags(stack, entry.getKey().stack)) count += stack.getCount();
            }
            if (count < entry.getValue()) return false;
        }
        return true;
    }

    private static boolean hasOutputSpace(Container container, ItemStack result) {
        int remaining = result.getCount();
        for (int i = 0; i < AutoCraftingBlockEntity.OUTPUT_SLOT_COUNT; i++) {
            ItemStack stack = container.getItem(AutoCraftingBlockEntity.OUTPUT_SLOT_START + i);
            if (!stack.isEmpty() && ItemStack.isSameItemSameTags(stack, result)) remaining -= Math.max(0, stack.getMaxStackSize() - stack.getCount());
        }
        for (int i = 0; i < AutoCraftingBlockEntity.OUTPUT_SLOT_COUNT && remaining > 0; i++) if (container.getItem(AutoCraftingBlockEntity.OUTPUT_SLOT_START + i).isEmpty()) remaining -= result.getMaxStackSize();
        return remaining <= 0;
    }

    private static void removeResources(Container container, ItemStack template, int count) {
        for (int i = 0; i < AutoCraftingBlockEntity.RESOURCE_SLOT_COUNT && count > 0; i++) {
            ItemStack stack = container.getItem(AutoCraftingBlockEntity.RESOURCE_SLOT_START + i);
            if (!stack.isEmpty() && ItemStack.isSameItemSameTags(stack, template)) {
                int moved = Math.min(count, stack.getCount());
                stack.shrink(moved);
                count -= moved;
            }
        }
    }

    private static void insertOutput(Container container, ItemStack result) {
        for (int i = 0; i < AutoCraftingBlockEntity.OUTPUT_SLOT_COUNT && !result.isEmpty(); i++) {
            ItemStack stack = container.getItem(AutoCraftingBlockEntity.OUTPUT_SLOT_START + i);
            if (!stack.isEmpty() && ItemStack.isSameItemSameTags(stack, result)) {
                int moved = Math.min(result.getCount(), stack.getMaxStackSize() - stack.getCount());
                stack.grow(moved); result.shrink(moved);
            }
        }
        for (int i = 0; i < AutoCraftingBlockEntity.OUTPUT_SLOT_COUNT && !result.isEmpty(); i++) if (container.getItem(AutoCraftingBlockEntity.OUTPUT_SLOT_START + i).isEmpty()) {
            int moved = Math.min(result.getCount(), result.getMaxStackSize());
            container.setItem(AutoCraftingBlockEntity.OUTPUT_SLOT_START + i, result.copyWithCount(moved)); result.shrink(moved);
        }
    }

    private static Map<StackKey, Integer> required(CraftingContainer template) {
        Map<StackKey, Integer> values = new LinkedHashMap<>();
        for (int i = 0; i < 9; i++) { ItemStack stack = template.getItem(i); if (!stack.isEmpty()) values.merge(new StackKey(stack.copyWithCount(1)), stack.getCount(), Integer::sum); }
        return values;
    }

    private static ItemStack[] items(CraftingContainer crafting) { ItemStack[] values = new ItemStack[9]; for (int i = 0; i < 9; i++) values[i] = crafting.getItem(i); return values; }
    private record StackKey(ItemStack stack) { @Override public boolean equals(Object o) { return o instanceof StackKey other && ItemStack.isSameItemSameTags(stack, other.stack); } @Override public int hashCode() { return stack.getItem().hashCode() * 31 + (stack.getTag() == null ? 0 : stack.getTag().hashCode()); } }
}
