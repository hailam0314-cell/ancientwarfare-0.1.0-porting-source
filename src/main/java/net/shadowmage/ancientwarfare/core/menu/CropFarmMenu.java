package net.shadowmage.ancientwarfare.core.menu;

import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.shadowmage.ancientwarfare.core.common.platform.AWCorePlatform;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreIds;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreRegistryAccess;
import net.shadowmage.ancientwarfare.core.tile.CropFarmBlockEntity;

public class CropFarmMenu extends AbstractContainerMenu {
    public static final int SIDES_BUTTON = 0;
    public static final int BOUNDS_BUTTON = 1;
    private final Container container;
    private final BlockPos pos;
    private final Level level;

    public CropFarmMenu(int containerId, Inventory playerInventory, BlockPos pos) {
        super(AWCoreRegistryAccess.menu(AWCoreIds.CROP_FARM), containerId);
        this.pos = pos;
        this.level = playerInventory.player.level();
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity instanceof CropFarmBlockEntity cropFarm) {
            this.container = cropFarm;
        } else {
            this.container = new SimpleContainer(CropFarmBlockEntity.SLOT_COUNT);
        }
        this.container.startOpen(playerInventory.player);

        addSlotGrid(container, CropFarmBlockEntity.MAIN_SLOT_START, 8, 18, 9, 3, Slot::new);
        addSlotGrid(container, CropFarmBlockEntity.PLANTABLE_SLOT_START, 8, 84, 3, 1, PlantableSlot::new);
        addSlotGrid(container, CropFarmBlockEntity.UPGRADE_SLOT_START, 80, 84, 5, 1, (c, index, x, y) -> new WorksiteUpgradeSlot(c, index, x, y, CropFarmBlockEntity.UPGRADE_SLOT_START, CropFarmBlockEntity.UPGRADE_SLOT_COUNT, false));
        addSlotGrid(container, CropFarmBlockEntity.MISC_SLOT_START, 8, 114, 3, 1, MiscSlot::new);
        addPlayerInventory(playerInventory, 8, 140);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id == SIDES_BUTTON && !level.isClientSide) {
            AWCorePlatform.openMenu(player, new net.minecraft.world.SimpleMenuProvider(
                    (containerId, inventory, p) -> new WorksiteSideConfigMenu(containerId, inventory, pos),
                    net.minecraft.network.chat.Component.translatable("container.ancientwarfare.worksite_side_config")),
                    buffer -> buffer.writeBlockPos(pos));
            return true;
        }
        if (id == BOUNDS_BUTTON && !level.isClientSide && level.getBlockEntity(pos) instanceof CropFarmBlockEntity cropFarm) {
            AWCorePlatform.openMenu(player, new net.minecraft.world.SimpleMenuProvider(
                    (containerId, inventory, p) -> cropFarm.createBoundsMenu(containerId, inventory),
                    net.minecraft.network.chat.Component.translatable("container.ancientwarfare.crop_farm_bounds")),
                    buffer -> buffer.writeBlockPos(pos));
            return true;
        }
        return super.clickMenuButton(player, id);
    }

    private void addSlotGrid(Container container, int firstSlot, int x, int y, int columns, int rows, SlotFactory factory) {
        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < columns; col++) {
                int index = firstSlot + row * columns + col;
                addSlot(factory.create(container, index, x + col * 18, y + row * 18));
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
        return stillValid(net.minecraft.world.inventory.ContainerLevelAccess.create(player.level(), pos), player, AWCoreRegistryAccess.block(AWCoreIds.CROP_FARM));
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        container.stopOpen(player);
    }

    private interface SlotFactory {
        Slot create(Container container, int index, int x, int y);
    }

    private class PlantableSlot extends Slot {
        private PlantableSlot(Container container, int index, int x, int y) {
            super(container, index, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return container instanceof CropFarmBlockEntity cropFarm && cropFarm.isPlantable(stack);
        }
    }

    private class MiscSlot extends Slot {
        private MiscSlot(Container container, int index, int x, int y) {
            super(container, index, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return container instanceof CropFarmBlockEntity cropFarm && cropFarm.isMiscItem(stack);
        }
    }

}

