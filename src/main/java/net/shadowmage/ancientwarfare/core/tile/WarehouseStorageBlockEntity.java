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
import net.minecraft.world.level.block.state.BlockState;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreIds;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreRegistryAccess;
import net.shadowmage.ancientwarfare.core.menu.WarehouseStorageMenu;
import org.jetbrains.annotations.Nullable;

public class WarehouseStorageBlockEntity extends net.minecraft.world.level.block.entity.BlockEntity implements Container, MenuProvider {
    private static final String SIZE_TAG = "Size";
    private int size;
    private NonNullList<ItemStack> items;

    public WarehouseStorageBlockEntity(BlockPos pos, BlockState state) {
        this(pos, state, storageSize(state));
    }

    public WarehouseStorageBlockEntity(BlockPos pos, BlockState state, int size) {
        super(AWCoreRegistryAccess.blockEntityType(AWCoreIds.WAREHOUSE_STORAGE), pos, state);
        this.size = size;
        this.items = NonNullList.withSize(size, ItemStack.EMPTY);
    }

    public static int storageSize(BlockState state) {
        if (state.is(AWCoreRegistryAccess.block(AWCoreIds.WAREHOUSE_STORAGE_LARGE))) {
            return 54;
        }
        if (state.is(AWCoreRegistryAccess.block(AWCoreIds.WAREHOUSE_STORAGE_MEDIUM))) {
            return 45;
        }
        return 27;
    }

    public ItemStack insertStack(ItemStack stack) {
        ensureCorrectSize();
        ItemStack remaining = stack.copy();
        for (int slot = 0; slot < items.size() && !remaining.isEmpty(); slot++) {
            ItemStack existing = items.get(slot);
            if (existing.isEmpty()) {
                items.set(slot, remaining.copy());
                remaining.setCount(0);
            } else if (ItemStack.isSameItemSameTags(existing, remaining) && existing.getCount() < existing.getMaxStackSize()) {
                int moved = Math.min(remaining.getCount(), existing.getMaxStackSize() - existing.getCount());
                existing.grow(moved);
                remaining.shrink(moved);
            }
        }
        if (remaining.getCount() != stack.getCount()) {
            syncChanged();
        }
        return remaining;
    }

    public ItemStack extractMatching(ItemStack filter, int amount) {
        ensureCorrectSize();
        if (filter.isEmpty() || amount <= 0) {
            return ItemStack.EMPTY;
        }
        ItemStack result = filter.copy();
        result.setCount(0);
        for (int slot = 0; slot < items.size() && result.getCount() < amount; slot++) {
            ItemStack existing = items.get(slot);
            if (!existing.isEmpty() && ItemStack.isSameItemSameTags(existing, filter)) {
                int moved = Math.min(amount - result.getCount(), existing.getCount());
                result.grow(moved);
                existing.shrink(moved);
                if (existing.isEmpty()) {
                    items.set(slot, ItemStack.EMPTY);
                }
            }
        }
        if (!result.isEmpty()) {
            syncChanged();
        }
        return result;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ensureCorrectSize();
        tag.putInt(SIZE_TAG, size);
        ContainerHelper.saveAllItems(tag, items);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        ensureCorrectSize();
        ContainerHelper.loadAllItems(tag, items);
    }

    @Override
    public int getContainerSize() {
        ensureCorrectSize();
        return items.size();
    }

    @Override
    public boolean isEmpty() {
        return items.stream().allMatch(ItemStack::isEmpty);
    }

    @Override
    public ItemStack getItem(int slot) {
        ensureCorrectSize();
        return slot >= 0 && slot < items.size() ? items.get(slot) : ItemStack.EMPTY;
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ensureCorrectSize();
        ItemStack removed = slot >= 0 && slot < items.size() ? ContainerHelper.removeItem(items, slot, amount) : ItemStack.EMPTY;
        if (!removed.isEmpty()) {
            syncChanged();
        }
        return removed;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        ensureCorrectSize();
        ItemStack removed = slot >= 0 && slot < items.size() ? ContainerHelper.takeItem(items, slot) : ItemStack.EMPTY;
        if (!removed.isEmpty()) {
            syncChanged();
        }
        return removed;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        ensureCorrectSize();
        if (slot < 0 || slot >= items.size()) {
            return;
        }
        items.set(slot, stack);
        if (!stack.isEmpty() && stack.getCount() > getMaxStackSize()) {
            stack.setCount(getMaxStackSize());
        }
        syncChanged();
    }

    @Override
    public boolean stillValid(Player player) {
        return level != null && level.getBlockEntity(worldPosition) == this && player.distanceToSqr(worldPosition.getX() + 0.5D, worldPosition.getY() + 0.5D, worldPosition.getZ() + 0.5D) <= 64.0D;
    }

    @Override
    public void clearContent() {
        ensureCorrectSize();
        items.clear();
        syncChanged();
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.ancientwarfare.warehouse_storage");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        ensureCorrectSize();
        return new WarehouseStorageMenu(containerId, playerInventory, worldPosition);
    }

    private void ensureCorrectSize() {
        int expectedSize = storageSize(getBlockState());
        if (expectedSize == items.size()) {
            size = expectedSize;
            return;
        }
        NonNullList<ItemStack> resized = NonNullList.withSize(expectedSize, ItemStack.EMPTY);
        for (int slot = 0; slot < Math.min(items.size(), resized.size()); slot++) {
            resized.set(slot, items.get(slot));
        }
        items = resized;
        size = expectedSize;
    }

    private void syncChanged() {
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }
}
