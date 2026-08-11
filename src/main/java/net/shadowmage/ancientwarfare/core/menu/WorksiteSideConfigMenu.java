package net.shadowmage.ancientwarfare.core.menu;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreIds;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreRegistryAccess;
import net.shadowmage.ancientwarfare.core.common.worksite.SideConfigurableWorksite;
import net.shadowmage.ancientwarfare.core.common.worksite.WorksiteInventoryAccess;
import net.shadowmage.ancientwarfare.core.common.worksite.WorksiteRelativeSide;

public class WorksiteSideConfigMenu extends AbstractContainerMenu {
    private final BlockPos pos;
    private final Level level;
    private final SideConfigurableWorksite worksite;
    private final WorksiteInventoryAccess[] previewAccess = new WorksiteInventoryAccess[WorksiteRelativeSide.values().length];

    public WorksiteSideConfigMenu(int containerId, Inventory playerInventory, BlockPos pos) {
        super(AWCoreRegistryAccess.menu(AWCoreIds.WORKSITE_SIDE_CONFIG), containerId);
        this.pos = pos;
        this.level = playerInventory.player.level();
        BlockEntity blockEntity = level.getBlockEntity(pos);
        this.worksite = blockEntity instanceof SideConfigurableWorksite configurable ? configurable : null;
        for (WorksiteRelativeSide side : WorksiteRelativeSide.values()) {
            previewAccess[side.ordinal()] = getSideAccessFromWorksite(side);
        }
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (worksite == null || level.isClientSide || id < 0 || id >= WorksiteRelativeSide.values().length) {
            return false;
        }
        WorksiteRelativeSide side = WorksiteRelativeSide.values()[id];
        worksite.setSideAccess(side, worksite.getSideAccess(side).next());
        previewAccess[side.ordinal()] = worksite.getSideAccess(side);
        if (level.getBlockEntity(pos) != null) {
            level.getBlockEntity(pos).setChanged();
        }
        broadcastChanges();
        return true;
    }

    public WorksiteInventoryAccess getSideAccess(WorksiteRelativeSide side) {
        return level.isClientSide ? previewAccess[side.ordinal()] : getSideAccessFromWorksite(side);
    }

    public void previewButton(int id) {
        if (id >= 0 && id < previewAccess.length) {
            previewAccess[id] = previewAccess[id].next();
        }
    }

    private WorksiteInventoryAccess getSideAccessFromWorksite(WorksiteRelativeSide side) {
        return worksite == null ? WorksiteInventoryAccess.NONE : worksite.getSideAccess(side);
    }

    public BlockPos getWorksitePos() {
        return pos;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(ContainerLevelAccess.create(player.level(), pos), player, player.level().getBlockState(pos).getBlock());
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }
}
