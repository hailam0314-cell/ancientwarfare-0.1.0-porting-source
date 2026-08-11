package net.shadowmage.ancientwarfare.core.forge;

import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.shadowmage.ancientwarfare.core.AncientWarfareCore;
import net.shadowmage.ancientwarfare.core.structure.TerritoryProtectionData;

@Mod.EventBusSubscriber(modid = AncientWarfareCore.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ForgeTerritoryProtectionEvents {
    private ForgeTerritoryProtectionEvents() {}

    @SubscribeEvent
    public static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        if (event.getEntity().level() instanceof ServerLevel serverLevel
                && TerritoryProtectionData.get(serverLevel).isProtected(event.getPosition().orElse(event.getEntity().blockPosition()))) {
            event.setNewSpeed(event.getNewSpeed() * 0.5F);
        }
    }
}
