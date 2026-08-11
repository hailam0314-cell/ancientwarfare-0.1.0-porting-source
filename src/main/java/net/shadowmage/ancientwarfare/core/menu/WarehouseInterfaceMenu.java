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
import net.shadowmage.ancientwarfare.core.common.warehouse.WarehouseInterfaceFilter;
import net.shadowmage.ancientwarfare.core.tile.WarehouseInterfaceBlockEntity;

public class WarehouseInterfaceMenu extends AbstractContainerMenu {
    public static final int FILTER_COUNT = WarehouseInterfaceBlockEntity.FILTER_COUNT;
    public static final int QUANTITY_BUTTON_BASE = 100;

    private final WarehouseInterfaceBlockEntity warehouseInterface;
    private final Container inventoryContainer;
    private final BlockPos pos;
    private final Level level;
    private final ItemStack[] filterItems = new ItemStack[FILTER_COUNT];
    private final int[] filterQuantities = new int[FILTER_COUNT];

    public WarehouseInterfaceMenu(int containerId, Inventory playerInventory, BlockPos pos) {
        super(AWCoreRegistryAccess.menu(AWCoreIds.WAREHOUSE_INTERFACE), containerId);
        this.pos = pos;
        this.level = playerInventory.player.level();
        BlockEntity blockEntity = level.getBlockEntity(pos);
        this.warehouseInterface = blockEntity instanceof WarehouseInterfaceBlockEntity iface ? iface : null;
        this.inventoryContainer = warehouseInterface == null ? new SimpleContainer(WarehouseInterfaceBlockEntity.SLOT_COUNT) : warehouseInterface;
        refreshFilters();
        inventoryContainer.startOpen(playerInventory.player);

        addSlotGrid(inventoryContainer, 0, 106, 102, 3, 3);
        addPlayerInventory(playerInventory, 8, 162);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        int offset = id - QUANTITY_BUTTON_BASE;
        if (offset < 0 || offset >= FILTER_COUNT * 2) {
            return super.clickMenuButton(player, id);
        }
        int index = offset / 2;
        int delta = offset % 2 == 0 ? -1 : 1;
        if (level.isClientSide) {
            filterQuantities[index] = Math.max(0, filterQuantities[index] + delta);
            return true;
        }
        if (warehouseInterface != null) {
            warehouseInterface.adjustFilterQuantity(index, delta);
            refreshFilters();
            broadcastChanges();
            return true;
        }
        return false;
    }

    public void previewQuantityButton(int id) {
        clickMenuButton(null, id);
    }

    public void previewFilterItem(int index, ItemStack stack) {
        if (index < 0 || index >= FILTER_COUNT) {
            return;
        }
        filterItems[index] = stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1);
        if (stack.isEmpty()) {
            filterQuantities[index] = 0;
        } else if (filterQuantities[index] <= 0) {
            filterQuantities[index] = 64;
        }
    }

    public ItemStack getFilterItem(int index) {
        return index >= 0 && index < filterItems.length ? filterItems[index] : ItemStack.EMPTY;
    }

    public int getFilterQuantity(int index) {
        return index >= 0 && index < filterQuantities.length ? filterQuantities[index] : 0;
    }

    public BlockPos getPos() {
        return pos;
    }

    private void refreshFilters() {
        for (int i = 0; i < FILTER_COUNT; i++) {
            WarehouseInterfaceFilter filter = warehouseInterface == null ? null : warehouseInterface.getFilter(i);
            filterItems[i] = filter == null ? ItemStack.EMPTY : filter.item().copy();
            filterQuantities[i] = filter == null ? 0 : filter.quantity();
        }
    }

    private void addSlotGrid(Container container, int firstSlot, int x, int y, int columns, int rows) {
        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < columns; col++) {
                int index = firstSlot + row * columns + col;
                addSlot(new Slot(container, index, x + col * 18, y + row * 18));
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
        return stillValid(ContainerLevelAccess.create(player.level(), pos), player, AWCoreRegistryAccess.block(AWCoreIds.WAREHOUSE_INTERFACE));
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack copy = ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (slot != null && slot.hasItem()) {
            ItemStack stack = slot.getItem();
            copy = stack.copy();
            if (index < WarehouseInterfaceBlockEntity.SLOT_COUNT) {
                if (!moveItemStackTo(stack, WarehouseInterfaceBlockEntity.SLOT_COUNT, slots.size(), true)) {
                    return ItemStack.EMPTY;
                }
            } else if (!moveItemStackTo(stack, 0, WarehouseInterfaceBlockEntity.SLOT_COUNT, false)) {
                return ItemStack.EMPTY;
            }
            if (stack.isEmpty()) {
                slot.setByPlayer(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
        }
        return copy;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        inventoryContainer.stopOpen(player);
    }
}
