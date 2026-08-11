package net.shadowmage.ancientwarfare.core.entity;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

final class SiegeWeaponNpcControl {
    private static final double FRIENDLY_STRUCTURE_SAFETY_DISTANCE = 8.0D;

    private SiegeWeaponNpcControl() {}

    static boolean canOperate(ChestPushcartEntity weapon, NpcBaseEntity engineer) {
        if (!weapon.isAlive() || !engineer.isAlive()) {
            return false;
        }
        Entity passenger = weapon.getFirstPassenger();
        return passenger == null || passenger == engineer;
    }

    static boolean beginOperation(ChestPushcartEntity weapon, NpcBaseEntity engineer) {
        if (!canOperate(weapon, engineer)) {
            return false;
        }
        if (engineer.getVehicle() == weapon) {
            return true;
        }
        engineer.getNavigation().stop();
        return engineer.startRiding(weapon, true);
    }

    static void stopOperation(ChestPushcartEntity weapon, NpcBaseEntity engineer) {
        if (engineer.getVehicle() == weapon) {
            engineer.stopRiding();
        }
    }

    static boolean canAttack(ChestPushcartEntity weapon, LivingEntity target, double minimumRange, double maximumRange) {
        if (target == null || !target.isAlive() || target == weapon.getControllingPassenger()) {
            return false;
        }
        double distanceSqr = weapon.distanceToSqr(target);
        return distanceSqr >= minimumRange * minimumRange && distanceSqr <= maximumRange * maximumRange;
    }

    static float worldYawTo(LivingEntity target, Entity weapon) {
        double x = target.getX() - weapon.getX();
        double z = target.getZ() - weapon.getZ();
        return (float) Math.toDegrees(Math.atan2(-x, z));
    }

    static float pitchTo(LivingEntity target, Entity weapon, double muzzleHeight) {
        double x = target.getX() - weapon.getX();
        double z = target.getZ() - weapon.getZ();
        double y = target.getY(0.5D) - (weapon.getY() + muzzleHeight);
        return (float) Math.toDegrees(Math.atan2(y, Math.sqrt(x * x + z * z)));
    }

    static float ballisticPitchTo(LivingEntity target, Entity weapon, double muzzleHeight,
                                  double projectileSpeed, double gravity) {
        double x = target.getX() - weapon.getX();
        double z = target.getZ() - weapon.getZ();
        double distance = Math.sqrt(x * x + z * z);
        if (distance < 0.001D || projectileSpeed <= 0.001D || gravity <= 0.0D) {
            return pitchTo(target, weapon, muzzleHeight);
        }
        double height = target.getY(0.5D) - (weapon.getY() + muzzleHeight);
        double speedSquared = projectileSpeed * projectileSpeed;
        double discriminant = speedSquared * speedSquared
                - gravity * (gravity * distance * distance + 2.0D * height * speedSquared);
        if (discriminant < 0.0D) {
            return 45.0F;
        }
        double angle = Math.atan((speedSquared - Math.sqrt(discriminant)) / (gravity * distance));
        return (float) Math.toDegrees(angle);
    }

    static float localYaw(float worldYaw, Entity weapon) {
        return Mth.wrapDegrees(worldYaw - weapon.getYRot());
    }

    static boolean isWithinYaw(float desiredLocalYaw, float maximumYaw) {
        return Math.abs(Mth.wrapDegrees(desiredLocalYaw)) <= maximumYaw;
    }

    /**
     * Checks the launch section of the projectile arc so an engineer does not
     * immediately fire into the wall or tower holding its own weapon. Once the
     * projectile has safely cleared the nearby emplacement, distant terrain and
     * structures are valid siege targets rather than reasons to refuse to fire.
     */
    static boolean hasClearBallisticPath(Level level, Entity weapon, LivingEntity target, double muzzleHeight,
                                         double speed, double gravity, float worldYaw, float pitchDegrees) {
        if (level == null || target == null || speed <= 0.001D || gravity < 0.0D) {
            return false;
        }
        double yaw = Math.toRadians(worldYaw);
        double pitch = Math.toRadians(pitchDegrees);
        Vec3 horizontal = new Vec3(-Math.sin(yaw), 0.0D, Math.cos(yaw)).scale(Math.cos(pitch) * speed);
        Vec3 start = weapon.position().add(0.0D, muzzleHeight, 0.0D);
        double targetDistance = Math.sqrt(weapon.distanceToSqr(target.getX(), weapon.getY(), target.getZ()));
        double safetyDistance = Math.min(targetDistance, FRIENDLY_STRUCTURE_SAFETY_DISTANCE);
        int steps = Math.max(4, (int) Math.ceil(safetyDistance / Math.max(0.05D, speed * 0.25D)));
        Vec3 previous = start;
        for (int step = 1; step <= steps; step++) {
            double time = step * 0.25D;
            Vec3 current = start.add(horizontal.scale(time)).add(0.0D,
                    Math.sin(pitch) * speed * time - 0.5D * gravity * time * time, 0.0D);
            BlockHitResult hit = level.clip(new ClipContext(previous, current,
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, weapon));
            if (hit.getType() != HitResult.Type.MISS) {
                return false;
            }
            if (current.subtract(start).horizontalDistanceSqr() >= safetyDistance * safetyDistance) {
                return true;
            }
            previous = current;
        }
        return true;
    }

    static void faceVehicle(Entity weapon, float worldYaw) {
        weapon.setYRot(worldYaw);
        weapon.setYHeadRot(worldYaw);
        weapon.setYBodyRot(worldYaw);
        weapon.yRotO = worldYaw;
    }

    static void supplyFactionAmmo(NpcBaseEntity engineer, ChestPushcartEntity weapon, ItemStack ammo) {
        if (!(engineer instanceof FactionSiegeEngineerNpcEntity) || hasMatchingItem(weapon, ammo)) {
            return;
        }
        for (int slot = 0; slot < weapon.getContainerSize(); slot++) {
            if (weapon.getItem(slot).isEmpty() && weapon.canPlaceItem(slot, ammo)) {
                weapon.setItem(slot, ammo.copy());
                weapon.setChanged();
                return;
            }
        }
    }

    private static boolean hasMatchingItem(ChestPushcartEntity weapon, ItemStack ammo) {
        for (int slot = 0; slot < weapon.getContainerSize(); slot++) {
            if (ItemStack.isSameItemSameTags(weapon.getItem(slot), ammo)) {
                return true;
            }
        }
        return false;
    }
}
