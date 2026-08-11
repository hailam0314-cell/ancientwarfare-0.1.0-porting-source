package net.shadowmage.ancientwarfare.core.entity;

import java.util.Comparator;
import java.util.Optional;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.shadowmage.ancientwarfare.core.common.siege.SiegeWeaponControl;

final class SiegeEngineerBrain {
    static final double SIEGE_SEARCH_RANGE = 32.0D;
    static final double ENEMY_SEARCH_RANGE = 96.0D;
    static final double OPERATE_DISTANCE = 3.0D;
    private final NpcBaseEntity engineer;
    private SiegeWeaponControl siegeWeapon;

    SiegeEngineerBrain(NpcBaseEntity engineer) {
        this.engineer = engineer;
    }

    Optional<SiegeWeaponControl> getSiegeWeapon() {
        return Optional.ofNullable(siegeWeapon);
    }

    void setSiegeWeapon(SiegeWeaponControl siegeWeapon) {
        this.siegeWeapon = siegeWeapon;
    }

    void clearSiegeWeapon() {
        if (this.siegeWeapon != null) {
            this.siegeWeapon.stopOperation(this.engineer);
        }
        this.siegeWeapon = null;
    }

    Optional<Entity> findNearestWeapon() {
        AABB searchBox = this.engineer.getBoundingBox().inflate(SIEGE_SEARCH_RANGE);
        return this.engineer.level().getEntities(this.engineer, searchBox, entity -> entity instanceof SiegeWeaponControl control
                        && control.canBeOperatedBy(this.engineer))
                .stream()
                .min(Comparator.comparingDouble(this.engineer::distanceToSqr));
    }

    boolean isCloseEnoughToOperate(Entity weaponEntity) {
        return this.engineer.distanceToSqr(weaponEntity) <= OPERATE_DISTANCE * OPERATE_DISTANCE;
    }

    LivingEntity chooseTarget(java.util.function.Predicate<LivingEntity> targetFilter) {
        SiegeWeaponControl weapon = this.siegeWeapon;
        if (weapon == null) {
            return null;
        }
        LivingEntity commandedTarget = this.engineer.getTarget();
        if (commandedTarget != null && commandedTarget.isAlive()
                && commandedTarget != this.engineer
                && !this.engineer.isAlliedTo(commandedTarget)
                && targetFilter.test(commandedTarget)
                && (!weapon.isMobile() ? weapon.canAttackTarget(commandedTarget) : withinSearchDistance(commandedTarget))) {
            return commandedTarget;
        }
        AABB searchBox = this.engineer.getBoundingBox().inflate(ENEMY_SEARCH_RANGE);
        return this.engineer.level().getEntitiesOfClass(LivingEntity.class, searchBox,
                        target -> target != this.engineer
                                && !this.engineer.isAlliedTo(target)
                                && targetFilter.test(target)
                                && this.engineer.distanceToSqr(target) <= ENEMY_SEARCH_RANGE * ENEMY_SEARCH_RANGE)
                .stream()
                .min(Comparator.comparingInt(SiegeEngineerBrain::targetPriority)
                        .thenComparingDouble(this.engineer::distanceToSqr))
                .orElse(null);
    }

    private boolean withinSearchDistance(LivingEntity target) {
        return this.engineer.distanceToSqr(target) <= ENEMY_SEARCH_RANGE * ENEMY_SEARCH_RANGE;
    }

    private static int targetPriority(LivingEntity target) {
        return target instanceof NpcBaseEntity ? 0 : 1;
    }

    void tickWeapon(java.util.function.Predicate<LivingEntity> targetFilter, FireDelay fireDelay) {
        SiegeWeaponControl weapon = this.siegeWeapon;
        if (weapon == null || !weapon.canBeOperatedBy(this.engineer)) {
            clearSiegeWeapon();
            return;
        }
        if (weapon instanceof Entity weaponEntity && this.engineer.getVehicle() != weaponEntity) {
            if (!weapon.beginOperation(this.engineer)) {
                clearSiegeWeapon();
                return;
            }
        }
        LivingEntity target = chooseTarget(targetFilter);
        if (target == null) {
            return;
        }
        this.engineer.getLookControl().setLookAt(target);
        weapon.aimAt(this.engineer, target);
        if (weapon instanceof ChestPushcartEntity cart && weapon.isMobile()) {
            double distance = cart.distanceToSqr(target);
            double min = weapon.minimumAttackRange();
            double max = weapon.maximumAttackRange();
            // Start repositioning before crossing the hard firing limits. This
            // leaves an overlap where the vehicle is moving and the weapon is
            // still allowed to fire instead of always stopping at the instant
            // the target becomes shootable.
            double advanceUntil = max * 0.85D;
            double retreatUntil = min + Math.max(4.0D, min * 0.5D);
            float forward = 0.0F;
            if (distance > advanceUntil * advanceUntil) {
                forward = 1.0F;
            } else if (distance < retreatUntil * retreatUntil) {
                forward = -1.0F;
            }
            cart.setVehicleInput(forward, 0.0F);
        }
        if (fireDelay.value > 0) {
            fireDelay.value--;
            return;
        }
        if (weapon.fireAt(this.engineer, target)) {
            this.engineer.swing(InteractionHand.MAIN_HAND);
            // Hwacha fireAt() is stateful: it represents holding the fire key
            // and emits one rocket every 5 ticks until the 16-rocket burst is
            // complete. Other siege weapons retain the normal cadence.
            fireDelay.value = weapon instanceof HwachaEntity ? 5 : 20;
        }
    }

    static boolean canOperateAsEntity(Entity entity) {
        return entity instanceof SiegeWeaponControl;
    }

    static final class FireDelay {
        int value;
    }
}
