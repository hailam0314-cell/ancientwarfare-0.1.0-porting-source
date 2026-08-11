package net.shadowmage.ancientwarfare.core.entity;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.shadowmage.ancientwarfare.core.common.npc.FactionNpcRole;

public class FactionMountedArcherNpcEntity extends FactionArcherNpcEntity {
    private static final double ORBIT_SPEED = 0.45D;
    private static final double ORBIT_RADIUS = 14.0D;
    private static final double ORBIT_MIN_RADIUS = 10.0D;
    private static final double ORBIT_MAX_RADIUS = 18.0D;
    private boolean orbitClockwise;
    private LivingEntity orbitTarget;

    public FactionMountedArcherNpcEntity(EntityType<? extends FactionArcherNpcEntity> entityType, Level level) {
        super(entityType, level, FactionNpcRole.MOUNTED_ARCHER);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createMobAttributes()
                .add(Attributes.MAX_HEALTH, 24.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.30D)
                .add(Attributes.FOLLOW_RANGE, 40.0D);
    }

    @Override
    protected boolean usesCustomMountedMovement() {
        return true;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        tickMountedOrbit();
    }

    private void tickMountedOrbit() {
        if (!(getVehicle() instanceof Mob mount)) {
            return;
        }
        LivingEntity target = getTarget();
        if (target == null || !target.isAlive()) {
            orbitTarget = null;
            mount.getNavigation().stop();
            mount.setDeltaMovement(mount.getDeltaMovement().multiply(0.45D, 1.0D, 0.45D));
            return;
        }
        if (orbitTarget != target) {
            orbitTarget = target;
            orbitClockwise = getRandom().nextBoolean();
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

        // Keep circling while correcting inward/outward drift so the mount
        // stays in the bow's useful range instead of stopping in front of it.
        Vec3 tangent = orbitClockwise
                ? new Vec3(-radial.z, 0.0D, radial.x)
                : new Vec3(radial.z, 0.0D, -radial.x);
        double radialCorrection = 0.0D;
        if (distance < ORBIT_MIN_RADIUS) {
            radialCorrection = 1.0D;
        } else if (distance > ORBIT_MAX_RADIUS) {
            radialCorrection = -1.0D;
        } else {
            radialCorrection = (ORBIT_RADIUS - distance) * 0.12D;
        }
        Vec3 direction = tangent.add(radial.scale(radialCorrection)).normalize();
        if (!NpcMovementSafety.canMoveSafely(mount, direction)) {
            orbitClockwise = !orbitClockwise;
            mount.getNavigation().stop();
            mount.setDeltaMovement(mount.getDeltaMovement().multiply(0.35D, 1.0D, 0.35D));
            return;
        }
        var movement = mount.getAttribute(Attributes.MOVEMENT_SPEED);
        if (movement != null) {
            movement.setBaseValue(Math.max(movement.getBaseValue(), ORBIT_SPEED));
        }
        Vec3 current = mount.getDeltaMovement();
        mount.setDeltaMovement(direction.x * ORBIT_SPEED, current.y, direction.z * ORBIT_SPEED);
        mount.getNavigation().stop();
        faceDirection(mount, direction);
        faceDirection(this, target.position().subtract(position()));
    }

    private void faceDirection(Mob mount, Vec3 direction) {
        float yaw = (float) (Math.atan2(direction.z, direction.x) * 57.2957763671875D) - 90.0F;
        mount.setYRot(yaw);
        mount.setYBodyRot(yaw);
        mount.setYHeadRot(yaw);
    }

    private void faceDirection(FactionMountedArcherNpcEntity rider, Vec3 direction) {
        Vec3 horizontal = new Vec3(direction.x, 0.0D, direction.z);
        if (horizontal.lengthSqr() < 0.0001D) return;
        float yaw = (float) (Math.atan2(horizontal.z, horizontal.x) * 57.2957763671875D) - 90.0F;
        rider.setYRot(yaw);
        rider.setYBodyRot(yaw);
        rider.setYHeadRot(yaw);
    }
}
