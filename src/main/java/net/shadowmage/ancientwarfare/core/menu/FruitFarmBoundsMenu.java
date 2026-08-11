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
import net.shadowmage.ancientwarfare.core.tile.FruitFarmBlockEntity;

public class FruitFarmBoundsMenu extends AbstractContainerMenu {
    public static final int NORTH = 0;
    public static final int SOUTH = 1;
    public static final int WEST = 2;
    public static final int EAST = 3;
    public static final int X_SIZE_MINUS = 4;
    public static final int X_SIZE_PLUS = 5;
    public static final int Z_SIZE_MINUS = 6;
    public static final int Z_SIZE_PLUS = 7;

    private final BlockPos pos;
    private final Level level;
    private final FruitFarmBlockEntity fruitFarm;
    private BlockPos previewMin;
    private BlockPos previewMax;

    public FruitFarmBoundsMenu(int containerId, Inventory playerInventory, BlockPos pos) {
        super(AWCoreRegistryAccess.menu(AWCoreIds.FRUIT_FARM_BOUNDS), containerId);
        this.pos = pos;
        this.level = playerInventory.player.level();
        BlockEntity blockEntity = level.getBlockEntity(pos);
        this.fruitFarm = blockEntity instanceof FruitFarmBlockEntity farm ? farm : null;
        this.previewMin = fruitFarm == null ? pos : fruitFarm.getBoundsMin();
        this.previewMax = fruitFarm == null ? pos : fruitFarm.getBoundsMax();
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (fruitFarm == null || level.isClientSide) {
            return false;
        }
        switch (id) {
            case NORTH -> adjustServerAndPreview(0, 0, -1, -1);
            case SOUTH -> adjustServerAndPreview(0, 0, 1, 1);
            case WEST -> adjustServerAndPreview(-1, -1, 0, 0);
            case EAST -> adjustServerAndPreview(1, 1, 0, 0);
            case X_SIZE_MINUS -> adjustServerAndPreview(0, -1, 0, 0);
            case X_SIZE_PLUS -> adjustServerAndPreview(0, 1, 0, 0);
            case Z_SIZE_MINUS -> adjustServerAndPreview(0, 0, 0, -1);
            case Z_SIZE_PLUS -> adjustServerAndPreview(0, 0, 0, 1);
            default -> {
                return false;
            }
        }
        broadcastChanges();
        return true;
    }

    public void previewButton(int id) {
        switch (id) {
            case NORTH -> adjustPreview(0, 0, -1, -1);
            case SOUTH -> adjustPreview(0, 0, 1, 1);
            case WEST -> adjustPreview(-1, -1, 0, 0);
            case EAST -> adjustPreview(1, 1, 0, 0);
            case X_SIZE_MINUS -> adjustPreview(0, -1, 0, 0);
            case X_SIZE_PLUS -> adjustPreview(0, 1, 0, 0);
            case Z_SIZE_MINUS -> adjustPreview(0, 0, 0, -1);
            case Z_SIZE_PLUS -> adjustPreview(0, 0, 0, 1);
            default -> {}
        }
    }

    private void adjustServerAndPreview(int minXDelta, int maxXDelta, int minZDelta, int maxZDelta) {
        fruitFarm.adjustBounds(minXDelta, maxXDelta, minZDelta, maxZDelta);
        previewMin = fruitFarm.getBoundsMin();
        previewMax = fruitFarm.getBoundsMax();
    }

    private void adjustPreview(int minXDelta, int maxXDelta, int minZDelta, int maxZDelta) {
        BlockPos min = previewMin.offset(minXDelta, 0, minZDelta);
        BlockPos max = previewMax.offset(maxXDelta, 0, maxZDelta);
        if (max.getX() < min.getX() || max.getZ() < min.getZ()) {
            return;
        }
        if (max.getX() - min.getX() + 1 > fruitFarm.getMaxBoundsWidth() || max.getZ() - min.getZ() + 1 > fruitFarm.getMaxBoundsWidth()) {
            return;
        }
        previewMin = min;
        previewMax = max;
    }

    public BlockPos getBoundsMin() {
        return fruitFarm == null ? pos : previewMin;
    }

    public BlockPos getBoundsMax() {
        return fruitFarm == null ? pos : previewMax;
    }

    public BlockPos getWorksitePos() {
        return pos;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(ContainerLevelAccess.create(player.level(), pos), player, AWCoreRegistryAccess.block(AWCoreIds.FRUIT_FARM));
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }
}

