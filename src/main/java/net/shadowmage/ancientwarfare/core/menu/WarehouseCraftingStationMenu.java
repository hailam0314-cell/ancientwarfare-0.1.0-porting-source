package net.shadowmage.ancientwarfare.core.menu;

import java.util.Optional;
import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.shadowmage.ancientwarfare.core.common.engineering.EngineeringRecipeLogic;
import net.shadowmage.ancientwarfare.core.common.engineering.EngineeringRecipeMatch;
import net.shadowmage.ancientwarfare.core.common.platform.AWCorePlatform;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreIds;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreRegistryAccess;
import net.shadowmage.ancientwarfare.core.common.worksite.WorksiteInventoryAccess;
import net.shadowmage.ancientwarfare.core.common.worksite.WorksiteRelativeSide;
import net.shadowmage.ancientwarfare.core.item.ResearchBookItem;
import net.shadowmage.ancientwarfare.core.tile.WarehouseControlBlockEntity;
import net.shadowmage.ancientwarfare.core.tile.WarehouseCraftingStationBlockEntity;

public class WarehouseCraftingStationMenu extends AbstractContainerMenu {
    public static final int SIDES_BUTTON = 0;
    private static final int BOOK_SLOT = WarehouseCraftingStationBlockEntity.BOOK_SLOT;
    private static final int CRAFT_START = WarehouseCraftingStationBlockEntity.CRAFT_SLOT_START;
    private static final int CRAFT_SLOT_COUNT = WarehouseCraftingStationBlockEntity.CRAFT_SLOT_COUNT;
    private static final int OUTPUT_START = WarehouseCraftingStationBlockEntity.OUTPUT_SLOT_START;
    private static final int OUTPUT_SLOT_COUNT = WarehouseCraftingStationBlockEntity.OUTPUT_SLOT_COUNT;
    private static final int CONTAINER_SLOT_COUNT = WarehouseCraftingStationBlockEntity.SLOT_COUNT;
    private static final int PLAYER_START = CONTAINER_SLOT_COUNT + 1;

    private final Container container;
    private final ResultContainer resultSlots = new ResultContainer();
    private final BlockPos pos;
    private final Level level;
    private final WarehouseCraftingStationBlockEntity craftingStation;
    private boolean buildingCraftingInput;

    public WarehouseCraftingStationMenu(int containerId, Inventory playerInventory, BlockPos pos) {
        super(AWCoreRegistryAccess.menu(AWCoreIds.WAREHOUSE_CRAFTING), containerId);
        this.pos = pos;
        this.level = playerInventory.player.level();
        BlockEntity blockEntity = level.getBlockEntity(pos);
        this.craftingStation = blockEntity instanceof WarehouseCraftingStationBlockEntity station ? station : null;
        this.container = craftingStation == null ? new SimpleContainer(CONTAINER_SLOT_COUNT) : craftingStation;
        this.container.startOpen(playerInventory.player);

        addSlot(new Slot(resultSlots, 0, 134, 26) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }

            @Override
            public boolean mayPickup(Player player) {
                return super.mayPickup(player) && hasWarehouse() && !getItem().isEmpty();
            }

            @Override
            public void onTake(Player player, ItemStack stack) {
                consumeRecipeAndRefill(player);
                super.onTake(player, stack);
                slotsChanged(container);
            }
        });
        addSlot(new Slot(container, BOOK_SLOT, 8, 26) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.getItem() instanceof ResearchBookItem;
            }
        });
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                addSlot(new CraftSlot(container, CRAFT_START + row * 3 + col, 62 + col * 18, 8 + row * 18));
            }
        }
        for (int col = 0; col < OUTPUT_SLOT_COUNT; col++) {
            addSlot(new Slot(container, OUTPUT_START + col, 8 + col * 18, 66));
        }
        addPlayerInventory(playerInventory);
        slotsChanged(container);
    }

    @Override
    public void slotsChanged(Container changedContainer) {
        if (!level.isClientSide && !buildingCraftingInput) {
            CraftingContainer crafting = buildCraftingInput();
            resultSlots.setItem(0, hasWarehouse() && canCraftFromWarehouse(crafting, false) ? getCraftingResult(crafting) : ItemStack.EMPTY);
            broadcastChanges();
        }
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id == SIDES_BUTTON && craftingStation != null && !level.isClientSide) {
            AWCorePlatform.openMenu(player, new SimpleMenuProvider(
                    (containerId, inventory, p) -> new WorksiteSideConfigMenu(containerId, inventory, pos),
                    Component.translatable("container.ancientwarfare.worksite_side_config")),
                    buffer -> buffer.writeBlockPos(pos));
            return true;
        }
        return false;
    }

    public boolean hasWarehouse() {
        return getWarehouse() != null;
    }

    private WarehouseControlBlockEntity getWarehouse() {
        return craftingStation == null ? null : craftingStation.getWarehouse();
    }

    private ItemStack getCraftingResult() {
        CraftingContainer crafting = buildCraftingInput();
        return getCraftingResult(crafting);
    }

    private ItemStack getCraftingResult(CraftingContainer crafting) {
        ItemStack engineeringResult = getEngineeringRecipeResult(crafting);
        if (!engineeringResult.isEmpty()) {
            return engineeringResult;
        }
        Optional<CraftingRecipe> recipe = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, crafting, level);
        return recipe.map(craftingRecipe -> craftingRecipe.assemble(crafting, level.registryAccess())).orElse(ItemStack.EMPTY);
    }

    private Optional<CraftingRecipe> getCurrentRecipe(CraftingContainer crafting) {
        return level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, crafting, level);
    }

    private CraftingContainer buildCraftingInput() {
        CraftingContainer crafting = new TransientCraftingContainer(this, 3, 3);
        buildingCraftingInput = true;
        try {
            for (int slot = 0; slot < CRAFT_SLOT_COUNT; slot++) {
                crafting.setItem(slot, container.getItem(CRAFT_START + slot));
            }
        } finally {
            buildingCraftingInput = false;
        }
        return crafting;
    }

    private void consumeRecipeAndRefill(Player player) {
        craftTemplate(level, container, player, false);
    }

    private boolean canCraftFromWarehouse(CraftingContainer crafting, boolean requireOutputSpace) {
        WarehouseControlBlockEntity warehouse = getWarehouse();
        return warehouse != null
                && hasRecipe(crafting)
                && isResearchUnlocked(crafting)
                && (!requireOutputSpace || craftingStation == null || craftingStation.canAcceptOutput(getCraftingResult(crafting)))
                && hasRequiredStacks(warehouse, getRequiredStacks(crafting));
    }

    private static Map<StackKey, RequiredStack> getRequiredStacks(CraftingContainer crafting) {
        Map<StackKey, RequiredStack> required = new LinkedHashMap<>();
        for (int slot = 0; slot < CRAFT_SLOT_COUNT; slot++) {
            ItemStack stack = crafting.getItem(slot);
            if (stack.isEmpty()) {
                continue;
            }
            StackKey key = new StackKey(stack);
            required.computeIfAbsent(key, ignored -> new RequiredStack(stack.copyWithCount(1))).count++;
        }
        return required;
    }

    private static boolean hasRequiredStacks(WarehouseControlBlockEntity warehouse, Map<StackKey, RequiredStack> required) {
        for (RequiredStack requiredStack : required.values()) {
            if (warehouse.getCountOf(requiredStack.template) < requiredStack.count) {
                return false;
            }
        }
        return true;
    }

    private static void storeCraftingRemainder(Player player, WarehouseControlBlockEntity warehouse, ItemStack stack) {
        ItemStack remaining = warehouse.insertIntoStorage(stack);
        if (!remaining.isEmpty() && !player.getInventory().add(remaining)) {
            player.drop(remaining, false);
        }
    }

    private void addPlayerInventory(Inventory playerInventory) {
        int top = 102;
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
        return stillValid(ContainerLevelAccess.create(player.level(), pos), player, AWCoreRegistryAccess.block(AWCoreIds.WAREHOUSE_CRAFTING));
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
        if (index == 0) {
            stack.getItem().onCraftedBy(stack, level, player);
            if (!moveItemStackTo(stack, PLAYER_START, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
            slot.onQuickCraft(stack, original);
        } else if (index >= PLAYER_START) {
            if (stack.getItem() instanceof ResearchBookItem) {
                if (!moveItemStackTo(stack, 1, 2, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (!moveItemStackTo(stack, CRAFT_START + 1, OUTPUT_START + 1, false)) {
                return ItemStack.EMPTY;
            }
        } else if (!moveItemStackTo(stack, PLAYER_START, slots.size(), false)) {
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
        return original;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        container.stopOpen(player);
    }

    private class CraftSlot extends Slot {
        private CraftSlot(Container container, int slot, int x, int y) {
            super(container, slot, x, y);
        }

        @Override
        public void setChanged() {
            super.setChanged();
            WarehouseCraftingStationMenu.this.slotsChanged(container);
        }
    }

    public int getStoredEnergy() {
        return craftingStation == null ? 0 : craftingStation.getStoredEnergy();
    }

    public int getMaxEnergy() {
        return craftingStation == null ? 0 : craftingStation.getMaxEnergy();
    }

    public WorksiteInventoryAccess getSideAccess(WorksiteRelativeSide side) {
        return craftingStation == null ? WorksiteInventoryAccess.NONE : craftingStation.getSideAccess(side);
    }

    public static boolean canCraftTemplate(Level level, WarehouseCraftingStationBlockEntity station, boolean requireOutputSpace) {
        return canCraftTemplate(level, station, requireOutputSpace, null);
    }

    public static boolean canCraftTemplate(Level level, Container container, boolean requireOutputSpace, @javax.annotation.Nullable ItemStack resultOverride) {
        CraftingContainer crafting = buildStaticCraftingInput(container);
        ItemStack result = resultOverride == null ? getCraftingResult(level, crafting) : resultOverride;
        WarehouseControlBlockEntity warehouse = container instanceof WarehouseCraftingStationBlockEntity station ? station.getWarehouse() : null;
        return warehouse != null
                && !result.isEmpty()
                && isResearchUnlocked(container, crafting)
                && (!requireOutputSpace || !(container instanceof WarehouseCraftingStationBlockEntity station) || station.canAcceptOutput(result))
                && hasRequiredStacks(warehouse, getRequiredStacks(crafting));
    }

    public static boolean craftTemplateToOutput(Level level, WarehouseCraftingStationBlockEntity station, @javax.annotation.Nullable Player player) {
        return craftTemplate(level, station, player, true);
    }

    private static boolean craftTemplate(Level level, Container container, @javax.annotation.Nullable Player player, boolean toOutput) {
        if (level.isClientSide) {
            return false;
        }
        CraftingContainer crafting = buildStaticCraftingInput(container);
        ItemStack result = getCraftingResult(level, crafting);
        if (result.isEmpty() || !canCraftTemplate(level, container, toOutput, result)) {
            return false;
        }
        WarehouseControlBlockEntity warehouse = container instanceof WarehouseCraftingStationBlockEntity station ? station.getWarehouse() : null;
        if (warehouse == null) {
            return false;
        }
        Map<StackKey, RequiredStack> required = getRequiredStacks(crafting);
        java.util.List<ItemStack> extractedStacks = new java.util.ArrayList<>();
        for (RequiredStack requiredStack : required.values()) {
            ItemStack extracted = warehouse.extractFromStorage(requiredStack.template, requiredStack.count);
            if (extracted.getCount() != requiredStack.count) {
                if (!extracted.isEmpty()) {
                    extractedStacks.add(extracted);
                }
                for (ItemStack rollback : extractedStacks) {
                    warehouse.insertIntoStorage(rollback);
                }
                return false;
            }
            extractedStacks.add(extracted);
        }
        NonNullList<ItemStack> remainingItems = getRemainingItems(level, crafting);
        for (int slot = 0; slot < CRAFT_SLOT_COUNT; slot++) {
            ItemStack remaining = remainingItems.get(slot);
            if (!remaining.isEmpty()) {
                if (player == null) {
                    warehouse.insertIntoStorage(remaining);
                } else {
                    storeCraftingRemainder(player, warehouse, remaining);
                }
            }
        }
        if (toOutput && container instanceof WarehouseCraftingStationBlockEntity station) {
            if (!station.insertOutput(result)) {
                warehouse.insertIntoStorage(result);
                return false;
            }
        }
        container.setChanged();
        return true;
    }

    private static CraftingContainer buildStaticCraftingInput(Container container) {
        CraftingContainer crafting = new TransientCraftingContainer(new AbstractContainerMenu(null, -1) {
            @Override
            public ItemStack quickMoveStack(Player player, int index) {
                return ItemStack.EMPTY;
            }

            @Override
            public boolean stillValid(Player player) {
                return true;
            }
        }, 3, 3);
        for (int slot = 0; slot < CRAFT_SLOT_COUNT; slot++) {
            crafting.setItem(slot, container.getItem(CRAFT_START + slot));
        }
        return crafting;
    }

    private static boolean hasRecipe(Level level, CraftingContainer crafting) {
        return !getEngineeringRecipeResult(level, crafting).isEmpty()
                || level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, crafting, level).isPresent();
    }

    private boolean hasRecipe(CraftingContainer crafting) {
        return hasRecipe(level, crafting);
    }

    private static ItemStack getCraftingResult(Level level, CraftingContainer crafting) {
        ItemStack engineeringResult = getEngineeringRecipeResult(level, crafting);
        if (!engineeringResult.isEmpty()) {
            return engineeringResult;
        }
        Optional<CraftingRecipe> recipe = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, crafting, level);
        return recipe.map(craftingRecipe -> craftingRecipe.assemble(crafting, level.registryAccess())).orElse(ItemStack.EMPTY);
    }

    private static NonNullList<ItemStack> getRemainingItems(Level level, CraftingContainer crafting) {
        if (!getEngineeringRecipeResult(level, crafting).isEmpty()) {
            return NonNullList.withSize(CRAFT_SLOT_COUNT, ItemStack.EMPTY);
        }
        return level.getRecipeManager().getRemainingItemsFor(RecipeType.CRAFTING, crafting, level);
    }

    private ItemStack getEngineeringRecipeResult(CraftingContainer crafting) {
        return getEngineeringRecipeResult(level, crafting);
    }

    private static ItemStack getEngineeringRecipeResult(Level level, CraftingContainer crafting) {
        EngineeringRecipeMatch match = getEngineeringRecipeMatch(crafting);
        return match.result();
    }

    private static EngineeringRecipeMatch getEngineeringRecipeMatch(CraftingContainer crafting) {
        ItemStack[] grid = new ItemStack[CRAFT_SLOT_COUNT];
        for (int i = 0; i < CRAFT_SLOT_COUNT; i++) {
            grid[i] = crafting.getItem(i);
        }
        return EngineeringRecipeLogic.match(grid);
    }

    private boolean isResearchUnlocked(CraftingContainer crafting) {
        return isResearchUnlocked(container, crafting);
    }

    private static boolean isResearchUnlocked(Container container, CraftingContainer crafting) {
        String required = getEngineeringRecipeMatch(crafting).requiredResearch();
        if (required == null) {
            return true;
        }
        ItemStack book = container.getItem(BOOK_SLOT);
        return !book.isEmpty() && EngineeringRecipeLogic.hasCompletedResearch(ResearchBookItem.getCompletedResearch(book), required);
    }

    private record StackKey(ItemStack stack) {
        @Override
        public boolean equals(Object obj) {
            return obj instanceof StackKey other && ItemStack.isSameItemSameTags(stack, other.stack);
        }

        @Override
        public int hashCode() {
            int result = stack.getItem().hashCode();
            return 31 * result + (stack.getTag() == null ? 0 : stack.getTag().hashCode());
        }
    }

    private static class RequiredStack {
        private final ItemStack template;
        private int count;

        private RequiredStack(ItemStack template) {
            this.template = template;
        }
    }
}
