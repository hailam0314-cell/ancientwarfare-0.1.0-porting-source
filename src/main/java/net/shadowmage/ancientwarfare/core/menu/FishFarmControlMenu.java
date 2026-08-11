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
import net.shadowmage.ancientwarfare.core.tile.FishFarmBlockEntity;

public class FishFarmControlMenu extends AbstractContainerMenu {
    public static final int TOGGLE_FISH = 0;
    public static final int TOGGLE_INK = 1;
    private final BlockPos pos;
    private final Level level;
    private final FishFarmBlockEntity fishFarm;
    private boolean previewFish;
    private boolean previewInk;

    public FishFarmControlMenu(int containerId, Inventory playerInventory, BlockPos pos) {
        super(AWCoreRegistryAccess.menu(AWCoreIds.FISH_FARM_CONTROL), containerId);
        this.pos = pos;
        this.level = playerInventory.player.level();
        BlockEntity blockEntity = level.getBlockEntity(pos);
        this.fishFarm = blockEntity instanceof FishFarmBlockEntity farm ? farm : null;
        this.previewFish = fishFarm == null || fishFarm.harvestFish();
        this.previewInk = fishFarm == null || fishFarm.harvestInk();
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (fishFarm == null || level.isClientSide) {
            return false;
        }
        if (id == TOGGLE_FISH) {
            fishFarm.toggleHarvestFish();
            previewFish = fishFarm.harvestFish();
            return true;
        }
        if (id == TOGGLE_INK) {
            fishFarm.toggleHarvestInk();
            previewInk = fishFarm.harvestInk();
            return true;
        }
        return false;
    }

    public void previewButton(int id) {
        if (id == TOGGLE_FISH) {
            previewFish = !previewFish;
        } else if (id == TOGGLE_INK) {
            previewInk = !previewInk;
        }
    }

    public boolean harvestFish() {
        return level.isClientSide ? previewFish : fishFarm == null || fishFarm.harvestFish();
    }

    public boolean harvestInk() {
        return level.isClientSide ? previewInk : fishFarm == null || fishFarm.harvestInk();
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(ContainerLevelAccess.create(player.level(), pos), player, AWCoreRegistryAccess.block(AWCoreIds.FISH_FARM));
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }
}
