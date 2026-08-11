package net.shadowmage.ancientwarfare.core.menu;

import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreIds;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreRegistryAccess;
import net.shadowmage.ancientwarfare.core.item.ResearchBookItem;
import net.shadowmage.ancientwarfare.core.tile.EngineeringStationBlockEntity;
import net.shadowmage.ancientwarfare.core.common.engineering.EngineeringRecipeLogic;
import net.shadowmage.ancientwarfare.core.common.engineering.EngineeringRecipeMatch;

public class EngineeringStationMenu extends AbstractContainerMenu {
    private static final int BOOK_SLOT = EngineeringStationBlockEntity.BOOK_SLOT;
    private static final int CRAFT_START = EngineeringStationBlockEntity.CRAFT_SLOT_START;
    private static final int STORAGE_START = EngineeringStationBlockEntity.STORAGE_SLOT_START;
    private static final int CONTAINER_SLOT_COUNT = EngineeringStationBlockEntity.SLOT_COUNT;
    private final Container container;
    private final ResultContainer resultSlots = new ResultContainer();
    private boolean syncingCraftSlots;
    private final BlockPos pos;
    private final Level level;

    public EngineeringStationMenu(int containerId, Inventory playerInventory, BlockPos pos) {
        super(AWCoreRegistryAccess.menu(AWCoreIds.ENGINEERING_STATION), containerId);
        this.pos = pos;
        this.level = playerInventory.player.level();
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity instanceof EngineeringStationBlockEntity engineeringStation) {
            this.container = engineeringStation;
        } else {
            this.container = new SimpleContainer(CONTAINER_SLOT_COUNT);
        }
        this.container.startOpen(playerInventory.player);

        addSlot(new ResearchBookSlot(container, BOOK_SLOT, 8, 26));
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                int index = CRAFT_START + row * 3 + col;
                addSlot(new CraftInputSlot(container, index, 62 + col * 18, 8 + row * 18));
            }
        }
        addSlot(new Slot(resultSlots, 0, 134, 26) {
            @Override
            public boolean mayPickup(Player player) {
                return super.mayPickup(player) && isResearchUnlocked(resultSlots.getItem(0));
            }

            @Override
            public void onTake(Player player, ItemStack stack) {
                consumeCraftingIngredients(player);
                super.onTake(player, stack);
                slotsChanged(container);
            }
        });
        for (int row = 0; row < 2; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(container, STORAGE_START + row * 9 + col, 8 + col * 18, 66 + row * 18));
            }
        }
        addPlayerInventory(playerInventory);
        slotsChanged(container);
    }

    @Override
    public void slotsChanged(Container changedContainer) {
        if (!level.isClientSide) {
            resultSlots.setItem(0, getEngineeringRecipeResult());
            broadcastChanges();
        }
    }

    public boolean isResearchUnlocked(ItemStack result) {
        String required = getRequiredResearch(result);
        if (required == null) {
            return true;
        }
        ItemStack book = container.getItem(BOOK_SLOT);
        return !book.isEmpty() && hasCompletedResearch(book, required);
    }

    public String getLockedResearchName() {
        ItemStack result = getEngineeringRecipeRawResult();
        String required = getRequiredResearch(result);
        return required == null || isResearchUnlocked(result) ? "" : required;
    }

    private boolean hasCompletedResearch(ItemStack book, String required) {
        Set<String> completed = ResearchBookItem.getCompletedResearch(book);
        if (completed.contains(required) || completed.contains("ancientwarfare:" + required)) {
            return true;
        }
        for (String id : completed) {
            if (id.equals(required) || id.endsWith(":" + required)) {
                return true;
            }
        }
        return false;
    }
    private String getRequiredResearch(ItemStack result) {
        return getRecipeMatch().requiredResearch();
    }

    private ItemStack getEngineeringRecipeResult() {
        ItemStack result = getEngineeringRecipeRawResult();
        return isResearchUnlocked(result) ? result : ItemStack.EMPTY;
    }

    private ItemStack getEngineeringRecipeRawResult() {
        return getRecipeMatch().result();
    }

    private EngineeringRecipeMatch getRecipeMatch() {
        ItemStack[] grid = new ItemStack[9];
        for (int i = 0; i < 9; i++) {
            grid[i] = container.getItem(CRAFT_START + i);
        }
        return EngineeringRecipeLogic.match(grid);
    }

    private void consumeCraftingIngredients(Player player) {
        for (int i = 0; i < 9; i++) {
            ItemStack stack = container.getItem(CRAFT_START + i);
            if (!stack.isEmpty()) {
                stack.shrink(1);
                container.setItem(CRAFT_START + i, stack);
            }
        }
        container.setChanged();
    }

    private void addPlayerInventory(Inventory playerInventory) {
        int top = 110;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, top + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(playerInventory, col, 8 + col * 18, top + 58));
        }
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(net.minecraft.world.inventory.ContainerLevelAccess.create(player.level(), pos), player, AWCoreRegistryAccess.block(AWCoreIds.ENGINEERING_STATION));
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

    private class CraftInputSlot extends Slot {
        private CraftInputSlot(Container container, int slot, int x, int y) {
            super(container, slot, x, y);
        }

        @Override
        public void setChanged() {
            super.setChanged();
            EngineeringStationMenu.this.slotsChanged(container);
        }
    }
}
