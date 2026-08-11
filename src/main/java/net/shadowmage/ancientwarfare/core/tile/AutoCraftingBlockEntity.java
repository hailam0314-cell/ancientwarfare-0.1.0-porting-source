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
import net.shadowmage.ancientwarfare.core.menu.AutoCraftingMenu;
import org.jetbrains.annotations.Nullable;

public class AutoCraftingBlockEntity extends BasicWorksiteBlockEntity implements Container, MenuProvider {
    public static final int BOOK_SLOT = 0;
    public static final int CRAFT_SLOT_START = 1;
    public static final int CRAFT_SLOT_COUNT = 9;
    public static final int RESOURCE_SLOT_START = 10;
    public static final int RESOURCE_SLOT_COUNT = 18;
    public static final int OUTPUT_SLOT_START = 28;
    public static final int OUTPUT_SLOT_COUNT = 9;
    public static final int SLOT_COUNT = 37;
    private static final int WORK_COST = 100;
    private final NonNullList<ItemStack> items = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);

    public AutoCraftingBlockEntity(BlockPos pos, BlockState state) {
        super(AWCoreRegistryAccess.blockEntityType(AWCoreIds.AUTO_CRAFTING), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, AutoCraftingBlockEntity station) {
        if (!level.isClientSide && station.storedEnergy >= WORK_COST && station.craftOnce()) {
            station.storedEnergy -= WORK_COST;
            station.setChanged();
            level.sendBlockUpdated(pos, state, state, 3);
        }
    }

    public boolean craftOnce() {
        return level != null && !level.isClientSide && AutoCraftingMenu.craftOnce(level, this);
    }

    @Override public boolean hasWork() { return storedEnergy < getMaxEnergy() && AutoCraftingMenu.canCraft(level, this); }
    @Override public void addEnergyFromWorker(WorkerAccess worker) {
        if (level != null && !level.isClientSide && worker.canWorkAt(getWorkType()) && hasWork()) {
            storedEnergy = Math.min(getMaxEnergy(), storedEnergy + Math.max(1, Math.round(1600 * worker.getWorkEffectiveness(getWorkType()))));
            if (storedEnergy >= WORK_COST && craftOnce()) storedEnergy -= WORK_COST;
            setChanged();
        }
    }
    @Override public NpcWorkType getWorkType() { return NpcWorkType.CRAFTING; }
    @Override public String getDescriptionId() { return "block.ancientwarfare.auto_crafting"; }
    @Override protected void saveAdditional(CompoundTag tag) { super.saveAdditional(tag); ContainerHelper.saveAllItems(tag, items); }
    @Override public void load(CompoundTag tag) { super.load(tag); ContainerHelper.loadAllItems(tag, items); }
    @Override public int getContainerSize() { return SLOT_COUNT; }
    @Override public boolean isEmpty() { return items.stream().allMatch(ItemStack::isEmpty); }
    @Override public ItemStack getItem(int slot) { return slot >= 0 && slot < SLOT_COUNT ? items.get(slot) : ItemStack.EMPTY; }
    @Override public ItemStack removeItem(int slot, int amount) { return slot >= 0 && slot < SLOT_COUNT ? ContainerHelper.removeItem(items, slot, amount) : ItemStack.EMPTY; }
    @Override public ItemStack removeItemNoUpdate(int slot) { return slot >= 0 && slot < SLOT_COUNT ? ContainerHelper.takeItem(items, slot) : ItemStack.EMPTY; }
    @Override public void setItem(int slot, ItemStack stack) { if (slot >= 0 && slot < SLOT_COUNT) { items.set(slot, stack); setChanged(); } }
    @Override public boolean stillValid(Player player) { return level != null && level.getBlockEntity(worldPosition) == this && player.distanceToSqr(worldPosition.getX()+.5, worldPosition.getY()+.5, worldPosition.getZ()+.5) <= 64; }
    @Override public void clearContent() { items.clear(); setChanged(); }
    @Override public Component getDisplayName() { return Component.translatable("container.ancientwarfare.auto_crafting"); }
    @Nullable @Override public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) { return new AutoCraftingMenu(id, inv, worldPosition); }
}
