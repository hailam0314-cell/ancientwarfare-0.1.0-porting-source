package net.shadowmage.ancientwarfare.core.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.shadowmage.ancientwarfare.core.common.platform.AWCorePlatform;
import net.shadowmage.ancientwarfare.core.common.npc.NpcCommandType;
import net.shadowmage.ancientwarfare.core.common.npc.NpcWorkType;
import net.shadowmage.ancientwarfare.core.common.npc.WorkerProfessionResolver;
import net.shadowmage.ancientwarfare.core.common.npc.WorkOrderData;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreIds;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreRegistryAccess;
import net.shadowmage.ancientwarfare.core.common.worksite.WorkSite;
import net.shadowmage.ancientwarfare.core.common.worksite.WorkSites;
import net.shadowmage.ancientwarfare.core.common.worksite.WorkerAccess;
import net.shadowmage.ancientwarfare.core.item.CommandBatonItem;
import net.shadowmage.ancientwarfare.core.menu.NpcInventoryMenu;

import java.util.EnumSet;
import java.util.Optional;
import java.util.UUID;

public class WorkerNpcEntity extends PlayerOwnedNpcEntity implements WorkerAccess {
    private static final EntityDataAccessor<String> WORK_STATE = SynchedEntityData.defineId(WorkerNpcEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Optional<UUID>> FOLLOW_TARGET = SynchedEntityData.defineId(WorkerNpcEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final String DEFAULT_WORK_STATE = "idle";
    private static final String FOLLOW_WORK_STATE = "follow";
    private static final String MOVE_TO_WORK_STATE = "moving_to_work";
    private static final String WORKING_STATE = "working";
    private static final String NO_WORK_SITE_STATE = "no_work_site";
    private static final String NO_WORK_STATE = "no_work";
    private static final String TAG_WORK_STATE = "WorkState";
    private static final String TAG_FOLLOW_TARGET = "FollowTarget";
    private static final String TAG_WORK_ORDER_INDEX = "WorkOrderIndex";
    private static final String TAG_WORK_TICKS_AT_SITE = "WorkTicksAtSite";

    private int workOrderIndex;
    private int workTicksAtSite;
    private BlockPos sleepBed;

    public WorkerNpcEntity(EntityType<? extends WorkerNpcEntity> entityType, Level level) {
        super(entityType, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.25D)
                .add(Attributes.FOLLOW_RANGE, 24.0D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new SleepGoal(this, 1.0D));
        this.goalSelector.addGoal(2, new MoveToCommandGoal(this, 1.0D, 2.0D));
        this.goalSelector.addGoal(3, new FollowAssignedPlayerGoal(this, 1.0D, 3.0F, 10.0F));
        this.goalSelector.addGoal(4, new WorkOrderGoal(this, 1.0D, 2.0D));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8D));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(WORK_STATE, DEFAULT_WORK_STATE);
        this.entityData.define(FOLLOW_TARGET, Optional.empty());
    }

    @Override
    public void tick() {
        if (!level().isClientSide) {
            migrateLegacyOrderState();
            if (isNoAi() && !isGuiInteractionPaused()) {
                setNoAi(false);
            }
        }
        super.tick();
    }

    private void migrateLegacyOrderState() {
        if (AWCoreRegistryAccess.is(getOrdersStack(), AWCoreIds.WORK_ORDER)) {
            return;
        }
        if (AWCoreRegistryAccess.is(getUpkeepStack(), AWCoreIds.WORK_ORDER)) {
            ItemStack legacyOrder = getUpkeepStack().copy();
            super.setOrdersStack(legacyOrder);
            super.setUpkeepStack(ItemStack.EMPTY);
            resetWorkOrderProgress();
            if (getCurrentCommand() != NpcCommandType.NONE) {
                clearCommand();
                setFollowTarget(null);
            }
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString(TAG_WORK_STATE, getWorkState());
        tag.putInt(TAG_WORK_ORDER_INDEX, workOrderIndex);
        tag.putInt(TAG_WORK_TICKS_AT_SITE, workTicksAtSite);
        getFollowTarget().ifPresent(uuid -> tag.putUUID(TAG_FOLLOW_TARGET, uuid));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        // Migrate NPCs saved while the old GUI pause implementation used the
        // persistent vanilla NoAI flag.
        if (tag.getBoolean("NoAI")) {
            setNoAi(false);
        }
        setWorkState(tag.getString(TAG_WORK_STATE));
        workOrderIndex = tag.getInt(TAG_WORK_ORDER_INDEX);
        workTicksAtSite = tag.getInt(TAG_WORK_TICKS_AT_SITE);
        if (tag.hasUUID(TAG_FOLLOW_TARGET)) {
            setFollowTarget(tag.getUUID(TAG_FOLLOW_TARGET));
        }
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (tryAcceptFood(player, hand)) {
            return InteractionResult.sidedSuccess(this.level().isClientSide);
        }
        if (player.getItemInHand(hand).getItem() instanceof CommandBatonItem) {
            if (!this.level().isClientSide && hasCommandPermission(player)) {
                CommandBatonItem.toggleNpcSelection(player.getItemInHand(hand), player, this);
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide);
        }
        if (!this.level().isClientSide) {
            if (hasCommandPermission(player)) {
                AWCorePlatform.openMenu(player, new SimpleMenuProvider(
                        (containerId, inventory, openedPlayer) -> new NpcInventoryMenu(containerId, inventory, this),
                        getDisplayName()),
                        buffer -> buffer.writeInt(getId()));
            }
        }
        return InteractionResult.sidedSuccess(this.level().isClientSide);
    }

    public void toggleFollow(Player player) {
        if (getCurrentCommand() == NpcCommandType.FOLLOW) {
            setCurrentCommand(NpcCommandType.NONE);
            setWorkState(DEFAULT_WORK_STATE);
            setFollowTarget(null);
        } else {
            setCurrentCommand(NpcCommandType.FOLLOW);
            setWorkState(FOLLOW_WORK_STATE);
            setFollowTarget(player.getUUID());
        }
        player.displayClientMessage(this.getDisplayName().copy().append(": ").append(getWorkState()), true);
    }

    public String getWorkState() {
        return this.entityData.get(WORK_STATE);
    }

    public boolean isWorkingAnimation() {
        String state = getWorkState();
        return "working".equals(state);
    }

    public void setWorkState(String workState) {
        this.entityData.set(WORK_STATE, workState == null || workState.isBlank() ? DEFAULT_WORK_STATE : workState);
    }

    public Optional<UUID> getFollowTarget() {
        return this.entityData.get(FOLLOW_TARGET);
    }

    public void setFollowTarget(UUID followTarget) {
        this.entityData.set(FOLLOW_TARGET, Optional.ofNullable(followTarget));
    }

    @Override
    public void setOrdersStack(ItemStack stack) {
        super.setOrdersStack(stack);
        resetWorkOrderProgress();
        if (AWCoreRegistryAccess.is(stack, AWCoreIds.WORK_ORDER)
                && getCurrentCommand() != NpcCommandType.NONE) {
            clearCommand();
            setFollowTarget(null);
        }
    }

    @Override
    public void setUpkeepStack(ItemStack stack) {
        // Older GUI builds exposed the two order slots in reverse. Migrate a
        // misplaced work order when the NPC is loaded or its slot is updated.
        if (AWCoreRegistryAccess.is(stack, AWCoreIds.WORK_ORDER)) {
            super.setOrdersStack(stack);
            super.setUpkeepStack(ItemStack.EMPTY);
            resetWorkOrderProgress();
            if (getCurrentCommand() != NpcCommandType.NONE) {
                clearCommand();
                setFollowTarget(null);
            }
            return;
        }
        super.setUpkeepStack(stack);
    }

    public void resetWorkOrderProgress() {
        this.workOrderIndex = 0;
        this.workTicksAtSite = 0;
    }

    private boolean shouldSleepNow() {
        if (level().isClientSide || getCurrentCommand() != NpcCommandType.NONE || isGuiInteractionPaused()) {
            return false;
        }
        boolean nightShift = AWCoreRegistryAccess.is(getOrdersStack(), AWCoreIds.WORK_ORDER)
                && WorkOrderData.isNightShift(getOrdersStack());
        return nightShift ? !level().isNight() : level().isNight();
    }

    private boolean bedReservedByAnother(BlockPos bed) {
        AABB search = new AABB(bed).inflate(24.0D, 8.0D, 24.0D);
        for (WorkerNpcEntity other : level().getEntitiesOfClass(WorkerNpcEntity.class, search)) {
            if (other != this && bed.equals(other.sleepBed)) {
                return true;
            }
            if (other != this && other.isSleeping() && other.getSleepingPos().isPresent()
                    && bed.equals(other.getSleepingPos().get())) {
                return true;
            }
        }
        return false;
    }

    private BlockPos findAvailableBed(BlockPos center) {
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-16, -4, -16), center.offset(16, 4, 16))) {
            cursor.set(pos);
            BlockState state = level().getBlockState(cursor);
            if (state.getBlock() instanceof BedBlock && !bedReservedByAnother(cursor.immutable())) {
                return cursor.immutable();
            }
        }
        return null;
    }

    private static class SleepGoal extends Goal {
        private final WorkerNpcEntity worker;
        private final double speed;
        private BlockPos restCenter;
        private BlockPos targetBed;
        private boolean reachedCenter;

        private SleepGoal(WorkerNpcEntity worker, double speed) {
            this.worker = worker;
            this.speed = speed;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!worker.shouldSleepNow() || worker.isSleeping()) {
                return false;
            }
            restCenter = worker.hasHome() ? worker.getHomePos() : worker.blockPosition();
            reachedCenter = worker.distanceToSqr(restCenter.getX() + 0.5D, restCenter.getY() + 0.5D, restCenter.getZ() + 0.5D) <= 9.0D;
            targetBed = null;
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            return worker.shouldSleepNow() && !worker.isSleeping();
        }

        @Override
        public void tick() {
            if (!reachedCenter) {
                worker.getLookControl().setLookAt(restCenter.getX() + 0.5D, restCenter.getY() + 0.5D, restCenter.getZ() + 0.5D);
                worker.getNavigation().moveTo(restCenter.getX() + 0.5D, restCenter.getY() + 0.5D, restCenter.getZ() + 0.5D, worker.playerWalkNavigationSpeed());
                reachedCenter = worker.distanceToSqr(restCenter.getX() + 0.5D, restCenter.getY() + 0.5D, restCenter.getZ() + 0.5D) <= 9.0D;
                return;
            }
            worker.getNavigation().stop();
            if (targetBed == null) {
                targetBed = worker.findAvailableBed(restCenter);
                worker.sleepBed = targetBed;
                if (targetBed == null) {
                    worker.setWorkState("sleeping_no_bed");
                    return;
                }
            }
            double distance = worker.distanceToSqr(targetBed.getX() + 0.5D, targetBed.getY() + 0.5D, targetBed.getZ() + 0.5D);
            if (distance > 4.0D) {
                worker.getLookControl().setLookAt(targetBed.getX() + 0.5D, targetBed.getY() + 0.5D, targetBed.getZ() + 0.5D);
                worker.getNavigation().moveTo(targetBed.getX() + 0.5D, targetBed.getY() + 0.5D, targetBed.getZ() + 0.5D, worker.playerWalkNavigationSpeed());
                return;
            }
            if (worker.level().getBlockState(targetBed).getBlock() instanceof BedBlock) {
                worker.startSleeping(targetBed);
                worker.setWorkState("sleeping");
            } else {
                targetBed = null;
                worker.sleepBed = null;
            }
        }

        @Override
        public void stop() {
            if (worker.isSleeping()) {
                worker.stopSleeping();
            }
            worker.sleepBed = null;
            worker.getNavigation().stop();
            if (worker.getCurrentCommand() == NpcCommandType.NONE) {
                worker.setWorkState(DEFAULT_WORK_STATE);
            }
            targetBed = null;
            restCenter = null;
        }
    }

    public NpcWorkType getWorkType() {
        return WorkerProfessionResolver.workTypeFor(getMainHandItem());
    }

    @Override
    public String getNpcSubtype() {
        return WorkerProfessionResolver.subtypeFor(getMainHandItem());
    }

    @Override
    public Component getTypeName() {
        return Component.translatable("entity.ancientwarfare.worker." + getNpcSubtype());
    }

    @Override
    public float getWorkEffectiveness(NpcWorkType type) {
        return canWorkAt(type) ? 1.0F : 0.0F;
    }

    @Override
    public boolean canWorkAt(NpcWorkType type) {
        NpcWorkType ownType = getWorkType();
        return type != null && type != NpcWorkType.NONE && type == ownType;
    }

    @Override
    public double getWorkRangeSq() {
        return 4.0D;
    }

    private static class FollowAssignedPlayerGoal extends Goal {
        private final WorkerNpcEntity worker;
        private final double speedModifier;
        private final float stopDistance;
        private final float startDistance;
        private Player target;

        private FollowAssignedPlayerGoal(WorkerNpcEntity worker, double speedModifier, float stopDistance, float startDistance) {
            this.worker = worker;
            this.speedModifier = speedModifier;
            this.stopDistance = stopDistance;
            this.startDistance = startDistance;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (this.worker.getCurrentCommand() != NpcCommandType.FOLLOW) {
                return false;
            }
            Optional<UUID> followTarget = this.worker.getFollowTarget();
            if (followTarget.isEmpty()) {
                return false;
            }
            Player player = this.worker.level().getPlayerByUUID(followTarget.get());
            if (player == null || player.isSpectator()) {
                return false;
            }
            this.target = player;
            return this.worker.distanceToSqr(player) > this.startDistance * this.startDistance;
        }

        @Override
        public boolean canContinueToUse() {
            return this.target != null
                    && this.worker.getCurrentCommand() == NpcCommandType.FOLLOW
                    && this.worker.distanceToSqr(this.target) > this.stopDistance * this.stopDistance;
        }

        @Override
        public void tick() {
            this.worker.getLookControl().setLookAt(this.target, 10.0F, this.worker.getMaxHeadXRot());
            this.worker.getNavigation().moveTo(this.target, this.worker.playerWalkNavigationSpeed());
        }

        @Override
        public void stop() {
            this.target = null;
            this.worker.getNavigation().stop();
        }
    }

    private static class MoveToCommandGoal extends Goal {
        private final WorkerNpcEntity worker;
        private final double speedModifier;
        private final double stopDistanceSq;
        private BlockPos target;

        private MoveToCommandGoal(WorkerNpcEntity worker, double speedModifier, double stopDistance) {
            this.worker = worker;
            this.speedModifier = speedModifier;
            this.stopDistanceSq = stopDistance * stopDistance;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (this.worker.getCurrentCommand() != NpcCommandType.MOVE) {
                return false;
            }
            this.target = this.worker.getCommandTarget();
            return !BlockPos.ZERO.equals(this.target) && distanceToTargetSq() > this.stopDistanceSq;
        }

        @Override
        public boolean canContinueToUse() {
            return this.worker.getCurrentCommand() == NpcCommandType.MOVE
                    && this.target != null
                    && distanceToTargetSq() > this.stopDistanceSq;
        }

        @Override
        public void tick() {
            this.worker.getLookControl().setLookAt(this.target.getX() + 0.5D, this.target.getY(), this.target.getZ() + 0.5D);
            this.worker.getNavigation().moveTo(this.target.getX() + 0.5D, this.target.getY(), this.target.getZ() + 0.5D, this.worker.playerWalkNavigationSpeed());
        }

        @Override
        public void stop() {
            if (this.worker.getCurrentCommand() == NpcCommandType.MOVE && this.target != null && distanceToTargetSq() <= this.stopDistanceSq) {
                this.worker.clearCommand();
                this.worker.setWorkState(DEFAULT_WORK_STATE);
            }
            this.target = null;
            this.worker.getNavigation().stop();
        }

        private double distanceToTargetSq() {
            return this.worker.distanceToSqr(this.target.getX() + 0.5D, this.target.getY(), this.target.getZ() + 0.5D);
        }
    }

    private static class WorkOrderGoal extends Goal {
        private static final int DEFAULT_WORK_TICKS = 10;
        private static final int INVALID_SITE_WAIT_TICKS = 40;
        private final WorkerNpcEntity worker;
        private final double speedModifier;
        private BlockPos target;

        private WorkOrderGoal(WorkerNpcEntity worker, double speedModifier, double stopDistance) {
            this.worker = worker;
            this.speedModifier = speedModifier;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (worker.getCurrentCommand() != NpcCommandType.NONE || !AWCoreRegistryAccess.is(worker.getOrdersStack(), AWCoreIds.WORK_ORDER)) {
                return false;
            }
            if (!WorkOrderData.matchesDimension(worker.getOrdersStack(), worker.level())) {
                worker.setWorkState(NO_WORK_STATE);
                return false;
            }
            if (!shouldWorkThisShift()) {
                worker.setWorkState(DEFAULT_WORK_STATE);
                return false;
            }
            return selectTarget();
        }

        @Override
        public boolean canContinueToUse() {
            if (worker.getCurrentCommand() != NpcCommandType.NONE
                    || !AWCoreRegistryAccess.is(worker.getOrdersStack(), AWCoreIds.WORK_ORDER)
                    || !WorkOrderData.matchesDimension(worker.getOrdersStack(), worker.level())
                    || !shouldWorkThisShift()
                    || !selectTarget()) {
                return false;
            }
            // End the current goal as soon as the worksite becomes idle. This
            // lets the goal selector retry it after a player, hopper, or pipe
            // removes items from a previously full output inventory.
            WorkSite site = target == null ? null : WorkSites.get(worker.level(), target).orElse(null);
            return site != null && worker.canWorkAt(site.getWorkType()) && site.hasWork();
        }

        @Override
        public void tick() {
            if (target == null) {
                return;
            }
            worker.getLookControl().setLookAt(target.getX() + 0.5D, target.getY(), target.getZ() + 0.5D);
            if (distanceToTargetSq() > worker.getWorkRangeSq()) {
                worker.workTicksAtSite = 0;
                worker.setWorkState(MOVE_TO_WORK_STATE);
                worker.getNavigation().moveTo(target.getX() + 0.5D, target.getY(), target.getZ() + 0.5D, worker.playerWalkNavigationSpeed());
                return;
            }

            worker.getNavigation().stop();
            WorkSite site = WorkSites.get(worker.level(), target).orElse(null);
            if (site == null || !worker.canWorkAt(site.getWorkType())) {
                worker.setWorkState(NO_WORK_SITE_STATE);
                worker.workTicksAtSite++;
                if (worker.workTicksAtSite >= INVALID_SITE_WAIT_TICKS) {
                    worker.workTicksAtSite = 0;
                    advanceToNextSite();
                }
                return;
            }
            if (!site.hasWork()) {
                // Keep the worker assigned to the site. Worksites such as the
                // tree farm can become temporarily idle while waiting for
                // input, a tree to grow, or a dropped item to arrive.
                worker.setWorkState(NO_WORK_STATE);
                worker.workTicksAtSite++;
                return;
            }

            worker.setWorkState(WORKING_STATE);
            worker.workTicksAtSite++;
            if (worker.tickCount % 10 == 0) {
                worker.swing(InteractionHand.MAIN_HAND);
            }
            if (worker.workTicksAtSite >= getTicksForCurrentSite()) {
                site.addEnergyFromWorker(worker);
                worker.workTicksAtSite = 0;
                advanceToNextSite();
            }
        }

        @Override
        public void stop() {
            target = null;
            worker.getNavigation().stop();
            if (worker.getCurrentCommand() == NpcCommandType.NONE) {
                worker.setWorkState(DEFAULT_WORK_STATE);
            }
        }

        private boolean selectTarget() {
            var entries = WorkOrderData.getWorkEntries(worker.getOrdersStack());
            if (entries.isEmpty()) {
                worker.resetWorkOrderProgress();
                return false;
            }
            String currentDimension = worker.level().dimension().location().toString();
            if (entries.stream().anyMatch(entry -> !entry.dimension().isEmpty() && !entry.dimension().equals(currentDimension))) {
                worker.setWorkState(NO_WORK_STATE);
                return false;
            }
            if (worker.workOrderIndex < 0 || worker.workOrderIndex >= entries.size()) {
                worker.workOrderIndex = 0;
                worker.workTicksAtSite = 0;
            }
            target = entries.get(worker.workOrderIndex).pos();
            return target != null;
        }

        private int getTicksForCurrentSite() {
            var entries = WorkOrderData.getWorkEntries(worker.getOrdersStack());
            if (worker.workOrderIndex < 0 || worker.workOrderIndex >= entries.size()) {
                return DEFAULT_WORK_TICKS;
            }
            int configuredTicks = entries.get(worker.workOrderIndex).workLength();
            return configuredTicks > 0 ? configuredTicks : DEFAULT_WORK_TICKS;
        }

        private void advanceToNextSite() {
            int size = WorkOrderData.getWorkEntries(worker.getOrdersStack()).size();
            if (size <= 0) {
                worker.resetWorkOrderProgress();
                return;
            }
            worker.workOrderIndex = (worker.workOrderIndex + 1) % size;
            selectTarget();
        }

        private boolean shouldWorkThisShift() {
            boolean nightShift = WorkOrderData.isNightShift(worker.getOrdersStack());
            return nightShift == worker.level().isNight();
        }

        private double distanceToTargetSq() {
            return worker.distanceToSqr(target.getX() + 0.5D, target.getY(), target.getZ() + 0.5D);
        }
    }
}
