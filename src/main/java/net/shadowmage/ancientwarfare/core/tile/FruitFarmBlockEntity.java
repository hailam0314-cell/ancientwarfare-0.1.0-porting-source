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
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.CaveVines;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.shadowmage.ancientwarfare.core.block.AutomationWorksiteBlock;
import net.shadowmage.ancientwarfare.core.common.npc.NpcWorkType;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreIds;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreRegistryAccess;
import net.shadowmage.ancientwarfare.core.common.worksite.BoundedWorkSite;
import net.shadowmage.ancientwarfare.core.common.worksite.WorkerAccess;
import net.shadowmage.ancientwarfare.core.common.worksite.WorksiteUpgradeHelper;
import net.shadowmage.ancientwarfare.core.menu.FruitFarmBoundsMenu;
import net.shadowmage.ancientwarfare.core.menu.FruitFarmMenu;
import org.jetbrains.annotations.Nullable;

public class FruitFarmBlockEntity extends BasicWorksiteBlockEntity implements Container, MenuProvider, BoundedWorkSite {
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
    private static final int MAX_HEIGHT_SEARCH = 7;

    private final NonNullList<ItemStack> items = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
    private BlockPos boundsMin;
    private BlockPos boundsMax;
    private byte[] targetMap = createFilledTargetMap();

    public FruitFarmBlockEntity(BlockPos pos, BlockState state) {
        super(AWCoreRegistryAccess.blockEntityType(AWCoreIds.FRUIT_FARM), pos, state);
        resetDefaultBounds(pos, state);
    }

    @Override
    public NpcWorkType getWorkType() {
        return NpcWorkType.FARMING;
    }

    @Override
    public String getDescriptionId() {
        return "block.ancientwarfare.fruit_farm";
    }

    @Override
    public boolean hasWork() {
        if (level == null || level.isClientSide) {
            return false;
        }
        return findHarvestTarget().isPresent() || findPlantingTarget().isPresent() || findFertilizeTarget().isPresent();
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
        return tryHarvest() || tryPlant() || tryFertilize();
    }

    private boolean tryHarvest() {
        Optional<BlockPos> target = findHarvestTarget();
        if (target.isEmpty() || !(level instanceof ServerLevel serverLevel)) {
            return false;
        }
        BlockPos pos = target.get();
        BlockState state = level.getBlockState(pos);
        if (isSweetBerryHarvestable(state)) {
            int age = state.getValue(SweetBerryBushBlock.AGE);
            ItemStack berries = new ItemStack(Items.SWEET_BERRIES, 1 + level.random.nextInt(2) + (age == SweetBerryBushBlock.MAX_AGE ? 1 : 0));
            level.setBlock(pos, state.setValue(SweetBerryBushBlock.AGE, 1), 3);
            level.playSound(null, pos, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, SoundSource.BLOCKS, 1.0F, 0.8F + level.random.nextFloat() * 0.4F);
            insertOrDrop(pos, berries);
            return true;
        }
        if (hasGlowBerries(state)) {
            level.setBlock(pos, state.setValue(CaveVines.BERRIES, false), 3);
            level.playSound(null, pos, SoundEvents.CAVE_VINES_PICK_BERRIES, SoundSource.BLOCKS, 1.0F, 0.8F + level.random.nextFloat() * 0.4F);
            insertOrDrop(pos, new ItemStack(Items.GLOW_BERRIES));
            return true;
        }
        List<ItemStack> drops = new ArrayList<>(Block.getDrops(state, serverLevel, pos, level.getBlockEntity(pos), null, WorksiteUpgradeHelper.fortuneTool(Items.DIAMOND_AXE, this, UPGRADE_SLOT_START, UPGRADE_SLOT_COUNT)));
        if (drops.isEmpty()) {
            return false;
        }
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

    private Optional<BlockPos> findHarvestTarget() {
        return scanFruitArea().stream().filter(this::isHarvestableFruit).findFirst();
    }

    private Optional<PlantingTarget> findPlantingTarget() {
        if (!hasPlantable()) {
            return Optional.empty();
        }
        for (BlockPos pos : scanFruitArea()) {
            if (!level.getBlockState(pos).canBeReplaced()) {
                continue;
            }
            for (int slot = PLANTABLE_SLOT_START; slot < PLANTABLE_SLOT_START + PLANTABLE_SLOT_COUNT; slot++) {
                BlockState fruit = fruitForPlantable(items.get(slot), pos);
                if (fruit != null && fruit.canSurvive(level, pos)) {
                    return Optional.of(new PlantingTarget(pos, slot, fruit));
                }
            }
        }
        return Optional.empty();
    }

    private Optional<BlockPos> findFertilizeTarget() {
        if (findBoneMealSlot().isEmpty()) {
            return Optional.empty();
        }
        return scanFruitArea().stream().filter(this::canFertilize).findFirst();
    }

    private List<BlockPos> scanFruitArea() {
        List<BlockPos> targets = new ArrayList<>();
        BlockPos min = getBoundsMin();
        BlockPos max = getBoundsMax();
        for (int x = min.getX(); x <= max.getX(); x++) {
            for (int z = min.getZ(); z <= max.getZ(); z++) {
                BlockPos ground = new BlockPos(x, min.getY(), z);
                if (!isTarget(ground)) {
                    continue;
                }
                for (int y = 0; y < MAX_HEIGHT_SEARCH; y++) {
                    targets.add(ground.above(y));
                }
            }
        }
        return targets;
    }

    private boolean isHarvestableFruit(BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return isMatureCocoa(state) || isSweetBerryHarvestable(state) || hasGlowBerries(state);
    }

    private boolean canFertilize(BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.getBlock() instanceof BonemealableBlock bonemealable && bonemealable.isValidBonemealTarget(level, pos, state, false);
    }

    private boolean isMatureCocoa(BlockState state) {
        return state.is(Blocks.COCOA) && state.getValue(CocoaBlock.AGE) >= CocoaBlock.MAX_AGE;
    }

    private boolean isSweetBerryHarvestable(BlockState state) {
        return state.is(Blocks.SWEET_BERRY_BUSH) && state.getValue(SweetBerryBushBlock.AGE) >= 2;
    }

    private boolean hasGlowBerries(BlockState state) {
        return state.hasProperty(CaveVines.BERRIES) && state.getValue(CaveVines.BERRIES);
    }

    @Nullable
    private BlockState fruitForPlantable(ItemStack stack, BlockPos pos) {
        if (stack.is(Items.COCOA_BEANS)) {
            for (Direction direction : Direction.Plane.HORIZONTAL) {
                BlockState cocoa = Blocks.COCOA.defaultBlockState().setValue(CocoaBlock.FACING, direction);
                if (cocoa.canSurvive(level, pos)) {
                    return cocoa;
                }
            }
        }
        if (stack.is(Items.SWEET_BERRIES)) {
            return Blocks.SWEET_BERRY_BUSH.defaultBlockState();
        }
        if (stack.is(Items.GLOW_BERRIES)) {
            return Blocks.CAVE_VINES.defaultBlockState().setValue(CaveVines.BERRIES, true);
        }
        return null;
    }

    public boolean isPlantable(ItemStack stack) {
        return stack.is(Items.COCOA_BEANS) || stack.is(Items.SWEET_BERRIES) || stack.is(Items.GLOW_BERRIES);
    }

    public boolean isMiscItem(ItemStack stack) {
        return stack.is(Items.BONE_MEAL);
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

    private void insertOrDrop(BlockPos pos, List<ItemStack> drops) {
        for (ItemStack drop : drops) {
            insertOrDrop(pos, drop);
        }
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
                && pos.getY() < min.getY() + MAX_HEIGHT_SEARCH;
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
        return new FruitFarmMenu(containerId, playerInventory, worldPosition);
    }

    public AbstractContainerMenu createBoundsMenu(int containerId, Inventory playerInventory) {
        return new FruitFarmBoundsMenu(containerId, playerInventory, worldPosition);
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

    private record PlantingTarget(BlockPos pos, int slot, BlockState state) {
    }
}







