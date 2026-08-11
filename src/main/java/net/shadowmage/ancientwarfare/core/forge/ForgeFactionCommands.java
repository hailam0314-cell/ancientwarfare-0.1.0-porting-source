package net.shadowmage.ancientwarfare.core.forge;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.shadowmage.ancientwarfare.core.AncientWarfareCore;
import net.shadowmage.ancientwarfare.core.common.npc.FactionRegistry;
import net.shadowmage.ancientwarfare.core.common.npc.FactionStandingData;

@Mod.EventBusSubscriber(modid = AncientWarfareCore.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ForgeFactionCommands {
    private ForgeFactionCommands() {}

    @SubscribeEvent
    public static void registerCommands(RegisterCommandsEvent event) {
        var factionArgument = Commands.argument("faction", StringArgumentType.word())
                .suggests((context, builder) -> SharedSuggestionProvider.suggest(FactionRegistry.factionNames(), builder));
        event.getDispatcher().register(Commands.literal("awfaction")
                .then(Commands.literal("get")
                        .then(factionArgument.executes(context -> showStanding(
                                context.getSource().getPlayerOrException(), StringArgumentType.getString(context, "faction")))))
                .then(Commands.literal("set").requires(source -> source.hasPermission(2))
                        .then(Commands.argument("faction", StringArgumentType.word())
                                .suggests((context, builder) -> SharedSuggestionProvider.suggest(FactionRegistry.factionNames(), builder))
                                .then(Commands.argument("value", IntegerArgumentType.integer())
                                        .executes(context -> setStanding(context.getSource().getPlayerOrException(),
                                                StringArgumentType.getString(context, "faction"),
                                                IntegerArgumentType.getInteger(context, "value"))))))
                .then(Commands.literal("add").requires(source -> source.hasPermission(2))
                        .then(Commands.argument("faction", StringArgumentType.word())
                                .suggests((context, builder) -> SharedSuggestionProvider.suggest(FactionRegistry.factionNames(), builder))
                                .then(Commands.argument("value", IntegerArgumentType.integer())
                                        .executes(context -> addStanding(context.getSource().getPlayerOrException(),
                                                StringArgumentType.getString(context, "faction"),
                                                IntegerArgumentType.getInteger(context, "value")))))));
    }

    private static int showStanding(ServerPlayer player, String faction) {
        int standing = FactionStandingData.get(player.serverLevel()).getStanding(player.getUUID(), faction);
        player.sendSystemMessage(Component.literal("Faction " + faction + " standing: " + standing
                + (standing < 0 ? " (hostile)" : " (neutral/friendly)")));
        return standing;
    }

    private static int setStanding(ServerPlayer player, String faction, int value) {
        int standing = FactionStandingData.get(player.serverLevel()).setStanding(player.getUUID(), faction, value);
        player.sendSystemMessage(Component.literal("Faction " + faction + " standing set to " + standing));
        return standing;
    }

    private static int addStanding(ServerPlayer player, String faction, int value) {
        int standing = FactionStandingData.get(player.serverLevel()).adjustStanding(player.getUUID(), faction, value);
        player.sendSystemMessage(Component.literal("Faction " + faction + " standing is now " + standing));
        return standing;
    }
}
