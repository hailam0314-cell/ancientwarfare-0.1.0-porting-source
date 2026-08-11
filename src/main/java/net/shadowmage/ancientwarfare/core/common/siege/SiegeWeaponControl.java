package net.shadowmage.ancientwarfare.core.common.siege;

import net.minecraft.world.entity.LivingEntity;
import net.shadowmage.ancientwarfare.core.entity.NpcBaseEntity;

public interface SiegeWeaponControl {
    boolean canBeOperatedBy(NpcBaseEntity engineer);

    boolean beginOperation(NpcBaseEntity engineer);

    void stopOperation(NpcBaseEntity engineer);

    boolean canAttackTarget(LivingEntity target);

    /** Projectile parameters used by NPC aiming. Values are blocks/tick and blocks/tick^2. */
    default float projectileSpeed() {
        return 3.0F;
    }

    default float projectileGravity() {
        return 0.03F;
    }

    default double muzzleHeight() {
        return 1.5D;
    }

    default double minimumAttackRange() { return 0.0D; }

    default double maximumAttackRange() { return 128.0D; }

    default boolean isMobile() { return false; }

    void aimAt(NpcBaseEntity engineer, LivingEntity target);

    boolean fireAt(NpcBaseEntity engineer, LivingEntity target);
}
