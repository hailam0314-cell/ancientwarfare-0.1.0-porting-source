package net.shadowmage.ancientwarfare.core.entity;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.ItemStack;

final class NpcRangedAttackHelper {
    private NpcRangedAttackHelper() {
    }

    /** Restores the ranged damage and bow enchantment handling used by the original mod. */
    static void configureBowArrow(LivingEntity attacker, AbstractArrow arrow, float drawForce) {
        arrow.setBaseDamage(drawForce * 2.0D + attacker.getRandom().nextGaussian() * 0.25D);

        int power = EnchantmentHelper.getItemEnchantmentLevel(Enchantments.POWER_ARROWS, attacker.getMainHandItem());
        if (power > 0) {
            arrow.setBaseDamage(arrow.getBaseDamage() + power * 0.5D + 0.5D);
        }

        int punch = EnchantmentHelper.getItemEnchantmentLevel(Enchantments.PUNCH_ARROWS, attacker.getMainHandItem());
        if (punch > 0) {
            arrow.setKnockback(punch);
        }

        if (EnchantmentHelper.getItemEnchantmentLevel(Enchantments.FLAMING_ARROWS, attacker.getMainHandItem()) > 0) {
            arrow.setSecondsOnFire(100);
        }
    }

    static void configureCrossbowArrow(LivingEntity attacker, AbstractArrow arrow, ItemStack crossbow) {
        arrow.setBaseDamage(2.0D + attacker.getRandom().nextGaussian() * 0.25D);
        int piercing = EnchantmentHelper.getItemEnchantmentLevel(Enchantments.PIERCING, crossbow);
        if (piercing > 0) {
            arrow.setPierceLevel((byte) piercing);
        }
    }

    static int crossbowProjectileCount(ItemStack crossbow) {
        return EnchantmentHelper.getItemEnchantmentLevel(Enchantments.MULTISHOT, crossbow) > 0 ? 3 : 1;
    }

    static int crossbowChargeDuration(ItemStack crossbow) {
        int quickCharge = EnchantmentHelper.getItemEnchantmentLevel(Enchantments.QUICK_CHARGE, crossbow);
        return Math.max(5, 25 - quickCharge * 5);
    }

    /**
     * Leads moving targets by the time the projectile needs to reach them.
     * A few iterations keep the estimate stable for the longer shots.
     */
    static Vec3 predictTargetPosition(LivingEntity attacker, LivingEntity target, double projectileSpeed) {
        Vec3 predicted = target.position().add(0.0D, target.getBbHeight() / 3.0D, 0.0D);
        Vec3 targetVelocity = target.getDeltaMovement();
        for (int iteration = 0; iteration < 3; iteration++) {
            double distance = attacker.getEyePosition().distanceTo(predicted);
            double flightTicks = distance / Math.max(0.1D, projectileSpeed);
            predicted = target.position().add(targetVelocity.scale(flightTicks));
            predicted = predicted.add(0.0D, target.getBbHeight() / 3.0D, 0.0D);
        }
        return predicted;
    }
}
