package net.shadowmage.ancientwarfare.core.common.npc;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.shadowmage.ancientwarfare.core.item.NpcShieldItem;

public final class NpcShielding {
    private static final double PROJECTILE_SCAN_RANGE = 10.0D;

    private NpcShielding() {}

    public static boolean hasShield(LivingEntity entity) {
        return entity != null && entity.getOffhandItem().getItem() instanceof NpcShieldItem;
    }

    public static boolean shouldRaiseShield(LivingEntity entity, LivingEntity target) {
        if (!hasShield(entity)) {
            return false;
        }
        return targetIsUsingRangedWeapon(target) || incomingProjectile(entity);
    }

    public static boolean isBlockedFromFront(LivingEntity entity, Vec3 sourcePosition) {
        if (entity == null || sourcePosition == null) {
            return false;
        }
        Vec3 look = entity.getViewVector(1.0F).normalize();
        Vec3 incoming = sourcePosition.vectorTo(entity.position()).normalize();
        return incoming.dot(look) < -0.25D;
    }

    private static boolean targetIsUsingRangedWeapon(LivingEntity target) {
        return target != null && target.isUsingItem() && target.getUseItem().getUseDuration() > 0
                && isRangedWeapon(target.getUseItem());
    }

    private static boolean incomingProjectile(LivingEntity entity) {
        AABB box = entity.getBoundingBox().inflate(PROJECTILE_SCAN_RANGE);
        for (Projectile projectile : entity.level().getEntitiesOfClass(Projectile.class, box, projectile -> projectile.isAlive() && projectile.getOwner() != entity)) {
            Vec3 velocity = projectile.getDeltaMovement();
            if (velocity.lengthSqr() < 0.01D) {
                continue;
            }
            Vec3 projectileToNpc = entity.position().add(0.0D, entity.getBbHeight() * 0.5D, 0.0D).subtract(projectile.position()).normalize();
            if (velocity.normalize().dot(projectileToNpc) > 0.75D) {
                return true;
            }
        }
        return false;
    }

    private static boolean isRangedWeapon(ItemStack stack) {
        return stack.is(net.minecraft.world.item.Items.BOW)
                || stack.is(net.minecraft.world.item.Items.CROSSBOW)
                || stack.is(net.minecraft.world.item.Items.TRIDENT);
    }
}
