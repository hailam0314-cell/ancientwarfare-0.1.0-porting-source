package net.shadowmage.ancientwarfare.core.tile;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Queue;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.shadowmage.ancientwarfare.core.block.AutomationWorksiteBlock;
import net.shadowmage.ancientwarfare.core.common.npc.NpcWorkType;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreIds;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreRegistryAccess;
import net.shadowmage.ancientwarfare.core.common.worksite.BoundedWorkSite;
import net.shadowmage.ancientwarfare.core.common.worksite.WorkerAccess;
import net.shadowmage.ancientwarfare.core.common.worksite.WorksiteUpgradeHelper;
import net.shadowmage.ancientwarfare.core.menu.TreeFarmBoundsMenu;
import net.shadowmage.ancientwarfare.core.menu.TreeFarmMenu;
import org.jetbrains.annotations.Nullable;

public class TreeFarmBlockEntity extends BasicWorksiteBlockEntity implements Container, MenuProvider, BoundedWorkSite {
    public static final int MAIN_SLOT_START = 0;
    public static final int MAIN_SLOT_COUNT = 27;
    public static final int PLANTABLE_SLOT_START = 27;
    public static final int PLANTABLE_SLOT_COUNT = 3;
    public static final int MISC_SLOT_START = 30;
    public static final int MISC_SLOT_COUNT = 3;
    public static final int UPGRADE_SLOT_START = 33;
    public static final int UPGRADE_SLOT_COUNT = 5;
    public static final int SLOT_COUNT = MAIN_SLOT_COUNT + PLANTABLE_SLOT_COUNT + MISC_SLOT_COUNT + UPGRADE_SLOT_COUNT;
    public static final int DEFAULT_RADIUS = 2;
    public static final int DEFAULT_DEPTH = 5;
    public static final int MAX_BOUNDS_WIDTH = 16;

    private static final String MIN_TAG = "BoundsMin";
    private static final String MAX_TAG = "BoundsMax";
    private static final String TARGETS_TAG = "TargetMap";
    private static final int WORK_COST = 100;
    private static final int WORKER_ENERGY_PER_VISIT = 1600;
    private static final int TREE_SCAN_HEIGHT = 16;
    private static final int MAX_TREE_BLOCKS = 384;
    private static final int LEAF_SCAN_RADIUS = 5;

    private final NonNullList<ItemStack> items = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
    private BlockPos boundsMin;
    private BlockPos boundsMax;
    private byte[] targetMap = createFilledTargetMap();
    private int targetScanCursor;

    public TreeFarmBlockEntity(BlockPos pos, BlockState state) {
        super(AWCoreRegistryAccess.blockEntityType(AWCoreIds.TREE_FARM), pos, state);
        resetDefaultBounds(pos, state);
    }

    @Override
    public NpcWorkType getWorkType() {
        return NpcWorkType.FORESTRY;
    }

    @Override
    public String getDescriptionId() {
        return "block.ancientwarfare.tree_farm";
    }

    @Override
    public boolean hasWork() {
        if (level == null || level.isClientSide) {
            return false;
        }
        return findPickup().isPresent()
                || findShearTarget().isPresent()
                || findLeafTarget().isPresent()
                || findLogTarget().isPresent()
                || findPlantTarget().isPresent()
                || findFertilizeTarget().isPresent();
    }

    @Override
    public void addEnergyFromWorker(WorkerAccess worker) {
        if (level == null || level.isClientSide || !worker.canWorkAt(getWorkType())) {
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
        setChanged();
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
        return tryPickup() || tryShearLeaf() || tryBreakLeaf() || tryBreakLog() || tryPlant() || tryFertilize();
    }

    private boolean tryPickup() {
        Optional<ItemEntity> target = findPickup();
        if (target.isEmpty()) {
            return false;
        }
        ItemEntity item = target.get();
        ItemStack remaining = insertStack(item.getItem());
        if (remaining.isEmpty()) {
            item.discard();
        } else {
            item.setItem(remaining);
        }
        return true;
    }

    private boolean tryShearLeaf() {
        Optional<BlockPos> target = findShearTarget();
        Optional<Integer> shearsSlot = findShearsSlot();
        if (target.isEmpty() || shearsSlot.isEmpty() || !(level instanceof ServerLevel serverLevel)) {
            return false;
        }
        BlockPos pos = target.get();
        BlockState state = level.getBlockState(pos);
        ItemStack shears = items.get(shearsSlot.get());
        insertOrDrop(pos, new ItemStack(state.getBlock().asItem()));
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
        if (shears.hurt(1, serverLevel.random, null)) {
            shears.shrink(1);
        }
        setChanged();
        return true;
    }

    private boolean tryBreakLeaf() {
        Optional<BlockPos> target = findLeafTarget();
        if (target.isEmpty()) {
            return false;
        }
        return harvestBlock(target.get());
    }

    private boolean tryBreakLog() {
        Optional<BlockPos> target = findLogTarget();
        if (target.isEmpty()) {
            return false;
        }
        return harvestBlock(target.get());
    }

    private boolean harvestBlock(BlockPos pos) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return false;
        }
        BlockState state = level.getBlockState(pos);
        List<ItemStack> drops = new ArrayList<>(Block.getDrops(state, serverLevel, pos, level.getBlockEntity(pos), null, WorksiteUpgradeHelper.fortuneTool(Items.DIAMOND_AXE, this, UPGRADE_SLOT_START, UPGRADE_SLOT_COUNT)));
        level.destroyBlock(pos, false);
        insertOrDrop(pos, drops);
        return true;
    }

    private boolean tryPlant() {
        Optional<PlantingTarget> target = findPlantingTarget();
        if (target.isEmpty()) {
            return false;
        }
        PlantingTarget plantingTarget = target.get();
        level.setBlock(plantingTarget.pos(), plantingTarget.state(), 3);
        items.get(plantingTarget.slot()).shrink(1);
        setChanged();
        return true;
    }

    private boolean tryFertilize() {
        Optional<BlockPos> target = findFertilizeTarget();
        Optional<Integer> boneMealSlot = findBoneMealSlot();
        if (target.isEmpty() || boneMealSlot.isEmpty() || !(level instanceof ServerLevel serverLevel)) {
            return false;
        }
        BlockPos pos = target.get();
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof BonemealableBlock bonemealable
                && bonemealable.isValidBonemealTarget(level, pos, state, false)
                && bonemealable.isBonemealSuccess(level, level.random, pos, state)) {
            bonemealable.performBonemeal(serverLevel, level.random, pos, state);
            items.get(boneMealSlot.get()).shrink(1);
            level.levelEvent(2005, pos, 0);
            setChanged();
            return true;
        }
        return false;
    }

    private Optional<ItemEntity> findPickup() {
        return level.getEntitiesOfClass(ItemEntity.class, workAabb(), item -> item.isAlive() && isTreeDrop(item.getItem())).stream().findFirst();
    }

    private Optional<BlockPos> findShearTarget() {
        if (findShearsSlot().isEmpty()) {
            return Optional.empty();
        }
        return findTreeTargets().leaves.stream().findFirst();
    }

    private Optional<BlockPos> findLeafTarget() {
        return findTreeTargets().leaves.stream().findFirst();
    }

    private Optional<BlockPos> findLogTarget() {
        return findTreeTargets().logs.stream().findFirst();
    }

    private Optional<BlockPos> findPlantTarget() {
        if (!hasPlantable()) {
            return Optional.empty();
        }
        return scanGroundTargetsFromCursor().stream().map(this::plantPos).filter(Optional::isPresent).map(Optional::get).findFirst();
    }

    private Optional<PlantingTarget> findPlantingTarget() {
        if (!hasPlantable()) {
            return Optional.empty();
        }
        for (BlockPos workPos : scanGroundTargetsFromCursor()) {
            Optional<BlockPos> target = plantPos(workPos);
            if (target.isEmpty()) {
                continue;
            }
            for (int slot = PLANTABLE_SLOT_START; slot < PLANTABLE_SLOT_START + PLANTABLE_SLOT_COUNT; slot++) {
                ItemStack stack = items.get(slot);
                BlockState sapling = blockStateForPlantable(stack);
                if (!stack.isEmpty() && sapling != null && canPlant(target.get(), sapling)) {
                    return Optional.of(new PlantingTarget(target.get(), slot, sapling));
                }
            }
        }
        return Optional.empty();
    }

    private Optional<BlockPos> findFertilizeTarget() {
        if (findBoneMealSlot().isEmpty()) {
            return Optional.empty();
        }
        return scanGroundTargetsFromCursor().stream().flatMap(pos -> List.of(pos, pos.above()).stream())
                .filter(this::canFertilize)
                .findFirst();
    }

    private boolean canFertilize(BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.getBlock() instanceof BonemealableBlock bonemealable && bonemealable.isValidBonemealTarget(level, pos, state, false);
    }

    private TreeTargets findTreeTargets() {
        List<BlockPos> logs = new ArrayList<>();
        List<BlockPos> leaves = new ArrayList<>();
        for (BlockPos pos : scanTreeArea()) {
            BlockState state = level.getBlockState(pos);
            if (isLogLike(state)) {
                logs.add(pos);
            } else if (isLeafLike(state)) {
                leaves.add(pos);
            } else if (isChorusLike(state)) {
                logs.add(pos);
            }
        }
        return logs.isEmpty() && leaves.isEmpty() ? TreeTargets.EMPTY : new TreeTargets(logs, leaves);
    }

    private List<BlockPos> scanGroundTargets() {
        List<BlockPos> targets = new ArrayList<>();
        BlockPos min = getBoundsMin();
        BlockPos max = getBoundsMax();
        for (int x = min.getX(); x <= max.getX(); x++) {
            for (int z = min.getZ(); z <= max.getZ(); z++) {
                BlockPos pos = new BlockPos(x, min.getY(), z);
                if (isTarget(pos)) {
                    targets.add(pos);
                }
            }
        }
        return targets;
    }

    private List<BlockPos> scanGroundTargetsFromCursor() {
        List<BlockPos> targets = scanGroundTargets();
        if (targets.size() <= 1) {
            return targets;
        }
        int start = Math.floorMod(targetScanCursor, targets.size());
        List<BlockPos> rotated = new ArrayList<>(targets.size());
        rotated.addAll(targets.subList(start, targets.size()));
        rotated.addAll(targets.subList(0, start));
        targetScanCursor = (start + 1) % targets.size();
        return rotated;
    }

    private List<BlockPos> scanTreeArea() {
        List<BlockPos> targets = new ArrayList<>();
        for (BlockPos ground : scanGroundTargetsFromCursor()) {
            for (int y = 0; y <= TREE_SCAN_HEIGHT; y++) {
                targets.add(ground.above(y));
            }
        }
        return targets;
    }

    private Optional<BlockPos> plantPos(BlockPos workPos) {
        if (level.getBlockState(workPos).canBeReplaced()) {
            return Optional.of(workPos);
        }
        if (level.getBlockState(workPos.above()).canBeReplaced()) {
            return Optional.of(workPos.above());
        }
        return Optional.empty();
    }

    private boolean canPlant(BlockPos pos, BlockState sapling) {
        return level.getBlockState(pos).canBeReplaced() && sapling.canSurvive(level, pos);
    }

    @Nullable
    private BlockState blockStateForPlantable(ItemStack stack) {
        if (!(stack.getItem() instanceof BlockItem blockItem)) {
            return null;
        }
        BlockState state = blockItem.getBlock().defaultBlockState();
        return isPlantableBlock(state) ? state : null;
    }

    public boolean isPlantable(ItemStack stack) {
        return blockStateForPlantable(stack) != null;
    }

    public boolean isMiscItem(ItemStack stack) {
        return stack.is(Items.BONE_MEAL) || stack.is(Items.SHEARS);
    }

    private boolean hasPlantable() {
        for (int slot = PLANTABLE_SLOT_START; slot < PLANTABLE_SLOT_START + PLANTABLE_SLOT_COUNT; slot++) {
            if (isPlantable(items.get(slot))) {
                return true;
            }
        }
        return false;
    }

    private Optional<Integer> findBoneMealSlot() {
        for (int slot = MISC_SLOT_START; slot < MISC_SLOT_START + MISC_SLOT_COUNT; slot++) {
            if (items.get(slot).is(Items.BONE_MEAL)) {
                return Optional.of(slot);
            }
        }
        return Optional.empty();
    }

    private Optional<Integer> findShearsSlot() {
        for (int slot = MISC_SLOT_START; slot < MISC_SLOT_START + MISC_SLOT_COUNT; slot++) {
            if (items.get(slot).is(Items.SHEARS)) {
                return Optional.of(slot);
            }
        }
        return Optional.empty();
    }

    private boolean isTreeDrop(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        BlockState state = blockStateForItem(stack);
        return state != null && (isPlantableBlock(state) || isLogLike(state) || isLeafLike(state) || isChorusLike(state));
    }

    @Nullable
    private BlockState blockStateForItem(ItemStack stack) {
        return stack.getItem() instanceof BlockItem blockItem ? blockItem.getBlock().defaultBlockState() : null;
    }

    private boolean isPlantableBlock(BlockState state) {
        return state.is(BlockTags.SAPLINGS)
                || state.is(Blocks.MANGROVE_PROPAGULE)
                || state.is(Blocks.BROWN_MUSHROOM)
                || state.is(Blocks.RED_MUSHROOM)
                || state.is(Blocks.CRIMSON_FUNGUS)
                || state.is(Blocks.WARPED_FUNGUS)
                || state.is(Blocks.AZALEA)
                || state.is(Blocks.FLOWERING_AZALEA)
                || state.is(Blocks.CHORUS_FLOWER);
    }

    private boolean isLogLike(BlockState state) {
        return state.is(BlockTags.LOGS)
                || state.is(Blocks.MUSHROOM_STEM);
    }

    private boolean isLeafLike(BlockState state) {
        return state.is(BlockTags.LEAVES)
                || state.is(Blocks.NETHER_WART_BLOCK)
                || state.is(Blocks.WARPED_WART_BLOCK)
                || state.is(Blocks.SHROOMLIGHT)
                || state.is(Blocks.BROWN_MUSHROOM_BLOCK)
                || state.is(Blocks.RED_MUSHROOM_BLOCK);
    }

    private boolean isChorusLike(BlockState state) {
        return state.is(Blocks.CHORUS_PLANT) || state.is(Blocks.CHORUS_FLOWER);
    }

    private boolean withinTreeScan(BlockPos pos) {
        BlockPos min = getBoundsMin();
        BlockPos max = getBoundsMax();
        return pos.getX() >= min.getX() - 2
                && pos.getX() <= max.getX() + 2
                && pos.getZ() >= min.getZ() - 2
                && pos.getZ() <= max.getZ() + 2
                && pos.getY() >= min.getY()
                && pos.getY() <= min.getY() + TREE_SCAN_HEIGHT;
    }

    private AABB workAabb() {
        BlockPos min = getBoundsMin();
        BlockPos max = getBoundsMax();
        return new AABB(min.getX(), min.getY(), min.getZ(), max.getX() + 1.0D, max.getY() + TREE_SCAN_HEIGHT + 1.0D, max.getZ() + 1.0D);
    }

    private void insertOrDrop(BlockPos pos, ItemStack stack) {
        if (stack.isEmpty()) {
            return;
        }
        ItemStack remaining = insertStack(stack);
        if (!remaining.isEmpty()) {
            Block.popResource(level, pos, remaining);
        }
    }

    private void insertOrDrop(BlockPos pos, List<ItemStack> drops) {
        for (ItemStack drop : drops) {
            insertOrDrop(pos, drop);
        }
    }

    private ItemStack insertStack(ItemStack stack) {
        ItemStack remaining = stack.copy();
        if (isPlantable(remaining)) {
            remaining = insertIntoRange(remaining, PLANTABLE_SLOT_START, PLANTABLE_SLOT_COUNT);
        }
        return insertIntoRange(remaining, MAIN_SLOT_START, MAIN_SLOT_COUNT);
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
        return WorksiteUpgradeHelper.getBoundsMaxWidth(this, UPGRADE_SLOT_START, UPGRADE_SLOT_COUNT);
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
        boundsMin = min;
        boundsMax = max;
        saveAndSyncWorksiteState();
    }

    public boolean isTarget(BlockPos pos) {
        int index = targetIndex(pos);
        return index >= 0 && index < targetMap.length && targetMap[index] == 1;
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
                && pos.getY() <= min.getY() + TREE_SCAN_HEIGHT;
    }

    public byte[] getTargetMap() {
        return targetMap.clone();
    }

    public void setTargetMap(byte[] targetMap) {
        if (targetMap.length <= MAX_BOUNDS_WIDTH * MAX_BOUNDS_WIDTH) {
            normalizeTargetMap(targetMap);
            setChanged();
        }
    }

    private int targetIndex(BlockPos pos) {
        int x = pos.getX() - getBoundsMin().getX();
        int z = pos.getZ() - getBoundsMin().getZ();
        return z * MAX_BOUNDS_WIDTH + x;
    }

    private void resetDefaultBounds(BlockPos pos, BlockState state) {
        Direction facing = state.hasProperty(AutomationWorksiteBlock.FACING) ? state.getValue(AutomationWorksiteBlock.FACING) : Direction.NORTH;
        BlockPos near = pos.relative(facing);
        BlockPos far = pos.relative(facing, DEFAULT_DEPTH);
        if (facing.getAxis() == Direction.Axis.Z) {
            boundsMin = new BlockPos(pos.getX() - DEFAULT_RADIUS, pos.getY(), Math.min(near.getZ(), far.getZ()));
            boundsMax = new BlockPos(pos.getX() + DEFAULT_RADIUS, pos.getY(), Math.max(near.getZ(), far.getZ()));
        } else {
            boundsMin = new BlockPos(Math.min(near.getX(), far.getX()), pos.getY(), pos.getZ() - DEFAULT_RADIUS);
            boundsMax = new BlockPos(Math.max(near.getX(), far.getX()), pos.getY(), pos.getZ() + DEFAULT_RADIUS);
        }
    }

    private static byte[] createFilledTargetMap() {
        byte[] map = new byte[MAX_BOUNDS_WIDTH * MAX_BOUNDS_WIDTH];
        for (int i = 0; i < map.length; i++) {
            map[i] = 1;
        }
        return map;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, items);
        tag.putLong(MIN_TAG, getBoundsMin().asLong());
        tag.putLong(MAX_TAG, getBoundsMax().asLong());
        tag.putByteArray(TARGETS_TAG, targetMap);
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
        if (tag.contains(TARGETS_TAG)) {
            byte[] loadedTargets = tag.getByteArray(TARGETS_TAG);
            if (loadedTargets.length <= MAX_BOUNDS_WIDTH * MAX_BOUNDS_WIDTH) {
                normalizeTargetMap(loadedTargets);
            }
        }
        normalizeLoadedBounds();
    }


    private void normalizeTargetMap(byte[] loadedTargets) {
        byte[] map = createFilledTargetMap();
        int oldWidth = (int) Math.round(Math.sqrt(loadedTargets.length));
        if (oldWidth > 0 && oldWidth * oldWidth == loadedTargets.length && oldWidth <= MAX_BOUNDS_WIDTH) {
            for (int z = 0; z < oldWidth; z++) {
                for (int x = 0; x < oldWidth; x++) {
                    map[z * MAX_BOUNDS_WIDTH + x] = loadedTargets[z * oldWidth + x];
                }
            }
        }
        targetMap = map;
    }
    private void normalizeLoadedBounds() {
        if (level != null && level.isClientSide) {
            return;
        }
        if (boundsMin != null && boundsMax != null
                && (boundsMax.getX() - boundsMin.getX() + 1 > getMaxBoundsWidth() || boundsMax.getZ() - boundsMin.getZ() + 1 > getMaxBoundsWidth())) {
            resetDefaultBounds(worldPosition, getBlockState());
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
        tag.putByteArray(TARGETS_TAG, targetMap);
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
        return new TreeFarmMenu(containerId, playerInventory, worldPosition);
    }

    public AbstractContainerMenu createBoundsMenu(int containerId, Inventory playerInventory) {
        return new TreeFarmBoundsMenu(containerId, playerInventory, worldPosition);
    }


    @Override
    protected UpgradeSlots getUpgradeSlots() {
        return new UpgradeSlots(UPGRADE_SLOT_START, UPGRADE_SLOT_COUNT);
    }
    @Override protected boolean isOutputSlot(int slot) { return slot >= MAIN_SLOT_START && slot < MAIN_SLOT_START + MAIN_SLOT_COUNT; }
    @Override protected boolean isInputSlot(int slot) { return slot >= PLANTABLE_SLOT_START && slot < PLANTABLE_SLOT_START + PLANTABLE_SLOT_COUNT; }
    @Override protected boolean isSpecialSlot(int slot) { return slot >= MISC_SLOT_START && slot < MISC_SLOT_START + MISC_SLOT_COUNT; }
    private boolean isValidSlot(int slot) {
        return slot >= 0 && slot < SLOT_COUNT;
    }

    private record TreeTargets(List<BlockPos> logs, List<BlockPos> leaves) {
        private static final TreeTargets EMPTY = new TreeTargets(List.of(), List.of());

        private boolean hasHarvestableBlocks() {
            return !logs.isEmpty() || !leaves.isEmpty();
        }
    }

    private record PlantingTarget(BlockPos pos, int slot, BlockState state) {
    }
}







