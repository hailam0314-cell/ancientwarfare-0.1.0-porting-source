package net.shadowmage.ancientwarfare.core.tile;

import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreIds;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreRegistryAccess;
import net.shadowmage.ancientwarfare.core.common.warehouse.WarehouseInterfaceFilter;
import net.shadowmage.ancientwarfare.core.menu.WarehouseInterfaceMenu;
import org.jetbrains.annotations.Nullable;

public class WarehouseInterfaceBlockEntity extends net.minecraft.world.level.block.entity.BlockEntity implements Container, MenuProvider {
    public static final int SLOT_COUNT = 9;
    public static final int FILTER_COUNT = 9;

    private static final int CONTROLLER_SEARCH_RADIUS = 16;
    private static final String FILTERS_TAG = "Filters";

    private final NonNullList<ItemStack> items = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
    private final WarehouseInterfaceFilter[] filters = new WarehouseInterfaceFilter[FILTER_COUNT];
    private final LazyOptional<IItemHandler> itemHandler = LazyOptional.of(ExternalHandler::new);
    private int tickCounter;

    public WarehouseInterfaceBlockEntity(BlockPos pos, BlockState state) {
        super(AWCoreRegistryAccess.blockEntityType(AWCoreIds.WAREHOUSE_INTERFACE), pos, state);
        for (int i = 0; i < filters.length; i++) {
            filters[i] = new WarehouseInterfaceFilter();
        }
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, WarehouseInterfaceBlockEntity blockEntity) {
        if (++blockEntity.tickCounter >= 10) {
            blockEntity.tickCounter = 0;
            blockEntity.processWarehouseExchange();
        }
    }

    public WarehouseInterfaceFilter getFilter(int index) {
        return index >= 0 && index < filters.length ? filters[index] : new WarehouseInterfaceFilter();
    }

    public void setFilterItem(int index, ItemStack stack) {
        if (index < 0 || index >= filters.length) {
            return;
        }
        int quantity = filters[index].quantity();
        filters[index].set(stack, stack.isEmpty() ? 0 : Math.max(1, quantity == 0 ? 64 : quantity));
        syncChanged();
    }

    public void adjustFilterQuantity(int index, int delta) {
        if (index < 0 || index >= filters.length) {
            return;
        }
        filters[index].adjustQuantity(delta);
        syncChanged();
    }

    private void processWarehouseExchange() {
        if (level == null || level.isClientSide) {
            return;
        }
        Optional<WarehouseControlBlockEntity> controller = findController();
        if (controller.isEmpty()) {
            return;
        }
        boolean changed = emptyUnwantedOrExcess(controller.get());
        changed |= fillRequested(controller.get());
        if (changed) {
            syncChanged();
        }
    }

    private boolean emptyUnwantedOrExcess(WarehouseControlBlockEntity controller) {
        boolean changed = false;
        for (int slot = 0; slot < items.size(); slot++) {
            ItemStack stack = items.get(slot);
            if (stack.isEmpty()) {
                continue;
            }
            int allowed = getRequestedQuantity(stack);
            int total = countMatching(stack);
            if (allowed <= 0) {
                changed |= moveToWarehouse(controller, slot, stack.getCount());
            } else if (total > allowed) {
                changed |= moveToWarehouse(controller, slot, Math.min(stack.getCount(), total - allowed));
            }
        }
        return changed;
    }

    private boolean fillRequested(WarehouseControlBlockEntity controller) {
        boolean changed = false;
        for (WarehouseInterfaceFilter filter : filters) {
            if (filter.item().isEmpty() || filter.quantity() <= 0) {
                continue;
            }
            int missing = filter.quantity() - countMatching(filter.item());
            while (missing > 0) {
                ItemStack extracted = controller.extractFromStorage(filter.item(), Math.min(missing, filter.item().getMaxStackSize()));
                if (extracted.isEmpty()) {
                    break;
                }
                int extractedCount = extracted.getCount();
                ItemStack remaining = insertIntoInterface(extracted);
                changed = true;
                missing -= extractedCount - remaining.getCount();
                if (!remaining.isEmpty()) {
                    controller.insertIntoStorage(remaining);
                    break;
                }
            }
        }
        return changed;
    }

    private boolean moveToWarehouse(WarehouseControlBlockEntity controller, int slot, int amount) {
        ItemStack existing = items.get(slot);
        if (existing.isEmpty() || amount <= 0) {
            return false;
        }
        ItemStack moving = existing.copyWithCount(Math.min(amount, existing.getCount()));
        ItemStack remaining = controller.insertIntoStorage(moving);
        int moved = moving.getCount() - remaining.getCount();
        if (moved <= 0) {
            return false;
        }
        existing.shrink(moved);
        if (existing.isEmpty()) {
            items.set(slot, ItemStack.EMPTY);
        }
        return true;
    }

    private ItemStack insertIntoInterface(ItemStack stack) {
        ItemStack remaining = stack.copy();
        for (int slot = 0; slot < items.size() && !remaining.isEmpty(); slot++) {
            ItemStack existing = items.get(slot);
            if (!existing.isEmpty() && ItemStack.isSameItemSameTags(existing, remaining) && existing.getCount() < existing.getMaxStackSize()) {
                int moved = Math.min(remaining.getCount(), existing.getMaxStackSize() - existing.getCount());
                existing.grow(moved);
                remaining.shrink(moved);
            }
        }
        for (int slot = 0; slot < items.size() && !remaining.isEmpty(); slot++) {
            if (items.get(slot).isEmpty()) {
                items.set(slot, remaining.copy());
                remaining.setCount(0);
            }
        }
        return remaining;
    }

    private int countMatching(ItemStack filter) {
        int count = 0;
        for (ItemStack stack : items) {
            if (!stack.isEmpty() && ItemStack.isSameItemSameTags(stack, filter)) {
                count += stack.getCount();
            }
        }
        return count;
    }

    private int getRequestedQuantity(ItemStack stack) {
        int quantity = 0;
        for (WarehouseInterfaceFilter filter : filters) {
            if (filter.matches(stack)) {
                quantity += filter.quantity();
            }
        }
        return quantity;
    }

    private Optional<WarehouseControlBlockEntity> findController() {
        if (level == null) {
            return Optional.empty();
        }
        BlockPos min = worldPosition.offset(-CONTROLLER_SEARCH_RADIUS, -4, -CONTROLLER_SEARCH_RADIUS);
        BlockPos max = worldPosition.offset(CONTROLLER_SEARCH_RADIUS, 4, CONTROLLER_SEARCH_RADIUS);
        for (BlockPos pos : BlockPos.betweenClosed(min, max)) {
            if (level.getBlockEntity(pos) instanceof WarehouseControlBlockEntity control && control.containsWorkTarget(worldPosition)) {
                return Optional.of(control);
            }
        }
        return Optional.empty();
    }

    private void syncChanged() {
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, items);
        saveFilters(tag);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        ContainerHelper.loadAllItems(tag, items);
        loadFilters(tag);
    }

    @Nullable
    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = super.getUpdateTag();
        saveFilters(tag);
        return tag;
    }

    private void saveFilters(CompoundTag tag) {
        ListTag list = new ListTag();
        for (WarehouseInterfaceFilter filter : filters) {
            list.add(filter.save());
        }
        tag.put(FILTERS_TAG, list);
    }

    private void loadFilters(CompoundTag tag) {
        if (!tag.contains(FILTERS_TAG)) {
            return;
        }
        ListTag list = tag.getList(FILTERS_TAG, CompoundTag.TAG_COMPOUND);
        for (int i = 0; i < filters.length && i < list.size(); i++) {
            filters[i].load(list.getCompound(i));
        }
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
            syncChanged();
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
        syncChanged();
    }

    @Override
    public boolean stillValid(Player player) {
        return level != null && level.getBlockEntity(worldPosition) == this && player.distanceToSqr(worldPosition.getX() + 0.5D, worldPosition.getY() + 0.5D, worldPosition.getZ() + 0.5D) <= 64.0D;
    }

    @Override
    public void clearContent() {
        items.clear();
        syncChanged();
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.ancientwarfare.warehouse_interface");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new WarehouseInterfaceMenu(containerId, playerInventory, worldPosition);
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable net.minecraft.core.Direction side) {
        if (capability == ForgeCapabilities.ITEM_HANDLER) {
            return itemHandler.cast();
        }
        return super.getCapability(capability, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        itemHandler.invalidate();
    }

    private class ExternalHandler implements IItemHandler {
        @Override
        public int getSlots() {
            return SLOT_COUNT;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return getItem(slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (slot < 0 || slot >= SLOT_COUNT || stack.isEmpty()) {
                return stack;
            }
            ItemStack existing = items.get(slot);
            if (!existing.isEmpty() && !ItemStack.isSameItemSameTags(existing, stack)) {
                return stack;
            }
            int limit = Math.min(getSlotLimit(slot), stack.getMaxStackSize());
            int moved = existing.isEmpty() ? Math.min(stack.getCount(), limit) : Math.min(stack.getCount(), limit - existing.getCount());
            if (moved <= 0) {
                return stack;
            }
            if (!simulate) {
                if (existing.isEmpty()) {
                    items.set(slot, stack.copyWithCount(moved));
                } else {
                    existing.grow(moved);
                }
                syncChanged();
            }
            ItemStack remaining = stack.copy();
            remaining.shrink(moved);
            return remaining;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (slot < 0 || slot >= SLOT_COUNT || amount <= 0 || items.get(slot).isEmpty()) {
                return ItemStack.EMPTY;
            }
            ItemStack existing = items.get(slot);
            ItemStack extracted = existing.copyWithCount(Math.min(amount, existing.getCount()));
            if (!simulate) {
                existing.shrink(extracted.getCount());
                if (existing.isEmpty()) {
                    items.set(slot, ItemStack.EMPTY);
                }
                syncChanged();
            }
            return extracted;
        }

        @Override
        public int getSlotLimit(int slot) {
            return getMaxStackSize();
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return true;
        }
    }
}
