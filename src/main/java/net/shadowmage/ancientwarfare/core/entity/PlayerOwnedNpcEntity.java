package net.shadowmage.ancientwarfare.core.entity;

import java.util.Optional;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraft.util.Mth;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.items.IItemHandler;
import net.shadowmage.ancientwarfare.core.common.npc.NpcCommandType;
import net.shadowmage.ancientwarfare.core.common.npc.UpkeepOrderData;
import net.shadowmage.ancientwarfare.core.item.CommandBatonItem;
import net.shadowmage.ancientwarfare.core.tile.TownHallBlockEntity;
import net.shadowmage.ancientwarfare.core.tile.TownHallBlockEntity;

public abstract class PlayerOwnedNpcEntity extends NpcBaseEntity {
    private static final EntityDataAccessor<Optional<UUID>> OWNER = SynchedEntityData.defineId(PlayerOwnedNpcEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<String> CURRENT_COMMAND = SynchedEntityData.defineId(PlayerOwnedNpcEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<BlockPos> COMMAND_TARGET = SynchedEntityData.defineId(PlayerOwnedNpcEntity.class, EntityDataSerializers.BLOCK_POS);
    private static final EntityDataAccessor<Boolean> HOME_SET = SynchedEntityData.defineId(PlayerOwnedNpcEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<BlockPos> HOME_POS = SynchedEntityData.defineId(PlayerOwnedNpcEntity.class, EntityDataSerializers.BLOCK_POS);
    private static final EntityDataAccessor<ItemStack> ORDERS_STACK = SynchedEntityData.defineId(PlayerOwnedNpcEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<ItemStack> UPKEEP_STACK = SynchedEntityData.defineId(PlayerOwnedNpcEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<ItemStack> FOOD_STACK = SynchedEntityData.defineId(PlayerOwnedNpcEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<Integer> FOOD_REMAINING = SynchedEntityData.defineId(PlayerOwnedNpcEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> GETTING_FOOD = SynchedEntityData.defineId(PlayerOwnedNpcEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> TOWN_HALL_SET = SynchedEntityData.defineId(PlayerOwnedNpcEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<BlockPos> TOWN_HALL_POS = SynchedEntityData.defineId(PlayerOwnedNpcEntity.class, EntityDataSerializers.BLOCK_POS);
    private static final String TAG_OWNER = "Owner";
    private static final String TAG_CURRENT_COMMAND = "CurrentCommand";
    private static final String TAG_COMMAND_TARGET = "CommandTarget";
    private static final String TAG_HOME_SET = "HomeSet";
    private static final String TAG_HOME_POS = "HomePos";
    private static final String TAG_ORDERS_STACK = "OrdersStack";
    private static final String TAG_UPKEEP_STACK = "UpkeepStack";
    private static final String TAG_FOOD_STACK = "FoodStack";
    private static final String TAG_TOWN_HALL_SET = "TownHallSet";
    private static final String TAG_TOWN_HALL_POS = "TownHallPos";
    private static final String TAG_FOOD_REMAINING = "FoodRemaining";
    private static final int FOOD_ACTION_RANGE = 3;
    private final Map<UUID, Integer> guiViewers = new HashMap<>();
    private UUID combatGroupCommanderId;
    private Vec3 combatGroupOffset = Vec3.ZERO;
    private long combatGroupRefreshTime = Long.MIN_VALUE;

    protected PlayerOwnedNpcEntity(EntityType<? extends PlayerOwnedNpcEntity> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(OWNER, Optional.empty());
        this.entityData.define(CURRENT_COMMAND, NpcCommandType.NONE.name());
        this.entityData.define(COMMAND_TARGET, BlockPos.ZERO);
        this.entityData.define(HOME_SET, false);
        this.entityData.define(HOME_POS, BlockPos.ZERO);
        this.entityData.define(ORDERS_STACK, ItemStack.EMPTY);
        this.entityData.define(UPKEEP_STACK, ItemStack.EMPTY);
        this.entityData.define(FOOD_STACK, ItemStack.EMPTY);
        this.entityData.define(FOOD_REMAINING, 0);
        this.entityData.define(GETTING_FOOD, false);
        this.entityData.define(TOWN_HALL_SET, false);
        this.entityData.define(TOWN_HALL_POS, BlockPos.ZERO);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        getOwner().ifPresent(uuid -> tag.putUUID(TAG_OWNER, uuid));
        tag.putString(TAG_CURRENT_COMMAND, getCurrentCommand().name());
        tag.putLong(TAG_COMMAND_TARGET, getCommandTarget().asLong());
        tag.putBoolean(TAG_HOME_SET, hasHome());
        tag.putLong(TAG_HOME_POS, getHomePos().asLong());
        if (!getOrdersStack().isEmpty()) {
            tag.put(TAG_ORDERS_STACK, getOrdersStack().save(new CompoundTag()));
        }
        if (!getUpkeepStack().isEmpty()) {
            tag.put(TAG_UPKEEP_STACK, getUpkeepStack().save(new CompoundTag()));
        }
        if (!getFoodStack().isEmpty()) {
            tag.put(TAG_FOOD_STACK, getFoodStack().save(new CompoundTag()));
        }
        tag.putInt(TAG_FOOD_REMAINING, getFoodRemaining());
        tag.putBoolean(TAG_TOWN_HALL_SET, hasTownHall());
        tag.putLong(TAG_TOWN_HALL_POS, getTownHallPos().asLong());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID(TAG_OWNER)) {
            setOwner(tag.getUUID(TAG_OWNER));
        }
        if (tag.contains(TAG_CURRENT_COMMAND)) {
            setCurrentCommand(parseCommand(tag.getString(TAG_CURRENT_COMMAND)));
        }
        if (tag.contains(TAG_COMMAND_TARGET)) {
            setCommandTarget(BlockPos.of(tag.getLong(TAG_COMMAND_TARGET)));
        }
        if (tag.contains(TAG_HOME_SET)) {
            this.entityData.set(HOME_SET, tag.getBoolean(TAG_HOME_SET));
        }
        if (tag.contains(TAG_HOME_POS)) {
            this.entityData.set(HOME_POS, BlockPos.of(tag.getLong(TAG_HOME_POS)));
        }
        if (tag.contains(TAG_ORDERS_STACK)) {
            setOrdersStack(ItemStack.of(tag.getCompound(TAG_ORDERS_STACK)));
        }
        if (tag.contains(TAG_UPKEEP_STACK)) {
            setUpkeepStack(ItemStack.of(tag.getCompound(TAG_UPKEEP_STACK)));
        }
        if (tag.contains(TAG_FOOD_STACK)) {
            setFoodStack(ItemStack.of(tag.getCompound(TAG_FOOD_STACK)));
        }
        if (tag.contains(TAG_FOOD_REMAINING)) {
            setFoodRemaining(tag.getInt(TAG_FOOD_REMAINING));
        }
        if (tag.contains(TAG_TOWN_HALL_SET)) {
            this.entityData.set(TOWN_HALL_SET, tag.getBoolean(TAG_TOWN_HALL_SET));
        }
        if (tag.contains(TAG_TOWN_HALL_POS)) {
            this.entityData.set(TOWN_HALL_POS, BlockPos.of(tag.getLong(TAG_TOWN_HALL_POS)));
        }
    }

    public Optional<UUID> getOwner() {
        return this.entityData.get(OWNER);
    }

    public void setOwner(UUID owner) {
        this.entityData.set(OWNER, Optional.ofNullable(owner));
    }

    public void beginGuiInteraction(Player player) {
        if (level().isClientSide || player == null || !hasCommandPermission(player)) {
            return;
        }
        if (guiViewers.isEmpty()) {
            freezeForGui();
        }
        guiViewers.merge(player.getUUID(), 1, Integer::sum);
    }

    public void endGuiInteraction(Player player) {
        if (level().isClientSide || player == null) {
            return;
        }
        UUID playerId = player.getUUID();
        Integer openMenus = guiViewers.get(playerId);
        if (openMenus == null) {
            return;
        }
        if (openMenus > 1) {
            guiViewers.put(playerId, openMenus - 1);
        } else {
            guiViewers.remove(playerId);
        }
        if (guiViewers.isEmpty()) {
            getNavigation().stop();
        }
    }

    public boolean isGuiInteractionPaused() {
        return !guiViewers.isEmpty();
    }

    @Override
    public void tick() {
        updateFoodSupply();
        if (isGuiInteractionPaused()) {
            freezeForGui();
        }
        super.tick();
        if (isGuiInteractionPaused()) {
            freezeForGui();
        }
    }

    private void freezeForGui() {
        getNavigation().stop();
        setDeltaMovement(Vec3.ZERO);
        Entity vehicle = getVehicle();
        if (vehicle != null && vehicle.getFirstPassenger() == this) {
            if (vehicle instanceof Mob mount) {
                mount.getNavigation().stop();
            }
            vehicle.setDeltaMovement(Vec3.ZERO);
        }
    }

    public boolean hasCommandPermission(Player player) {
        return getOwner().map(owner -> owner.equals(player.getUUID())).orElse(true);
    }

    public NpcCommandType getCurrentCommand() {
        return parseCommand(this.entityData.get(CURRENT_COMMAND));
    }

    public void setCurrentCommand(NpcCommandType command) {
        this.entityData.set(CURRENT_COMMAND, (command == null ? NpcCommandType.NONE : command).name());
    }

    public BlockPos getCommandTarget() {
        return this.entityData.get(COMMAND_TARGET);
    }

    public void setCommandTarget(BlockPos target) {
        this.entityData.set(COMMAND_TARGET, target == null ? BlockPos.ZERO : target);
    }

    public void setMoveCommand(BlockPos target) {
        setCommandTarget(target);
        setCurrentCommand(NpcCommandType.MOVE);
    }

    public void setAttackCommand(LivingEntity target) {
        if (target == null || !target.isAlive() || target instanceof Player player && player.isCreative()) {
            return;
        }
        setTarget(target);
        setCurrentCommand(NpcCommandType.ATTACK);
    }

    public void clearCommand() {
        setCurrentCommand(NpcCommandType.NONE);
        setCommandTarget(BlockPos.ZERO);
        setTarget(null);
    }

    public void assignCombatGroupFormation(PlayerOwnedNpcEntity commander, double lateralOffset, double rearOffset) {
        if (commander == null) {
            return;
        }
        this.combatGroupCommanderId = commander.getUUID();
        this.combatGroupOffset = new Vec3(lateralOffset, 0.0D, rearOffset);
        this.combatGroupRefreshTime = level().getGameTime();
    }

    public boolean canJoinCombatGroup(PlayerOwnedNpcEntity commander) {
        if (commander == null || commander == this) {
            return false;
        }
        Optional<PlayerOwnedNpcEntity> currentCommander = getCombatGroupCommander();
        return currentCommander.isEmpty() || currentCommander.get() == commander;
    }

    public Optional<PlayerOwnedNpcEntity> getCombatGroupCommander() {
        if (combatGroupCommanderId == null || level().isClientSide
                || level().getGameTime() - combatGroupRefreshTime > 40L) {
            return Optional.empty();
        }
        Entity entity = ((net.minecraft.server.level.ServerLevel) level()).getEntity(combatGroupCommanderId);
        if (!(entity instanceof PlayerOwnedNpcEntity commander) || !commander.isAlive()
                || !getOwner().equals(commander.getOwner())
                || !CommandBatonItem.isCombatGroupMode(commander.getMainHandItem())
                || !(commander instanceof CombatNpcEntity || commander instanceof SiegeEngineerNpcEntity)
                || !CommandBatonItem.containsCombatGroupNpc(commander.getMainHandItem(), getUUID())) {
            return Optional.empty();
        }
        return Optional.of(commander);
    }

    public Optional<Vec3> getCombatGroupFormationPosition() {
        return getCombatGroupCommander().map(commander -> {
            double yaw = Math.toRadians(commander.getYRot());
            Vec3 right = new Vec3(Math.cos(yaw), 0.0D, Math.sin(yaw));
            Vec3 rear = new Vec3(Math.sin(yaw), 0.0D, -Math.cos(yaw));
            return commander.position()
                    .add(right.scale(combatGroupOffset.x))
                    .add(rear.scale(combatGroupOffset.z));
        });
    }

    public boolean isCombatGroupCommander() {
        return (this instanceof CombatNpcEntity || this instanceof SiegeEngineerNpcEntity)
                && CommandBatonItem.isCombatGroupMode(getMainHandItem());
    }

    public boolean shouldFollowCombatGroupFormation() {
        LivingEntity target = getTarget();
        return getCurrentCommand() == NpcCommandType.NONE
                && !isGettingFood()
                && (target == null || !target.isAlive())
                && getCombatGroupCommander().isPresent();
    }

    public boolean hasHome() {
        return this.entityData.get(HOME_SET);
    }

    public BlockPos getHomePos() {
        return this.entityData.get(HOME_POS);
    }

    public void setHome(BlockPos pos) {
        this.entityData.set(HOME_SET, true);
        this.entityData.set(HOME_POS, pos == null ? blockPosition() : pos);
    }

    public void clearHome() {
        this.entityData.set(HOME_SET, false);
        this.entityData.set(HOME_POS, BlockPos.ZERO);
    }

    public ItemStack getOrdersStack() {
        return this.entityData.get(ORDERS_STACK);
    }

    public void setOrdersStack(ItemStack stack) {
        this.entityData.set(ORDERS_STACK, stack == null ? ItemStack.EMPTY : stack.copy());
    }

    public ItemStack getUpkeepStack() {
        return this.entityData.get(UPKEEP_STACK);
    }

    public void setUpkeepStack(ItemStack stack) {
        this.entityData.set(UPKEEP_STACK, stack == null ? ItemStack.EMPTY : stack.copy());
    }

    public ItemStack getFoodStack() {
        return this.entityData.get(FOOD_STACK);
    }

    public void setFoodStack(ItemStack stack) {
        if (stack == null || stack.isEmpty() || foodValue(stack) <= 0) {
            this.entityData.set(FOOD_STACK, ItemStack.EMPTY);
            return;
        }
        ItemStack stored = stack.copy();
        stored.setCount(Math.min(stored.getCount(), 64));
        this.entityData.set(FOOD_STACK, stored);
    }

    public int getFoodRemaining() {
        return this.entityData.get(FOOD_REMAINING);
    }

    /** Client-visible state used by the NPC overhead status renderer. */
    public boolean isGettingFood() {
        return this.entityData.get(GETTING_FOOD);
    }

    private void setGettingFood(boolean gettingFood) {
        this.entityData.set(GETTING_FOOD, gettingFood);
    }

    public void setFoodRemaining(int amount) {
        this.entityData.set(FOOD_REMAINING, Math.max(0, amount));
    }

    /** Mirrors the 1.12 food duration formula and its default overrides. */
    public static int foodValue(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return 0;
        }
        if (stack.is(Items.ROTTEN_FLESH) || stack.is(Items.POISONOUS_POTATO) || stack.is(Items.SPIDER_EYE)) {
            return 0;
        }
        if (stack.is(Items.APPLE)) {
            return 3000;
        }
        if (stack.is(Items.MUSHROOM_STEW)) {
            return 4500;
        }
        FoodProperties food = stack.getFoodProperties(null);
        if (food == null) {
            return 0;
        }
        int nutrition = food.getNutrition();
        return Math.max(0, (nutrition + nutrition * (int) (food.getSaturationModifier() * 2.0F)) * 350);
    }

    protected boolean tryAcceptFood(Player player, InteractionHand hand) {
        ItemStack offered = player.getItemInHand(hand);
        int value = foodValue(offered);
        UpkeepOrderData.UpkeepEntry entry = UpkeepOrderData.getEntry(getUpkeepStack()).orElse(null);
        int target = entry == null ? UpkeepOrderData.DEFAULT_UPKEEP_AMOUNT : entry.upkeepAmount();
        if (value <= 0 || getFoodRemaining() >= target) {
            return false;
        }
        if (!level().isClientSide && !player.getAbilities().instabuild) {
            offered.shrink(1);
        }
        setFoodRemaining(getFoodRemaining() + value);
        setGettingFood(true);
        return true;
    }

    public boolean withdrawFood(IItemHandler handler) {
        UpkeepOrderData.UpkeepEntry entry = UpkeepOrderData.getEntry(getUpkeepStack()).orElse(null);
        int target = entry == null ? UpkeepOrderData.DEFAULT_UPKEEP_AMOUNT : entry.upkeepAmount();
        int needed = target - getFoodRemaining();
        if (needed <= 0 || handler == null) {
            return getFoodRemaining() >= target;
        }
        ItemStack requestedFood = entry == null ? ItemStack.EMPTY : UpkeepOrderData.getFoodTarget(getUpkeepStack());
        ItemStack storedFood = getFoodStack();
        if (!requestedFood.isEmpty() && !storedFood.isEmpty()
                && !ItemStack.isSameItemSameTags(requestedFood, storedFood)) {
            return false;
        }
        int gained = 0;
        for (int slot = 0; slot < handler.getSlots() && gained < needed; slot++) {
            ItemStack stack = handler.getStackInSlot(slot);
            if (foodValue(stack) <= 0) {
                continue;
            }
            if (!requestedFood.isEmpty() && !ItemStack.isSameItemSameTags(requestedFood, stack)) {
                continue;
            }
            int maxCount = requestedFood.isEmpty() ? 1 : requestedFood.getCount();
            ItemStack removed = handler.extractItem(slot, Math.min(maxCount, stack.getCount()), false);
            if (!removed.isEmpty()) {
                int value = foodValue(removed);
                int consumeCount = Math.min(removed.getCount(), Math.max(1, (int) Math.ceil((double) needed / Math.max(1, value))));
                gained += value * consumeCount;
                if (removed.getCount() > consumeCount) {
                    storeFood(removed.copyWithCount(removed.getCount() - consumeCount));
                }
            }
        }
        if (gained > 0) {
            setFoodRemaining(getFoodRemaining() + gained);
        }
        return gained > 0;
    }

    private void storeFood(ItemStack food) {
        if (food.isEmpty() || foodValue(food) <= 0) {
            return;
        }
        ItemStack current = getFoodStack();
        if (current.isEmpty()) {
            setFoodStack(food);
        } else if (ItemStack.isSameItemSameTags(current, food)) {
            current.grow(Math.min(food.getCount(), 64 - current.getCount()));
            setFoodStack(current);
        }
    }

    private void updateFoodSupply() {
        if (level().isClientSide || isSleeping()) {
            return;
        }
        if (getFoodRemaining() > 0) {
            setFoodRemaining(getFoodRemaining() - 1);
        }
        if (getFoodRemaining() <= 0 && consumeFoodStack()) {
            return;
        }
        UpkeepOrderData.UpkeepEntry entry = UpkeepOrderData.getEntry(getUpkeepStack()).orElse(null);
        BlockPos supplyPos = entry == null ? (hasTownHall() ? getTownHallPos() : null) : entry.pos();
        int target = entry == null ? UpkeepOrderData.DEFAULT_UPKEEP_AMOUNT : entry.upkeepAmount();
        if (getFoodRemaining() <= 0 && supplyPos != null && isSameSupplyDimension(entry)) {
            setGettingFood(true);
        }
        if (!isGettingFood() || supplyPos == null || !isSameSupplyDimension(entry)) {
            return;
        }
        if (getFoodRemaining() >= target) {
            setGettingFood(false);
            getNavigation().stop();
            return;
        }
        double distance = distanceToSqr(supplyPos.getX() + 0.5D, supplyPos.getY() + 0.5D, supplyPos.getZ() + 0.5D);
        if (distance > FOOD_ACTION_RANGE * FOOD_ACTION_RANGE) {
            getNavigation().moveTo(supplyPos.getX() + 0.5D, supplyPos.getY() + 0.5D, supplyPos.getZ() + 0.5D, playerWalkNavigationSpeed());
            getLookControl().setLookAt(supplyPos.getX() + 0.5D, supplyPos.getY() + 0.5D, supplyPos.getZ() + 0.5D);
            return;
        }
        BlockEntity blockEntity = level().getBlockEntity(supplyPos);
        Direction side = entry == null ? Direction.DOWN : entry.side();
        if (blockEntity instanceof TownHallBlockEntity townHall) {
            ItemStack removed = townHall.extractFoodLike(1);
            if (!removed.isEmpty()) {
                setFoodRemaining(getFoodRemaining() + foodValue(removed));
            }
        } else if (blockEntity != null) {
            blockEntity.getCapability(ForgeCapabilities.ITEM_HANDLER, side).ifPresent(this::withdrawFood);
        }
    }

    private boolean consumeFoodStack() {
        ItemStack food = getFoodStack();
        if (food.isEmpty()) {
            return false;
        }
        int value = foodValue(food);
        if (value <= 0) {
            setFoodStack(ItemStack.EMPTY);
            return false;
        }
        ItemStack remaining = food.copy();
        remaining.shrink(1);
        setFoodStack(remaining);
        setFoodRemaining(value);
        return true;
    }

    private boolean isSameSupplyDimension(UpkeepOrderData.UpkeepEntry entry) {
        return entry == null || entry.dimension().isEmpty()
                || entry.dimension().equals(level().dimension().location().toString());
    }

    public boolean hasTownHall() {
        return this.entityData.get(TOWN_HALL_SET);
    }

    public BlockPos getTownHallPos() {
        return this.entityData.get(TOWN_HALL_POS);
    }

    public void handleTownHallBroadcast(BlockPos pos) {
        if (pos == null) {
            return;
        }
        if (!hasTownHall() || closerThanCurrentTownHall(pos)) {
            this.entityData.set(TOWN_HALL_SET, true);
            this.entityData.set(TOWN_HALL_POS, pos.immutable());
        }
    }

    public void clearTownHall() {
        this.entityData.set(TOWN_HALL_SET, false);
        this.entityData.set(TOWN_HALL_POS, BlockPos.ZERO);
    }

    @Override
    public void aiStep() {
        if (isGuiInteractionPaused()) {
            freezeForGui();
            return;
        }
        super.aiStep();
        updateOwnedMountedMovement();
    }

    @Override
    public double getMyRidingOffset() {
        if (getVehicle() instanceof Mob) {
            return super.getMyRidingOffset() - 0.45D;
        }
        return super.getMyRidingOffset();
    }

    @Override
    public void die(DamageSource damageSource) {
        recordTownHallDeath(damageSource);
        super.die(damageSource);
    }

    private boolean closerThanCurrentTownHall(BlockPos pos) {
        BlockPos current = getTownHallPos();
        if (BlockPos.ZERO.equals(current)) {
            return true;
        }
        return distanceToSqr(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D)
                < distanceToSqr(current.getX() + 0.5D, current.getY() + 0.5D, current.getZ() + 0.5D);
    }

    private void recordTownHallDeath(DamageSource damageSource) {
        if (level().isClientSide || !hasTownHall()) {
            return;
        }
        if (level().getBlockEntity(getTownHallPos()) instanceof TownHallBlockEntity townHall) {
            townHall.recordNpcDeath(this, damageSource);
        } else {
            clearTownHall();
        }
    }

    private void updateOwnedMountedMovement() {
        Entity vehicle = getVehicle();
        if (shouldFollowCombatGroupFormation()) {
            Optional<Vec3> formationPosition = getCombatGroupFormationPosition();
            if (formationPosition.isPresent()) {
                Vec3 destination = formationPosition.get();
                if (vehicle instanceof ChestPushcartEntity cart) {
                    driveCombatGroupCart(cart, destination);
                    return;
                }
                if (vehicle instanceof Mob mount && mount.position().distanceToSqr(destination) > 2.25D) {
                    driveMountToward(mount, destination);
                } else if (vehicle instanceof Mob mount) {
                    stopMount(mount, 0.5D);
                }
                if (vehicle instanceof Mob) {
                    return;
                }
            }
        }
        if (!(vehicle instanceof Mob mount)) {
            return;
        }
        if (usesCustomMountedMovement()) {
            return;
        }
        LivingEntity target = getTarget();
        if (target != null && target.isAlive()) {
            double stopDistance = "archer".equals(getNpcSubtype()) ? 12.0D : 2.5D;
            if (mount.distanceToSqr(target) > stopDistance * stopDistance) {
                driveMountToward(mount, target.position());
            } else {
                stopMount(mount, 0.55D);
                faceMountedTarget(mount, target.position());
            }
            return;
        }
        if (getCurrentCommand() == NpcCommandType.MOVE) {
            BlockPos targetPos = getCommandTarget();
            if (!BlockPos.ZERO.equals(targetPos)) {
                Vec3 destination = Vec3.atBottomCenterOf(targetPos);
                if (mount.distanceToSqr(destination) > 2.0D * 2.0D) {
                    driveMountToward(mount, destination);
                } else {
                    stopMount(mount, 0.4D);
                    clearCommand();
                }
                return;
            }
        }
        if (shouldSkipIdleMountedStop()) {
            return;
        }
        stopMount(mount, 0.4D);
    }

    private void driveCombatGroupCart(ChestPushcartEntity cart, Vec3 destination) {
        Vec3 delta = destination.subtract(cart.position());
        if (delta.horizontalDistanceSqr() <= 2.25D) {
            cart.setVehicleInput(0.0F, 0.0F);
            return;
        }
        float desiredYaw = (float) Math.toDegrees(Math.atan2(-delta.x, delta.z));
        float yawError = Mth.wrapDegrees(desiredYaw - cart.getYRot());
        float turn = Mth.clamp(-yawError / 28.0F, -1.0F, 1.0F);
        float forward = Math.abs(yawError) > 75.0F ? 0.2F : 1.0F;
        cart.setVehicleInput(forward, turn);
    }

    protected boolean shouldSkipIdleMountedStop() {
        return false;
    }

    protected boolean usesCustomMountedMovement() {
        return false;
    }

    private void driveMountToward(Mob mount, Vec3 destination) {
        Vec3 delta = destination.subtract(mount.position());
        Vec3 horizontal = new Vec3(delta.x, 0.0D, delta.z);
        if (horizontal.lengthSqr() < 0.0001D) {
            return;
        }
        double speed = 0.22D;
        var speedAttribute = mount.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speedAttribute != null) {
            speed = Math.max(speed, speedAttribute.getValue() * 0.65D);
        }
        Vec3 direction = horizontal.normalize();
        Vec3 current = mount.getDeltaMovement();
        mount.setDeltaMovement(direction.x * speed, current.y, direction.z * speed);
        mount.getNavigation().stop();
        faceDirection(mount, direction);
    }

    private void stopMount(Mob mount, double damping) {
        mount.getNavigation().stop();
        mount.setDeltaMovement(mount.getDeltaMovement().multiply(damping, 1.0D, damping));
    }

    private void faceMountedTarget(Mob mount, Vec3 destination) {
        Vec3 delta = destination.subtract(mount.position());
        Vec3 horizontal = new Vec3(delta.x, 0.0D, delta.z);
        if (horizontal.lengthSqr() >= 0.0001D) {
            faceDirection(mount, horizontal.normalize());
        }
    }

    private void faceDirection(Mob mount, Vec3 direction) {
        float yaw = (float) (Math.atan2(direction.z, direction.x) * 57.2957763671875D) - 90.0F;
        mount.setYRot(yaw);
        mount.setYBodyRot(yaw);
        mount.setYHeadRot(yaw);
        setYRot(yaw);
        setYBodyRot(yaw);
        setYHeadRot(yaw);
    }

    private static NpcCommandType parseCommand(String name) {
        try {
            return NpcCommandType.valueOf(name);
        } catch (IllegalArgumentException ignored) {
            return NpcCommandType.NONE;
        }
    }
}
