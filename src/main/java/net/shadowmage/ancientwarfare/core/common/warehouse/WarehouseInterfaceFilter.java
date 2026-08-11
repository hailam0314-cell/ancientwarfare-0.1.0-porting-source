package net.shadowmage.ancientwarfare.core.common.warehouse;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

public class WarehouseInterfaceFilter {
    private static final String ITEM_TAG = "Item";
    private static final String QUANTITY_TAG = "Quantity";

    private ItemStack item = ItemStack.EMPTY;
    private int quantity;

    public ItemStack item() {
        return item;
    }

    public int quantity() {
        return quantity;
    }

    public void set(ItemStack stack, int quantity) {
        item = stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1);
        this.quantity = Math.max(0, quantity);
    }

    public void adjustQuantity(int delta) {
        quantity = Math.max(0, quantity + delta);
    }

    public boolean matches(ItemStack stack) {
        return !item.isEmpty() && !stack.isEmpty() && ItemStack.isSameItemSameTags(item, stack);
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putInt(QUANTITY_TAG, quantity);
        if (!item.isEmpty()) {
            tag.put(ITEM_TAG, item.save(new CompoundTag()));
        }
        return tag;
    }

    public void load(CompoundTag tag) {
        quantity = Math.max(0, tag.getInt(QUANTITY_TAG));
        item = tag.contains(ITEM_TAG) ? ItemStack.of(tag.getCompound(ITEM_TAG)) : ItemStack.EMPTY;
        if (!item.isEmpty()) {
            item.setCount(1);
        }
    }
}
