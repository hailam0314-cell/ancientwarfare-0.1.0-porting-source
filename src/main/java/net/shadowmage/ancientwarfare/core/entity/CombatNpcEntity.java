package net.shadowmage.ancientwarfare.core.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Items;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.shadowmage.ancientwarfare.core.common.npc.CombatProfessionResolver;
import net.shadowmage.ancientwarfare.core.common.npc.CombatOrderData;
import net.shadowmage.ancientwarfare.core.common.npc.NpcCommandType;
import net.shadowmage.ancientwarfare.core.common.npc.NpcDefinitionRegistry;
import net.shadowmage.ancientwarfare.core.common.npc.NpcShielding;
import net.shadowmage.ancientwarfare.core.common.platform.AWCorePlatform;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreIds;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreRegistryAccess;
import net.shadowmage.ancientwarfare.core.item.CommandBatonItem;
import net.shadowmage.ancientwarfare.core.item.NpcWeaponItem;
import net.shadowmage.ancientwarfare.core.menu.NpcInventoryMenu;

import java.util.EnumSet;
import java.util.List;

public class CombatNpcEntity extends PlayerOwnedNpcEntity implements RangedAttackMob {
    private static final double MOUNT_CHARGE_SPEED = 0.45D;
    private static final double MOUNT_ATTACK_DISTANCE = 3.2D;
    private static final double MOUNT_PASS_DISTANCE = 10.0D;
    private static final int MOUNT_PASS_TICKS = 28;
    private static final int MOUNT_ATTACK_COOLDOWN = 14;
    private static final double MOUNTED_ARCHER_SPEED = 0.45D;
    private static final double MOUNTED_ARCHER_RADIUS = 14.0D;
    private static final double MOUNTED_ARCHER_MIN_RADIUS = 10.0D;
    private static final double MOUNTED_ARCHER_MAX_RADIUS = 18.0D;
    private int patrolIndex;
    private boolean patrolAtPoint;
    private int patrolTicksAtPoint;
    private boolean patrolDrivingMount;
    private Vec3 mountPassDestination;
    private int mountPassTicks;
    private int mountAttackCooldown;
    private boolean mountAttackedThisCharge;
    private boolean mountedArcherClockwise;
    private LivingEntity mountedArcherTarget;

    public CombatNpcEntity(EntityType<? extends CombatNpcEntity> entityType, Level level) {
        super(entityType, level);
        setNpcType(NpcDefinitionRegistry.COMBAT);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createMobAttributes()
                .add(Attributes.MAX_HEALTH, 24.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.27D)
                .add(Attributes.ATTACK_DAMAGE, 2.0D)
                .add(Attributes.FOLLOW_RANGE, 32.0D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new MoveToCommandGoal(this, 1.0D, 2.0D));
        this.goalSelector.addGoal(1, new ShieldDefenseGoal(this));
        this.goalSelector.addGoal(2, new CombatRangedAttackGoal(this));
        this.goalSelector.addGoal(2, new CombatMeleeAttackGoal(this, playerSprintNavigationSpeed(), true));
        this.goalSelector.addGoal(3, new CommanderAuraGoal(this));
        this.goalSelector.addGoal(3, new MedicHealGoal(this));
        this.goalSelector.addGoal(3, new CombatGroupFollowGoal(this));
        this.goalSelector.addGoal(4, new PatrolOrderGoal(this, 1.0D));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8D));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(
                this, FactionNpcEntity.class, 10, true, false, this::isHostileFactionNpc));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(
                this, Monster.class, 10, true, false, this::canAttackTarget));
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
        if (!this.level().isClientSide && hasCommandPermission(player)) {
            AWCorePlatform.openMenu(player, new SimpleMenuProvider(
                    (containerId, inventory, openedPlayer) -> new NpcInventoryMenu(containerId, inventory, this),
                    getDisplayName()),
                    buffer -> buffer.writeInt(getId()));
        }
        return InteractionResult.sidedSuccess(this.level().isClientSide);
    }

    @Override
    public String getNpcType() {
        return NpcDefinitionRegistry.COMBAT;
    }

    @Override
    public String getNpcSubtype() {
        return CombatProfessionResolver.subtypeFor(getMainHandItem(), getOffhandItem());
    }

    @Override
    public Component getTypeName() {
        return Component.translatable("entity.ancientwarfare.combat." + getNpcSubtype());
    }

    private boolean canAttackTarget(LivingEntity target) {
        return target != null && target.isAlive()
                && (!(target instanceof Player player) || !player.isCreative())
                && !(target instanceof PlayerOwnedNpcEntity);
    }

    private boolean isHostileFactionNpc(LivingEntity target) {
        return target instanceof FactionNpcEntity factionNpc && factionNpc.isHostileTowards(this);
    }

    private boolean isCommander() {
        return NpcDefinitionRegistry.COMMANDER.equals(getNpcSubtype());
    }

    private boolean isMedic() {
        return NpcDefinitionRegistry.MEDIC.equals(getNpcSubtype());
    }

    private boolean isRangedCombatant() {
        return getMainHandItem().getItem() instanceof BowItem || getMainHandItem().getItem() instanceof CrossbowItem;
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        if (isRangedCombatant()) {
            return false;
        }
        swing(InteractionHand.MAIN_HAND, true);
        return super.doHurtTarget(target);
    }

    @Override
    public void performRangedAttack(LivingEntity target, float velocity) {
        if (getMainHandItem().getItem() instanceof CrossbowItem) {
            performCrossbowAttack(target);
            return;
        }
        ItemStack projectileStack = getProjectile(getMainHandItem());
        AbstractArrow arrow = ProjectileUtil.getMobArrow(this, projectileStack, velocity);
        float projectileSpeed = calculateProjectileVelocity(target);
        Vec3 aim = NpcRangedAttackHelper.predictTargetPosition(this, target, projectileSpeed);
        double x = aim.x - getX();
        double y = aim.y - arrow.getY();
        double z = aim.z - getZ();
        double horizontal = Math.sqrt(x * x + z * z);
        arrow.shoot(x, y + horizontal * 0.2D, z, projectileSpeed, 14 - level().getDifficulty().getId() * 4);
        NpcRangedAttackHelper.configureBowArrow(this, arrow, velocity);
        playSound(SoundEvents.SKELETON_SHOOT, 1.0F, 1.0F / (getRandom().nextFloat() * 0.4F + 0.8F));
        level().addFreshEntity(arrow);
    }

    private void performCrossbowAttack(LivingEntity target) {
        ItemStack crossbow = getMainHandItem();
        ItemStack projectileStack = getProjectile(crossbow);
        if (projectileStack.isEmpty()) {
            projectileStack = new ItemStack(Items.ARROW);
        }
        Vec3 aim = NpcRangedAttackHelper.predictTargetPosition(this, target, 3.15D);
        double x = aim.x - getX();
        double y = aim.y - getEyeY();
        double z = aim.z - getZ();
        double horizontal = Math.sqrt(x * x + z * z);
        Vec3 direction = new Vec3(x, y + horizontal * 0.2D, z).normalize();
        int projectileCount = NpcRangedAttackHelper.crossbowProjectileCount(crossbow);
        for (int shot = 0; shot < projectileCount; shot++) {
            double angle = projectileCount == 1 ? 0.0D : (shot - 1) * Math.toRadians(10.0D);
            double cos = Math.cos(angle);
            double sin = Math.sin(angle);
            Vec3 shotDirection = new Vec3(direction.x * cos - direction.z * sin, direction.y,
                    direction.x * sin + direction.z * cos);
            AbstractArrow arrow = ProjectileUtil.getMobArrow(this, projectileStack, 1.0F);
            NpcRangedAttackHelper.configureCrossbowArrow(this, arrow, crossbow);
            arrow.shoot(shotDirection.x, shotDirection.y, shotDirection.z, 3.15F,
                    8 - level().getDifficulty().getId() * 2);
            level().addFreshEntity(arrow);
        }
        playSound(SoundEvents.CROSSBOW_SHOOT, 1.0F, 1.0F / (getRandom().nextFloat() * 0.4F + 0.8F));
    }

    private float calculateProjectileVelocity(LivingEntity target) {
        double dx = target.getX() - getX();
        double dz = target.getZ() - getZ();
        double distance = Math.sqrt(dx * dx + dz * dz);
        double height = target.getY(0.35D) - getY(0.9D);
        double gravity = 0.05D;
        double angle = Math.toRadians(35.0D);
        double cos = Math.cos(angle);
        double denominator = 2.0D * cos * cos * (distance * Math.tan(angle) - height);
        if (denominator <= 0.001D) {
            return 3.0F;
        }
        double speed = Math.sqrt(gravity * distance * distance / denominator);
        return (float) Math.max(1.6D, Math.min(4.0D, speed));
    }

    @Override
    public void addAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("PatrolIndex", patrolIndex);
        tag.putBoolean("PatrolAtPoint", patrolAtPoint);
        tag.putInt("PatrolTicksAtPoint", patrolTicksAtPoint);
    }

    @Override
    public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        patrolIndex = tag.getInt("PatrolIndex");
        patrolAtPoint = tag.getBoolean("PatrolAtPoint");
        patrolTicksAtPoint = tag.getInt("PatrolTicksAtPoint");
    }

    @Override
    protected boolean shouldSkipIdleMountedStop() {
        return patrolDrivingMount;
    }

    @Override
    protected boolean usesCustomMountedMovement() {
        return getVehicle() instanceof net.minecraft.world.entity.Mob;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (isCommander()) {
            CombatGroupController.tick(this);
        }
        tickOwnedCavalryCharge();
        tickOwnedMountedArcherOrbit();
    }

    private void tickOwnedCavalryCharge() {
        if (isRangedCombatant()) {
            return;
        }
        if (!(getVehicle() instanceof net.minecraft.world.entity.Mob mount)) {
            return;
        }
        LivingEntity target = getTarget();
        if (!validMountedTarget(target) && shouldFollowCombatGroupFormation()) {
            return;
        }
        if (!usesCustomMountedMovement() || !validMountedTarget(target)) {
            stopMountedCharge(mount);
            mountPassDestination = null;
            mountAttackedThisCharge = false;
            return;
        }
        if (mountAttackCooldown > 0) {
            mountAttackCooldown--;
        }
        getLookControl().setLookAt(target, 30.0F, 30.0F);
        if (mountPassDestination != null) {
            mountPassTicks--;
            driveMountedCharge(mount, mountPassDestination);
            if (mountPassTicks <= 0 || mount.position().distanceToSqr(mountPassDestination) < 3.0D) {
                mountPassDestination = null;
                mountAttackedThisCharge = false;
            }
            return;
        }
        if (mount.distanceToSqr(target) > MOUNT_ATTACK_DISTANCE * MOUNT_ATTACK_DISTANCE) {
            mountAttackedThisCharge = false;
            driveMountedCharge(mount, target.position());
            return;
        }
        if (!mountAttackedThisCharge && mountAttackCooldown <= 0) {
            swing(InteractionHand.MAIN_HAND);
            doHurtTarget(target);
            mountAttackedThisCharge = true;
            mountAttackCooldown = MOUNT_ATTACK_COOLDOWN;
            Vec3 direction = target.position().subtract(mount.position());
            Vec3 horizontal = new Vec3(direction.x, 0.0D, direction.z);
            horizontal = horizontal.lengthSqr() < 0.0001D ? new Vec3(0.0D, 0.0D, 1.0D) : horizontal.normalize();
            mountPassDestination = target.position().add(horizontal.scale(MOUNT_PASS_DISTANCE));
            mountPassTicks = MOUNT_PASS_TICKS;
        }
    }

    private void tickOwnedMountedArcherOrbit() {
        if (!isRangedCombatant() || !(getVehicle() instanceof net.minecraft.world.entity.Mob mount)) {
            mountedArcherTarget = null;
            return;
        }
        LivingEntity target = getTarget();
        if (!validMountedTarget(target) && shouldFollowCombatGroupFormation()) {
            return;
        }
        if (!validMountedTarget(target)) {
            mountedArcherTarget = null;
            mount.getNavigation().stop();
            mount.setDeltaMovement(mount.getDeltaMovement().multiply(0.45D, 1.0D, 0.45D));
            return;
        }
        if (mountedArcherTarget != target) {
            mountedArcherTarget = target;
            mountedArcherClockwise = getRandom().nextBoolean();
        }

        Vec3 offset = mount.position().subtract(target.position());
        Vec3 radial = new Vec3(offset.x, 0.0D, offset.z);
        double distance = radial.length();
        if (distance < 0.001D) {
            radial = new Vec3(1.0D, 0.0D, 0.0D);
            distance = 1.0D;
        } else {
            radial = radial.scale(1.0D / distance);
        }
        Vec3 tangent = mountedArcherClockwise
                ? new Vec3(-radial.z, 0.0D, radial.x)
                : new Vec3(radial.z, 0.0D, -radial.x);
        double correction = (MOUNTED_ARCHER_RADIUS - distance) * 0.12D;
        if (distance < MOUNTED_ARCHER_MIN_RADIUS) correction = 1.0D;
        if (distance > MOUNTED_ARCHER_MAX_RADIUS) correction = -1.0D;
        Vec3 direction = tangent.add(radial.scale(correction)).normalize();
        if (!NpcMovementSafety.canMoveSafely(mount, direction)) {
            mountedArcherClockwise = !mountedArcherClockwise;
            stopMountedCharge(mount);
            return;
        }
        var movement = mount.getAttribute(Attributes.MOVEMENT_SPEED);
        if (movement != null) {
            movement.setBaseValue(Math.max(movement.getBaseValue(), MOUNTED_ARCHER_SPEED));
        }
        Vec3 current = mount.getDeltaMovement();
        mount.setDeltaMovement(direction.x * MOUNTED_ARCHER_SPEED, current.y, direction.z * MOUNTED_ARCHER_SPEED);
        mount.getNavigation().stop();
        faceMountedDirection(mount, direction);
        faceRiderAtTarget(target);
    }

    private void faceMountedDirection(net.minecraft.world.entity.Mob mount, Vec3 direction) {
        float yaw = (float) (Math.atan2(direction.z, direction.x) * 57.2957763671875D) - 90.0F;
        mount.setYRot(yaw);
        mount.setYBodyRot(yaw);
        mount.setYHeadRot(yaw);
    }

    private void faceRiderAtTarget(LivingEntity target) {
        Vec3 direction = target.position().subtract(position());
        Vec3 horizontal = new Vec3(direction.x, 0.0D, direction.z);
        if (horizontal.lengthSqr() < 0.0001D) return;
        float yaw = (float) (Math.atan2(horizontal.z, horizontal.x) * 57.2957763671875D) - 90.0F;
        setYRot(yaw);
        setYBodyRot(yaw);
        setYHeadRot(yaw);
    }

    private boolean validMountedTarget(LivingEntity target) {
        return target != null && target.isAlive()
                && (!(target instanceof Player player) || !player.isCreative())
                && !(target instanceof PlayerOwnedNpcEntity);
    }

    private void driveMountedCharge(net.minecraft.world.entity.Mob mount, Vec3 destination) {
        Vec3 delta = destination.subtract(mount.position());
        Vec3 horizontal = new Vec3(delta.x, 0.0D, delta.z);
        if (horizontal.lengthSqr() < 0.0001D) {
            return;
        }
        Vec3 direction = horizontal.normalize();
        if (!NpcMovementSafety.canMoveSafely(mount, direction)) {
            stopMountedCharge(mount);
            mountPassDestination = null;
            return;
        }
        var movement = mount.getAttribute(Attributes.MOVEMENT_SPEED);
        if (movement != null) {
            movement.setBaseValue(Math.max(movement.getBaseValue(), MOUNT_CHARGE_SPEED));
        }
        Vec3 current = mount.getDeltaMovement();
        mount.setDeltaMovement(direction.x * MOUNT_CHARGE_SPEED, current.y, direction.z * MOUNT_CHARGE_SPEED);
        mount.getNavigation().stop();
        float yaw = (float) (Math.atan2(direction.z, direction.x) * 57.2957763671875D) - 90.0F;
        mount.setYRot(yaw);
        mount.setYBodyRot(yaw);
        mount.setYHeadRot(yaw);
        setYRot(yaw);
        setYBodyRot(yaw);
        setYHeadRot(yaw);
    }

    private void stopMountedCharge(net.minecraft.world.entity.Mob mount) {
        mount.getNavigation().stop();
        mount.setDeltaMovement(mount.getDeltaMovement().multiply(0.45D, 1.0D, 0.45D));
    }

    private static class CommanderAuraGoal extends Goal {
        private static final int INTERVAL_TICKS = 40;
        private static final int EFFECT_TICKS = 200;
        private final CombatNpcEntity commander;
        private int cooldown;

        private CommanderAuraGoal(CombatNpcEntity commander) {
            this.commander = commander;
        }

        @Override
        public boolean canUse() {
            if (!this.commander.isCommander()) {
                return false;
            }
            if (cooldown > 0) {
                cooldown--;
                return false;
            }
            return true;
        }

        @Override
        public void start() {
            cooldown = INTERVAL_TICKS;
            double range = 32.0D;
            var followRange = this.commander.getAttribute(Attributes.FOLLOW_RANGE);
            if (followRange != null) {
                range = followRange.getValue();
            }
            AABB box = this.commander.getBoundingBox().inflate(range, range / 2.0D, range);
            for (PlayerOwnedNpcEntity ally : this.commander.level().getEntitiesOfClass(PlayerOwnedNpcEntity.class, box, this::canBoost)) {
                ally.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, EFFECT_TICKS, 0, true, false));
                ally.addEffect(new MobEffectInstance(MobEffects.REGENERATION, EFFECT_TICKS, 0, true, false));
            }
        }

        private boolean canBoost(PlayerOwnedNpcEntity ally) {
            return ally != null
                    && ally.isAlive()
                    && ally != this.commander
                    && ally.getOwner().equals(this.commander.getOwner())
                    && !(ally instanceof CombatNpcEntity combat && combat.isCommander());
        }
    }

    private static class MedicHealGoal extends Goal {
        private static final int INTERVAL_TICKS = 40;
        private static final double SEARCH_RANGE = 8.0D;
        private static final double HEAL_RANGE_SQ = 6.0D * 6.0D;
        private final CombatNpcEntity medic;
        private int cooldown;
        private LivingEntity target;

        private MedicHealGoal(CombatNpcEntity medic) {
            this.medic = medic;
            this.setFlags(EnumSet.of(Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!this.medic.isMedic()) {
                return false;
            }
            if (this.cooldown > 0) {
                this.cooldown--;
                return false;
            }
            this.target = findWoundedAlly();
            return this.target != null;
        }

        @Override
        public boolean canContinueToUse() {
            return this.medic.isMedic()
                    && this.target != null
                    && this.target.isAlive()
                    && this.target.getHealth() < this.target.getMaxHealth()
                    && this.medic.distanceToSqr(this.target) <= SEARCH_RANGE * SEARCH_RANGE;
        }

        @Override
        public void start() {
            this.cooldown = INTERVAL_TICKS;
        }

        @Override
        public void tick() {
            if (this.target == null) {
                return;
            }
            this.medic.getLookControl().setLookAt(this.target);
            if (this.medic.distanceToSqr(this.target) > HEAL_RANGE_SQ) {
                this.medic.getNavigation().moveTo(this.target, this.medic.playerWalkNavigationSpeed());
                return;
            }
            this.medic.getNavigation().stop();
            this.target.heal(2.0F);
            this.medic.swing(InteractionHand.MAIN_HAND);
            this.cooldown = INTERVAL_TICKS;
            this.target = null;
        }

        @Override
        public void stop() {
            this.target = null;
        }

        private LivingEntity findWoundedAlly() {
            AABB box = this.medic.getBoundingBox().inflate(SEARCH_RANGE);
            return this.medic.level().getEntitiesOfClass(LivingEntity.class, box, this::canHeal)
                    .stream()
                    .min((first, second) -> Double.compare(this.medic.distanceToSqr(first), this.medic.distanceToSqr(second)))
                    .orElse(null);
        }

        private boolean canHeal(LivingEntity entity) {
            if (entity == null || !entity.isAlive() || entity == this.medic || entity.getHealth() >= entity.getMaxHealth()) {
                return false;
            }
            if (entity instanceof Player player) {
                return this.medic.getOwner().map(player.getUUID()::equals).orElse(false);
            }
            return entity instanceof PlayerOwnedNpcEntity ally
                    && ally.getOwner().isPresent()
                    && ally.getOwner().equals(this.medic.getOwner());
        }
    }

    private static class CombatMeleeAttackGoal extends MeleeAttackGoal {
        private final CombatNpcEntity npc;

        private CombatMeleeAttackGoal(CombatNpcEntity npc, double speedModifier, boolean followTargetEvenIfNotSeen) {
            super(npc, speedModifier, followTargetEvenIfNotSeen);
            this.npc = npc;
        }

        @Override
        public boolean canUse() {
            return !npc.isRangedCombatant() && super.canUse();
        }

        @Override
        public boolean canContinueToUse() {
            return !npc.isRangedCombatant() && super.canContinueToUse();
        }

        @Override
        protected double getAttackReachSqr(LivingEntity target) {
            ItemStack weapon = this.npc.getMainHandItem();
            if (weapon.getItem() instanceof NpcWeaponItem npcWeapon) {
                double reach = npcWeapon.reach();
                return reach * reach;
            }
            return super.getAttackReachSqr(target);
        }
    }

    private static class CombatRangedAttackGoal extends Goal {
        private static final double MAX_RANGE = 18.0D;
        private static final double MIN_RANGE = 8.0D;
        private static final int DRAW_TICKS = 20;
        private static final int COOLDOWN_TICKS = 30;
        private final CombatNpcEntity npc;
        private LivingEntity target;
        private int drawTicks;
        private int cooldown;
        private int retreatRepathTicks;
        private Vec3 retreatPosition;

        private CombatRangedAttackGoal(CombatNpcEntity npc) {
            this.npc = npc;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            target = npc.getTarget();
            return npc.isRangedCombatant() && validTarget();
        }

        @Override
        public boolean canContinueToUse() {
            return npc.isRangedCombatant() && npc.getTarget() == target && validTarget();
        }

        @Override
        public void tick() {
            target = npc.getTarget();
            if (!validTarget()) {
                stopUsingWeapon();
                return;
            }
            npc.getLookControl().setLookAt(target, 30.0F, 30.0F);
            double distanceSqr = npc.distanceToSqr(target);
            if (cooldown > 0) {
                cooldown--;
            }

            // Commit to a shot after drawing starts. A target closing into the
            // preferred range must not repeatedly reset the draw animation.
            if (npc.isUsingItem()) {
                if (distanceSqr < MIN_RANGE * MIN_RANGE) {
                    continueRetreating();
                } else {
                    clearRetreat();
                    npc.getNavigation().stop();
                }
                int requiredDrawTicks = npc.getMainHandItem().getItem() instanceof CrossbowItem
                        ? NpcRangedAttackHelper.crossbowChargeDuration(npc.getMainHandItem()) : DRAW_TICKS;
                if (++drawTicks >= requiredDrawTicks) {
                    npc.performRangedAttack(target, 1.0F);
                    stopUsingWeapon();
                    drawTicks = 0;
                    cooldown = COOLDOWN_TICKS;
                }
                return;
            }

            if (!npc.getSensing().hasLineOfSight(target)) {
                stopUsingWeapon();
                clearRetreat();
                drawTicks = 0;
                npc.getNavigation().moveTo(target, npc.playerSprintNavigationSpeed());
                return;
            }
            if (cooldown > 0 && distanceSqr < MIN_RANGE * MIN_RANGE) {
                stopUsingWeapon();
                drawTicks = 0;
                continueRetreating();
                return;
            }
            clearRetreat();
            npc.getNavigation().stop();
            if (cooldown <= 0) {
                npc.startUsingItem(InteractionHand.MAIN_HAND);
                drawTicks = 0;
            }
        }

        @Override
        public void stop() {
            stopUsingWeapon();
            npc.getNavigation().stop();
            target = null;
            drawTicks = 0;
            clearRetreat();
        }

        private boolean validTarget() {
            return target != null && target.isAlive()
                    && (!(target instanceof Player player) || !player.isCreative());
        }

        private void stopUsingWeapon() {
            if (npc.isUsingItem()) npc.stopUsingItem();
        }

        private void continueRetreating() {
            if (retreatRepathTicks > 0) {
                retreatRepathTicks--;
            }
            boolean reachedPoint = retreatPosition != null && npc.position().distanceToSqr(retreatPosition) < 2.25D;
            if (retreatPosition == null || retreatRepathTicks <= 0
                    || reachedPoint || npc.getNavigation().isDone()) {
                Vec3 candidate = DefaultRandomPos.getPosAway(npc, 10, 4, target.position());
                if (candidate == null) {
                    Vec3 away = npc.position().subtract(target.position());
                    if (away.horizontalDistanceSqr() < 0.0001D) {
                        return;
                    }
                    candidate = npc.position().add(away.normalize().scale(7.0D));
                }
                retreatPosition = candidate;
                retreatRepathTicks = 12;
                npc.getNavigation().moveTo(candidate.x, candidate.y, candidate.z, npc.playerSprintNavigationSpeed());
            }
        }

        private void clearRetreat() {
            retreatPosition = null;
            retreatRepathTicks = 0;
        }
    }

    private static class PatrolOrderGoal extends Goal {
        private static final int MAX_TICKS_AT_POINT = 50;
        private static final double STOP_DISTANCE_SQ = 2.0D * 2.0D;
        private final CombatNpcEntity npc;
        private final double speedModifier;
        private List<BlockPos> entries = List.of();

        private PatrolOrderGoal(CombatNpcEntity npc, double speedModifier) {
            this.npc = npc;
            this.speedModifier = speedModifier;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (npc.getCurrentCommand() != NpcCommandType.NONE || npc.getTarget() != null) {
                return false;
            }
            if (!AWCoreRegistryAccess.is(npc.getOrdersStack(), AWCoreIds.COMBAT_ORDER)
                    || !CombatOrderData.matchesDimension(npc.getOrdersStack(), npc.level())) {
                return false;
            }
            entries = CombatOrderData.getEntries(npc.getOrdersStack());
            if (entries.isEmpty()) {
                return false;
            }
            if (npc.patrolIndex >= entries.size()) {
                npc.patrolIndex = 0;
            }
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            return canUse();
        }

        @Override
        public void tick() {
            BlockPos pos = entries.get(npc.patrolIndex);
            double distance = npc.distanceToSqr(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);
            if (npc.patrolAtPoint) {
                npc.getNavigation().stop();
                npc.patrolTicksAtPoint++;
                if (npc.patrolTicksAtPoint > MAX_TICKS_AT_POINT) {
                    moveToNextPoint();
                }
                return;
            }
            if (distance > STOP_DISTANCE_SQ) {
                npc.getLookControl().setLookAt(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);
                if (npc.getVehicle() instanceof net.minecraft.world.entity.Mob mount) {
                    npc.patrolDrivingMount = true;
                    mount.getNavigation().moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, speedModifier);
                } else {
                    npc.patrolDrivingMount = false;
                    npc.getNavigation().moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, npc.playerWalkNavigationSpeed());
                }
            } else {
                npc.patrolDrivingMount = false;
                npc.patrolAtPoint = true;
                npc.patrolTicksAtPoint = 0;
            }
        }

        @Override
        public void stop() {
            npc.patrolTicksAtPoint = 0;
            npc.patrolDrivingMount = false;
            npc.getNavigation().stop();
        }

        private void moveToNextPoint() {
            npc.patrolAtPoint = false;
            npc.patrolTicksAtPoint = 0;
            npc.patrolIndex++;
            if (npc.patrolIndex >= entries.size()) {
                npc.patrolIndex = 0;
            }
        }
    }

    private static class ShieldDefenseGoal extends Goal {
        private final CombatNpcEntity npc;

        private ShieldDefenseGoal(CombatNpcEntity npc) {
            this.npc = npc;
            this.setFlags(EnumSet.of(Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return NpcDefinitionRegistry.SOLDIER.equals(npc.getNpcSubtype())
                    && !npc.isPassenger()
                    && NpcShielding.shouldRaiseShield(npc, npc.getTarget());
        }

        @Override
        public boolean canContinueToUse() {
            return canUse();
        }

        @Override
        public void start() {
            npc.setShielding(true);
        }

        @Override
        public void tick() {
            LivingEntity target = npc.getTarget();
            if (target != null) {
                npc.getLookControl().setLookAt(target);
            }
            npc.setShielding(true);
        }

        @Override
        public void stop() {
            npc.setShielding(false);
        }
    }

    private static class MoveToCommandGoal extends Goal {
        private final CombatNpcEntity npc;
        private final double speedModifier;
        private final double stopDistanceSq;
        private BlockPos target;

        private MoveToCommandGoal(CombatNpcEntity npc, double speedModifier, double stopDistance) {
            this.npc = npc;
            this.speedModifier = speedModifier;
            this.stopDistanceSq = stopDistance * stopDistance;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (this.npc.getCurrentCommand() != NpcCommandType.MOVE) {
                return false;
            }
            this.target = this.npc.getCommandTarget();
            return !BlockPos.ZERO.equals(this.target) && distanceToTargetSq() > this.stopDistanceSq;
        }

        @Override
        public boolean canContinueToUse() {
            return this.npc.getCurrentCommand() == NpcCommandType.MOVE
                    && this.target != null
                    && distanceToTargetSq() > this.stopDistanceSq;
        }

        @Override
        public void tick() {
            this.npc.getLookControl().setLookAt(this.target.getX() + 0.5D, this.target.getY(), this.target.getZ() + 0.5D);
            this.npc.getNavigation().moveTo(this.target.getX() + 0.5D, this.target.getY(), this.target.getZ() + 0.5D, this.npc.playerSprintNavigationSpeed());
        }

        @Override
        public void stop() {
            if (this.npc.getCurrentCommand() == NpcCommandType.MOVE && this.target != null && distanceToTargetSq() <= this.stopDistanceSq) {
                this.npc.clearCommand();
            }
            this.target = null;
            this.npc.getNavigation().stop();
        }

        private double distanceToTargetSq() {
            return this.npc.distanceToSqr(this.target.getX() + 0.5D, this.target.getY(), this.target.getZ() + 0.5D);
        }
    }
}
