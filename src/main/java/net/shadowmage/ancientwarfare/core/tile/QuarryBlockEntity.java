package net.shadowmage.ancientwarfare.core.tile;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.shadowmage.ancientwarfare.core.block.AutomationWorksiteBlock;
import net.shadowmage.ancientwarfare.core.common.npc.NpcWorkType;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreIds;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreRegistryAccess;
import net.shadowmage.ancientwarfare.core.common.worksite.WorksiteInventoryAccess;
import net.shadowmage.ancientwarfare.core.common.worksite.WorksiteRelativeSide;
import net.shadowmage.ancientwarfare.core.common.worksite.WorksiteInventoryAccess;
import net.shadowmage.ancientwarfare.core.common.worksite.WorksiteRelativeSide;
import net.shadowmage.ancientwarfare.core.common.worksite.BoundedWorkSite;
import net.shadowmage.ancientwarfare.core.common.worksite.WorkerAccess;
import net.shadowmage.ancientwarfare.core.common.worksite.WorksiteUpgradeHelper;
import net.shadowmage.ancientwarfare.core.menu.QuarryBoundsMenu;
import net.shadowmage.ancientwarfare.core.menu.QuarryMenu;
import org.jetbrains.annotations.Nullable;

public class QuarryBlockEntity extends BasicWorksiteBlockEntity implements Container, MenuProvider, BoundedWorkSite {
    public static final int MAIN_SLOT_START = 0;
    public static final int MAIN_SLOT_COUNT = 45;
    public static final int UPGRADE_SLOT_START = 45;
    public static final int UPGRADE_SLOT_COUNT = 5;
    public static final int SLOT_COUNT = MAIN_SLOT_COUNT + UPGRADE_SLOT_COUNT;
    public static final int DEFAULT_SIZE = 5;
    public static final int MAX_BOUNDS_WIDTH = 64;

    private static final String MIN_TAG = "BoundsMin";
    private static final String MAX_TAG = "BoundsMax";
    private static final String CURRENT_TAG = "Current";
    private static final String FINISHED_TAG = "Finished";
    private static final int WORK_COST = 100;
    private static final int WORKER_ENERGY_PER_VISIT = 1600;

    private final NonNullList<ItemStack> items = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
    private BlockPos boundsMin;
    private BlockPos boundsMax;
    private BlockPos current;
    private boolean finished;

    public QuarryBlockEntity(BlockPos pos, BlockState state) {
        super(AWCoreRegistryAccess.blockEntityType(AWCoreIds.QUARRY), pos, state);
        resetDefaultBounds(pos, state);
        resetCurrent();
    }

    @Override
    protected void resetDefaultSideAccess() {
        super.resetDefaultSideAccess();
        // Legacy quarry: the main inventory is exposed on the physical bottom.
        setSideAccess(WorksiteRelativeSide.TOP, WorksiteInventoryAccess.NONE);
        setSideAccess(WorksiteRelativeSide.FRONT, WorksiteInventoryAccess.NONE);
        setSideAccess(WorksiteRelativeSide.BACK, WorksiteInventoryAccess.NONE);
        setSideAccess(WorksiteRelativeSide.LEFT, WorksiteInventoryAccess.NONE);
        setSideAccess(WorksiteRelativeSide.RIGHT, WorksiteInventoryAccess.NONE);
        setSideAccess(WorksiteRelativeSide.BOTTOM, WorksiteInventoryAccess.OUTPUT);
    }

    @Override
    public NpcWorkType getWorkType() {
        return NpcWorkType.MINING;
    }

    @Override
    public String getDescriptionId() {
        return "block.ancientwarfare.quarry";
    }

    @Override
    public boolean hasWork() {
        if (level == null || level.isClientSide) {
            return false;
        }
        // Finished means the current scan reached the end of the bounds. Do
        // not use it as a permanent lock: bounds can be changed and the world
        // can change after the quarry has completed a pass.
        if (finished) {
            resetCurrent();
        }
        return findNextMineTarget().isPresent();
    }

    @Override
    public void addEnergyFromWorker(WorkerAccess worker) {
        if (level == null || level.isClientSide || !worker.canWorkAt(getWorkType()) || !hasWork()) {
            return;
        }
        storedEnergy = Math.min(getMaxEnergy(), storedEnergy + Math.max(1, Math.round(WORKER_ENERGY_PER_VISIT * worker.getWorkEffectiveness(getWorkType()))));
        processStoredEnergy();
        setChanged();
    }

    @Override
    protected void onWorkEnergyAdded() {
        processStoredEnergy();
    }

    @Override
    protected void onStoredEnergyTick() {
        processStoredEnergy();
    }

    private void processStoredEnergy() {
        int processed = 0;
        int workCost = getEffectiveWorkCost();
        while (storedEnergy >= workCost && processed < 8 && processNextAction()) {
            storedEnergy -= workCost;
            processed++;
        }
    }


    private int getEffectiveWorkCost() {
        return WorksiteUpgradeHelper.adjustedWorkCost(WORK_COST, this, UPGRADE_SLOT_START, UPGRADE_SLOT_COUNT);
    }

    private boolean processNextAction() {
        Optional<BlockPos> target = findNextMineTarget();
        if (target.isEmpty() || !(level instanceof ServerLevel serverLevel)) {
            finished = target.isEmpty();
            return false;
        }
        BlockPos pos = target.get();
        BlockState state = level.getBlockState(pos);
        List<ItemStack> drops = new ArrayList<>(Block.getDrops(state, serverLevel, pos, level.getBlockEntity(pos), null, WorksiteUpgradeHelper.fortuneTool(net.minecraft.world.item.Items.DIAMOND_PICKAXE, this, UPGRADE_SLOT_START, UPGRADE_SLOT_COUNT)));
        if (!canInsertAll(drops)) {
            // The quarry is blocked by a full output inventory, not finished.
            // Keep the cursor in place so removing items allows work to resume.
            finished = false;
            return false;
        }
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
        insertOrDrop(pos, drops);
        current = nextPosition(pos);
        setChanged();
        return true;
    }

    private Optional<BlockPos> findNextMineTarget() {
        if (level == null || finished) {
            return Optional.empty();
        }
        BlockPos cursor = normalizeCurrent();
        while (cursor != null) {
            if (isMineable(cursor)) {
                return Optional.of(cursor);
            }
            cursor = nextPosition(cursor);
        }
        return Optional.empty();
    }

    private boolean isMineable(BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return !state.isAir()
                && !state.is(Blocks.BEDROCK)
                && state.getFluidState().isEmpty();
    }

    @Nullable
    private BlockPos nextPosition(BlockPos pos) {
        BlockPos min = getBoundsMin();
        BlockPos max = getBoundsMax();
        if (pos.getX() < max.getX()) {
            return pos.east();
        }
        if (pos.getZ() < max.getZ()) {
            return new BlockPos(min.getX(), pos.getY(), pos.getZ() + 1);
        }
        if (pos.getY() > level.getMinBuildHeight()) {
            return new BlockPos(min.getX(), pos.getY() - 1, min.getZ());
        }
        return null;
    }

    private BlockPos normalizeCurrent() {
        BlockPos min = getBoundsMin();
        BlockPos max = getBoundsMax();
        if (current == null
                || current.getX() < min.getX()
                || current.getX() > max.getX()
                || current.getZ() < min.getZ()
                || current.getZ() > max.getZ()
                || current.getY() > max.getY()
                || current.getY() < level.getMinBuildHeight()) {
            resetCurrent();
        }
        return current;
    }

    private void resetCurrent() {
        BlockPos min = getBoundsMin();
        BlockPos max = getBoundsMax();
        current = new BlockPos(min.getX(), max.getY(), min.getZ());
        finished = false;
    }

    private boolean canInsertAll(List<ItemStack> drops) {
        NonNullList<ItemStack> simulated = NonNullList.withSize(MAIN_SLOT_COUNT, ItemStack.EMPTY);
        for (int slot = 0; slot < MAIN_SLOT_COUNT; slot++) {
            simulated.set(slot, items.get(MAIN_SLOT_START + slot).copy());
        }
        for (ItemStack drop : drops) {
            ItemStack remaining = insertIntoList(drop.copy(), simulated);
            if (!remaining.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    private ItemStack insertIntoList(ItemStack stack, NonNullList<ItemStack> target) {
        for (int slot = 0; slot < target.size() && !stack.isEmpty(); slot++) {
            ItemStack existing = target.get(slot);
            if (existing.isEmpty()) {
                target.set(slot, stack.copy());
                stack.setCount(0);
            } else if (ItemStack.isSameItemSameTags(existing, stack) && existing.getCount() < existing.getMaxStackSize()) {
                int moved = Math.min(stack.getCount(), existing.getMaxStackSize() - existing.getCount());
                existing.grow(moved);
                stack.shrink(moved);
            }
        }
        return stack;
    }

    private void insertOrDrop(BlockPos pos, List<ItemStack> drops) {
        for (ItemStack drop : drops) {
            if (drop.isEmpty()) {
                continue;
            }
            ItemStack remaining = insertStack(drop);
            if (!remaining.isEmpty()) {
                Block.popResource(level, pos, remaining);
            }
        }
    }

    private ItemStack insertStack(ItemStack stack) {
        return insertIntoRange(stack.copy(), MAIN_SLOT_START, MAIN_SLOT_COUNT);
    }

    private ItemStack insertIntoRange(ItemStack stack, int start, int count) {
        for (int slot = start; slot < start + count && !stack.isEmpty(); slot++) {
            ItemStack existing = items.get(slot);
            if (existing.isEmpty()) {
                items.set(slot, stack.copy());
                stack.setCount(0);
            } else if (ItemStack.isSameItemSameTags(existing, stack) && existing.getCount() < existing.getMaxStackSize()) {
                int moved = Math.min(stack.getCount(), existing.getMaxStackSize() - existing.getCount());
                existing.grow(moved);
                stack.shrink(moved);
            }
        }
        setChanged();
        return stack;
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


    public int getMaxBoundsWidth() {
        return WorksiteUpgradeHelper.getQuarryBoundsMaxWidth(this, UPGRADE_SLOT_START, UPGRADE_SLOT_COUNT);
    }
    public void adjustBounds(int minXDelta, int maxXDelta, int minZDelta, int maxZDelta) {
        BlockPos min = getBoundsMin().offset(minXDelta, 0, minZDelta);
        BlockPos max = getBoundsMax().offset(maxXDelta, 0, maxZDelta);
        if (max.getX() < min.getX() || max.getZ() < min.getZ()) {
            return;
        }
        if (max.getX() - min.getX() + 1 > getMaxBoundsWidth() || max.getZ() - min.getZ() + 1 > getMaxBoundsWidth()) {
            return;
        }
        boundsMin = new BlockPos(min.getX(), level == null ? min.getY() : level.getMinBuildHeight(), min.getZ());
        boundsMax = new BlockPos(max.getX(), worldPosition.getY() - 1, max.getZ());
        resetCurrent();
        saveAndSyncWorksiteState();
    }

    @Override
    public boolean containsWorkTarget(BlockPos pos) {
        BlockPos min = getBoundsMin();
        BlockPos max = getBoundsMax();
        return pos.getX() >= min.getX()
                && pos.getX() <= max.getX()
                && pos.getZ() >= min.getZ()
                && pos.getZ() <= max.getZ()
                && pos.getY() >= min.getY()
                && pos.getY() <= max.getY();
    }

    private void resetDefaultBounds(BlockPos pos, BlockState state) {
        Direction facing = state.hasProperty(AutomationWorksiteBlock.FACING) ? state.getValue(AutomationWorksiteBlock.FACING) : Direction.NORTH;
        BlockPos near = pos.relative(facing);
        BlockPos far = pos.relative(facing, DEFAULT_SIZE);
        int minY = level == null ? pos.getY() - 1 : level.getMinBuildHeight();
        int maxY = pos.getY() - 1;
        if (facing.getAxis() == Direction.Axis.Z) {
            boundsMin = new BlockPos(pos.getX() - 2, minY, Math.min(near.getZ(), far.getZ()));
            boundsMax = new BlockPos(pos.getX() + 2, maxY, Math.max(near.getZ(), far.getZ()));
        } else {
            boundsMin = new BlockPos(Math.min(near.getX(), far.getX()), minY, pos.getZ() - 2);
            boundsMax = new BlockPos(Math.max(near.getX(), far.getX()), maxY, pos.getZ() + 2);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, items);
        tag.putLong(MIN_TAG, getBoundsMin().asLong());
        tag.putLong(MAX_TAG, getBoundsMax().asLong());
        tag.putLong(CURRENT_TAG, normalizeCurrent().asLong());
        tag.putBoolean(FINISHED_TAG, finished);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        ContainerHelper.loadAllItems(tag, items);
        if (tag.contains(MIN_TAG)) {
            boundsMin = BlockPos.of(tag.getLong(MIN_TAG));
        }
        if (tag.contains(MAX_TAG)) {
            boundsMax = BlockPos.of(tag.getLong(MAX_TAG));
        }
        if (tag.contains(CURRENT_TAG)) {
            current = BlockPos.of(tag.getLong(CURRENT_TAG));
        }
        finished = tag.getBoolean(FINISHED_TAG);
        normalizeLoadedBounds();
    }

    private void normalizeLoadedBounds() {
        if (level != null && level.isClientSide) {
            return;
        }
        if (boundsMin != null && boundsMax != null
                && (boundsMax.getX() - boundsMin.getX() + 1 > getMaxBoundsWidth() || boundsMax.getZ() - boundsMin.getZ() + 1 > getMaxBoundsWidth())) {
            resetDefaultBounds(worldPosition, getBlockState());
            resetCurrent();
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
        ItemStack removed = isValidSlot(slot) ? ContainerHelper.removeItem(items, slot, amount) : ItemStack.EMPTY;
        if (!removed.isEmpty()) {
            setChanged();
        }
        return removed;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return isValidSlot(slot) ? ContainerHelper.takeItem(items, slot) : ItemStack.EMPTY;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        if (!isValidSlot(slot)) {
            return;
        }
        items.set(slot, stack);
        if (!stack.isEmpty() && stack.getCount() > getMaxStackSize()) {
            stack.setCount(getMaxStackSize());
        }
        setChanged();
        if (slot >= UPGRADE_SLOT_START && slot < UPGRADE_SLOT_START + UPGRADE_SLOT_COUNT) {
            refreshChunkLoading();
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
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable(getDescriptionId());
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new QuarryMenu(containerId, playerInventory, worldPosition);
    }

    public AbstractContainerMenu createBoundsMenu(int containerId, Inventory playerInventory) {
        return new QuarryBoundsMenu(containerId, playerInventory, worldPosition);
    }


    @Override
    protected UpgradeSlots getUpgradeSlots() {
        return new UpgradeSlots(UPGRADE_SLOT_START, UPGRADE_SLOT_COUNT);
    }
    @Override protected boolean isOutputSlot(int slot) { return slot >= MAIN_SLOT_START && slot < MAIN_SLOT_START + MAIN_SLOT_COUNT; }
    @Override protected boolean isInputSlot(int slot) { return false; }
    @Override
    protected boolean isQuarryWorksite() {
        return true;
    }
    private boolean isValidSlot(int slot) {
        return slot >= 0 && slot < SLOT_COUNT;
    }
}






