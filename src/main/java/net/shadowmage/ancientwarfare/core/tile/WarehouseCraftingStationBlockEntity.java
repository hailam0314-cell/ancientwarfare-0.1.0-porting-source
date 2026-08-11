package net.shadowmage.ancientwarfare.core.tile;

import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.shadowmage.ancientwarfare.core.common.npc.NpcWorkType;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreIds;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreRegistryAccess;
import net.shadowmage.ancientwarfare.core.common.worksite.WorkerAccess;
import net.shadowmage.ancientwarfare.core.menu.WarehouseCraftingStationMenu;
import org.jetbrains.annotations.Nullable;

public class WarehouseCraftingStationBlockEntity extends BasicWorksiteBlockEntity implements Container, MenuProvider {
    public static final int BOOK_SLOT = 0;
    public static final int CRAFT_SLOT_START = 1;
    public static final int CRAFT_SLOT_COUNT = 9;
    public static final int OUTPUT_SLOT_START = CRAFT_SLOT_START + CRAFT_SLOT_COUNT;
    public static final int OUTPUT_SLOT_COUNT = 9;
    public static final int SLOT_COUNT = OUTPUT_SLOT_START + OUTPUT_SLOT_COUNT;
    private static final int WORK_COST = 100;
    private static final int WORKER_ENERGY_PER_VISIT = 1600;

    private final NonNullList<ItemStack> items = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);

    public WarehouseCraftingStationBlockEntity(BlockPos pos, BlockState state) {
        super(AWCoreRegistryAccess.blockEntityType(AWCoreIds.WAREHOUSE_CRAFTING), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, WarehouseCraftingStationBlockEntity station) {
        if (level.isClientSide || station.storedEnergy < WORK_COST) {
            return;
        }
        int processed = 0;
        while (station.storedEnergy >= WORK_COST && processed < 1 && station.craftToOutput()) {
            station.storedEnergy -= WORK_COST;
            processed++;
        }
        if (processed > 0) {
            station.setChanged();
            level.sendBlockUpdated(pos, state, state, 3);
        }
    }

    @Nullable
    public WarehouseControlBlockEntity getWarehouse() {
        if (level == null) {
            return null;
        }
        return level.getBlockEntity(worldPosition.below()) instanceof WarehouseControlBlockEntity warehouse ? warehouse : null;
    }

    public boolean canAcceptOutput(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        ItemStack remaining = stack.copy();
        for (int slot = OUTPUT_SLOT_START; slot < SLOT_COUNT; slot++) {
            ItemStack existing = items.get(slot);
            if (!existing.isEmpty() && ItemStack.isSameItemSameTags(existing, remaining)) {
                int moved = Math.min(remaining.getCount(), existing.getMaxStackSize() - existing.getCount());
                remaining.shrink(Math.max(0, moved));
            }
        }
        for (int slot = OUTPUT_SLOT_START; slot < SLOT_COUNT && !remaining.isEmpty(); slot++) {
            if (items.get(slot).isEmpty()) {
                remaining.shrink(Math.min(remaining.getCount(), remaining.getMaxStackSize()));
            }
        }
        return remaining.isEmpty();
    }

    public boolean insertOutput(ItemStack stack) {
        ItemStack remaining = stack.copy();
        for (int slot = OUTPUT_SLOT_START; slot < SLOT_COUNT && !remaining.isEmpty(); slot++) {
            ItemStack existing = items.get(slot);
            if (!existing.isEmpty() && ItemStack.isSameItemSameTags(existing, remaining)) {
                int moved = Math.min(remaining.getCount(), existing.getMaxStackSize() - existing.getCount());
                if (moved > 0) {
                    existing.grow(moved);
                    remaining.shrink(moved);
                }
            }
        }
        for (int slot = OUTPUT_SLOT_START; slot < SLOT_COUNT && !remaining.isEmpty(); slot++) {
            if (items.get(slot).isEmpty()) {
                int moved = Math.min(remaining.getCount(), remaining.getMaxStackSize());
                items.set(slot, remaining.copyWithCount(moved));
                remaining.shrink(moved);
            }
        }
        if (remaining.isEmpty()) {
            setChanged();
            return true;
        }
        return false;
    }

    public boolean craftToOutput() {
        if (level == null || level.isClientSide) {
            return false;
        }
        return WarehouseCraftingStationMenu.craftTemplateToOutput(level, this, null);
    }

    @Override
    public boolean hasWork() {
        if (level == null || level.isClientSide || storedEnergy >= getMaxEnergy()) {
            return false;
        }
        return WarehouseCraftingStationMenu.canCraftTemplate(level, this, true);
    }

    @Override
    public void addEnergyFromWorker(WorkerAccess worker) {
        if (level == null || level.isClientSide || !worker.canWorkAt(getWorkType()) || !hasWork()) {
            return;
        }
        storedEnergy = Math.min(getMaxEnergy(), storedEnergy + Math.max(1, Math.round(WORKER_ENERGY_PER_VISIT * worker.getWorkEffectiveness(getWorkType()))));
        int processed = 0;
        while (storedEnergy >= WORK_COST && processed < 1 && craftToOutput()) {
            storedEnergy -= WORK_COST;
            processed++;
        }
        setChanged();
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    @Override
    public NpcWorkType getWorkType() {
        return NpcWorkType.CRAFTING;
    }

    @Override
    public String getDescriptionId() {
        return "block.ancientwarfare.warehouse_crafting";
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, items);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        ContainerHelper.loadAllItems(tag, items);
    }

    @Override
    public int getContainerSize() {
        return items.size();
    }

    @Override
    public boolean isEmpty() {
        return items.stream().allMatch(ItemStack::isEmpty);
    }

    @Override
    public ItemStack getItem(int slot) {
        return slot >= 0 && slot < items.size() ? items.get(slot) : ItemStack.EMPTY;
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack removed = slot >= 0 && slot < items.size() ? ContainerHelper.removeItem(items, slot, amount) : ItemStack.EMPTY;
        if (!removed.isEmpty()) {
            setChanged();
        }
        return removed;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return slot >= 0 && slot < items.size() ? ContainerHelper.takeItem(items, slot) : ItemStack.EMPTY;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        if (slot < 0 || slot >= items.size()) {
            return;
        }
        items.set(slot, stack);
        if (!stack.isEmpty() && stack.getCount() > getMaxStackSize()) {
            stack.setCount(getMaxStackSize());
        }
        setChanged();
    }

    @Override
    public boolean stillValid(Player player) {
        return level != null && level.getBlockEntity(worldPosition) == this && player.distanceToSqr(worldPosition.getX() + 0.5D, worldPosition.getY() + 0.5D, worldPosition.getZ() + 0.5D) <= 64.0D;
    }

    @Override
    public void clearContent() {
        items.clear();
        setChanged();
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.ancientwarfare.warehouse_crafting");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new WarehouseCraftingStationMenu(containerId, playerInventory, worldPosition);
    }
}
