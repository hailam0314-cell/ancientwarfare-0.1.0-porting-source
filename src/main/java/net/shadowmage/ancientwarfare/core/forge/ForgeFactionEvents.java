package net.shadowmage.ancientwarfare.core.forge;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.shadowmage.ancientwarfare.core.AncientWarfareCore;
import net.shadowmage.ancientwarfare.core.common.npc.FactionRegistry;
import net.shadowmage.ancientwarfare.core.common.npc.FactionStandingData;
import net.shadowmage.ancientwarfare.core.entity.FactionNpcEntity;

@Mod.EventBusSubscriber(modid = AncientWarfareCore.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ForgeFactionEvents {
    private ForgeFactionEvents() {}

    @SubscribeEvent
    public static void onFactionNpcDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof FactionNpcEntity npc) || !(npc.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        Entity killer = event.getSource().getEntity();
        if (killer instanceof Player player) {
            String faction = npc.getFactionName();
            FactionStandingData.get(serverLevel).adjustStanding(
                    player.getUUID(), faction, FactionRegistry.get(faction).killStandingChange());
        }
    }
}
