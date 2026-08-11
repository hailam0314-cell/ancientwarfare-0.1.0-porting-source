package net.shadowmage.ancientwarfare.core.tile;

import net.shadowmage.ancientwarfare.core.common.registry.AWCoreIds;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreRegistryAccess;
import java.util.ArrayList;
import java.util.List;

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
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.shadowmage.ancientwarfare.core.block.ResearchStationBlock;
import net.shadowmage.ancientwarfare.core.common.npc.NpcWorkType;
import net.shadowmage.ancientwarfare.core.common.worksite.WorkSite;
import net.shadowmage.ancientwarfare.core.common.worksite.WorkerAccess;
import net.shadowmage.ancientwarfare.core.item.ResearchBookItem;
import net.shadowmage.ancientwarfare.core.menu.ResearchStationMenu;
import net.shadowmage.ancientwarfare.core.research.ResearchGoal;
import net.shadowmage.ancientwarfare.core.research.ResearchRegistry;
import org.jetbrains.annotations.Nullable;

public class ResearchStationBlockEntity extends BlockEntity implements Container, MenuProvider, WorkSite {
    public static final int BOOK_SLOT = 0;
    public static final int RESOURCE_SLOT_START = 1;
    public static final int SLOT_COUNT = 10;
    private final NonNullList<ItemStack> items = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);

    public ResearchStationBlockEntity(BlockPos pos, BlockState state) {
        super(AWCoreRegistryAccess.blockEntityType(AWCoreIds.RESEARCH_STATION), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, ResearchStationBlockEntity station) {
        station.tickResearch();
    }

    private void tickResearch() {
        if (level == null || level.isClientSide) {
            return;
        }
        ItemStack book = items.get(BOOK_SLOT);
        if (book.isEmpty() || ResearchBookItem.getResearcherName(book) == null) {
            return;
        }
        if (ResearchBookItem.getCurrentResearch(book) == null) {
            startNextQueuedResearch(book);
        }
        if (ResearchBookItem.getCurrentResearch(book) != null) {
            ResearchBookItem.addProgress(book, 1);
            setChanged();
        }
    }

    private void startNextQueuedResearch(ItemStack book) {
        String nextId = ResearchBookItem.peekNextQueuedResearch(book);
        ResearchGoal next = nextId == null ? null : ResearchRegistry.get(nextId);
        if (next != null && consumeResearchResources(next)) {
            ResearchBookItem.startNextQueuedResearch(book);
            setChanged();
        }
    }

    private boolean consumeResearchResources(ResearchGoal goal) {
        List<ItemStack> required = new ArrayList<>();
        for (ItemStack stack : goal.resources()) {
            required.add(stack.copy());
        }
        for (ItemStack requirement : required) {
            int available = 0;
            for (int slot = RESOURCE_SLOT_START; slot < SLOT_COUNT; slot++) {
                ItemStack stack = items.get(slot);
                if (ItemStack.isSameItemSameTags(stack, requirement)) {
                    available += stack.getCount();
                }
            }
            if (available < requirement.getCount()) {
                return false;
            }
        }
        for (ItemStack requirement : required) {
            int remaining = requirement.getCount();
            for (int slot = RESOURCE_SLOT_START; slot < SLOT_COUNT && remaining > 0; slot++) {
                ItemStack stack = items.get(slot);
                if (ItemStack.isSameItemSameTags(stack, requirement)) {
                    int removed = Math.min(remaining, stack.getCount());
                    stack.shrink(removed);
                    remaining -= removed;
                    if (stack.isEmpty()) {
                        items.set(slot, ItemStack.EMPTY);
                    }
                }
            }
        }
        setChanged();
        return true;
    }

    @Override
    public boolean hasWork() {
        ItemStack book = items.get(BOOK_SLOT);
        if (book.isEmpty() || ResearchBookItem.getResearcherName(book) == null) {
            return false;
        }
        return ResearchBookItem.getCurrentResearch(book) != null || ResearchBookItem.peekNextQueuedResearch(book) != null;
    }

    @Override
    public void addEnergyFromWorker(WorkerAccess worker) {
        if (level == null || level.isClientSide || !worker.canWorkAt(getWorkType())) {
            return;
        }
        ItemStack book = items.get(BOOK_SLOT);
        if (book.isEmpty() || ResearchBookItem.getResearcherName(book) == null) {
            return;
        }
        if (ResearchBookItem.getCurrentResearch(book) == null) {
            startNextQueuedResearch(book);
        }
        if (ResearchBookItem.getCurrentResearch(book) != null) {
            ResearchBookItem.addProgress(book, Math.max(1, Math.round(worker.getWorkEffectiveness(getWorkType()))));
            setChanged();
        }
    }

    @Override
    public NpcWorkType getWorkType() {
        return NpcWorkType.RESEARCH;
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
        updateBookState();
    }

    @Override
    public int getContainerSize() {
        return SLOT_COUNT;
    }

    @Override
    public boolean isEmpty() {
        return items.stream().allMatch(ItemStack::isEmpty);
    }

    @Override
    public ItemStack getItem(int slot) {
        return isValidSlot(slot) ? items.get(slot) : ItemStack.EMPTY;
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        if (!isValidSlot(slot) || amount <= 0) {
            return ItemStack.EMPTY;
        }
        ItemStack removed = ContainerHelper.removeItem(items, slot, amount);
        if (!removed.isEmpty()) {
            setChanged();
            updateBookState();
        }
        return removed;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        if (!isValidSlot(slot)) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = ContainerHelper.takeItem(items, slot);
        updateBookState();
        return stack;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        if (isValidSlot(slot)) {
            items.set(slot, stack);
            if (!stack.isEmpty() && stack.getCount() > getMaxStackSize()) {
                stack.setCount(getMaxStackSize());
            }
            if (slot == BOOK_SLOT && !stack.isEmpty() && stack.getCount() > 1) {
                stack.setCount(1);
            }
            setChanged();
            updateBookState();
        }
    }

    @Override
    public boolean stillValid(Player player) {
        return level != null && level.getBlockEntity(worldPosition) == this && player.distanceToSqr(worldPosition.getX() + 0.5D, worldPosition.getY() + 0.5D, worldPosition.getZ() + 0.5D) <= 64.0D;
    }

    @Override
    public void clearContent() {
        items.clear();
        setChanged();
        updateBookState();
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.ancientwarfare.research_station");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new ResearchStationMenu(containerId, playerInventory, worldPosition);
    }

    public NonNullList<ItemStack> getDrops() {
        NonNullList<ItemStack> drops = NonNullList.create();
        for (ItemStack stack : items) {
            if (!stack.isEmpty()) {
                drops.add(stack.copy());
            }
        }
        return drops;
    }

    private boolean isValidSlot(int slot) {
        return slot >= 0 && slot < SLOT_COUNT;
    }

    private void updateBookState() {
        if (level == null || level.isClientSide) {
            return;
        }
        BlockState state = getBlockState();
        boolean hasBook = !items.get(BOOK_SLOT).isEmpty();
        if (state.hasProperty(ResearchStationBlock.HAS_BOOK) && state.getValue(ResearchStationBlock.HAS_BOOK) != hasBook) {
            level.setBlock(worldPosition, state.setValue(ResearchStationBlock.HAS_BOOK, hasBook), 3);
        }
    }
}
