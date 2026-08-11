package net.shadowmage.ancientwarfare.core.tile;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import net.shadowmage.ancientwarfare.core.block.AutomationWorksiteBlock;
import net.shadowmage.ancientwarfare.core.common.npc.NpcWorkType;
import net.shadowmage.ancientwarfare.core.common.platform.AWCorePlatform;
import net.shadowmage.ancientwarfare.core.common.torque.TorqueAccess;
import net.shadowmage.ancientwarfare.core.common.worksite.SideConfigurableWorksite;
import net.shadowmage.ancientwarfare.core.common.worksite.WorkSite;
import net.shadowmage.ancientwarfare.core.common.worksite.WorksiteInventoryAccess;
import net.shadowmage.ancientwarfare.core.common.worksite.WorksiteRelativeSide;
import net.shadowmage.ancientwarfare.core.common.worksite.WorkerAccess;
import net.shadowmage.ancientwarfare.core.common.worksite.BoundedArea;
import net.shadowmage.ancientwarfare.core.common.worksite.WorksiteUpgradeHelper;

import javax.annotation.Nullable;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public abstract class BasicWorksiteBlockEntity extends BlockEntity implements WorkSite, SideConfigurableWorksite, TorqueAccess {
    private static final String ENERGY_TAG = "StoredEnergy";
    private static final String FRACTIONAL_ENERGY_TAG = "FractionalStoredEnergy";
    private static final String SIDE_ACCESS_TAG = "SideAccess";
    private static final int DEFAULT_MAX_ENERGY = 1600;
    private static final int BASE_WORKER_ENERGY = 1600;
    // Worksites accept the full light-tier transfer rate. This matches the
    // Stirling generator output and avoids the legacy 32/tick bottleneck.
    private static final double MAX_TORQUE_INPUT_PER_TICK = 1_000.0D;
    private static final double TORQUE_TO_WORK_ENERGY = 1.0D;
    private static final int STORED_ENERGY_WORK_INTERVAL = 10;
    private static final int CHUNK_LOAD_REFRESH_INTERVAL = 40;

    protected int storedEnergy;
    private double fractionalStoredEnergy;
    private int storedEnergyWorkCooldown;
    private int chunkLoadRefreshCooldown;
    private boolean chunkLoadingActive;
    private final Set<Long> forcedChunks = new HashSet<>();
    private final EnumMap<WorksiteRelativeSide, WorksiteInventoryAccess> sideAccess = new EnumMap<>(WorksiteRelativeSide.class);
    private final EnumMap<net.minecraft.core.Direction, LazyOptional<IItemHandler>> sidedItemHandlers = new EnumMap<>(net.minecraft.core.Direction.class);

    protected BasicWorksiteBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        resetDefaultSideAccess();
        createSidedItemHandlers();
    }

    public static void tickStoredEnergy(Level level, BlockPos pos, BlockState state, BasicWorksiteBlockEntity worksite) {
        if (level.isClientSide || worksite.storedEnergy <= 0) {
            return;
        }
        if (worksite.storedEnergyWorkCooldown > 0) {
            worksite.storedEnergyWorkCooldown--;
            return;
        }
        worksite.storedEnergyWorkCooldown = STORED_ENERGY_WORK_INTERVAL;
        worksite.onStoredEnergyTick();
    }

    @Override
    public boolean hasWork() {
        return storedEnergy < getMaxEnergy();
    }

    @Override
    public void addEnergyFromWorker(WorkerAccess worker) {
        if (level == null || level.isClientSide || !worker.canWorkAt(getWorkType()) || !hasWork()) {
            return;
        }
        int amount = Math.max(1, Math.round(BASE_WORKER_ENERGY * worker.getWorkEffectiveness(getWorkType())));
        storedEnergy = Math.min(getMaxEnergy(), storedEnergy + amount);
        setChanged();
    }

    @Override
    public abstract NpcWorkType getWorkType();

    public int getStoredEnergy() {
        return storedEnergy;
    }

    public int getMaxEnergy() {
        return DEFAULT_MAX_ENERGY;
    }

    @Override
    public double getMaxTorque(@Nullable net.minecraft.core.Direction side) {
        return getMaxEnergy();
    }

    @Override
    public double getTorqueStored(@Nullable net.minecraft.core.Direction side) {
        return storedEnergy + fractionalStoredEnergy;
    }

    @Override
    public double addTorque(@Nullable net.minecraft.core.Direction side, double amount) {
        if (level == null || level.isClientSide || !canInputTorque(side)) {
            return 0.0D;
        }
        double accepted = Math.min(amount, getMaxTorqueInput(side));
        if (accepted <= 0.0D) {
            return 0.0D;
        }
        addStoredEnergy(accepted * TORQUE_TO_WORK_ENERGY);
        onWorkEnergyAdded();
        setChanged();
        return accepted;
    }

    @Override
    public double drainTorque(@Nullable net.minecraft.core.Direction side, double amount) {
        return 0.0D;
    }

    @Override
    public double getMaxTorqueOutput(net.minecraft.core.Direction side) {
        return 0.0D;
    }

    @Override
    public double getMaxTorqueInput(@Nullable net.minecraft.core.Direction side) {
        if (!canInputTorque(side)) {
            return 0.0D;
        }
        return Math.min(MAX_TORQUE_INPUT_PER_TICK, Math.max(0.0D, getMaxEnergy() - getTorqueStored(side)));
    }

    @Override
    public boolean canOutputTorque(net.minecraft.core.Direction side) {
        return false;
    }

    @Override
    public boolean canInputTorque(@Nullable net.minecraft.core.Direction side) {
        return side != null && getTorqueStored(side) < getMaxEnergy();
    }

    protected void onWorkEnergyAdded() {
    }

    protected void onStoredEnergyTick() {
    }

    private void addStoredEnergy(double amount) {
        double total = Math.min(getMaxEnergy(), storedEnergy + fractionalStoredEnergy + amount);
        storedEnergy = (int) Math.floor(total);
        fractionalStoredEnergy = total - storedEnergy;
    }


    private void tickChunkLoading() {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        if (chunkLoadRefreshCooldown > 0) {
            chunkLoadRefreshCooldown--;
            return;
        }
        chunkLoadRefreshCooldown = CHUNK_LOAD_REFRESH_INTERVAL;
        refreshChunkLoading(serverLevel);
    }

    protected void refreshChunkLoading() {
        if (level instanceof ServerLevel serverLevel) {
            refreshChunkLoading(serverLevel);
        }
    }

    public void releaseChunkLoading() {
        if (level instanceof ServerLevel serverLevel) {
            setForcedChunks(serverLevel, Set.of(), false);
        }
    }

    private void refreshChunkLoading(ServerLevel serverLevel) {
        boolean shouldLoad = hasChunkLoaderUpgrade();
        Set<Long> desired = shouldLoad ? desiredForcedChunks() : Set.of();
        setForcedChunks(serverLevel, desired, shouldLoad);
    }

    private void setForcedChunks(ServerLevel serverLevel, Set<Long> desired, boolean ticking) {
        for (long chunk : Set.copyOf(forcedChunks)) {
            if (!desired.contains(chunk) || chunkLoadingActive != ticking) {
                ChunkPos chunkPos = new ChunkPos(chunk);
                AWCorePlatform.setChunkForced(serverLevel, worldPosition, chunkPos, false, chunkLoadingActive);
                forcedChunks.remove(chunk);
            }
        }
        for (long chunk : desired) {
            if (!forcedChunks.contains(chunk) || !chunkLoadingActive) {
                ChunkPos chunkPos = new ChunkPos(chunk);
                if (AWCorePlatform.setChunkForced(serverLevel, worldPosition, chunkPos, true, ticking)) {
                    forcedChunks.add(chunk);
                }
            }
        }
        chunkLoadingActive = ticking && !forcedChunks.isEmpty();
    }

    private Set<Long> desiredForcedChunks() {
        Set<Long> chunks = new HashSet<>();
        chunks.add(new ChunkPos(worldPosition).toLong());
        if (this instanceof BoundedArea boundedArea) {
            BlockPos min = boundedArea.getBoundsMin();
            BlockPos max = boundedArea.getBoundsMax();
            int minChunkX = Math.floorDiv(min.getX(), 16);
            int maxChunkX = Math.floorDiv(max.getX(), 16);
            int minChunkZ = Math.floorDiv(min.getZ(), 16);
            int maxChunkZ = Math.floorDiv(max.getZ(), 16);
            for (int chunkX = minChunkX; chunkX <= maxChunkX; chunkX++) {
                for (int chunkZ = minChunkZ; chunkZ <= maxChunkZ; chunkZ++) {
                    chunks.add(ChunkPos.asLong(chunkX, chunkZ));
                }
            }
        }
        return chunks;
    }

    private boolean hasChunkLoaderUpgrade() {
        if (!(this instanceof Container container)) {
            return false;
        }
        UpgradeSlots slots = getUpgradeSlots();
        if (slots == null) {
            return false;
        }
        return WorksiteUpgradeHelper.hasChunkLoader(container, slots.start(), slots.count(), isQuarryWorksite());
    }

    protected boolean isQuarryWorksite() {
        return false;
    }

    @Nullable
    protected UpgradeSlots getUpgradeSlots() {
        return null;
    }

    protected record UpgradeSlots(int start, int count) {}

    protected boolean isOutputSlot(int slot) {
        UpgradeSlots upgrades = getUpgradeSlots();
        return upgrades == null || slot < upgrades.start() || slot >= upgrades.start() + upgrades.count();
    }

    protected boolean isInputSlot(int slot) {
        return isOutputSlot(slot);
    }

    protected boolean isSpecialSlot(int slot) {
        return false;
    }

    protected boolean isUpgradeSlot(int slot) {
        UpgradeSlots upgrades = getUpgradeSlots();
        return upgrades != null && slot >= upgrades.start() && slot < upgrades.start() + upgrades.count();
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable net.minecraft.core.Direction side) {
        if (capability == ForgeCapabilities.ITEM_HANDLER && side != null && this instanceof Container) {
            return sidedItemHandlers.get(side).cast();
        }
        return super.getCapability(capability, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        sidedItemHandlers.values().forEach(LazyOptional::invalidate);
        sidedItemHandlers.clear();
    }

    @Override
    public void reviveCaps() {
        super.reviveCaps();
        createSidedItemHandlers();
    }

    public IItemHandler getItemHandler(net.minecraft.core.Direction side) {
        return new WorksiteItemHandler(side);
    }

    private void createSidedItemHandlers() {
        if (!sidedItemHandlers.isEmpty()) return;
        for (net.minecraft.core.Direction direction : net.minecraft.core.Direction.values()) {
            sidedItemHandlers.put(direction, LazyOptional.of(() -> new WorksiteItemHandler(direction)));
        }
    }

    public WorksiteRelativeSide getRelativeSide(net.minecraft.core.Direction side) {
        if (side == net.minecraft.core.Direction.UP) return WorksiteRelativeSide.TOP;
        if (side == net.minecraft.core.Direction.DOWN) return WorksiteRelativeSide.BOTTOM;
        net.minecraft.core.Direction front = getBlockState().hasProperty(AutomationWorksiteBlock.FACING)
                ? getBlockState().getValue(AutomationWorksiteBlock.FACING)
                : net.minecraft.core.Direction.NORTH;
        if (side == front) return WorksiteRelativeSide.FRONT;
        if (side == front.getOpposite()) return WorksiteRelativeSide.BACK;
        // Match the legacy four-way map: viewed from the machine front,
        // counter-clockwise is right and clockwise is left.
        if (side == front.getCounterClockWise()) return WorksiteRelativeSide.RIGHT;
        return WorksiteRelativeSide.LEFT;
    }

    private boolean slotMatchesAccess(int slot, WorksiteInventoryAccess access) {
        return switch (access) {
            case OUTPUT -> isOutputSlot(slot);
            case INPUT -> isInputSlot(slot);
            case SPECIAL -> isSpecialSlot(slot);
            case UPGRADE -> isUpgradeSlot(slot);
            case NONE -> false;
        };
    }

    private final class WorksiteItemHandler implements IItemHandler {
        private final net.minecraft.core.Direction side;

        private WorksiteItemHandler(net.minecraft.core.Direction side) {
            this.side = side;
        }

        private Container container() {
            return (Container) BasicWorksiteBlockEntity.this;
        }

        private WorksiteInventoryAccess access() {
            return getSideAccess(getRelativeSide(side));
        }

        @Override public int getSlots() { return container().getContainerSize(); }
        @Override public ItemStack getStackInSlot(int slot) {
            return valid(slot) && slotMatchesAccess(slot, access()) ? container().getItem(slot) : ItemStack.EMPTY;
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            WorksiteInventoryAccess access = access();
            if (!valid(slot) || stack.isEmpty() || access == WorksiteInventoryAccess.OUTPUT
                    || !slotMatchesAccess(slot, access) || !container().canPlaceItem(slot, stack)) return stack;
            ItemStack existing = container().getItem(slot);
            if (!existing.isEmpty() && !ItemStack.isSameItemSameTags(existing, stack)) return stack;
            int limit = Math.min(container().getMaxStackSize(), stack.getMaxStackSize());
            int moved = Math.min(existing.isEmpty() ? limit : limit - existing.getCount(), stack.getCount());
            if (moved <= 0) return stack;
            if (!simulate) {
                if (existing.isEmpty()) container().setItem(slot, stack.copyWithCount(moved));
                else { existing.grow(moved); container().setItem(slot, existing); }
                container().setChanged();
            }
            ItemStack remaining = stack.copy();
            remaining.shrink(moved);
            return remaining;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            WorksiteInventoryAccess access = access();
            if (!valid(slot) || amount <= 0 || access == WorksiteInventoryAccess.INPUT
                    || !slotMatchesAccess(slot, access)) return ItemStack.EMPTY;
            ItemStack existing = container().getItem(slot);
            if (existing.isEmpty()) return ItemStack.EMPTY;
            int moved = Math.min(amount, existing.getCount());
            ItemStack result = existing.copyWithCount(moved);
            if (!simulate) { container().removeItem(slot, moved); container().setChanged(); }
            return result;
        }

        @Override public int getSlotLimit(int slot) { return valid(slot) ? container().getMaxStackSize() : 0; }
        @Override public boolean isItemValid(int slot, ItemStack stack) {
            WorksiteInventoryAccess access = access();
            return valid(slot) && access != WorksiteInventoryAccess.OUTPUT
                    && slotMatchesAccess(slot, access) && container().canPlaceItem(slot, stack);
        }
        private boolean valid(int slot) { return slot >= 0 && slot < container().getContainerSize(); }
    }
    public abstract String getDescriptionId();

    @Override
    public WorksiteInventoryAccess getSideAccess(WorksiteRelativeSide side) {
        return sideAccess.getOrDefault(side, WorksiteInventoryAccess.NONE);
    }

    @Override
    public void setSideAccess(WorksiteRelativeSide side, WorksiteInventoryAccess access) {
        sideAccess.put(side, access == null ? WorksiteInventoryAccess.NONE : access);
        setChanged();
    }

    @Override
    public Map<WorksiteRelativeSide, WorksiteInventoryAccess> getSideAccessMap() {
        return Map.copyOf(sideAccess);
    }

    protected void resetDefaultSideAccess() {
        for (WorksiteRelativeSide side : WorksiteRelativeSide.values()) {
            sideAccess.put(side, WorksiteInventoryAccess.NONE);
        }
        sideAccess.put(WorksiteRelativeSide.TOP, WorksiteInventoryAccess.OUTPUT);
        sideAccess.put(WorksiteRelativeSide.FRONT, WorksiteInventoryAccess.INPUT);
        sideAccess.put(WorksiteRelativeSide.BOTTOM, WorksiteInventoryAccess.SPECIAL);
    }

    /** Persists work-area changes and immediately refreshes the client-side bounds renderer. */
    protected final void saveAndSyncWorksiteState() {
        setChanged();
        if (level == null) {
            return;
        }
        if (level instanceof ServerLevel serverLevel) {
            serverLevel.getChunkAt(worldPosition).setUnsaved(true);
        }
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt(ENERGY_TAG, storedEnergy);
        tag.putDouble(FRACTIONAL_ENERGY_TAG, fractionalStoredEnergy);
        CompoundTag sideTag = new CompoundTag();
        for (Map.Entry<WorksiteRelativeSide, WorksiteInventoryAccess> entry : sideAccess.entrySet()) {
            sideTag.putString(entry.getKey().name(), entry.getValue().name());
        }
        tag.put(SIDE_ACCESS_TAG, sideTag);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        storedEnergy = Math.max(0, Math.min(getMaxEnergy(), tag.getInt(ENERGY_TAG)));
        fractionalStoredEnergy = Math.max(0.0D, Math.min(1.0D, tag.getDouble(FRACTIONAL_ENERGY_TAG)));
        if (storedEnergy >= getMaxEnergy()) {
            fractionalStoredEnergy = 0.0D;
        }
        resetDefaultSideAccess();
        if (tag.contains(SIDE_ACCESS_TAG)) {
            CompoundTag sideTag = tag.getCompound(SIDE_ACCESS_TAG);
            for (WorksiteRelativeSide side : WorksiteRelativeSide.values()) {
                if (sideTag.contains(side.name())) {
                    try {
                        sideAccess.put(side, WorksiteInventoryAccess.valueOf(sideTag.getString(side.name())));
                    } catch (IllegalArgumentException ignored) {
                        sideAccess.put(side, WorksiteInventoryAccess.NONE);
                    }
                }
            }
        }
    }

    @Override
    public void handleUpdateTag(CompoundTag tag) {
        // Chunk/block-entity update tags are the source used by the client-side
        // work-area renderer after reconnecting or loading a chunk.
        load(tag);
    }
}



