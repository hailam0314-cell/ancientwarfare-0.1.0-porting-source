package net.shadowmage.ancientwarfare.core.common.npc;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public final class WorkOrderData {
    public static final int MAX_ENTRIES = 8;
    public static final int WORK_LENGTH_STEP = 1200;
    private static final String ORDERS_TAG = "orders";
    private static final String ENTRIES_TAG = "entryList";
    private static final String POS_TAG = "pos";
    private static final String DIMENSION_TAG = "dim";
    private static final String LENGTH_TAG = "length";
    private static final String PRIORITY_TAG = "priorityType";
    private static final String NIGHT_SHIFT_TAG = "nightShift";

    private WorkOrderData() {}

    public static List<BlockPos> getEntries(ItemStack stack) {
        return getWorkEntries(stack).stream().map(WorkEntry::pos).toList();
    }

    public static List<WorkEntry> getWorkEntries(ItemStack stack) {
        List<WorkEntry> entries = new ArrayList<>();
        CompoundTag orders = getOrdersTag(stack);
        if (orders == null) {
            return entries;
        }
        ListTag list = orders.getList(ENTRIES_TAG, Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            entries.add(new WorkEntry(
                    BlockPos.of(entry.getLong(POS_TAG)),
                    entry.getString(DIMENSION_TAG),
                    entry.getInt(LENGTH_TAG)));
        }
        return entries;
    }

    public static boolean addEntry(ItemStack stack, BlockPos pos) {
        return addEntry(stack, null, pos);
    }

    public static boolean addEntry(ItemStack stack, Level level, BlockPos pos) {
        List<WorkEntry> entries = getWorkEntries(stack);
        if (pos == null || entries.stream().anyMatch(entry -> entry.pos().equals(pos)) || entries.size() >= MAX_ENTRIES) {
            return false;
        }
        String dimension = level == null ? "" : level.dimension().location().toString();
        CompoundTag existingOrders = getOrdersTag(stack);
        if (existingOrders != null && !dimension.equals(existingOrders.getString(DIMENSION_TAG))) {
            entries.clear();
        }
        entries.add(new WorkEntry(pos.immutable(), dimension, 0));
        setWorkEntries(stack, entries);
        return true;
    }

    public static String getDimension(ItemStack stack) {
        CompoundTag orders = getOrdersTag(stack);
        return orders == null ? "" : orders.getString(DIMENSION_TAG);
    }

    public static boolean matchesDimension(ItemStack stack, Level level) {
        String dimension = getDimension(stack);
        return dimension.isEmpty() || (level != null && dimension.equals(level.dimension().location().toString()));
    }

    public static boolean removeEntry(ItemStack stack, BlockPos pos) {
        List<WorkEntry> entries = getWorkEntries(stack);
        boolean removed = entries.removeIf(entry -> entry.pos().equals(pos));
        if (removed) {
            setWorkEntries(stack, entries);
        }
        return removed;
    }

    public static boolean removeEntry(ItemStack stack, int index) {
        List<WorkEntry> entries = getWorkEntries(stack);
        if (index < 0 || index >= entries.size()) {
            return false;
        }
        entries.remove(index);
        setWorkEntries(stack, entries);
        return true;
    }

    public static void incrementWorkLength(ItemStack stack, int index) {
        updateWorkLength(stack, index, WORK_LENGTH_STEP);
    }

    public static void decrementWorkLength(ItemStack stack, int index) {
        updateWorkLength(stack, index, -WORK_LENGTH_STEP);
    }

    public static PriorityType getPriorityType(ItemStack stack) {
        CompoundTag orders = getOrdersTag(stack);
        if (orders == null || !orders.contains(PRIORITY_TAG)) {
            return PriorityType.ROUTE;
        }
        int ordinal = orders.getInt(PRIORITY_TAG);
        PriorityType[] values = PriorityType.values();
        return ordinal >= 0 && ordinal < values.length ? values[ordinal] : PriorityType.ROUTE;
    }

    public static void togglePriority(ItemStack stack) {
        PriorityType[] values = PriorityType.values();
        PriorityType next = values[(getPriorityType(stack).ordinal() + 1) % values.length];
        getOrCreateOrdersTag(stack).putInt(PRIORITY_TAG, next.ordinal());
    }

    public static boolean isNightShift(ItemStack stack) {
        CompoundTag orders = getOrdersTag(stack);
        return orders != null && orders.getBoolean(NIGHT_SHIFT_TAG);
    }

    public static void toggleShift(ItemStack stack) {
        getOrCreateOrdersTag(stack).putBoolean(NIGHT_SHIFT_TAG, !isNightShift(stack));
    }

    public static void clear(ItemStack stack) {
        stack.getOrCreateTag().remove(ORDERS_TAG);
    }

    public static void setEntries(ItemStack stack, List<BlockPos> entries) {
        CompoundTag orders = new CompoundTag();
        ListTag list = new ListTag();
        entries.stream().limit(MAX_ENTRIES).forEach(pos -> {
            CompoundTag entry = new CompoundTag();
            entry.putLong(POS_TAG, pos.asLong());
            entry.putInt(LENGTH_TAG, 0);
            list.add(entry);
        });
        CompoundTag current = getOrdersTag(stack);
        if (current != null) {
            orders.putString(DIMENSION_TAG, current.getString(DIMENSION_TAG));
            orders.putInt(PRIORITY_TAG, current.getInt(PRIORITY_TAG));
            orders.putBoolean(NIGHT_SHIFT_TAG, current.getBoolean(NIGHT_SHIFT_TAG));
        }
        orders.put(ENTRIES_TAG, list);
        stack.getOrCreateTag().put(ORDERS_TAG, orders);
    }

    public static void setWorkEntries(ItemStack stack, List<WorkEntry> entries) {
        CompoundTag current = getOrdersTag(stack);
        CompoundTag orders = new CompoundTag();
        if (current != null) {
            orders.putInt(PRIORITY_TAG, current.getInt(PRIORITY_TAG));
            orders.putBoolean(NIGHT_SHIFT_TAG, current.getBoolean(NIGHT_SHIFT_TAG));
        } else {
            orders.putInt(PRIORITY_TAG, PriorityType.ROUTE.ordinal());
            orders.putBoolean(NIGHT_SHIFT_TAG, false);
        }

        ListTag list = new ListTag();
        entries.stream().limit(MAX_ENTRIES).forEach(workEntry -> {
            CompoundTag entry = new CompoundTag();
            entry.putLong(POS_TAG, workEntry.pos().asLong());
            entry.putString(DIMENSION_TAG, workEntry.dimension());
            entry.putInt(LENGTH_TAG, Math.max(0, workEntry.workLength()));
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

    private static CompoundTag getOrCreateOrdersTag(ItemStack stack) {
        CompoundTag tag = stack.getOrCreateTag();
        if (!tag.contains(ORDERS_TAG, Tag.TAG_COMPOUND)) {
            CompoundTag orders = new CompoundTag();
            orders.put(ENTRIES_TAG, new ListTag());
            orders.putInt(PRIORITY_TAG, PriorityType.ROUTE.ordinal());
            orders.putBoolean(NIGHT_SHIFT_TAG, false);
            tag.put(ORDERS_TAG, orders);
        }
        return tag.getCompound(ORDERS_TAG);
    }

    private static void updateWorkLength(ItemStack stack, int index, int delta) {
        List<WorkEntry> entries = getWorkEntries(stack);
        if (index < 0 || index >= entries.size()) {
            return;
        }
        WorkEntry entry = entries.get(index);
        entries.set(index, new WorkEntry(entry.pos(), entry.dimension(), Math.max(0, entry.workLength() + delta)));
        setWorkEntries(stack, entries);
    }

    public record WorkEntry(BlockPos pos, String dimension, int workLength) {}

    public enum PriorityType {
        SITE_NEED,
        ROUTE,
        TIMED
    }
}
