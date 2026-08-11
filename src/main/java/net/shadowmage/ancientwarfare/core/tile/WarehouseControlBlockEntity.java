package net.shadowmage.ancientwarfare.core.tile;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;
import net.shadowmage.ancientwarfare.core.block.WarehouseBlock;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreIds;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreRegistryAccess;
import net.shadowmage.ancientwarfare.core.common.warehouse.WarehouseSortType;
import net.shadowmage.ancientwarfare.core.common.worksite.BoundedArea;
import net.shadowmage.ancientwarfare.core.menu.WarehouseControlMenu;
import org.jetbrains.annotations.Nullable;

public class WarehouseControlBlockEntity extends net.minecraft.world.level.block.entity.BlockEntity implements Container, MenuProvider, BoundedArea {
    public static final int INPUT_SLOT_COUNT = 9;
    public static final int DEFAULT_RADIUS = 2;
    public static final int DEFAULT_DEPTH = 5;
    public static final int DEFAULT_HEIGHT = 4;
    public static final int MAX_BOUNDS_WIDTH = 16;

    private static final String MIN_TAG = "BoundsMin";
    private static final String MAX_TAG = "BoundsMax";

    private final NonNullList<ItemStack> inputItems = NonNullList.withSize(INPUT_SLOT_COUNT, ItemStack.EMPTY);
    private BlockPos boundsMin;
    private BlockPos boundsMax;
    private int tickCounter;

    public WarehouseControlBlockEntity(BlockPos pos, BlockState state) {
        super(AWCoreRegistryAccess.blockEntityType(AWCoreIds.WAREHOUSE_CONTROL), pos, state);
        resetDefaultBounds(pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, WarehouseControlBlockEntity warehouse) {
        if (++warehouse.tickCounter >= 10) {
            warehouse.tickCounter = 0;
            warehouse.depositInputs();
        }
    }

    public void depositInputs() {
        for (int slot = 0; slot < inputItems.size(); slot++) {
            ItemStack stack = inputItems.get(slot);
            if (!stack.isEmpty()) {
                inputItems.set(slot, insertIntoStorage(stack));
            }
        }
        setChanged();
    }

    public ItemStack insertIntoStorage(ItemStack stack) {
        ItemStack remaining = stack.copy();
        for (WarehouseStorageBlockEntity storage : findStorageBlocks()) {
            remaining = storage.insertStack(remaining);
            if (remaining.isEmpty()) {
                break;
            }
        }
        return remaining;
    }

    public ItemStack extractFromStorage(ItemStack filter, int amount) {
        ItemStack result = filter.copy();
        result.setCount(0);
        for (WarehouseStorageBlockEntity storage : findStorageBlocks()) {
            ItemStack extracted = storage.extractMatching(filter, amount - result.getCount());
            if (!extracted.isEmpty()) {
                result.grow(extracted.getCount());
            }
            if (result.getCount() >= amount) {
                break;
            }
        }
        return result.isEmpty() ? ItemStack.EMPTY : result;
    }

    public NonNullList<ItemStack> getDisplayItems(int maxSlots, String search, WarehouseSortType sortType, boolean descending, int offset) {
        List<ItemStack> totals = getStoredItemTotals(search, sortType, descending);
        NonNullList<ItemStack> display = NonNullList.withSize(maxSlots, ItemStack.EMPTY);
        int start = Math.max(0, Math.min(offset, totals.size()));
        for (int index = 0; index < maxSlots && start + index < totals.size(); index++) {
            display.set(index, totals.get(start + index).copy());
        }
        return display;
    }

    public int getDisplayItemCount(String search) {
        return getStoredItemTotals(search, WarehouseSortType.NAME, false).size();
    }

    public int getCurrentStoredCount() {
        int count = 0;
        for (WarehouseStorageBlockEntity storage : findStorageBlocks()) {
            for (int slot = 0; slot < storage.getContainerSize(); slot++) {
                count += storage.getItem(slot).getCount();
            }
        }
        return count;
    }

    public int getCountOf(ItemStack filter) {
        if (filter.isEmpty()) {
            return 0;
        }
        int count = 0;
        for (WarehouseStorageBlockEntity storage : findStorageBlocks()) {
            for (int slot = 0; slot < storage.getContainerSize(); slot++) {
                ItemStack stack = storage.getItem(slot);
                if (!stack.isEmpty() && ItemStack.isSameItemSameTags(stack, filter)) {
                    count += stack.getCount();
                }
            }
        }
        return count;
    }

    public int getMaxStorageCount() {
        int count = 0;
        for (WarehouseStorageBlockEntity storage : findStorageBlocks()) {
            count += storage.getContainerSize() * getMaxStackSize();
        }
        return count;
    }

    private List<ItemStack> getStoredItemTotals(String search, WarehouseSortType sortType, boolean descending) {
        Map<StackKey, ItemStack> totals = new LinkedHashMap<>();
        String searchTerm = search == null ? "" : search.toLowerCase(Locale.ROOT).trim();
        for (WarehouseStorageBlockEntity storage : findStorageBlocks()) {
            for (int slot = 0; slot < storage.getContainerSize(); slot++) {
                ItemStack stack = storage.getItem(slot);
                if (stack.isEmpty() || !matchesSearch(stack, searchTerm)) {
                    continue;
                }
                StackKey key = new StackKey(stack);
                ItemStack total = totals.computeIfAbsent(key, ignored -> {
                    ItemStack copy = stack.copy();
                    copy.setCount(0);
                    return copy;
                });
                total.grow(stack.getCount());
            }
        }
        List<ItemStack> items = new ArrayList<>(totals.values());
        Comparator<ItemStack> comparator = sortType == WarehouseSortType.COUNT
                ? Comparator.comparingInt(ItemStack::getCount).thenComparing(stack -> stack.getHoverName().getString())
                : Comparator.comparing(stack -> stack.getHoverName().getString().toLowerCase(Locale.ROOT));
        if (descending) {
            comparator = comparator.reversed();
        }
        items.sort(comparator);
        return items;
    }

    private boolean matchesSearch(ItemStack stack, String searchTerm) {
        if (searchTerm.isEmpty()) {
            return true;
        }
        String name = stack.getHoverName().getString().toLowerCase(Locale.ROOT);
        String itemId = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().toLowerCase(Locale.ROOT);
        if (searchTerm.startsWith("@")) {
            return itemId.contains(searchTerm.substring(1));
        }
        return name.contains(searchTerm) || itemId.contains(searchTerm);
    }

    public List<WarehouseStorageBlockEntity> findStorageBlocks() {
        List<WarehouseStorageBlockEntity> storages = new ArrayList<>();
        if (level == null) {
            return storages;
        }
        BlockPos min = getBoundsMin();
        BlockPos max = getBoundsMax();
        for (int x = min.getX(); x <= max.getX(); x++) {
            for (int y = min.getY(); y <= max.getY(); y++) {
                for (int z = min.getZ(); z <= max.getZ(); z++) {
                    if (level.getBlockEntity(new BlockPos(x, y, z)) instanceof WarehouseStorageBlockEntity storage) {
                        storages.add(storage);
                    }
                }
            }
        }
        return storages;
    }

    public BlockPos getBoundsMin() {
        if (boundsMin == null) {
            resetDefaultBounds(worldPosition, getBlockState());
        }
        return boundsMin;
    }

    public BlockPos getBoundsMax() {
        if (boundsMax == null) {
            resetDefaultBounds(worldPosition, getBlockState());
        }
        return boundsMax;
    }

    public void adjustBounds(int minXDelta, int maxXDelta, int minZDelta, int maxZDelta) {
        BlockPos min = getBoundsMin().offset(minXDelta, 0, minZDelta);
        BlockPos max = getBoundsMax().offset(maxXDelta, 0, maxZDelta);
        if (max.getX() < min.getX() || max.getZ() < min.getZ()) {
            return;
        }
        if (max.getX() - min.getX() + 1 > MAX_BOUNDS_WIDTH || max.getZ() - min.getZ() + 1 > MAX_BOUNDS_WIDTH) {
            return;
        }
        boundsMin = min;
        boundsMax = max;
        setChanged();
        if (level != null) {
            // Keep the adjusted area in the chunk save queue immediately. This matters
            // when the player closes the menu and leaves the area before the next save.
            if (level instanceof ServerLevel serverLevel) {
                serverLevel.getChunkAt(worldPosition).setUnsaved(true);
            }
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    public boolean containsWorkTarget(BlockPos pos) {
        BlockPos min = getBoundsMin();
        BlockPos max = getBoundsMax();
        return pos.getX() >= min.getX() && pos.getX() <= max.getX()
                && pos.getY() >= min.getY() && pos.getY() <= max.getY()
                && pos.getZ() >= min.getZ() && pos.getZ() <= max.getZ();
    }

    private void resetDefaultBounds(BlockPos pos, BlockState state) {
        Direction facing = state.hasProperty(WarehouseBlock.FACING) ? state.getValue(WarehouseBlock.FACING) : Direction.NORTH;
        BlockPos near = pos.relative(facing);
        BlockPos far = pos.relative(facing, DEFAULT_DEPTH);
        int minY = pos.getY();
        int maxY = pos.getY() + DEFAULT_HEIGHT - 1;
        if (facing.getAxis() == Direction.Axis.Z) {
            boundsMin = new BlockPos(pos.getX() - DEFAULT_RADIUS, minY, Math.min(near.getZ(), far.getZ()));
            boundsMax = new BlockPos(pos.getX() + DEFAULT_RADIUS, maxY, Math.max(near.getZ(), far.getZ()));
        } else {
            boundsMin = new BlockPos(Math.min(near.getX(), far.getX()), minY, pos.getZ() - DEFAULT_RADIUS);
            boundsMax = new BlockPos(Math.max(near.getX(), far.getX()), maxY, pos.getZ() + DEFAULT_RADIUS);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, inputItems);
        tag.putLong(MIN_TAG, getBoundsMin().asLong());
        tag.putLong(MAX_TAG, getBoundsMax().asLong());
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        ContainerHelper.loadAllItems(tag, inputItems);
        boolean hasMin = tag.contains(MIN_TAG);
        boolean hasMax = tag.contains(MAX_TAG);
        if (hasMin && hasMax) {
            boundsMin = BlockPos.of(tag.getLong(MIN_TAG));
            boundsMax = BlockPos.of(tag.getLong(MAX_TAG));
        }
    }

    @Nullable
    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = super.getUpdateTag();
        tag.putLong(MIN_TAG, getBoundsMin().asLong());
        tag.putLong(MAX_TAG, getBoundsMax().asLong());
        return tag;
    }

    @Override
    public void handleUpdateTag(CompoundTag tag) {
        load(tag);
    }

    @Override
    public int getContainerSize() {
        return inputItems.size();
    }

    @Override
    public boolean isEmpty() {
        return inputItems.stream().allMatch(ItemStack::isEmpty);
    }

    @Override
    public ItemStack getItem(int slot) {
        return slot >= 0 && slot < inputItems.size() ? inputItems.get(slot) : ItemStack.EMPTY;
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack removed = slot >= 0 && slot < inputItems.size() ? ContainerHelper.removeItem(inputItems, slot, amount) : ItemStack.EMPTY;
        if (!removed.isEmpty()) {
            setChanged();
        }
        return removed;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return slot >= 0 && slot < inputItems.size() ? ContainerHelper.takeItem(inputItems, slot) : ItemStack.EMPTY;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        if (slot < 0 || slot >= inputItems.size()) {
            return;
        }
        inputItems.set(slot, stack);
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
        inputItems.clear();
        setChanged();
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.ancientwarfare.warehouse_control");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new WarehouseControlMenu(containerId, playerInventory, worldPosition);
    }

    private record StackKey(ItemStack stack) {
        @Override
        public boolean equals(Object obj) {
            return obj instanceof StackKey other && ItemStack.isSameItemSameTags(stack, other.stack);
        }

        @Override
        public int hashCode() {
            int result = stack.getItem().hashCode();
            result = 31 * result + (stack.getTag() == null ? 0 : stack.getTag().hashCode());
            return result;
        }
    }
}
