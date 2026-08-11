package net.shadowmage.ancientwarfare.core.menu;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.shadowmage.ancientwarfare.core.common.worksite.WorksiteUpgrade;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreIds;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreRegistryAccess;
import net.shadowmage.ancientwarfare.core.entity.ChestPushcartEntity;
import net.shadowmage.ancientwarfare.core.item.VehicleArmorItem;
import net.shadowmage.ancientwarfare.core.item.VehicleUpgradeItem;

public class ChestPushcartMenu extends AbstractContainerMenu {
    private static final int VISIBLE_STORAGE_ROWS = 3;
    private static final int COLUMNS = 9;
    private static final int VISIBLE_STORAGE_SLOTS = VISIBLE_STORAGE_ROWS * COLUMNS;
    private static final int STORAGE_X = 8;
    private static final int STORAGE_Y = 34;
    private static final int UPGRADE_X = 62;
    private static final int UPGRADE_Y = 92;
    private static final int PLAYER_X = 8;
    private static final int PLAYER_Y = 128;
    private static final int SCROLL_UP_BUTTON = 0;
    private static final int SCROLL_DOWN_BUTTON = 1;
    private static final int PACK_BUTTON = 2;

    private final Container storage;
    private final Container upgrades;
    private final ChestPushcartEntity cart;
    private final int visibleStorageRows;
    private final int visibleStorageSlots;
    private final int upgradeStart;
    private final int playerStart;
    private int topStorageRow;

    public ChestPushcartMenu(int containerId, Inventory playerInventory, int entityId) {
        this(containerId, playerInventory, findCart(playerInventory.player.level(), entityId));
    }

    public ChestPushcartMenu(int containerId, Inventory playerInventory, ChestPushcartEntity cart) {
        super(AWCoreRegistryAccess.menu(AWCoreIds.CHEST_PUSHCART), containerId);
        this.cart = cart;
        this.storage = cart == null ? new SimpleContainer(ChestPushcartEntity.STORAGE_SLOT_COUNT) : cart;
        this.upgrades = cart == null ? new SimpleContainer(ChestPushcartEntity.UPGRADE_SLOT_COUNT) : cart.upgrades();
        this.visibleStorageRows = Math.min(VISIBLE_STORAGE_ROWS, Math.max(1, getStorageRows()));
        this.visibleStorageSlots = visibleStorageRows * COLUMNS;
        this.upgradeStart = visibleStorageSlots;
        this.playerStart = upgradeStart + ChestPushcartEntity.UPGRADE_SLOT_COUNT;
        storage.startOpen(playerInventory.player);
        upgrades.startOpen(playerInventory.player);
        addStorageSlots();
        addUpgradeSlots();
        addPlayerInventory(playerInventory, PLAYER_X, PLAYER_Y);
    }

    public int getTopStorageRow() {
        return topStorageRow;
    }

    public int getVisibleStorageRows() {
        return visibleStorageRows;
    }

    public int getStorageRows() {
        return Math.max(1, (storage.getContainerSize() + COLUMNS - 1) / COLUMNS);
    }

    public void scrollStorageRows(int amount) {
        setTopStorageRow(topStorageRow + amount);
    }

    public boolean canScrollUp() {
        return topStorageRow > 0;
    }

    public boolean canScrollDown() {
        return topStorageRow < getStorageRows() - visibleStorageRows;
    }

    public static int scrollUpButtonId() {
        return SCROLL_UP_BUTTON;
    }

    public static int scrollDownButtonId() {
        return SCROLL_DOWN_BUTTON;
    }

    public static int packButtonId() {
        return PACK_BUTTON;
    }

    private void addStorageSlots() {
        for (int row = 0; row < visibleStorageRows; row++) {
            for (int col = 0; col < COLUMNS; col++) {
                int visibleIndex = row * COLUMNS + col;
                addSlot(new ScrollingStorageSlot(storage, visibleIndex, STORAGE_X + col * 18, STORAGE_Y + row * 18));
            }
        }
    }

    private void addUpgradeSlots() {
        for (int i = 0; i < ChestPushcartEntity.UPGRADE_SLOT_COUNT; i++) {
            addSlot(new VehicleUpgradeSlot(upgrades, i, UPGRADE_X + i * 18, UPGRADE_Y));
        }
    }

    private void setTopStorageRow(int row) {
        int maxTop = Math.max(0, getStorageRows() - visibleStorageRows);
        topStorageRow = Math.max(0, Math.min(maxTop, row));
        broadcastChanges();
    }

    private int storageIndexForVisibleSlot(int visibleIndex) {
        int visibleRow = visibleIndex / COLUMNS;
        int col = visibleIndex % COLUMNS;
        return (topStorageRow + visibleRow) * COLUMNS + col;
    }

    private void addPlayerInventory(Inventory playerInventory, int x, int y) {
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(playerInventory, col + row * 9 + 9, x + col * 18, y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(playerInventory, col, x + col * 18, y + 58));
        }
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id == SCROLL_UP_BUTTON) {
            scrollStorageRows(-1);
            return true;
        }
        if (id == SCROLL_DOWN_BUTTON) {
            scrollStorageRows(1);
            return true;
        }
        if (id == PACK_BUTTON && cart != null) {
            cart.packIntoItem(player);
            return true;
        }
        return super.clickMenuButton(player, id);
    }

    @Override
    public boolean stillValid(Player player) {
        return storage.stillValid(player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size()) {
            return ItemStack.EMPTY;
        }
        Slot slot = slots.get(index);
        if (slot == null || !slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index < visibleStorageSlots) {
            if (!moveItemStackTo(stack, playerStart, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (index < playerStart) {
            if (!moveItemStackTo(stack, playerStart, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (isVehicleUpgradeStack(stack)) {
            if (!moveItemStackTo(stack, upgradeStart, playerStart, false) && !moveIntoStorage(stack)) {
                return ItemStack.EMPTY;
            }
        } else if (!moveIntoStorage(stack)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        if (stack.getCount() == original.getCount()) {
            return ItemStack.EMPTY;
        }
        slot.onTake(player, stack);
        broadcastChanges();
        return original;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        storage.stopOpen(player);
        upgrades.stopOpen(player);
    }

    private boolean moveIntoStorage(ItemStack stack) {
        boolean changed = false;
        if (stack.isStackable()) {
            for (int i = 0; i < storage.getContainerSize() && !stack.isEmpty(); i++) {
                ItemStack stored = storage.getItem(i);
                if (!stored.isEmpty() && ItemStack.isSameItemSameTags(stack, stored)) {
                    int room = Math.min(stored.getMaxStackSize(), storage.getMaxStackSize()) - stored.getCount();
                    if (room > 0) {
                        int moved = Math.min(room, stack.getCount());
                        stored.grow(moved);
                        stack.shrink(moved);
                        storage.setChanged();
                        changed = true;
                    }
                }
            }
        }
        for (int i = 0; i < storage.getContainerSize() && !stack.isEmpty(); i++) {
            if (storage.getItem(i).isEmpty()) {
                storage.setItem(i, stack.split(Math.min(stack.getMaxStackSize(), storage.getMaxStackSize())));
                changed = true;
            }
        }
        return changed;
    }

    private static boolean isVehicleUpgradeStack(ItemStack stack) {
        return WorksiteUpgrade.fromStack(stack) != null || stack.getItem() instanceof VehicleUpgradeItem || VehicleArmorItem.fromStack(stack) != null;
    }

    private static ChestPushcartEntity findCart(Level level, int entityId) {
        Entity entity = level.getEntity(entityId);
        return entity instanceof ChestPushcartEntity cart ? cart : null;
    }

    private class ScrollingStorageSlot extends Slot {
        private final int visibleIndex;

        private ScrollingStorageSlot(Container container, int visibleIndex, int x, int y) {
            super(container, visibleIndex, x, y);
            this.visibleIndex = visibleIndex;
        }

        @Override
        public int getContainerSlot() {
            return storageIndexForVisibleSlot(visibleIndex);
        }

        @Override
        public ItemStack getItem() {
            int slot = getContainerSlot();
            return slot < storage.getContainerSize() ? storage.getItem(slot) : ItemStack.EMPTY;
        }

        @Override
        public boolean hasItem() {
            return !getItem().isEmpty();
        }

        @Override
        public void set(ItemStack stack) {
            if (getContainerSlot() < storage.getContainerSize()) {
                storage.setItem(getContainerSlot(), stack);
            }
            setChanged();
        }

        @Override
        public void setByPlayer(ItemStack stack) {
            set(stack);
        }

        @Override
        public ItemStack remove(int amount) {
            return getContainerSlot() < storage.getContainerSize() ? storage.removeItem(getContainerSlot(), amount) : ItemStack.EMPTY;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return getContainerSlot() < storage.getContainerSize() && storage.canPlaceItem(getContainerSlot(), stack);
        }

        @Override
        public void setChanged() {
            storage.setChanged();
        }
    }

    private static class VehicleUpgradeSlot extends Slot {
        private VehicleUpgradeSlot(Container container, int slot, int x, int y) {
            super(container, slot, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return isVehicleUpgradeStack(stack);
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }
    }
}