package net.shadowmage.ancientwarfare.core.common.npc;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

public final class TradeOrderData {
    public static final int MAX_TRADES = 8;
    public static final int TRADE_GRID_SIZE = 9;
    private static final String ORDERS_TAG = "orders";
    private static final String TRADE_LIST_TAG = "tradeList";
    private static final String INPUT_TAG = "input";
    private static final String OUTPUT_TAG = "output";
    private static final String INPUTS_TAG = "inputs";
    private static final String OUTPUTS_TAG = "outputs";
    private static final String SLOT_TAG = "slot";

    private TradeOrderData() {}

    public static List<TradeEntry> getTrades(ItemStack stack) {
        List<TradeEntry> trades = new ArrayList<>();
        CompoundTag orders = getOrdersTag(stack);
        if (orders == null) {
            return trades;
        }
        ListTag list = orders.getList(TRADE_LIST_TAG, Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag trade = list.getCompound(i);
            trades.add(new TradeEntry(readStacks(trade, INPUTS_TAG, INPUT_TAG), readStacks(trade, OUTPUTS_TAG, OUTPUT_TAG)));
        }
        return trades;
    }

    public static boolean addTrade(ItemStack stack) {
        List<TradeEntry> trades = getTrades(stack);
        if (trades.size() >= MAX_TRADES) {
            return false;
        }
        trades.add(TradeEntry.empty());
        setTrades(stack, trades);
        return true;
    }

    public static boolean moveTradeUp(ItemStack stack, int index) {
        List<TradeEntry> trades = getTrades(stack);
        if (index <= 0 || index >= trades.size()) {
            return false;
        }
        TradeEntry entry = trades.remove(index);
        trades.add(index - 1, entry);
        setTrades(stack, trades);
        return true;
    }

    public static boolean moveTradeDown(ItemStack stack, int index) {
        List<TradeEntry> trades = getTrades(stack);
        if (index < 0 || index >= trades.size() - 1) {
            return false;
        }
        TradeEntry entry = trades.remove(index);
        trades.add(index + 1, entry);
        setTrades(stack, trades);
        return true;
    }

    public static boolean setTradeSlot(ItemStack stack, int tradeIndex, boolean output, int slot, ItemStack value) {
        if (slot < 0 || slot >= TRADE_GRID_SIZE) {
            return false;
        }
        List<TradeEntry> trades = getTrades(stack);
        if (tradeIndex < 0 || tradeIndex >= trades.size()) {
            return false;
        }
        TradeEntry entry = trades.get(tradeIndex);
        List<ItemStack> inputs = copyStacks(entry.inputs());
        List<ItemStack> outputs = copyStacks(entry.outputs());
        ItemStack ghost = value == null || value.isEmpty() ? ItemStack.EMPTY : value.copy();
        if (!ghost.isEmpty()) {
            ghost.setCount(Math.min(ghost.getCount(), ghost.getMaxStackSize()));
        }
        (output ? outputs : inputs).set(slot, ghost);
        trades.set(tradeIndex, new TradeEntry(inputs, outputs));
        setTrades(stack, trades);
        return true;
    }

    public static boolean removeTrade(ItemStack stack, int index) {
        List<TradeEntry> trades = getTrades(stack);
        if (index < 0 || index >= trades.size()) {
            return false;
        }
        trades.remove(index);
        setTrades(stack, trades);
        return true;
    }

    public static boolean isValidTradeOrder(ItemStack stack) {
        return getTrades(stack).stream().anyMatch(TradeEntry::isValid);
    }

    private static void setTrades(ItemStack stack, List<TradeEntry> trades) {
        CompoundTag orders = new CompoundTag();
        ListTag list = new ListTag();
        trades.stream().limit(MAX_TRADES).forEach(entry -> {
            CompoundTag trade = new CompoundTag();
            writeStacks(trade, INPUTS_TAG, entry.inputs());
            writeStacks(trade, OUTPUTS_TAG, entry.outputs());
            list.add(trade);
        });
        orders.put(TRADE_LIST_TAG, list);
        stack.getOrCreateTag().put(ORDERS_TAG, orders);
    }

    private static List<ItemStack> readStacks(CompoundTag trade, String listKey, String legacyKey) {
        List<ItemStack> stacks = emptyStacks();
        if (trade.contains(listKey, Tag.TAG_LIST)) {
            ListTag list = trade.getList(listKey, Tag.TAG_COMPOUND);
            for (int i = 0; i < list.size(); i++) {
                CompoundTag stackTag = list.getCompound(i);
                int slot = stackTag.getInt(SLOT_TAG);
                if (slot >= 0 && slot < TRADE_GRID_SIZE) {
                    stacks.set(slot, ItemStack.of(stackTag));
                }
            }
        } else if (trade.contains(legacyKey, Tag.TAG_COMPOUND)) {
            stacks.set(0, ItemStack.of(trade.getCompound(legacyKey)));
        }
        return stacks;
    }

    private static void writeStacks(CompoundTag trade, String listKey, List<ItemStack> stacks) {
        ListTag list = new ListTag();
        for (int i = 0; i < Math.min(TRADE_GRID_SIZE, stacks.size()); i++) {
            ItemStack stack = stacks.get(i);
            if (stack.isEmpty()) {
                continue;
            }
            CompoundTag stackTag = stack.save(new CompoundTag());
            stackTag.putInt(SLOT_TAG, i);
            list.add(stackTag);
        }
        trade.put(listKey, list);
    }

    private static List<ItemStack> emptyStacks() {
        List<ItemStack> stacks = new ArrayList<>();
        for (int i = 0; i < TRADE_GRID_SIZE; i++) {
            stacks.add(ItemStack.EMPTY);
        }
        return stacks;
    }

    private static List<ItemStack> copyStacks(List<ItemStack> source) {
        List<ItemStack> stacks = emptyStacks();
        for (int i = 0; i < Math.min(TRADE_GRID_SIZE, source.size()); i++) {
            stacks.set(i, source.get(i).copy());
        }
        return stacks;
    }

    private static CompoundTag getOrdersTag(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(ORDERS_TAG, Tag.TAG_COMPOUND)) {
            return null;
        }
        return tag.getCompound(ORDERS_TAG);
    }

    public record TradeEntry(List<ItemStack> inputs, List<ItemStack> outputs) {
        private static TradeEntry empty() {
            return new TradeEntry(emptyStacks(), emptyStacks());
        }

        public boolean isValid() {
            return inputs.stream().anyMatch(stack -> !stack.isEmpty()) && outputs.stream().anyMatch(stack -> !stack.isEmpty());
        }
    }
}
