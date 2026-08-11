package net.shadowmage.ancientwarfare.core.menu;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreIds;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreRegistryAccess;
import net.shadowmage.ancientwarfare.core.item.ResearchBookItem;
import net.shadowmage.ancientwarfare.core.research.ResearchGoal;
import net.shadowmage.ancientwarfare.core.research.ResearchRegistry;
import net.shadowmage.ancientwarfare.core.tile.ResearchStationBlockEntity;

public class ResearchStationMenu extends AbstractContainerMenu {
    private static final int STATION_SLOT_COUNT = ResearchStationBlockEntity.SLOT_COUNT;
    private final Container container;
    private final BlockPos pos;

    public ResearchStationMenu(int containerId, Inventory playerInventory, BlockPos pos) {
        super(AWCoreRegistryAccess.menu(AWCoreIds.RESEARCH_STATION), containerId);
        this.pos = pos;
        BlockEntity blockEntity = playerInventory.player.level().getBlockEntity(pos);
        if (blockEntity instanceof ResearchStationBlockEntity researchStation) {
            this.container = researchStation;
        } else {
            this.container = new SimpleContainer(STATION_SLOT_COUNT);
        }

        this.container.startOpen(playerInventory.player);
        addSlot(new ResearchBookSlot(this.container, ResearchStationBlockEntity.BOOK_SLOT, 8, 22));

        int yBase = 8 + 3 * 18 + 10 + 12 + 4 + 10;
        int slotNum = ResearchStationBlockEntity.RESOURCE_SLOT_START;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                addSlot(new Slot(this.container, slotNum++, 8 + 18 + col * 18, yBase + row * 18));
            }
        }

        addPlayerInventory(playerInventory);
    }

    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        tickResearch();
    }

    public void startNextQueuedResearch() {
        ItemStack book = getResearchBook();
        if (book.isEmpty() || ResearchBookItem.getCurrentResearch(book) != null) {
            return;
        }
        String nextId = ResearchBookItem.peekNextQueuedResearch(book);
        ResearchGoal next = nextId == null ? null : ResearchRegistry.get(nextId);
        if (next != null && consumeResearchResources(next)) {
            ResearchBookItem.startNextQueuedResearch(book);
            container.setChanged();
        }
    }

    public String getResearcherName() {
        ItemStack book = getResearchBook();
        String name = ResearchBookItem.getResearcherName(book);
        return name == null ? "" : name;
    }

    public String getCurrentResearchName() {
        ResearchGoal goal = getDisplayGoal();
        return goal == null ? "" : goal.displayName();
    }

    public int getCurrentProgress() {
        return ResearchBookItem.getCurrentProgress(getResearchBook());
    }

    public int getCurrentResearchTime() {
        ResearchGoal goal = getCurrentGoal();
        return goal == null ? 0 : goal.time();
    }

    public float getProgressRatio() {
        int total = getCurrentResearchTime();
        if (total <= 0) {
            return 0.0F;
        }
        return Math.min(1.0F, getCurrentProgress() / (float) total);
    }

    public List<ItemStack> getCurrentResearchResources() {
        ResearchGoal goal = getDisplayGoal();
        return goal == null ? List.of() : goal.resources();
    }

    private void tickResearch() {
        ItemStack book = getResearchBook();
        if (book.isEmpty() || ResearchBookItem.getResearcherName(book) == null) {
            return;
        }
        if (ResearchBookItem.getCurrentResearch(book) == null) {
            startNextQueuedResearch();
        }
        if (ResearchBookItem.getCurrentResearch(book) != null) {
            ResearchBookItem.addProgress(book, 1);
            container.setChanged();
        }
    }


    private boolean consumeResearchResources(ResearchGoal goal) {
        List<ItemStack> required = new ArrayList<>();
        for (ItemStack stack : goal.resources()) {
            required.add(stack.copy());
        }
        for (ItemStack requirement : required) {
            int available = 0;
            for (int slot = ResearchStationBlockEntity.RESOURCE_SLOT_START; slot < STATION_SLOT_COUNT; slot++) {
                ItemStack stack = container.getItem(slot);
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
            for (int slot = ResearchStationBlockEntity.RESOURCE_SLOT_START; slot < STATION_SLOT_COUNT && remaining > 0; slot++) {
                ItemStack stack = container.getItem(slot);
                if (ItemStack.isSameItemSameTags(stack, requirement)) {
                    int removed = Math.min(remaining, stack.getCount());
                    stack.shrink(removed);
                    remaining -= removed;
                    if (stack.isEmpty()) {
                        container.setItem(slot, ItemStack.EMPTY);
                    } else {
                        container.setChanged();
                    }
                }
            }
        }
        return true;
    }

    private ResearchGoal getDisplayGoal() {
        ResearchGoal current = getCurrentGoal();
        if (current != null) {
            return current;
        }
        String queued = ResearchBookItem.peekNextQueuedResearch(getResearchBook());
        return queued == null ? null : ResearchRegistry.get(queued);
    }
    private ResearchGoal getCurrentGoal() {
        String current = ResearchBookItem.getCurrentResearch(getResearchBook());
        return current == null ? null : ResearchRegistry.get(current);
    }

    private ItemStack getResearchBook() {
        return container.getItem(ResearchStationBlockEntity.BOOK_SLOT);
    }

    private void addPlayerInventory(Inventory playerInventory) {
        int top = 240 - 4 - 8 - 4 * 18;
        for (int col = 0; col < 9; ++col) {
            addSlot(new Slot(playerInventory, col, 8 + col * 18, top + 4 + 3 * 18));
        }
        for (int row = 0; row < 3; ++row) {
            for (int col = 0; col < 9; ++col) {
                addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, top + row * 18));
            }
        }
    }


    @Override
    public boolean clickMenuButton(Player player, int id) {
        ItemStack book = getResearchBook();
        if (book.isEmpty() || ResearchBookItem.getResearcherName(book) == null) {
            return false;
        }
        if (id >= 100) {
            int queueIndex = id - 100;
            List<String> queued = ResearchBookItem.getQueuedResearch(book);
            if (queueIndex >= 0 && queueIndex < queued.size()) {
                ResearchBookItem.removeQueuedResearch(book, queued.get(queueIndex));
                container.setChanged();
                return true;
            }
            return false;
        }
        ResearchGoal goal = ResearchRegistry.getByIndex(id);
        if (goal != null) {
            boolean changed = ResearchBookItem.queueResearch(book, goal.id());
            if (changed) {
                container.setChanged();
            }
            return changed;
        }
        return false;
    }

    public List<String> getQueuedResearch() {
        return ResearchBookItem.getQueuedResearch(getResearchBook());
    }

    public List<ResearchGoal> getLearnableResearch() {
        ItemStack book = getResearchBook();
        if (book.isEmpty()) {
            return List.of();
        }
        List<String> queued = ResearchBookItem.getQueuedResearch(book);
        List<ResearchGoal> learnable = new ArrayList<>();
        for (ResearchGoal goal : ResearchRegistry.all()) {
            if (!queued.contains(goal.id())
                    && !ResearchBookItem.getCompletedResearch(book).contains(goal.id())
                    && !goal.id().equals(ResearchBookItem.getCurrentResearch(book))
                    && goal.canResearch(ResearchBookItem.getCompletedResearch(book))) {
                learnable.add(goal);
            }
        }
        return learnable;
    }

    public ResearchGoal getQueuedGoal(int index) {
        List<String> queued = ResearchBookItem.getQueuedResearch(getResearchBook());
        if (index < 0 || index >= queued.size()) {
            return null;
        }
        return ResearchRegistry.get(queued.get(index));
    }
    @Override
    public boolean stillValid(Player player) {
        return stillValid(net.minecraft.world.inventory.ContainerLevelAccess.create(player.level(), pos), player, AWCoreRegistryAccess.block(AWCoreIds.RESEARCH_STATION));
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (slot.hasItem()) {
            ItemStack stack = slot.getItem();
            result = stack.copy();
            if (index < STATION_SLOT_COUNT) {
                if (!moveItemStackTo(stack, STATION_SLOT_COUNT, slots.size(), true)) {
                    return ItemStack.EMPTY;
                }
            } else if (AWCoreRegistryAccess.is(stack, AWCoreIds.RESEARCH_BOOK)) {
                if (!moveItemStackTo(stack, ResearchStationBlockEntity.BOOK_SLOT, ResearchStationBlockEntity.BOOK_SLOT + 1, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (!moveItemStackTo(stack, ResearchStationBlockEntity.RESOURCE_SLOT_START, STATION_SLOT_COUNT, false)) {
                return ItemStack.EMPTY;
            }

            if (stack.isEmpty()) {
                slot.set(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
        }
        return result;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        container.stopOpen(player);
    }
}