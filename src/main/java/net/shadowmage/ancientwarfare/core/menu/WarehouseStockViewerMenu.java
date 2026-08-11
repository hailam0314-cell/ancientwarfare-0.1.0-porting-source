package net.shadowmage.ancientwarfare.core.menu;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreIds;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreRegistryAccess;
import net.shadowmage.ancientwarfare.core.common.warehouse.WarehouseStockFilter;
import net.shadowmage.ancientwarfare.core.tile.WarehouseStockViewerBlockEntity;

public class WarehouseStockViewerMenu extends AbstractContainerMenu {
    public static final int FILTER_COUNT = WarehouseStockViewerBlockEntity.FILTER_COUNT;
    public static final int TARGET_BUTTON_BASE = 100;
    public static final int EQUALITY_BUTTON_BASE = 200;

    private final BlockPos pos;
    private final boolean linker;
    private final WarehouseStockViewerBlockEntity viewer;
    private final ItemStack[] filterItems = new ItemStack[FILTER_COUNT];
    private final int[] quantities = new int[FILTER_COUNT];
    private final int[] targets = new int[FILTER_COUNT];
    private final String[] equalities = new String[FILTER_COUNT];

    public WarehouseStockViewerMenu(int containerId, Inventory playerInventory, BlockPos pos, boolean linker) {
        super(AWCoreRegistryAccess.menu(linker ? AWCoreIds.WAREHOUSE_STOCK_LINKER : AWCoreIds.WAREHOUSE_STOCK_VIEWER), containerId);
        this.pos = pos;
        this.linker = linker;
        Level level = playerInventory.player.level();
        BlockEntity blockEntity = level.getBlockEntity(pos);
        this.viewer = blockEntity instanceof WarehouseStockViewerBlockEntity stockViewer ? stockViewer : null;
        refreshFilters();
        addPlayerInventory(playerInventory, 8, 88);
        for (int index = 0; index < FILTER_COUNT; index++) {
            final int filterIndex = index;
            addDataSlot(new DataSlot() {
                @Override
                public int get() {
                    return quantities[filterIndex];
                }

                @Override
                public void set(int value) {
                    quantities[filterIndex] = value;
                }
            });
            addDataSlot(new DataSlot() {
                @Override
                public int get() {
                    return targets[filterIndex];
                }

                @Override
                public void set(int value) {
                    targets[filterIndex] = value;
                }
            });
        }
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (viewer == null) {
            return false;
        }
        if (id >= TARGET_BUTTON_BASE && id < TARGET_BUTTON_BASE + FILTER_COUNT * 2) {
            int offset = id - TARGET_BUTTON_BASE;
            viewer.adjustTarget(offset / 2, offset % 2 == 0 ? -1 : 1);
            refreshFilters();
            broadcastChanges();
            return true;
        }
        if (id >= EQUALITY_BUTTON_BASE && id < EQUALITY_BUTTON_BASE + FILTER_COUNT) {
            viewer.cycleEquality(id - EQUALITY_BUTTON_BASE);
            refreshFilters();
            broadcastChanges();
            return true;
        }
        return super.clickMenuButton(player, id);
    }

    public void previewButton(int id) {
        clickMenuButton(null, id);
    }

    public void previewFilterItem(int index, ItemStack stack) {
        if (index < 0 || index >= FILTER_COUNT) {
            return;
        }
        filterItems[index] = stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1);
    }

    @Override
    public void broadcastChanges() {
        refreshFilters();
        super.broadcastChanges();
    }

    public BlockPos getPos() {
        return pos;
    }

    public boolean isLinker() {
        return linker;
    }

    public ItemStack getFilterItem(int index) {
        return index >= 0 && index < filterItems.length ? filterItems[index] : ItemStack.EMPTY;
    }

    public int getQuantity(int index) {
        return index >= 0 && index < quantities.length ? quantities[index] : 0;
    }

    public int getTarget(int index) {
        return index >= 0 && index < targets.length ? targets[index] : 0;
    }

    public String getEquality(int index) {
        return index >= 0 && index < equalities.length ? equalities[index] : "=";
    }

    private void refreshFilters() {
        for (int i = 0; i < FILTER_COUNT; i++) {
            WarehouseStockFilter filter = viewer == null ? null : viewer.getFilter(i);
            filterItems[i] = filter == null ? ItemStack.EMPTY : filter.item().copy();
            quantities[i] = filter == null ? 0 : filter.quantity();
            targets[i] = filter == null ? 0 : filter.target();
            equalities[i] = filter == null ? "=" : filter.equality().label();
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
        return stillValid(ContainerLevelAccess.create(player.level(), pos), player,
                AWCoreRegistryAccess.block(linker ? AWCoreIds.WAREHOUSE_STOCK_LINKER : AWCoreIds.WAREHOUSE_STOCK_VIEWER));
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }
}
