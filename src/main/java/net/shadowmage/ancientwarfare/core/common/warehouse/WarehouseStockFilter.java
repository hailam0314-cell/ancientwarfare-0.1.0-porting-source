package net.shadowmage.ancientwarfare.core.common.warehouse;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

public class WarehouseStockFilter {
    private static final String ITEM_TAG = "Item";
    private static final String TARGET_TAG = "Target";
    private static final String EQUALITY_TAG = "Equality";

    private ItemStack item = ItemStack.EMPTY;
    private int quantity;
    private int target;
    private Equality equality = Equality.EQUAL;

    public ItemStack item() {
        return item;
    }

    public int quantity() {
        return quantity;
    }

    public int target() {
        return target;
    }

    public Equality equality() {
        return equality;
    }

    public void setItem(ItemStack stack) {
        item = stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1);
    }

    public void setQuantity(int quantity) {
        this.quantity = Math.max(0, quantity);
    }

    public void adjustTarget(int delta) {
        target = Math.max(0, target + delta);
    }

    public void cycleEquality() {
        equality = equality.next();
    }

    public boolean passes() {
        return !item.isEmpty() && equality.test(quantity, target);
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        if (!item.isEmpty()) {
            tag.put(ITEM_TAG, item.save(new CompoundTag()));
        }
        tag.putInt(TARGET_TAG, target);
        tag.putInt(EQUALITY_TAG, equality.ordinal());
        return tag;
    }

    public void load(CompoundTag tag) {
        item = tag.contains(ITEM_TAG) ? ItemStack.of(tag.getCompound(ITEM_TAG)) : ItemStack.EMPTY;
        if (!item.isEmpty()) {
            item.setCount(1);
        }
        target = Math.max(0, tag.getInt(TARGET_TAG));
        int index = tag.getInt(EQUALITY_TAG);
        equality = index >= 0 && index < Equality.values().length ? Equality.values()[index] : Equality.EQUAL;
    }

    public enum Equality {
        EQUAL("=") {
            @Override
            boolean test(int quantity, int target) {
                return target > 0 && quantity == target;
            }
        },
        GREATER(">") {
            @Override
            boolean test(int quantity, int target) {
                return target > 0 && quantity > target;
            }
        },
        LESS("<") {
            @Override
            boolean test(int quantity, int target) {
                return target > 0 && quantity < target;
            }
        },
        GREATER_EQUAL(">=") {
            @Override
            boolean test(int quantity, int target) {
                return target > 0 && quantity >= target;
            }
        },
        LESS_EQUAL("<=") {
            @Override
            boolean test(int quantity, int target) {
                return target > 0 && quantity <= target;
            }
        };

        private final String label;

        Equality(String label) {
            this.label = label;
        }

        public String label() {
            return label;
        }

        public Equality next() {
            return values()[(ordinal() + 1) % values().length];
        }

        abstract boolean test(int quantity, int target);
    }
}
