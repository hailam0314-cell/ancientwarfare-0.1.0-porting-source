package net.shadowmage.ancientwarfare.core.common.npc;

import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreIds;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreRegistryAccess;

public final class UpkeepOrderData {
    public static final int DEFAULT_UPKEEP_AMOUNT = 6000;
    public static final int MIN_UPKEEP_AMOUNT = 200;
    public static final int MAX_UPKEEP_AMOUNT = 24000;
    public static final int UPKEEP_STEP = 200;
    private static final String ORDERS_TAG = "orders";
    private static final String POS_TAG = "upkeepPosition";
    private static final String DIMENSION_TAG = "dim";
    private static final String SIDE_TAG = "side";
    private static final String AMOUNT_TAG = "upkeepAmount";
    private static final String FOOD_TAG = "foodItem";
    private static final String FOOD_COUNT_TAG = "foodCount";

    private UpkeepOrderData() {}

    public static Optional<UpkeepEntry> getEntry(ItemStack stack) {
        CompoundTag orders = getOrdersTag(stack);
        if (orders == null || !orders.contains(POS_TAG)) {
            return Optional.empty();
        }
        return Optional.of(new UpkeepEntry(
                BlockPos.of(orders.getLong(POS_TAG)),
                orders.getString(DIMENSION_TAG),
                direction(orders.getInt(SIDE_TAG)),
                clampAmount(orders.getInt(AMOUNT_TAG))));
    }

    public static boolean setTarget(ItemStack stack, Level level, BlockPos pos, Direction side) {
        if (!AWCoreRegistryAccess.is(stack, AWCoreIds.UPKEEP_ORDER) || level == null || pos == null) {
            return false;
        }
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity == null) {
            return false;
        }
        UpkeepEntry previous = getEntry(stack).orElse(null);
        setEntry(stack, new UpkeepEntry(
                pos.immutable(),
                level.dimension().location().toString(),
                side == null ? Direction.DOWN : side,
                previous == null ? DEFAULT_UPKEEP_AMOUNT : previous.upkeepAmount()));
        return true;
    }

    public static void clear(ItemStack stack) {
        if (stack.hasTag()) {
            stack.getOrCreateTag().remove(ORDERS_TAG);
        }
    }

    public static ItemStack getFoodTarget(ItemStack stack) {
        CompoundTag orders = getOrdersTag(stack);
        if (orders == null || !orders.contains(FOOD_TAG, Tag.TAG_COMPOUND)) {
            return ItemStack.EMPTY;
        }
        ItemStack result = ItemStack.of(orders.getCompound(FOOD_TAG));
        result.setCount(Math.max(1, Math.min(64, orders.getInt(FOOD_COUNT_TAG))));
        return result;
    }

    public static void setFoodTarget(ItemStack stack, ItemStack food) {
        CompoundTag orders = getOrdersTag(stack);
        if (orders == null) {
            return;
        }
        if (food == null || food.isEmpty()) {
            orders.remove(FOOD_TAG);
            orders.remove(FOOD_COUNT_TAG);
            return;
        }
        ItemStack one = food.copy();
        one.setCount(1);
        orders.put(FOOD_TAG, one.save(new CompoundTag()));
        orders.putInt(FOOD_COUNT_TAG, Math.max(1, Math.min(64, food.getCount())));
    }

    public static void changeFoodCount(ItemStack stack, int delta) {
        CompoundTag orders = getOrdersTag(stack);
        if (orders == null || !orders.contains(FOOD_TAG, Tag.TAG_COMPOUND)) {
            return;
        }
        int count = Math.max(1, Math.min(64, orders.getInt(FOOD_COUNT_TAG) + delta));
        orders.putInt(FOOD_COUNT_TAG, count);
    }

    public static void cycleSide(ItemStack stack) {
        UpkeepEntry entry = getEntry(stack).orElse(null);
        if (entry == null) {
            return;
        }
        Direction[] values = Direction.values();
        setEntry(stack, new UpkeepEntry(entry.pos(), entry.dimension(), values[(entry.side().ordinal() + 1) % values.length], entry.upkeepAmount()));
    }

    public static void incrementAmount(ItemStack stack) {
        changeAmount(stack, UPKEEP_STEP);
    }

    public static void decrementAmount(ItemStack stack) {
        changeAmount(stack, -UPKEEP_STEP);
    }

    private static void changeAmount(ItemStack stack, int delta) {
        UpkeepEntry entry = getEntry(stack).orElse(null);
        if (entry == null) {
            return;
        }
        setEntry(stack, new UpkeepEntry(entry.pos(), entry.dimension(), entry.side(), clampAmount(entry.upkeepAmount() + delta)));
    }

    private static void setEntry(ItemStack stack, UpkeepEntry entry) {
        CompoundTag orders = new CompoundTag();
        orders.putLong(POS_TAG, entry.pos().asLong());
        orders.putString(DIMENSION_TAG, entry.dimension());
        orders.putInt(SIDE_TAG, entry.side().ordinal());
        orders.putInt(AMOUNT_TAG, clampAmount(entry.upkeepAmount()));
        ItemStack food = getFoodTarget(stack);
        if (!food.isEmpty()) {
            ItemStack one = food.copy();
            one.setCount(1);
            orders.put(FOOD_TAG, one.save(new CompoundTag()));
            orders.putInt(FOOD_COUNT_TAG, food.getCount());
        }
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

    private static int clampAmount(int amount) {
        if (amount <= 0) {
            return DEFAULT_UPKEEP_AMOUNT;
        }
        return Math.max(MIN_UPKEEP_AMOUNT, Math.min(MAX_UPKEEP_AMOUNT, amount));
    }

    public record UpkeepEntry(BlockPos pos, String dimension, Direction side, int upkeepAmount) {}
}
