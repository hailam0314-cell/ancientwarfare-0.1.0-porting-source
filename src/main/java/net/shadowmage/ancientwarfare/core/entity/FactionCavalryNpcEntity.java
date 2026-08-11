package net.shadowmage.ancientwarfare.core.entity;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.shadowmage.ancientwarfare.core.common.npc.FactionNpcRole;

import java.util.EnumSet;

public class FactionCavalryNpcEntity extends FactionSoldierNpcEntity {
    private static final double CHARGE_SPEED = 0.36D;
    private static final double ATTACK_DISTANCE = 3.2D;
    private static final double PASS_DISTANCE = 7.0D;
    private static final int PASS_TICKS = 24;
    private static final int ATTACK_COOLDOWN = 14;
    private Vec3 passDestination;
    private int passTicks;
    private int attackCooldown;
    private boolean hasAttackedThisCharge;

    public FactionCavalryNpcEntity(EntityType<? extends FactionSoldierNpcEntity> entityType, Level level) {
        super(entityType, level, FactionNpcRole.CAVALRY, new ItemStack(Items.IRON_SWORD));
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createMobAttributes()
                .add(Attributes.MAX_HEALTH, 28.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.30D)
                .add(Attributes.ATTACK_DAMAGE, 4.0D)
                .add(Attributes.FOLLOW_RANGE, 35.0D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8D));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        addFactionCombatTargets();
    }

    @Override
    protected boolean usesCustomMountedMovement() {
        return true;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        tickCharge();
    }

    private void tickCharge() {
        if (!(getVehicle() instanceof Mob mount)) {
            return;
        }
        LivingEntity target = getTarget();
        if (!validChargeTarget(target)) {
            stopChargeMovement(mount);
            passDestination = null;
            hasAttackedThisCharge = false;
            return;
        }
        if (attackCooldown > 0) {
            attackCooldown--;
        }
        getLookControl().setLookAt(target, 30.0F, 30.0F);
        if (passDestination != null) {
            passTicks--;
            driveToward(mount, passDestination);
            if (passTicks <= 0 || mount.position().distanceToSqr(passDestination) < 3.0D) {
                passDestination = null;
                hasAttackedThisCharge = false;
            }
            return;
        }
        if (mount.distanceToSqr(target) > ATTACK_DISTANCE * ATTACK_DISTANCE) {
            hasAttackedThisCharge = false;
            driveToward(mount, target.position());
            return;
        }
        if (!hasAttackedThisCharge && attackCooldown <= 0) {
            swingWeapon();
            doHurtTarget(target);
            hasAttackedThisCharge = true;
            attackCooldown = ATTACK_COOLDOWN;
            Vec3 direction = target.position().subtract(mount.position());
            Vec3 horizontal = new Vec3(direction.x, 0.0D, direction.z);
            horizontal = horizontal.lengthSqr() < 0.0001D ? new Vec3(0.0D, 0.0D, 1.0D) : horizontal.normalize();
            passDestination = target.position().add(horizontal.scale(PASS_DISTANCE));
            passTicks = PASS_TICKS;
        }
    }

    private boolean validChargeTarget(LivingEntity target) {
        return target != null && target.isAlive()
                && (!(target instanceof Player player) || !player.isCreative())
                && (target instanceof Monster || isHostileTowards(target));
    }

    private void stopChargeMovement(Mob mount) {
        mount.getNavigation().stop();
        mount.setDeltaMovement(mount.getDeltaMovement().multiply(0.45D, 1.0D, 0.45D));
    }

    private void driveToward(Mob mount, Vec3 destination) {
            Vec3 delta = destination.subtract(mount.position());
            Vec3 horizontal = new Vec3(delta.x, 0.0D, delta.z);
            if (horizontal.lengthSqr() < 0.0001D) {
                return;
            }
            Vec3 direction = horizontal.normalize();
            if (!NpcMovementSafety.canMoveSafely(mount, direction)) {
                passDestination = null;
                stopChargeMovement(mount);
                return;
            }
            Vec3 current = mount.getDeltaMovement();
            var movement = mount.getAttribute(Attributes.MOVEMENT_SPEED);
            if (movement != null) {
                movement.setBaseValue(Math.max(movement.getBaseValue(), CHARGE_SPEED));
            }
            mount.setDeltaMovement(direction.x * CHARGE_SPEED, current.y, direction.z * CHARGE_SPEED);
            mount.getNavigation().stop();
            float yaw = (float) (Math.atan2(direction.z, direction.x) * 57.2957763671875D) - 90.0F;
            mount.setYRot(yaw);
            mount.setYBodyRot(yaw);
            mount.setYHeadRot(yaw);
            setYRot(yaw);
            setYBodyRot(yaw);
            setYHeadRot(yaw);
    }
}
