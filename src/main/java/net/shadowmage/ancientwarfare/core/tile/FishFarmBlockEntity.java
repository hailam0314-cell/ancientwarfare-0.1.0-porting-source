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
import net.minecraft.world.item.Items;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.shadowmage.ancientwarfare.core.block.AutomationWorksiteBlock;
import net.shadowmage.ancientwarfare.core.common.npc.NpcWorkType;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreIds;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreRegistryAccess;
import net.shadowmage.ancientwarfare.core.common.worksite.BoundedWorkSite;
import net.shadowmage.ancientwarfare.core.common.worksite.WorkerAccess;
import net.shadowmage.ancientwarfare.core.common.worksite.WorksiteUpgradeHelper;
import net.shadowmage.ancientwarfare.core.menu.FishFarmBoundsMenu;
import net.shadowmage.ancientwarfare.core.menu.FishFarmControlMenu;
import net.shadowmage.ancientwarfare.core.menu.FishFarmMenu;
import org.jetbrains.annotations.Nullable;

public class FishFarmBlockEntity extends BasicWorksiteBlockEntity implements Container, MenuProvider, BoundedWorkSite {
    public static final int MAIN_SLOT_START = 0;
    public static final int MAIN_SLOT_COUNT = 27;
    public static final int UPGRADE_SLOT_START = 27;
    public static final int UPGRADE_SLOT_COUNT = 5;
    public static final int SLOT_COUNT = MAIN_SLOT_COUNT + UPGRADE_SLOT_COUNT;
    public static final int DEFAULT_RADIUS = 2;
    public static final int DEFAULT_DEPTH = 5;
    public static final int MAX_BOUNDS_WIDTH = 16;
    public static final int WATER_SCAN_DEPTH = 5;

    private static final String MIN_TAG = "BoundsMin";
    private static final String MAX_TAG = "BoundsMax";
    private static final String HARVEST_FISH_TAG = "HarvestFish";
    private static final String HARVEST_INK_TAG = "HarvestInk";
    private static final int WORK_COST = 100;
    private static final int WORKER_ENERGY_PER_VISIT = 1600;

    private final NonNullList<ItemStack> items = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
    private BlockPos boundsMin;
    private BlockPos boundsMax;
    private boolean harvestFish = true;
    private boolean harvestInk = true;

    public FishFarmBlockEntity(BlockPos pos, BlockState state) {
        super(AWCoreRegistryAccess.blockEntityType(AWCoreIds.FISH_FARM), pos, state);
        resetDefaultBounds(pos, state);
    }

    @Override
    public NpcWorkType getWorkType() {
        return NpcWorkType.FARMING;
    }

    @Override
    public String getDescriptionId() {
        return "block.ancientwarfare.fish_farm";
    }

    @Override
    public boolean hasWork() {
        return level != null && !level.isClientSide && countWater() > 0 && (harvestFish || harvestInk);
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
        while (storedEnergy >= workCost && processed < 1 && processNextAction()) {
            storedEnergy -= workCost;
            processed++;
        }
    }


    private int getEffectiveWorkCost() {
        return WorksiteUpgradeHelper.adjustedWorkCost(WORK_COST, this, UPGRADE_SLOT_START, UPGRADE_SLOT_COUNT);
    }

    private boolean processNextAction() {
        int water = countWater();
        if (water <= 0 || !(level instanceof ServerLevel serverLevel)) {
            return false;
        }
        boolean fish = harvestFish;
        boolean ink = harvestInk;
        if (fish && ink) {
            fish = level.random.nextBoolean();
            ink = !fish;
        }
        if (fish) {
            return produceFishingLoot(serverLevel, findWaterPos().orElse(worldPosition));
        }
        if (ink) {
            ItemStack inkStack = new ItemStack(Items.INK_SAC);
            insertOrDrop(worldPosition, inkStack);
            return true;
        }
        return false;
    }

    private boolean produceFishingLoot(ServerLevel serverLevel, BlockPos origin) {
        LootTable table = serverLevel.getServer().getLootData().getLootTable(BuiltInLootTables.FISHING);
        LootParams params = new LootParams.Builder(serverLevel)
                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(origin))
                .withParameter(LootContextParams.TOOL, new ItemStack(Items.FISHING_ROD))
                .create(LootContextParamSets.FISHING);
        List<ItemStack> drops = new ArrayList<>(table.getRandomItems(params));
        if (drops.isEmpty()) {
            return false;
        }
        insertOrDrop(origin, drops);
        return true;
    }

    private int countWater() {
        int count = 0;
        BlockPos min = getBoundsMin();
        BlockPos max = getBoundsMax();
        for (int x = min.getX(); x <= max.getX(); x++) {
            for (int z = min.getZ(); z <= max.getZ(); z++) {
                for (int y = max.getY(); y >= min.getY(); y--) {
                    if (level.getFluidState(new BlockPos(x, y, z)).is(FluidTags.WATER)) {
                        count++;
                    } else {
                        break;
                    }
                }
            }
        }
        return count;
    }

    private Optional<BlockPos> findWaterPos() {
        BlockPos min = getBoundsMin();
        BlockPos max = getBoundsMax();
        for (int x = min.getX(); x <= max.getX(); x++) {
            for (int z = min.getZ(); z <= max.getZ(); z++) {
                for (int y = max.getY(); y >= min.getY(); y--) {
                    BlockPos pos = new BlockPos(x, y, z);
                    if (level.getFluidState(pos).is(FluidTags.WATER)) {
                        return Optional.of(pos);
                    }
                }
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

    public boolean harvestFish() {
        return harvestFish;
    }

    public boolean harvestInk() {
        return harvestInk;
    }

    public void toggleHarvestFish() {
        harvestFish = !harvestFish;
        setChanged();
    }

    public void toggleHarvestInk() {
        harvestInk = !harvestInk;
        setChanged();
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
        BlockPos far = pos.relative(facing, DEFAULT_DEPTH);
        int minY = pos.getY() - WATER_SCAN_DEPTH;
        int maxY = pos.getY() - 1;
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
        ContainerHelper.saveAllItems(tag, items);
        tag.putLong(MIN_TAG, getBoundsMin().asLong());
        tag.putLong(MAX_TAG, getBoundsMax().asLong());
        tag.putBoolean(HARVEST_FISH_TAG, harvestFish);
        tag.putBoolean(HARVEST_INK_TAG, harvestInk);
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
        harvestFish = !tag.contains(HARVEST_FISH_TAG) || tag.getBoolean(HARVEST_FISH_TAG);
        harvestInk = !tag.contains(HARVEST_INK_TAG) || tag.getBoolean(HARVEST_INK_TAG);
        normalizeLoadedBounds();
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
        tag.putBoolean(HARVEST_FISH_TAG, harvestFish);
        tag.putBoolean(HARVEST_INK_TAG, harvestInk);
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
        return new FishFarmMenu(containerId, playerInventory, worldPosition);
    }

    public AbstractContainerMenu createBoundsMenu(int containerId, Inventory playerInventory) {
        return new FishFarmBoundsMenu(containerId, playerInventory, worldPosition);
    }

    public AbstractContainerMenu createControlMenu(int containerId, Inventory playerInventory) {
        return new FishFarmControlMenu(containerId, playerInventory, worldPosition);
    }


    @Override
    protected UpgradeSlots getUpgradeSlots() {
        return new UpgradeSlots(UPGRADE_SLOT_START, UPGRADE_SLOT_COUNT);
    }
    @Override protected boolean isOutputSlot(int slot) { return slot >= MAIN_SLOT_START && slot < MAIN_SLOT_START + MAIN_SLOT_COUNT; }
    @Override protected boolean isInputSlot(int slot) { return false; }
    private boolean isValidSlot(int slot) {
        return slot >= 0 && slot < SLOT_COUNT;
    }
}





