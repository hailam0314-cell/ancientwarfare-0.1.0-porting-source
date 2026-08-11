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
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.PitcherCropBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.shadowmage.ancientwarfare.core.block.AutomationWorksiteBlock;
import net.shadowmage.ancientwarfare.core.common.npc.NpcWorkType;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreIds;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreRegistryAccess;
import net.shadowmage.ancientwarfare.core.common.worksite.BoundedWorkSite;
import net.shadowmage.ancientwarfare.core.common.worksite.WorkerAccess;
import net.shadowmage.ancientwarfare.core.common.worksite.WorksiteUpgradeHelper;
import net.shadowmage.ancientwarfare.core.menu.CropFarmBoundsMenu;
import net.shadowmage.ancientwarfare.core.menu.CropFarmMenu;
import org.jetbrains.annotations.Nullable;

public class CropFarmBlockEntity extends BasicWorksiteBlockEntity implements Container, MenuProvider, BoundedWorkSite {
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

    private final NonNullList<ItemStack> items = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
    private BlockPos boundsMin;
    private BlockPos boundsMax;
    private byte[] targetMap = createFilledTargetMap();

    public CropFarmBlockEntity(BlockPos pos, BlockState state) {
        super(AWCoreRegistryAccess.blockEntityType(AWCoreIds.CROP_FARM), pos, state);
        resetDefaultBounds(pos, state);
    }

    @Override
    public NpcWorkType getWorkType() {
        return NpcWorkType.FARMING;
    }

    @Override
    public String getDescriptionId() {
        return "block.ancientwarfare.crop_farm";
    }

    @Override
    public boolean hasWork() {
        if (level == null || level.isClientSide) {
            return false;
        }
        return findHarvestTarget().isPresent()
                || findFertilizeTarget().isPresent()
                || findPlantTarget().isPresent()
                || findTillTarget().isPresent();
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
        return tryHarvest() || tryFertilize() || tryPlant() || tryTill();
    }

    private boolean tryHarvest() {
        Optional<BlockPos> target = findHarvestTarget();
        if (target.isEmpty() || !(level instanceof ServerLevel serverLevel)) {
            return false;
        }
        BlockPos pos = harvestPos(target.get()).orElse(target.get());
        BlockState state = level.getBlockState(pos);
        if (tryHarvestPreservingPlant(pos, state)) {
            return true;
        }
        List<ItemStack> drops = new ArrayList<>(Block.getDrops(state, serverLevel, pos, level.getBlockEntity(pos), null, WorksiteUpgradeHelper.fortuneTool(Items.DIAMOND_HOE, this, UPGRADE_SLOT_START, UPGRADE_SLOT_COUNT)));
        if (drops.isEmpty()) {
            return false;
        }
        level.destroyBlock(pos, false);
        if (shouldReplantAfterHarvest(state)) {
            replantFromDrops(pos, drops);
        }
        insertOrDrop(pos, drops);
        return true;
    }

    private boolean tryHarvestPreservingPlant(BlockPos pos, BlockState state) {
        if (!isSweetBerryHarvestable(state)) {
            return false;
        }
        int age = state.getValue(SweetBerryBushBlock.AGE);
        ItemStack berries = new ItemStack(Items.SWEET_BERRIES, 1 + level.random.nextInt(2) + (age == SweetBerryBushBlock.MAX_AGE ? 1 : 0));
        level.setBlock(pos, state.setValue(SweetBerryBushBlock.AGE, 1), 3);
        level.playSound(null, pos, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, SoundSource.BLOCKS, 1.0F, 0.8F + level.random.nextFloat() * 0.4F);
        insertOrDrop(pos, List.of(berries));
        return true;
    }

    private void replantFromDrops(BlockPos pos, List<ItemStack> drops) {
        for (ItemStack stack : drops) {
            BlockState crop = cropForPlantable(stack);
            if (!stack.isEmpty() && crop != null && canPlant(pos, crop)) {
                level.setBlock(pos, crop, 3);
                stack.shrink(1);
                return;
            }
        }
    }

    private boolean tryFertilize() {
        Optional<BlockPos> target = findFertilizeTarget();
        Optional<Integer> boneMealSlot = findBoneMealSlot();
        if (target.isEmpty() || boneMealSlot.isEmpty() || !(level instanceof ServerLevel serverLevel)) {
            return false;
        }
        BlockPos pos = fertilizablePos(target.get()).orElse(target.get());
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

    private boolean tryPlant() {
        // A target can be valid for one seed type but invalid for another.
        // Scan both dimensions so a full/occupied first planting slot does not
        // prevent the remaining seed slots from being used elsewhere.
        for (BlockPos workTarget : scanTargets()) {
            Optional<BlockPos> plantingPosition = plantPos(workTarget);
            if (plantingPosition.isEmpty()) {
                continue;
            }
            BlockPos pos = plantingPosition.get();
            for (int slot = PLANTABLE_SLOT_START; slot < PLANTABLE_SLOT_START + PLANTABLE_SLOT_COUNT; slot++) {
                ItemStack stack = items.get(slot);
                BlockState crop = cropForPlantable(stack);
                if (!stack.isEmpty() && crop != null && canPlant(pos, crop)) {
                    level.setBlock(pos, crop, 3);
                    stack.shrink(1);
                    setChanged();
                    return true;
                }
            }
        }
        return false;
    }

    private boolean tryTill() {
        Optional<BlockPos> target = findTillTarget();
        if (target.isEmpty()) {
            return false;
        }
        BlockPos pos = target.get();
        level.setBlock(pos, Blocks.FARMLAND.defaultBlockState(), 3);
        level.levelEvent(1501, pos, 0);
        return true;
    }

    private Optional<BlockPos> findHarvestTarget() {
        return scanTargets().stream().filter(this::isMatureCrop).findFirst();
    }

    private Optional<BlockPos> findFertilizeTarget() {
        if (findBoneMealSlot().isEmpty()) {
            return Optional.empty();
        }
        return scanTargets().stream().filter(this::canFertilize).findFirst();
    }

    private Optional<BlockPos> findPlantTarget() {
        if (!hasPlantable()) {
            return Optional.empty();
        }
        return scanTargets().stream().filter(pos -> plantPos(pos).isPresent()).findFirst();
    }

    private Optional<BlockPos> findTillTarget() {
        return scanTargets().stream().filter(pos -> isTillable(level.getBlockState(pos)) && level.getBlockState(pos.above()).canBeReplaced()).findFirst();
    }

    private List<BlockPos> scanTargets() {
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

    private boolean isMatureCrop(BlockPos pos) {
        Optional<BlockPos> harvestPos = harvestPos(pos);
        if (harvestPos.isEmpty()) {
            return false;
        }
        BlockState state = level.getBlockState(harvestPos.get());
        return isFruitBlock(state)
                || isHighCropHarvestBlock(harvestPos.get())
                || isSweetBerryHarvestable(state)
                || isMatureNetherWart(state)
                || isMaturePitcherCrop(state)
                || state.getBlock() instanceof CropBlock crop && crop.isMaxAge(state);
    }

    private boolean canFertilize(BlockPos pos) {
        Optional<BlockPos> fertilizablePos = fertilizablePos(pos);
        if (fertilizablePos.isEmpty()) {
            return false;
        }
        BlockState state = level.getBlockState(fertilizablePos.get());
        return state.getBlock() instanceof BonemealableBlock bonemealable && bonemealable.isValidBonemealTarget(level, fertilizablePos.get(), state, false);
    }

    private Optional<BlockPos> cropPos(BlockPos workPos) {
        if (level.getBlockState(workPos).getBlock() instanceof CropBlock) {
            return Optional.of(workPos);
        }
        if (level.getBlockState(workPos.above()).getBlock() instanceof CropBlock) {
            return Optional.of(workPos.above());
        }
        return Optional.empty();
    }

    private Optional<BlockPos> fertilizablePos(BlockPos workPos) {
        if (level.getBlockState(workPos).getBlock() instanceof BonemealableBlock) {
            return Optional.of(workPos);
        }
        if (level.getBlockState(workPos.above()).getBlock() instanceof BonemealableBlock) {
            return Optional.of(workPos.above());
        }
        return Optional.empty();
    }

    private Optional<BlockPos> harvestPos(BlockPos workPos) {
        if (isHighCropHarvestBlock(workPos.above(2))) {
            return Optional.of(workPos.above(2));
        }
        if (isFruitBlock(level.getBlockState(workPos))) {
            return Optional.of(workPos);
        }
        if (isFruitBlock(level.getBlockState(workPos.above()))) {
            return Optional.of(workPos.above());
        }
        if (isSweetBerryHarvestable(level.getBlockState(workPos)) || isMatureNetherWart(level.getBlockState(workPos))) {
            return Optional.of(workPos);
        }
        if (isSweetBerryHarvestable(level.getBlockState(workPos.above())) || isMatureNetherWart(level.getBlockState(workPos.above()))) {
            return Optional.of(workPos.above());
        }
        Optional<BlockPos> pitcherPos = maturePitcherCropPos(workPos);
        if (pitcherPos.isPresent()) {
            return pitcherPos;
        }
        return cropPos(workPos);
    }

    private Optional<BlockPos> maturePitcherCropPos(BlockPos workPos) {
        if (isMaturePitcherCrop(level.getBlockState(workPos))) {
            return Optional.of(lowerHalfPos(workPos));
        }
        if (isMaturePitcherCrop(level.getBlockState(workPos.above()))) {
            return Optional.of(lowerHalfPos(workPos.above()));
        }
        if (isMaturePitcherCrop(level.getBlockState(workPos.above(2)))) {
            return Optional.of(lowerHalfPos(workPos.above(2)));
        }
        return Optional.empty();
    }

    private BlockPos lowerHalfPos(BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.hasProperty(DoublePlantBlock.HALF) && state.getValue(DoublePlantBlock.HALF) == DoubleBlockHalf.UPPER) {
            return pos.below();
        }
        return pos;
    }

    private boolean isHighCropHarvestBlock(BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return isHighCropBlock(state) && isHighCropBlock(level.getBlockState(pos.below()));
    }

    private boolean isHighCropBlock(BlockState state) {
        return state.is(Blocks.SUGAR_CANE) || state.is(Blocks.BAMBOO) || state.is(Blocks.CACTUS);
    }

    private boolean isFruitBlock(BlockState state) {
        return state.is(Blocks.PUMPKIN) || state.is(Blocks.MELON);
    }

    private boolean isSweetBerryHarvestable(BlockState state) {
        return state.is(Blocks.SWEET_BERRY_BUSH) && state.getValue(SweetBerryBushBlock.AGE) >= 2;
    }

    private boolean isMatureNetherWart(BlockState state) {
        return state.is(Blocks.NETHER_WART) && state.getValue(NetherWartBlock.AGE) >= NetherWartBlock.MAX_AGE;
    }

    private boolean isMaturePitcherCrop(BlockState state) {
        return state.is(Blocks.PITCHER_CROP) && state.getValue(PitcherCropBlock.AGE) >= PitcherCropBlock.MAX_AGE;
    }

    private boolean shouldReplantAfterHarvest(BlockState harvestedState) {
        return !isFruitBlock(harvestedState) && !isHighCropBlock(harvestedState);
    }

    private Optional<BlockPos> plantPos(BlockPos workPos) {
        if (level.getBlockState(workPos).canBeReplaced() && level.getBlockState(workPos.below()).is(Blocks.FARMLAND)) {
            return Optional.of(workPos);
        }
        if (!level.getBlockState(workPos).canBeReplaced() && level.getBlockState(workPos.above()).canBeReplaced()) {
            return Optional.of(workPos.above());
        }
        return Optional.empty();
    }

    private boolean isTillable(BlockState state) {
        return state.is(Blocks.DIRT) || state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.DIRT_PATH);
    }

    private boolean hasPlantable() {
        for (int slot = PLANTABLE_SLOT_START; slot < PLANTABLE_SLOT_START + PLANTABLE_SLOT_COUNT; slot++) {
            if (cropForPlantable(items.get(slot)) != null) {
                return true;
            }
        }
        return false;
    }

    private Optional<Integer> findBoneMealSlot() {
        for (int slot = MISC_SLOT_START; slot < MISC_SLOT_START + MISC_SLOT_COUNT; slot++) {
            ItemStack stack = items.get(slot);
            if (stack.is(Items.BONE_MEAL)) {
                return Optional.of(slot);
            }
        }
        return Optional.empty();
    }

    @Nullable
    private BlockState cropForPlantable(ItemStack stack) {
        if (stack.is(Items.WHEAT_SEEDS)) {
            return Blocks.WHEAT.defaultBlockState();
        }
        if (stack.is(Items.CARROT)) {
            return Blocks.CARROTS.defaultBlockState();
        }
        if (stack.is(Items.POTATO)) {
            return Blocks.POTATOES.defaultBlockState();
        }
        if (stack.is(Items.BEETROOT_SEEDS)) {
            return Blocks.BEETROOTS.defaultBlockState();
        }
        if (stack.is(Items.PUMPKIN_SEEDS)) {
            return Blocks.PUMPKIN_STEM.defaultBlockState();
        }
        if (stack.is(Items.MELON_SEEDS)) {
            return Blocks.MELON_STEM.defaultBlockState();
        }
        if (stack.is(Items.SUGAR_CANE)) {
            return Blocks.SUGAR_CANE.defaultBlockState();
        }
        if (stack.is(Items.NETHER_WART)) {
            return Blocks.NETHER_WART.defaultBlockState();
        }
        if (stack.is(Items.SWEET_BERRIES)) {
            return Blocks.SWEET_BERRY_BUSH.defaultBlockState();
        }
        if (stack.is(Items.BAMBOO)) {
            return Blocks.BAMBOO_SAPLING.defaultBlockState();
        }
        if (stack.is(Items.CACTUS)) {
            return Blocks.CACTUS.defaultBlockState();
        }
        if (stack.is(Items.TORCHFLOWER_SEEDS)) {
            return Blocks.TORCHFLOWER_CROP.defaultBlockState();
        }
        if (stack.is(Items.PITCHER_POD)) {
            return Blocks.PITCHER_CROP.defaultBlockState();
        }
        return null;
    }

    private boolean canPlant(BlockPos pos, BlockState crop) {
        return level.getBlockState(pos).canBeReplaced() && crop.canSurvive(level, pos);
    }

    public boolean isPlantable(ItemStack stack) {
        return cropForPlantable(stack) != null;
    }

    public boolean isMiscItem(ItemStack stack) {
        return stack.is(Items.BONE_MEAL);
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
                && Math.abs(pos.getY() - min.getY()) <= 1;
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
        BlockPos origin = pos;
        BlockPos near = origin.relative(facing);
        BlockPos far = origin.relative(facing, DEFAULT_DEPTH);
        if (facing.getAxis() == Direction.Axis.Z) {
            boundsMin = new BlockPos(origin.getX() - DEFAULT_RADIUS, origin.getY(), Math.min(near.getZ(), far.getZ()));
            boundsMax = new BlockPos(origin.getX() + DEFAULT_RADIUS, origin.getY(), Math.max(near.getZ(), far.getZ()));
        } else {
            boundsMin = new BlockPos(Math.min(near.getX(), far.getX()), origin.getY(), origin.getZ() - DEFAULT_RADIUS);
            boundsMax = new BlockPos(Math.max(near.getX(), far.getX()), origin.getY(), origin.getZ() + DEFAULT_RADIUS);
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
        if (boundsMin != null && boundsMax != null && boundsMin.getY() == worldPosition.getY() + 1 && boundsMax.getY() == worldPosition.getY() + 1) {
            boundsMin = boundsMin.below();
            boundsMax = boundsMax.below();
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
        return new CropFarmMenu(containerId, playerInventory, worldPosition);
    }

    public AbstractContainerMenu createBoundsMenu(int containerId, Inventory playerInventory) {
        return new CropFarmBoundsMenu(containerId, playerInventory, worldPosition);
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
}







