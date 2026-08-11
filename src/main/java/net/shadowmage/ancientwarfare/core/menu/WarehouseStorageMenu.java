package net.shadowmage.ancientwarfare.core.menu;

import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreIds;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreRegistryAccess;
import net.shadowmage.ancientwarfare.core.tile.WarehouseStorageBlockEntity;

public class WarehouseStorageMenu extends AbstractContainerMenu {
    private final Container container;
    private final BlockPos pos;
    private final int storageRows;
    private final int storageSlotCount;
    private final int playerStart;

    public WarehouseStorageMenu(int containerId, Inventory playerInventory, BlockPos pos) {
        super(AWCoreRegistryAccess.menu(AWCoreIds.WAREHOUSE_STORAGE), containerId);
        this.pos = pos;
        Level level = playerInventory.player.level();
        BlockEntity blockEntity = level.getBlockEntity(pos);
        int expectedSize = WarehouseStorageBlockEntity.storageSize(level.getBlockState(pos));
        if (blockEntity instanceof WarehouseStorageBlockEntity storage) {
            this.container = storage;
        } else {
            this.container = new SimpleContainer(expectedSize);
        }
        this.storageSlotCount = expectedSize;
        this.playerStart = storageSlotCount;
        this.storageRows = Math.max(1, (int) Math.ceil(storageSlotCount / 9.0D));
        this.container.startOpen(playerInventory.player);
        addSlotGrid(container, 0, 8, 18, 9, storageRows);
        addPlayerInventory(playerInventory, 8, 32 + storageRows * 18);
    }

    public int getStorageRows() {
        return storageRows;
    }

    private void addSlotGrid(Container container, int firstSlot, int x, int y, int columns, int rows) {
        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < columns; col++) {
                int index = firstSlot + row * columns + col;
                if (index < container.getContainerSize()) {
                    addSlot(new Slot(container, index, x + col * 18, y + row * 18));
                }
            }
        }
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
    public boolean stillValid(Player player) {
        return stillValid(ContainerLevelAccess.create(player.level(), pos), player, AWCoreRegistryAccess.block(AWCoreIds.WAREHOUSE_STORAGE_SMALL))
                || stillValid(ContainerLevelAccess.create(player.level(), pos), player, AWCoreRegistryAccess.block(AWCoreIds.WAREHOUSE_STORAGE_MEDIUM))
                || stillValid(ContainerLevelAccess.create(player.level(), pos), player, AWCoreRegistryAccess.block(AWCoreIds.WAREHOUSE_STORAGE_LARGE));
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
        if (index < storageSlotCount) {
            if (!moveItemStackTo(stack, playerStart, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (!moveItemStackTo(stack, 0, storageSlotCount, false)) {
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
        container.stopOpen(player);
    }
}
