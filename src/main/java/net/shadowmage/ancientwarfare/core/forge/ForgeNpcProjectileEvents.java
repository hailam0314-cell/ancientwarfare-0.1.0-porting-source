package net.shadowmage.ancientwarfare.core.forge;

import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.shadowmage.ancientwarfare.core.AncientWarfareCore;
import net.shadowmage.ancientwarfare.core.entity.NpcBaseEntity;

/** Prevents vanilla's failed-hit fallback from visibly bouncing NPC arrows backwards. */
@Mod.EventBusSubscriber(modid = AncientWarfareCore.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ForgeNpcProjectileEvents {
    private ForgeNpcProjectileEvents() {}

    @SubscribeEvent
    public static void onNpcArrowImpact(ProjectileImpactEvent event) {
        Projectile projectile = event.getProjectile();
        if (!(projectile instanceof AbstractArrow)
                || !(projectile.getOwner() instanceof NpcBaseEntity)
                || projectile.level().isClientSide()) {
            return;
        }

        // AbstractArrow reverses its velocity when LivingEntity.hurt() returns false.
        // Zeroing it before the hit keeps that fallback from producing a backwards shot.
        projectile.setDeltaMovement(0.0D, 0.0D, 0.0D);
    }
}
