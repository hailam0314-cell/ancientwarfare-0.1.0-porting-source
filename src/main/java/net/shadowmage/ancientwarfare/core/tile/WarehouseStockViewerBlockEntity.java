package net.shadowmage.ancientwarfare.core.tile;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreIds;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreRegistryAccess;
import net.shadowmage.ancientwarfare.core.common.warehouse.WarehouseStockFilter;
import net.shadowmage.ancientwarfare.core.menu.WarehouseStockViewerMenu;
import org.jetbrains.annotations.Nullable;

public class WarehouseStockViewerBlockEntity extends net.minecraft.world.level.block.entity.BlockEntity implements MenuProvider {
    public static final int FILTER_COUNT = 4;
    private static final int CONTROLLER_SEARCH_RADIUS = 16;
    private static final String FILTERS_TAG = "Filters";

    protected final WarehouseStockFilter[] filters = new WarehouseStockFilter[FILTER_COUNT];
    private int tickCounter;

    public WarehouseStockViewerBlockEntity(BlockPos pos, BlockState state) {
        this(AWCoreRegistryAccess.blockEntityType(AWCoreIds.WAREHOUSE_STOCK_VIEWER), pos, state);
    }

    protected WarehouseStockViewerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        for (int i = 0; i < filters.length; i++) {
            filters[i] = new WarehouseStockFilter();
        }
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, WarehouseStockViewerBlockEntity viewer) {
        if (++viewer.tickCounter >= 20) {
            viewer.tickCounter = 0;
            viewer.recount();
        }
    }

    public WarehouseStockFilter getFilter(int index) {
        return index >= 0 && index < filters.length ? filters[index] : new WarehouseStockFilter();
    }

    public void setFilterItem(int index, ItemStack stack) {
        if (index < 0 || index >= filters.length) {
            return;
        }
        filters[index].setItem(stack);
        recount();
        syncChanged();
    }

    public void adjustTarget(int index, int delta) {
        if (index < 0 || index >= filters.length) {
            return;
        }
        filters[index].adjustTarget(delta);
        recount();
        syncChanged();
    }

    public void cycleEquality(int index) {
        if (index < 0 || index >= filters.length) {
            return;
        }
        filters[index].cycleEquality();
        recount();
        syncChanged();
    }

    protected void recount() {
        WarehouseControlBlockEntity control = findController();
        for (WarehouseStockFilter filter : filters) {
            filter.setQuantity(control == null || filter.item().isEmpty() ? 0 : control.getCountOf(filter.item()));
        }
        syncChanged();
    }

    protected WarehouseControlBlockEntity findController() {
        if (level == null) {
            return null;
        }
        BlockPos min = worldPosition.offset(-CONTROLLER_SEARCH_RADIUS, -4, -CONTROLLER_SEARCH_RADIUS);
        BlockPos max = worldPosition.offset(CONTROLLER_SEARCH_RADIUS, 4, CONTROLLER_SEARCH_RADIUS);
        for (BlockPos pos : BlockPos.betweenClosed(min, max)) {
            if (level.getBlockEntity(pos) instanceof WarehouseControlBlockEntity control && control.containsWorkTarget(worldPosition)) {
                return control;
            }
        }
        return null;
    }

    protected void syncChanged() {
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        saveFilters(tag);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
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

    protected void saveFilters(CompoundTag tag) {
        ListTag list = new ListTag();
        for (WarehouseStockFilter filter : filters) {
            list.add(filter.save());
        }
        tag.put(FILTERS_TAG, list);
    }

    protected void loadFilters(CompoundTag tag) {
        if (!tag.contains(FILTERS_TAG)) {
            return;
        }
        ListTag list = tag.getList(FILTERS_TAG, CompoundTag.TAG_COMPOUND);
        for (int i = 0; i < filters.length && i < list.size(); i++) {
            filters[i].load(list.getCompound(i));
        }
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.ancientwarfare.warehouse_stock_viewer");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new WarehouseStockViewerMenu(containerId, playerInventory, worldPosition, false);
    }
}
