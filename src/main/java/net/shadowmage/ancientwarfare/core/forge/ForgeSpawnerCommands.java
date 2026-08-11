package net.shadowmage.ancientwarfare.core.forge;

import com.mojang.brigadier.arguments.BoolArgumentType;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.shadowmage.ancientwarfare.core.AncientWarfareCore;
import net.shadowmage.ancientwarfare.core.structure.AdvancedSpawnerWorldData;

@Mod.EventBusSubscriber(modid = AncientWarfareCore.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ForgeSpawnerCommands {
    private ForgeSpawnerCommands() {}

    @SubscribeEvent
    public static void registerCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("awspawner")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("creative")
                        .then(Commands.argument("enabled", BoolArgumentType.bool())
                                .executes(context -> setCreative(context.getSource().getPlayerOrException(),
                                        BoolArgumentType.getBool(context, "enabled")))))
                .then(Commands.literal("status")
                        .executes(context -> status(context.getSource().getPlayerOrException()))));
    }

    private static int setCreative(ServerPlayer player, boolean enabled) {
        AdvancedSpawnerWorldData.get(player.serverLevel()).setCreativePlayersActivateSpawners(enabled);
        player.sendSystemMessage(Component.literal("Advanced spawner creative activation: " + (enabled ? "enabled" : "disabled")));
        return 1;
    }

    private static int status(ServerPlayer player) {
        boolean enabled = AdvancedSpawnerWorldData.get(player.serverLevel()).creativePlayersActivateSpawners();
        player.sendSystemMessage(Component.literal("Advanced spawner creative activation is " + (enabled ? "enabled" : "disabled")));
        return enabled ? 1 : 0;
    }
}
