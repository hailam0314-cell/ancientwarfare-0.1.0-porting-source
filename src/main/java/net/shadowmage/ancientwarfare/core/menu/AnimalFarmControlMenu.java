package net.shadowmage.ancientwarfare.core.menu;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreIds;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreRegistryAccess;
import net.shadowmage.ancientwarfare.core.tile.AnimalFarmBlockEntity;

public class AnimalFarmControlMenu extends AbstractContainerMenu {
    public static final int ROWS_PER_PAGE = 8;
    public static final int PREV_PAGE = 1000;
    public static final int NEXT_PAGE = 1001;
    private final BlockPos pos;
    private final Level level;
    private final AnimalFarmBlockEntity animalFarm;
    private final int[] previewLimits = new int[AnimalFarmBlockEntity.SUPPORTED_ANIMAL_TYPES.length];
    private int page;

    public AnimalFarmControlMenu(int containerId, Inventory playerInventory, BlockPos pos) {
        super(AWCoreRegistryAccess.menu(AWCoreIds.ANIMAL_FARM_CONTROL), containerId);
        this.pos = pos;
        this.level = playerInventory.player.level();
        BlockEntity blockEntity = level.getBlockEntity(pos);
        this.animalFarm = blockEntity instanceof AnimalFarmBlockEntity farm ? farm : null;
        for (int i = 0; i < previewLimits.length; i++) {
            previewLimits[i] = animalFarm == null ? 0 : animalFarm.getAnimalLimit(AnimalFarmBlockEntity.SUPPORTED_ANIMAL_TYPES[i]);
        }
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id == PREV_PAGE) {
            page = Math.max(0, page - 1);
            return true;
        }
        if (id == NEXT_PAGE) {
            page = Math.min(getPageCount() - 1, page + 1);
            return true;
        }
        int visibleRow = id / 2;
        int action = id % 2;
        int index = page * ROWS_PER_PAGE + visibleRow;
        if (visibleRow < 0 || visibleRow >= ROWS_PER_PAGE || index < 0 || index >= previewLimits.length) {
            return false;
        }
        int delta = action == 0 ? -1 : 1;
        if (level.isClientSide) {
            previewLimits[index] = Math.max(0, previewLimits[index] + delta);
            return true;
        }
        if (animalFarm != null) {
            animalFarm.adjustAnimalLimit(AnimalFarmBlockEntity.SUPPORTED_ANIMAL_TYPES[index], delta);
            previewLimits[index] = animalFarm.getAnimalLimit(AnimalFarmBlockEntity.SUPPORTED_ANIMAL_TYPES[index]);
            broadcastChanges();
            return true;
        }
        return false;
    }

    public void previewButton(int id) {
        clickMenuButton(null, id);
    }

    public int getPage() {
        return page;
    }

    public int getPageCount() {
        return Math.max(1, (AnimalFarmBlockEntity.SUPPORTED_ANIMAL_TYPES.length + ROWS_PER_PAGE - 1) / ROWS_PER_PAGE);
    }

    public ResourceLocation getAnimalType(int visibleRow) {
        int index = page * ROWS_PER_PAGE + visibleRow;
        return index >= 0 && index < AnimalFarmBlockEntity.SUPPORTED_ANIMAL_TYPES.length ? AnimalFarmBlockEntity.SUPPORTED_ANIMAL_TYPES[index] : null;
    }

    public int getAnimalLimit(int visibleRow) {
        int index = page * ROWS_PER_PAGE + visibleRow;
        if (index < 0 || index >= previewLimits.length) {
            return 0;
        }
        return previewLimits[index];
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(ContainerLevelAccess.create(player.level(), pos), player, AWCoreRegistryAccess.block(AWCoreIds.ANIMAL_FARM));
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }
}
