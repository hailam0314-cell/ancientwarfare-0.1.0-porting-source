package net.shadowmage.ancientwarfare.core.menu;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.shadowmage.ancientwarfare.core.common.platform.AWCorePlatform;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreIds;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreRegistryAccess;
import net.shadowmage.ancientwarfare.core.common.warehouse.WarehouseSortType;
import net.shadowmage.ancientwarfare.core.tile.WarehouseControlBlockEntity;

public class WarehouseControlMenu extends AbstractContainerMenu {
    public static final int DISPLAY_COLUMNS = 8;
    public static final int DISPLAY_ROWS = 5;
    public static final int DISPLAY_SLOT_COUNT = DISPLAY_COLUMNS * DISPLAY_ROWS;
    public static final int SORT_BUTTON = 0;
    public static final int BOUNDS_BUTTON = 1;
    public static final int ORDER_BUTTON = 2;
    public static final int SCROLL_UP_BUTTON = 3;
    public static final int SCROLL_DOWN_BUTTON = 4;
    public static final int SCROLL_TO_ROW_BASE = 100;
    private static final int PLAYER_START = DISPLAY_SLOT_COUNT;

    private final WarehouseControlBlockEntity warehouse;
    private final Container inputContainer;
    private final WarehouseDisplayContainer displayContainer;
    private final BlockPos pos;
    private final Level level;
    private WarehouseSortType sortType = WarehouseSortType.NAME;
    private boolean descending = false;
    private String search = "";
    private int scrollOffset;
    private int matchedItemCount;
    private int currentStored;
    private int maxStorage;

    public WarehouseControlMenu(int containerId, Inventory playerInventory, BlockPos pos) {
        super(AWCoreRegistryAccess.menu(AWCoreIds.WAREHOUSE_CONTROL), containerId);
        this.pos = pos;
        this.level = playerInventory.player.level();
        BlockEntity blockEntity = level.getBlockEntity(pos);
        this.warehouse = blockEntity instanceof WarehouseControlBlockEntity control ? control : null;
        this.inputContainer = warehouse == null ? new SimpleContainer(WarehouseControlBlockEntity.INPUT_SLOT_COUNT) : warehouse;
        this.displayContainer = new WarehouseDisplayContainer();
        refreshDisplay();
        inputContainer.startOpen(playerInventory.player);

        addSlotGrid(displayContainer, 0, 8, 50, DISPLAY_COLUMNS, DISPLAY_ROWS, DisplaySlot::new);
        addPlayerInventory(playerInventory, 8, 144);
        addDataSlot(new DataSlot() {
            @Override
            public int get() {
                return currentStored;
            }

            @Override
            public void set(int value) {
                currentStored = value;
            }
        });
        addDataSlot(new DataSlot() {
            @Override
            public int get() {
                return maxStorage;
            }

            @Override
            public void set(int value) {
                maxStorage = value;
            }
        });
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id == SORT_BUTTON) {
            sortType = sortType.next();
            scrollOffset = 0;
            refreshAndBroadcastServer();
            return true;
        }
        if (id == ORDER_BUTTON) {
            descending = !descending;
            refreshAndBroadcastServer();
            return true;
        }
        if (id == SCROLL_UP_BUTTON) {
            scrollBy(-DISPLAY_COLUMNS);
            return true;
        }
        if (id == SCROLL_DOWN_BUTTON) {
            scrollBy(DISPLAY_COLUMNS);
            return true;
        }
        if (id >= SCROLL_TO_ROW_BASE) {
            scrollToRow(id - SCROLL_TO_ROW_BASE);
            return true;
        }
        if (id == BOUNDS_BUTTON && warehouse != null && !level.isClientSide) {
            AWCorePlatform.openMenu(player, new SimpleMenuProvider(
                    (containerId, inventory, p) -> new WarehouseBoundsMenu(containerId, inventory, pos),
                    Component.translatable("container.ancientwarfare.warehouse_bounds")),
                    buffer -> buffer.writeBlockPos(pos));
            return true;
        }
        return super.clickMenuButton(player, id);
    }

    public void setSearch(String search) {
        this.search = search == null ? "" : search;
        scrollOffset = 0;
        refreshAndBroadcastServer();
    }

    public void scrollBy(int amount) {
        scrollOffset = Math.max(0, Math.min(getMaxScrollOffset(), scrollOffset + amount));
        refreshAndBroadcastServer();
    }

    public void scrollToRow(int row) {
        scrollOffset = Math.max(0, Math.min(getMaxScrollOffset(), row * DISPLAY_COLUMNS));
        refreshAndBroadcastServer();
    }

    public WarehouseSortType getSortType() {
        return sortType;
    }

    public boolean isDescending() {
        return descending;
    }

    public int getCurrentStored() {
        return currentStored;
    }

    public int getMaxStorage() {
        return maxStorage;
    }

    public int getScrollOffset() {
        return scrollOffset;
    }

    public int getMatchedItemCount() {
        return matchedItemCount;
    }

    public int getMaxScrollOffset() {
        return Math.max(0, ((matchedItemCount + DISPLAY_COLUMNS - 1) / DISPLAY_COLUMNS - DISPLAY_ROWS) * DISPLAY_COLUMNS);
    }

    @Override
    public void broadcastChanges() {
        if (!level.isClientSide) {
            refreshDisplay();
        }
        super.broadcastChanges();
    }

    private void refreshAndBroadcastServer() {
        if (!level.isClientSide) {
            refreshDisplay();
            broadcastChanges();
        }
    }

    private void refreshDisplay() {
        if (warehouse == null) {
            return;
        }
        matchedItemCount = warehouse.getDisplayItemCount(search);
        scrollOffset = Math.max(0, Math.min(getMaxScrollOffset(), scrollOffset));
        currentStored = warehouse.getCurrentStoredCount();
        maxStorage = warehouse.getMaxStorageCount();
        displayContainer.setItems(warehouse.getDisplayItems(DISPLAY_SLOT_COUNT, search, sortType, descending, scrollOffset));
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
        return stillValid(ContainerLevelAccess.create(player.level(), pos), player, AWCoreRegistryAccess.block(AWCoreIds.WAREHOUSE_CONTROL));
    }

    @Override
    public void clicked(int slotId, int button, ClickType clickType, Player player) {
        if (warehouse != null
                && slotId >= 0
                && slotId < DISPLAY_SLOT_COUNT
                && clickType == ClickType.PICKUP
                && !getCarried().isEmpty()) {
            if (level.isClientSide) {
                return;
            }
            ItemStack carried = getCarried();
            int requested = button == 1 ? 1 : carried.getCount();
            ItemStack toInsert = carried.copyWithCount(requested);
            ItemStack remaining = warehouse.insertIntoStorage(toInsert);
            int inserted = requested - remaining.getCount();
            if (inserted > 0) {
                carried.shrink(inserted);
                setCarried(carried.isEmpty() ? ItemStack.EMPTY : carried);
                refreshDisplay();
                broadcastChanges();
            }
            return;
        }
        super.clicked(slotId, button, clickType, player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (warehouse == null || index < 0 || index >= slots.size()) {
            return ItemStack.EMPTY;
        }
        Slot slot = slots.get(index);
        if (slot == null || !slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index < DISPLAY_SLOT_COUNT) {
            ItemStack extracted = warehouse.extractFromStorage(stack, stack.getMaxStackSize());
            if (extracted.isEmpty()) {
                return ItemStack.EMPTY;
            }
            ItemStack movedStack = extracted.copy();
            boolean moved = moveItemStackTo(extracted, PLAYER_START, slots.size(), true);
            movedStack.setCount(movedStack.getCount() - extracted.getCount());
            if (!extracted.isEmpty()) {
                warehouse.insertIntoStorage(extracted);
            }
            if (!moved || movedStack.isEmpty()) {
                return ItemStack.EMPTY;
            }
            refreshDisplay();
            broadcastChanges();
            return movedStack;
        }
        if (index >= PLAYER_START) {
            ItemStack remaining = warehouse.insertIntoStorage(stack);
            int moved = stack.getCount() - remaining.getCount();
            if (moved <= 0) {
                return ItemStack.EMPTY;
            }
            stack.shrink(moved);
            if (stack.isEmpty()) {
                slot.setByPlayer(ItemStack.EMPTY);
            }
            refreshDisplay();
            return original;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        refreshDisplay();
        return original;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        inputContainer.stopOpen(player);
    }

    private interface SlotFactory {
        Slot create(Container container, int index, int x, int y);
    }

    private class DisplaySlot extends Slot {
        private DisplaySlot(Container container, int index, int x, int y) {
            super(container, index, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }

        @Override
        public boolean mayPickup(Player player) {
            return !getItem().isEmpty();
        }

        @Override
        public int getMaxStackSize() {
            return 64;
        }

        @Override
        public void onTake(Player player, ItemStack stack) {
            super.onTake(player, stack);
            refreshDisplay();
            broadcastChanges();
        }
    }

    private class WarehouseDisplayContainer extends SimpleContainer {
        private WarehouseDisplayContainer() {
            super(DISPLAY_SLOT_COUNT);
        }

        @Override
        public int getMaxStackSize() {
            return Integer.MAX_VALUE;
        }

        private void setItems(net.minecraft.core.NonNullList<ItemStack> items) {
            for (int slot = 0; slot < DISPLAY_SLOT_COUNT; slot++) {
                setItem(slot, slot < items.size() ? items.get(slot) : ItemStack.EMPTY);
            }
        }

        @Override
        public ItemStack removeItem(int slot, int amount) {
            ItemStack filter = getItem(slot);
            if (warehouse == null || filter.isEmpty()) {
                return ItemStack.EMPTY;
            }
            ItemStack extracted = warehouse.extractFromStorage(filter, Math.min(amount, filter.getMaxStackSize()));
            refreshDisplay();
            return extracted;
        }

        @Override
        public ItemStack removeItemNoUpdate(int slot) {
            return removeItem(slot, getItem(slot).getMaxStackSize());
        }
    }
}
