package net.shadowmage.ancientwarfare.core.common.npc;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public final class RoutingOrderData {
    public static final int MAX_ENTRIES = 16;
    public static final int FILTER_SLOTS = 12;
    private static final String ORDERS_TAG = "orders";
    private static final String ENTRIES_TAG = "entryList";
    private static final String POS_TAG = "pos";
    private static final String DIMENSION_TAG = "dim";
    private static final String SIDE_TAG = "side";
    private static final String TYPE_TAG = "type";
    private static final String FILTER_LIST_TAG = "filterList";
    private static final String SLOT_TAG = "slot";
    private static final String IGNORE_DAMAGE_TAG = "ignoreDamage";
    private static final String IGNORE_TAG_TAG = "ignoreTag";

    private RoutingOrderData() {}

    public static List<RouteEntry> getEntries(ItemStack stack) {
        List<RouteEntry> entries = new ArrayList<>();
        CompoundTag orders = getOrdersTag(stack);
        if (orders == null) {
            return entries;
        }
        ListTag list = orders.getList(ENTRIES_TAG, Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            entries.add(new RouteEntry(
                    BlockPos.of(entry.getLong(POS_TAG)),
                    entry.getString(DIMENSION_TAG),
                    direction(entry.getInt(SIDE_TAG)),
                    routeType(entry.getInt(TYPE_TAG)),
                    readFilters(entry),
                    entry.getBoolean(IGNORE_DAMAGE_TAG),
                    entry.getBoolean(IGNORE_TAG_TAG)));
        }
        return entries;
    }

    public static boolean addEntry(ItemStack stack, Level level, BlockPos pos, Direction side) {
        List<RouteEntry> entries = getEntries(stack);
        if (pos == null || entries.size() >= MAX_ENTRIES) {
            return false;
        }
        String dimension = level == null ? "" : level.dimension().location().toString();
        entries.add(new RouteEntry(pos.immutable(), dimension, side == null ? Direction.DOWN : side, RouteType.FILL_TARGET_TO, emptyFilters(), false, false));
        setEntries(stack, entries);
        return true;
    }

    public static boolean removeEntry(ItemStack stack, int index) {
        List<RouteEntry> entries = getEntries(stack);
        if (index < 0 || index >= entries.size()) {
            return false;
        }
        entries.remove(index);
        setEntries(stack, entries);
        return true;
    }

    public static void cycleSide(ItemStack stack, int index) {
        List<RouteEntry> entries = getEntries(stack);
        if (index < 0 || index >= entries.size()) {
            return;
        }
        RouteEntry entry = entries.get(index);
        Direction[] values = Direction.values();
        entries.set(index, new RouteEntry(entry.pos(), entry.dimension(), values[(entry.side().ordinal() + 1) % values.length], entry.routeType(), entry.filters(), entry.ignoreDamage(), entry.ignoreTag()));
        setEntries(stack, entries);
    }

    public static void cycleRouteType(ItemStack stack, int index) {
        List<RouteEntry> entries = getEntries(stack);
        if (index < 0 || index >= entries.size()) {
            return;
        }
        RouteEntry entry = entries.get(index);
        RouteType[] values = RouteType.values();
        entries.set(index, new RouteEntry(entry.pos(), entry.dimension(), entry.side(), values[(entry.routeType().ordinal() + 1) % values.length], entry.filters(), entry.ignoreDamage(), entry.ignoreTag()));
        setEntries(stack, entries);
    }

    public static void toggleIgnoreDamage(ItemStack stack, int index) {
        List<RouteEntry> entries = getEntries(stack);
        if (index < 0 || index >= entries.size()) {
            return;
        }
        RouteEntry entry = entries.get(index);
        entries.set(index, new RouteEntry(entry.pos(), entry.dimension(), entry.side(), entry.routeType(), entry.filters(), !entry.ignoreDamage(), entry.ignoreTag()));
        setEntries(stack, entries);
    }

    public static void toggleIgnoreTag(ItemStack stack, int index) {
        List<RouteEntry> entries = getEntries(stack);
        if (index < 0 || index >= entries.size()) {
            return;
        }
        RouteEntry entry = entries.get(index);
        entries.set(index, new RouteEntry(entry.pos(), entry.dimension(), entry.side(), entry.routeType(), entry.filters(), entry.ignoreDamage(), !entry.ignoreTag()));
        setEntries(stack, entries);
    }

    public static boolean moveEntryUp(ItemStack stack, int index) {
        List<RouteEntry> entries = getEntries(stack);
        if (index <= 0 || index >= entries.size()) {
            return false;
        }
        RouteEntry entry = entries.remove(index);
        entries.add(index - 1, entry);
        setEntries(stack, entries);
        return true;
    }

    public static boolean moveEntryDown(ItemStack stack, int index) {
        List<RouteEntry> entries = getEntries(stack);
        if (index < 0 || index >= entries.size() - 1) {
            return false;
        }
        RouteEntry entry = entries.remove(index);
        entries.add(index + 1, entry);
        setEntries(stack, entries);
        return true;
    }

    public static boolean setFilter(ItemStack stack, int entryIndex, int filterSlot, ItemStack value) {
        if (filterSlot < 0 || filterSlot >= FILTER_SLOTS) {
            return false;
        }
        List<RouteEntry> entries = getEntries(stack);
        if (entryIndex < 0 || entryIndex >= entries.size()) {
            return false;
        }
        RouteEntry entry = entries.get(entryIndex);
        List<ItemStack> filters = copyFilters(entry.filters());
        ItemStack ghost = value == null || value.isEmpty() ? ItemStack.EMPTY : value.copy();
        if (!ghost.isEmpty()) {
            ghost.setCount(Math.min(ghost.getCount(), ghost.getMaxStackSize()));
        }
        filters.set(filterSlot, ghost);
        entries.set(entryIndex, new RouteEntry(entry.pos(), entry.dimension(), entry.side(), entry.routeType(), filters, entry.ignoreDamage(), entry.ignoreTag()));
        setEntries(stack, entries);
        return true;
    }

    private static void setEntries(ItemStack stack, List<RouteEntry> entries) {
        CompoundTag orders = new CompoundTag();
        ListTag list = new ListTag();
        entries.stream().limit(MAX_ENTRIES).forEach(routeEntry -> {
            CompoundTag entry = new CompoundTag();
            entry.putLong(POS_TAG, routeEntry.pos().asLong());
            entry.putString(DIMENSION_TAG, routeEntry.dimension());
            entry.putInt(SIDE_TAG, routeEntry.side().ordinal());
            entry.putInt(TYPE_TAG, routeEntry.routeType().ordinal());
            entry.putBoolean(IGNORE_DAMAGE_TAG, routeEntry.ignoreDamage());
            entry.putBoolean(IGNORE_TAG_TAG, routeEntry.ignoreTag());
            writeFilters(entry, routeEntry.filters());
            list.add(entry);
        });
        orders.put(ENTRIES_TAG, list);
        stack.getOrCreateTag().put(ORDERS_TAG, orders);
    }

    private static CompoundTag getOrdersTag(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(ORDERS_TAG, Tag.TAG_COMPOUND)) {
            return null;
        }
        return tag.getCompound(ORDERS_TAG);
    }

    private static Direction direction(int ordinal) {
        Direction[] values = Direction.values();
        return ordinal >= 0 && ordinal < values.length ? values[ordinal] : Direction.DOWN;
    }

    private static RouteType routeType(int ordinal) {
        RouteType[] values = RouteType.values();
        return ordinal >= 0 && ordinal < values.length ? values[ordinal] : RouteType.FILL_TARGET_TO;
    }

    private static List<ItemStack> emptyFilters() {
        List<ItemStack> filters = new ArrayList<>();
        for (int i = 0; i < FILTER_SLOTS; i++) {
            filters.add(ItemStack.EMPTY);
        }
        return filters;
    }

    private static List<ItemStack> copyFilters(List<ItemStack> source) {
        List<ItemStack> filters = emptyFilters();
        for (int i = 0; i < Math.min(FILTER_SLOTS, source.size()); i++) {
            filters.set(i, source.get(i).copy());
        }
        return filters;
    }

    private static List<ItemStack> readFilters(CompoundTag entry) {
        List<ItemStack> filters = emptyFilters();
        ListTag list = entry.getList(FILTER_LIST_TAG, Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag stackTag = list.getCompound(i);
            int slot = stackTag.getInt(SLOT_TAG);
            if (slot >= 0 && slot < FILTER_SLOTS) {
                filters.set(slot, ItemStack.of(stackTag));
            }
        }
        return filters;
    }

    private static void writeFilters(CompoundTag entry, List<ItemStack> filters) {
        ListTag list = new ListTag();
        for (int i = 0; i < Math.min(FILTER_SLOTS, filters.size()); i++) {
            ItemStack filter = filters.get(i);
            if (filter.isEmpty()) {
                continue;
            }
            CompoundTag stackTag = filter.save(new CompoundTag());
            stackTag.putInt(SLOT_TAG, i);
            list.add(stackTag);
        }
        entry.put(FILTER_LIST_TAG, list);
    }

    public record RouteEntry(BlockPos pos, String dimension, Direction side, RouteType routeType, List<ItemStack> filters, boolean ignoreDamage, boolean ignoreTag) {}

    public enum RouteType {
        FILL_TARGET_TO("route.fill.upto"),
        FILL_COURIER_TO("route.take.upto"),
        DEPOSIT_ALL_OF("route.deposit.match"),
        WITHDRAW_ALL_OF("route.withdraw.match"),
        DEPOSIT_ALL_EXCEPT("route.deposit.no_match"),
        WITHDRAW_ALL_EXCEPT("route.withdraw.no_match"),
        DEPOSIT_RATIO("route.deposit.ratio"),
        WITHDRAW_RATIO("route.withdraw.ratio"),
        DEPOSIT_EXACT("route.deposit.exact"),
        WITHDRAW_EXACT("route.withdraw.exact"),
        FILL_MINIMUM("route.fill.minimum"),
        TAKE_MINIMUM("route.take.minimum");

        private final String translationKey;

        RouteType(String translationKey) {
            this.translationKey = translationKey;
        }

        public String translationKey() {
            return translationKey;
        }
    }
}
