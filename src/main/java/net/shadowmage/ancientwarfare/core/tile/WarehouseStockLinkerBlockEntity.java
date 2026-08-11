package net.shadowmage.ancientwarfare.core.tile;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.state.BlockState;
import net.shadowmage.ancientwarfare.core.block.WarehouseStockLinkerBlock;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreIds;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreRegistryAccess;
import net.shadowmage.ancientwarfare.core.common.warehouse.WarehouseStockFilter;
import net.shadowmage.ancientwarfare.core.menu.WarehouseStockViewerMenu;
import org.jetbrains.annotations.Nullable;

public class WarehouseStockLinkerBlockEntity extends WarehouseStockViewerBlockEntity {
    public WarehouseStockLinkerBlockEntity(BlockPos pos, BlockState state) {
        super(AWCoreRegistryAccess.blockEntityType(AWCoreIds.WAREHOUSE_STOCK_LINKER), pos, state);
    }

    public boolean isActive() {
        for (WarehouseStockFilter filter : filters) {
            if (filter.passes()) {
                return true;
            }
        }
        return false;
    }

    @Override
    protected void recount() {
        super.recount();
        if (level == null || level.isClientSide) {
            return;
        }
        BlockState state = getBlockState();
        if (state.hasProperty(WarehouseStockLinkerBlock.LIT) && state.getValue(WarehouseStockLinkerBlock.LIT) != isActive()) {
            level.setBlock(worldPosition, state.setValue(WarehouseStockLinkerBlock.LIT, isActive()), 3);
            level.updateNeighborsAt(worldPosition, state.getBlock());
        }
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new WarehouseStockViewerMenu(containerId, playerInventory, worldPosition, true);
    }
}
