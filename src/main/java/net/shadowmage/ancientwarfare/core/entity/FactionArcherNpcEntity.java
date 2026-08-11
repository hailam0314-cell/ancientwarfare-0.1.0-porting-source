package net.shadowmage.ancientwarfare.core.entity;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import net.shadowmage.ancientwarfare.core.common.npc.FactionNpcRole;

public class FactionArcherNpcEntity extends FactionNpcEntity implements RangedAttackMob {
    private static final int ATTACK_INTERVAL_TICKS = 30;
    private static final double MIN_ATTACK_RANGE = 8.0D;
    private static final int BOW_DRAW_TICKS = 20;

    public FactionArcherNpcEntity(EntityType<? extends FactionArcherNpcEntity> entityType, Level level) {
        super(entityType, level, FactionNpcRole.ARCHER);
        setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BOW));
        applyFactionDefaults();
    }

    protected FactionArcherNpcEntity(EntityType<? extends FactionArcherNpcEntity> entityType, Level level, FactionNpcRole role) {
        super(entityType, level, role);
        setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BOW));
        applyFactionDefaults();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.27D)
                .add(Attributes.FOLLOW_RANGE, 32.0D);
    }

    @Override
    protected void registerGoals() {
        addSharedGoals();
        this.goalSelector.addGoal(2, new ArcherRangedAttackGoal(this));
        addFactionCombatTargets();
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

    /** Archers are ranged-only units and must never fall back to a vanilla melee hit. */
    @Override
    public boolean doHurtTarget(Entity target) {
        return false;
    }

    private static final class ArcherRangedAttackGoal extends Goal {
        private final FactionArcherNpcEntity archer;
        private int cooldown;
        private int drawTicks;
        private int retreatRepathTicks;
        private LivingEntity target;
        private Vec3 retreatPosition;

        private ArcherRangedAttackGoal(FactionArcherNpcEntity archer) {
            this.archer = archer;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            target = archer.getTarget();
            return validTarget(target);
        }

        @Override
        public boolean canContinueToUse() {
            return validTarget(target) && archer.getTarget() == target;
        }

        @Override
        public void start() {
            cooldown = 0;
            drawTicks = 0;
            retreatRepathTicks = 0;
            retreatPosition = null;
        }

        @Override
        public void tick() {
            target = archer.getTarget();
            if (!validTarget(target)) {
                stopUsingBow();
                return;
            }

            archer.getLookControl().setLookAt(target, 30.0F, 30.0F);
            double distanceSqr = archer.distanceToSqr(target);
            if (cooldown > 0) {
                cooldown--;
            }

            // Once the bow is raised, finish the shot. Cancelling the draw as
            // soon as a pursuing target crosses the preferred minimum range
            // can otherwise keep an archer retreating forever without firing.
            if (archer.isUsingItem()) {
                if (distanceSqr < MIN_ATTACK_RANGE * MIN_ATTACK_RANGE) {
                    continueRetreating();
                } else {
                    clearRetreat();
                    archer.getNavigation().stop();
                }
                drawTicks++;
                int requiredDrawTicks = archer.getMainHandItem().getItem() instanceof CrossbowItem
                        ? NpcRangedAttackHelper.crossbowChargeDuration(archer.getMainHandItem()) : BOW_DRAW_TICKS;
                if (drawTicks >= requiredDrawTicks) {
                    archer.performRangedAttack(target, 1.0F);
                    stopUsingBow();
                    cooldown = ATTACK_INTERVAL_TICKS;
                    drawTicks = 0;
                }
                return;
            }

            if (!archer.getSensing().hasLineOfSight(target)) {
                stopUsingBow();
                clearRetreat();
                archer.getNavigation().moveTo(target, archer.playerSprintNavigationSpeed());
                drawTicks = 0;
                return;
            }

            if (cooldown > 0 && distanceSqr < MIN_ATTACK_RANGE * MIN_ATTACK_RANGE) {
                stopUsingBow();
                continueRetreating();
                drawTicks = 0;
                return;
            }

            clearRetreat();
            archer.getNavigation().stop();
            if (cooldown <= 0) {
                archer.startUsingItem(InteractionHand.MAIN_HAND);
                drawTicks = 0;
            }
        }

        @Override
        public void stop() {
            stopUsingBow();
            target = null;
            drawTicks = 0;
            clearRetreat();
            archer.getNavigation().stop();
        }

        private boolean validTarget(LivingEntity candidate) {
            return candidate != null && candidate.isAlive()
                    && (archer.getMainHandItem().getItem() instanceof BowItem
                    || archer.getMainHandItem().getItem() instanceof CrossbowItem)
                    && (!(candidate instanceof net.minecraft.world.entity.player.Player player) || !player.isCreative());
        }

        private void stopUsingBow() {
            if (archer.isUsingItem()) {
                archer.stopUsingItem();
            }
        }

        private void continueRetreating() {
            if (retreatRepathTicks > 0) {
                retreatRepathTicks--;
            }
            boolean reachedPoint = retreatPosition != null && archer.position().distanceToSqr(retreatPosition) < 2.25D;
            if (retreatPosition == null || retreatRepathTicks <= 0
                    || reachedPoint || archer.getNavigation().isDone()) {
                Vec3 candidate = DefaultRandomPos.getPosAway(archer, 10, 4, target.position());
                if (candidate == null) {
                    Vec3 away = archer.position().subtract(target.position());
                    if (away.horizontalDistanceSqr() < 0.0001D) {
                        return;
                    }
                    candidate = archer.position().add(away.normalize().scale(7.0D));
                }
                retreatPosition = candidate;
                retreatRepathTicks = 12;
                archer.getNavigation().moveTo(candidate.x, candidate.y, candidate.z, archer.playerSprintNavigationSpeed());
            }
        }

        private void clearRetreat() {
            retreatPosition = null;
            retreatRepathTicks = 0;
        }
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
}
