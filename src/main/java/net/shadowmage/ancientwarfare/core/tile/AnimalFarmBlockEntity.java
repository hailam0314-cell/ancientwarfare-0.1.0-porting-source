package net.shadowmage.ancientwarfare.core.tile;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import net.shadowmage.ancientwarfare.core.block.AutomationWorksiteBlock;
import net.shadowmage.ancientwarfare.core.common.npc.NpcWorkType;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreIds;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreRegistryAccess;
import net.shadowmage.ancientwarfare.core.common.worksite.BoundedWorkSite;
import net.shadowmage.ancientwarfare.core.common.worksite.WorkerAccess;
import net.shadowmage.ancientwarfare.core.common.worksite.WorksiteUpgradeHelper;
import net.shadowmage.ancientwarfare.core.menu.AnimalFarmBoundsMenu;
import net.shadowmage.ancientwarfare.core.menu.AnimalFarmControlMenu;
import net.shadowmage.ancientwarfare.core.menu.AnimalFarmMenu;
import org.jetbrains.annotations.Nullable;

public class AnimalFarmBlockEntity extends BasicWorksiteBlockEntity implements Container, MenuProvider, BoundedWorkSite {
    public static final int MAIN_SLOT_START = 0;
    public static final int MAIN_SLOT_COUNT = 27;
    public static final int FOOD_SLOT_START = 27;
    public static final int FOOD_SLOT_COUNT = 3;
    public static final int TOOL_SLOT_START = 30;
    public static final int TOOL_SLOT_COUNT = 3;
    public static final int UPGRADE_SLOT_START = 33;
    public static final int UPGRADE_SLOT_COUNT = 5;
    public static final int SLOT_COUNT = MAIN_SLOT_COUNT + FOOD_SLOT_COUNT + TOOL_SLOT_COUNT + UPGRADE_SLOT_COUNT;
    public static final int DEFAULT_RADIUS = 2;
    public static final int DEFAULT_DEPTH = 5;
    public static final int MAX_BOUNDS_WIDTH = 16;
    private static final String MIN_TAG = "BoundsMin";
    private static final String MAX_TAG = "BoundsMax";
    private static final String ANIMAL_LIMITS_TAG = "AnimalLimits";
    private static final int WORK_COST = 100;
    private static final int WORKER_ENERGY_PER_VISIT = 1600;
    public static final ResourceLocation[] SUPPORTED_ANIMAL_TYPES = {
            entityId("cow"),
            entityId("mooshroom"),
            entityId("sheep"),
            entityId("pig"),
            entityId("chicken"),
            entityId("rabbit"),
            entityId("bee"),
            entityId("turtle"),
            entityId("panda"),
            entityId("fox"),
            entityId("goat"),
            entityId("frog"),
            entityId("camel"),
            entityId("sniffer"),
            entityId("hoglin"),
            entityId("strider"),
            entityId("horse"),
            entityId("donkey"),
            entityId("mule"),
            entityId("llama"),
            entityId("trader_llama"),
            entityId("cat"),
            entityId("ocelot"),
            entityId("wolf"),
            entityId("axolotl")
    };

    private final NonNullList<ItemStack> items = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
    private final Map<ResourceLocation, Integer> animalLimits = new HashMap<>();
    private BlockPos boundsMin;
    private BlockPos boundsMax;
    private int cullLootingPickups;

    public AnimalFarmBlockEntity(BlockPos pos, BlockState state) {
        super(AWCoreRegistryAccess.blockEntityType(AWCoreIds.ANIMAL_FARM), pos, state);
        resetDefaultBounds(pos, state);
    }

    @Override
    public NpcWorkType getWorkType() {
        return NpcWorkType.FARMING;
    }

    @Override
    public String getDescriptionId() {
        return "block.ancientwarfare.animal_farm";
    }

    @Override
    public boolean hasWork() {
        if (level == null || level.isClientSide) {
            return false;
        }
        return findShearTarget().isPresent()
                || findMilkTarget().isPresent()
                || findCullTarget().isPresent()
                || findBreedPair().isPresent()
                || findPickup().isPresent();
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
        while (storedEnergy >= workCost && processed < 4 && processNextAction()) {
            storedEnergy -= workCost;
            processed++;
        }
    }


    private int getEffectiveWorkCost() {
        return WorksiteUpgradeHelper.adjustedWorkCost(WORK_COST, this, UPGRADE_SLOT_START, UPGRADE_SLOT_COUNT);
    }

    private boolean processNextAction() {
        return tryShear() || tryMilk() || tryCull() || tryBreed() || tryPickup();
    }

    private boolean tryShear() {
        Optional<Sheep> target = findShearTarget();
        Optional<Integer> shearsSlot = findToolSlot(stack -> stack.is(Items.SHEARS));
        if (target.isEmpty() || shearsSlot.isEmpty()) {
            return false;
        }
        target.get().shear(SoundSource.BLOCKS);
        setChanged();
        return true;
    }

    private boolean tryMilk() {
        Optional<Cow> target = findMilkTarget();
        Optional<Integer> bucketSlot = findToolSlot(stack -> stack.is(Items.BUCKET));
        if (target.isEmpty() || bucketSlot.isEmpty()) {
            return false;
        }
        items.get(bucketSlot.get()).shrink(1);
        insertOrDrop(target.get().blockPosition(), new ItemStack(Items.MILK_BUCKET));
        setChanged();
        return true;
    }

    private boolean tryBreed() {
        Optional<BreedPair> pair = findBreedPair();
        if (pair.isEmpty() || !(level instanceof ServerLevel serverLevel)) {
            return false;
        }
        BreedPair target = pair.get();
        target.first.setInLove(null);
        target.second.setInLove(null);
        target.first.spawnChildFromBreeding(serverLevel, target.second);
        items.get(target.foodSlot).shrink(2);
        setChanged();
        return true;
    }

    private boolean tryPickup() {
        Optional<ItemEntity> target = findPickup();
        if (target.isEmpty()) {
            return false;
        }
        ItemEntity item = target.get();
        ItemStack stack = item.getItem().copy();
        applyCullLootingBonus(stack);
        ItemStack remaining = insertStack(stack);
        if (remaining.isEmpty()) {
            item.discard();
        } else {
            item.setItem(remaining);
        }
        return true;
    }

    private boolean tryCull() {
        Optional<Animal> target = findCullTarget();
        if (target.isEmpty() || !(level instanceof ServerLevel serverLevel)) {
            return false;
        }
        Animal animal = target.get();
        cullLootingPickups = Math.max(cullLootingPickups, 4);
        animal.hurt(serverLevel.damageSources().generic(), animal.getMaxHealth() + 1.0F);
        return true;
    }


    private void applyCullLootingBonus(ItemStack stack) {
        if (cullLootingPickups <= 0 || !isAnimalDrop(stack)) {
            return;
        }
        int looting = WorksiteUpgradeHelper.getEnchantedToolsLevel(this, UPGRADE_SLOT_START, UPGRADE_SLOT_COUNT);
        if (looting <= 0) {
            return;
        }
        int bonus = 0;
        for (int i = 0; i < looting; i++) {
            if (level.random.nextFloat() < 0.5F) {
                bonus++;
            }
        }
        if (bonus > 0) {
            stack.grow(bonus);
        }
        cullLootingPickups--;
    }
    private Optional<Sheep> findShearTarget() {
        if (findToolSlot(stack -> stack.is(Items.SHEARS)).isEmpty()) {
            return Optional.empty();
        }
        return level.getEntitiesOfClass(Sheep.class, workAabb(), Sheep::readyForShearing).stream().findFirst();
    }

    private Optional<Cow> findMilkTarget() {
        if (findToolSlot(stack -> stack.is(Items.BUCKET)).isEmpty()) {
            return Optional.empty();
        }
        return level.getEntitiesOfClass(Cow.class, workAabb(), cow -> cow.isAlive() && !cow.isBaby()).stream().findFirst();
    }

    private Optional<BreedPair> findBreedPair() {
        List<Animal> animals = level.getEntitiesOfClass(Animal.class, workAabb(), animal -> animal.isAlive() && animal.canFallInLove());
        for (int firstIndex = 0; firstIndex < animals.size(); firstIndex++) {
            Animal first = animals.get(firstIndex);
            for (int secondIndex = firstIndex + 1; secondIndex < animals.size(); secondIndex++) {
                Animal second = animals.get(secondIndex);
                if (!canBreedTogether(first, second)) {
                    continue;
                }
                Optional<Integer> foodSlot = findFoodSlot(first, second);
                if (foodSlot.isPresent()) {
                    return Optional.of(new BreedPair(first, second, foodSlot.get()));
                }
            }
        }
        return Optional.empty();
    }

    private boolean canBreedTogether(Animal first, Animal second) {
        return first != second
                && first.getType() == second.getType()
                && first.canFallInLove()
                && second.canFallInLove();
    }

    private Optional<ItemEntity> findPickup() {
        return level.getEntitiesOfClass(ItemEntity.class, workAabb(), item -> item.isAlive() && isAnimalDrop(item.getItem())).stream().findFirst();
    }

    private Optional<Animal> findCullTarget() {
        for (ResourceLocation animalType : SUPPORTED_ANIMAL_TYPES) {
            if (!BuiltInRegistries.ENTITY_TYPE.containsKey(animalType)) {
                continue;
            }
            EntityType<?> entityType = BuiltInRegistries.ENTITY_TYPE.get(animalType);
            List<Animal> adults = level.getEntities(EntityTypeTest.forClass(Animal.class), workAabb(),
                    animal -> animal.getType() == entityType && animal.isAlive() && !animal.isBaby());
            if (adults.size() <= getAnimalLimit(animalType)) {
                continue;
            }
            for (Animal animal : adults) {
                if (!animal.isInLove()) {
                    return Optional.of(animal);
                }
            }
        }
        return Optional.empty();
    }

    private Optional<Integer> findFoodSlot(Animal first, Animal second) {
        for (int slot = FOOD_SLOT_START; slot < FOOD_SLOT_START + FOOD_SLOT_COUNT; slot++) {
            ItemStack stack = items.get(slot);
            if (stack.getCount() >= 2 && first.isFood(stack) && second.isFood(stack)) {
                return Optional.of(slot);
            }
        }
        return Optional.empty();
    }

    private Optional<Integer> findToolSlot(StackPredicate predicate) {
        for (int slot = TOOL_SLOT_START; slot < TOOL_SLOT_START + TOOL_SLOT_COUNT; slot++) {
            ItemStack stack = items.get(slot);
            if (!stack.isEmpty() && predicate.test(stack)) {
                return Optional.of(slot);
            }
        }
        return Optional.empty();
    }

    private AABB workAabb() {
        BlockPos min = getBoundsMin();
        BlockPos max = getBoundsMax();
        return new AABB(min.getX(), min.getY(), min.getZ(), max.getX() + 1.0D, max.getY() + 3.0D, max.getZ() + 1.0D);
    }

    public boolean isFoodItem(ItemStack stack) {
        return !stack.isEmpty()
                && ((level != null && level.getEntitiesOfClass(Animal.class, workAabb(), animal -> animal.isFood(stack)).size() > 0)
                || stack.is(ItemTags.FLOWERS)
                || stack.is(Items.WHEAT)
                || stack.is(Items.WHEAT_SEEDS)
                || stack.is(Items.MELON_SEEDS)
                || stack.is(Items.PUMPKIN_SEEDS)
                || stack.is(Items.TORCHFLOWER_SEEDS)
                || stack.is(Items.CARROT)
                || stack.is(Items.GOLDEN_CARROT)
                || stack.is(Items.POTATO)
                || stack.is(Items.BEETROOT)
                || stack.is(Items.BEETROOT_SEEDS)
                || stack.is(Items.APPLE)
                || stack.is(Items.GOLDEN_APPLE)
                || stack.is(Items.ENCHANTED_GOLDEN_APPLE)
                || stack.is(Items.DANDELION)
                || stack.is(Items.HAY_BLOCK)
                || stack.is(Items.SEAGRASS)
                || stack.is(Items.BAMBOO)
                || stack.is(Items.CACTUS)
                || stack.is(Items.SWEET_BERRIES)
                || stack.is(Items.GLOW_BERRIES)
                || stack.is(Items.SLIME_BALL)
                || stack.is(Items.COD)
                || stack.is(Items.SALMON)
                || stack.is(Items.TROPICAL_FISH)
                || stack.is(Items.TROPICAL_FISH_BUCKET)
                || stack.is(Items.CRIMSON_FUNGUS)
                || stack.is(Items.WARPED_FUNGUS)
                || stack.is(Items.ROTTEN_FLESH));
    }

    public boolean isToolItem(ItemStack stack) {
        return stack.is(Items.BUCKET) || stack.is(Items.SHEARS);
    }

    public int getAnimalLimit(ResourceLocation animalType) {
        return Math.max(0, animalLimits.getOrDefault(animalType, 0));
    }

    public void adjustAnimalLimit(ResourceLocation animalType, int delta) {
        setAnimalLimit(animalType, getAnimalLimit(animalType) + delta);
    }

    public void setAnimalLimit(ResourceLocation animalType, int limit) {
        animalLimits.put(animalType, Math.max(0, limit));
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    private boolean isAnimalDrop(ItemStack stack) {
        return stack.is(Items.EGG)
                || stack.is(Items.FEATHER)
                || stack.is(Items.LEATHER)
                || stack.is(Items.BEEF)
                || stack.is(Items.PORKCHOP)
                || stack.is(Items.CHICKEN)
                || stack.is(Items.MUTTON)
                || stack.is(Items.RABBIT)
                || stack.is(Items.RABBIT_HIDE)
                || stack.is(Items.RABBIT_FOOT)
                || stack.is(Items.WHITE_WOOL)
                || stack.is(Items.ORANGE_WOOL)
                || stack.is(Items.MAGENTA_WOOL)
                || stack.is(Items.LIGHT_BLUE_WOOL)
                || stack.is(Items.YELLOW_WOOL)
                || stack.is(Items.LIME_WOOL)
                || stack.is(Items.PINK_WOOL)
                || stack.is(Items.GRAY_WOOL)
                || stack.is(Items.LIGHT_GRAY_WOOL)
                || stack.is(Items.CYAN_WOOL)
                || stack.is(Items.PURPLE_WOOL)
                || stack.is(Items.BLUE_WOOL)
                || stack.is(Items.BROWN_WOOL)
                || stack.is(Items.GREEN_WOOL)
                || stack.is(Items.RED_WOOL)
                || stack.is(Items.BLACK_WOOL);
    }

    private void insertOrDrop(BlockPos pos, ItemStack stack) {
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

    @Override
    public BlockPos getBoundsMin() {
        if (boundsMin == null) {
            resetDefaultBounds(worldPosition, getBlockState());
        }
        return boundsMin;
    }

    @Override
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
                && pos.getY() <= min.getY() + 3;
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

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, items);
        tag.putLong(MIN_TAG, getBoundsMin().asLong());
        tag.putLong(MAX_TAG, getBoundsMax().asLong());
        CompoundTag limitsTag = new CompoundTag();
        animalLimits.forEach((animalType, limit) -> limitsTag.putInt(animalType.toString(), Math.max(0, limit)));
        tag.put(ANIMAL_LIMITS_TAG, limitsTag);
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
        animalLimits.clear();
        if (tag.contains(ANIMAL_LIMITS_TAG)) {
            CompoundTag limitsTag = tag.getCompound(ANIMAL_LIMITS_TAG);
            for (String key : limitsTag.getAllKeys()) {
                animalLimits.put(new ResourceLocation(key), Math.max(0, limitsTag.getInt(key)));
            }
        }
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
        CompoundTag limitsTag = new CompoundTag();
        animalLimits.forEach((animalType, limit) -> limitsTag.putInt(animalType.toString(), Math.max(0, limit)));
        tag.put(ANIMAL_LIMITS_TAG, limitsTag);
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
        return new AnimalFarmMenu(containerId, playerInventory, worldPosition);
    }

    public AbstractContainerMenu createBoundsMenu(int containerId, Inventory playerInventory) {
        return new AnimalFarmBoundsMenu(containerId, playerInventory, worldPosition);
    }

    public AbstractContainerMenu createControlMenu(int containerId, Inventory playerInventory) {
        return new AnimalFarmControlMenu(containerId, playerInventory, worldPosition);
    }


    @Override
    protected UpgradeSlots getUpgradeSlots() {
        return new UpgradeSlots(UPGRADE_SLOT_START, UPGRADE_SLOT_COUNT);
    }
    @Override protected boolean isOutputSlot(int slot) { return slot >= MAIN_SLOT_START && slot < MAIN_SLOT_START + MAIN_SLOT_COUNT; }
    @Override protected boolean isInputSlot(int slot) { return slot >= FOOD_SLOT_START && slot < FOOD_SLOT_START + FOOD_SLOT_COUNT; }
    @Override protected boolean isSpecialSlot(int slot) { return slot >= TOOL_SLOT_START && slot < TOOL_SLOT_START + TOOL_SLOT_COUNT; }
    private boolean isValidSlot(int slot) {
        return slot >= 0 && slot < SLOT_COUNT;
    }

    private record BreedPair(Animal first, Animal second, int foodSlot) {}

    private interface StackPredicate {
        boolean test(ItemStack stack);
    }

    private static ResourceLocation entityId(String path) {
        return new ResourceLocation("minecraft", path);
    }
}







