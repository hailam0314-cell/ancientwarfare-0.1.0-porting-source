package net.shadowmage.ancientwarfare.core.menu;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.InteractionHand;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreIds;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreRegistryAccess;
import net.shadowmage.ancientwarfare.core.item.BackpackItem;

public class BackpackMenu extends AbstractContainerMenu {
    private final InteractionHand hand;
    private final ItemStack backpackStack;
    private final SimpleContainer backpackInventory;
    private final int backpackSlots;
    private final int blockedHotbarSlot;

    public BackpackMenu(int containerId, Inventory playerInventory, InteractionHand hand) {
        super(AWCoreRegistryAccess.menu(AWCoreIds.BACKPACK), containerId);
        this.hand = hand;
        this.backpackStack = playerInventory.player.getItemInHand(hand);
        this.backpackSlots = BackpackItem.getSlotCount(backpackStack);
        this.blockedHotbarSlot = hand == InteractionHand.MAIN_HAND ? playerInventory.selected : -1;
        this.backpackInventory = new SimpleContainer(backpackSlots) {
            @Override
            public boolean canPlaceItem(int slot, ItemStack stack) {
                return !AWCoreRegistryAccess.is(stack, AWCoreIds.BACKPACK);
            }

            @Override
            public void setChanged() {
                super.setChanged();
                saveBackpackItems();
            }
        };
        loadBackpackItems();

        for (int i = 0; i < backpackSlots; i++) {
            addSlot(new BackpackSlot(backpackInventory, i, 8 + (i % 9) * 18, 8 + (i / 9) * 18));
        }
        addPlayerInventory(playerInventory, 8 + (backpackSlots / 9) * 18 + 8);
    }

    public int getBlockedHotbarSlot() {
        return blockedHotbarSlot;
    }

    public int getBackpackRows() {
        return backpackSlots / 9;
    }

    private void addPlayerInventory(Inventory playerInventory, int top) {
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, top + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            if (col == blockedHotbarSlot) {
                addSlot(new LockedSlot(playerInventory, col, 8 + col * 18, top + 58));
            } else {
                addSlot(new Slot(playerInventory, col, 8 + col * 18, top + 58));
            }
        }
    }

    private void loadBackpackItems() {
        CompoundTag tag = backpackStack.getOrCreateTag();
        if (!tag.contains(BackpackItem.ITEMS_TAG)) {
            return;
        }
        CompoundTag itemsTag = tag.getCompound(BackpackItem.ITEMS_TAG);
        for (int i = 0; i < backpackSlots; i++) {
            if (itemsTag.contains("slot" + i)) {
                backpackInventory.setItem(i, ItemStack.of(itemsTag.getCompound("slot" + i)));
            }
        }
    }

    private void saveBackpackItems() {
        CompoundTag itemsTag = new CompoundTag();
        for (int i = 0; i < backpackSlots; i++) {
            ItemStack stack = backpackInventory.getItem(i);
            if (!stack.isEmpty()) {
                itemsTag.put("slot" + i, stack.save(new CompoundTag()));
            }
        }
        backpackStack.getOrCreateTag().put(BackpackItem.ITEMS_TAG, itemsTag);
    }

    @Override
    public boolean stillValid(Player player) {
        return player.getItemInHand(hand) == backpackStack && AWCoreRegistryAccess.is(backpackStack, AWCoreIds.BACKPACK);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (slot != null && slot.hasItem()) {
            ItemStack stack = slot.getItem();
            result = stack.copy();
            if (index < backpackSlots) {
                if (!moveItemStackTo(stack, backpackSlots, slots.size(), true)) {
                    return ItemStack.EMPTY;
                }
            } else if (!AWCoreRegistryAccess.is(stack, AWCoreIds.BACKPACK)) {
                if (!moveItemStackTo(stack, 0, backpackSlots, false)) {
                    return ItemStack.EMPTY;
                }
            } else {
                return ItemStack.EMPTY;
            }
            if (stack.isEmpty()) {
                slot.set(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
        }
        return result;
    }

    @Override
    public void removed(Player player) {
        saveBackpackItems();
        super.removed(player);
    }

    private static class BackpackSlot extends Slot {
        private BackpackSlot(Container container, int slot, int x, int y) {
            super(container, slot, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return !AWCoreRegistryAccess.is(stack, AWCoreIds.BACKPACK);
        }
    }

    private static class LockedSlot extends Slot {
        private LockedSlot(Container container, int slot, int x, int y) {
            super(container, slot, x, y);
        }

        @Override
        public boolean mayPickup(Player player) {
            return false;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }
    }
}