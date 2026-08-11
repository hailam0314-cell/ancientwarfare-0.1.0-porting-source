package net.shadowmage.ancientwarfare.core.forge;

import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.shadowmage.ancientwarfare.core.AncientWarfareCore;
import net.shadowmage.ancientwarfare.core.structure.AwsWorldGenerationData;
import net.shadowmage.ancientwarfare.core.structure.AwsWorldGenerator;
import net.shadowmage.ancientwarfare.core.structure.AwsWorldGenTemplateRegistry;
import net.shadowmage.ancientwarfare.core.structure.AwtWorldGenerationData;
import net.shadowmage.ancientwarfare.core.structure.AwtWorldGenerator;
import net.shadowmage.ancientwarfare.core.structure.AwtWorldGenTemplateRegistry;

import java.util.Comparator;
import java.util.Locale;
import java.util.stream.Stream;

@Mod.EventBusSubscriber(modid = AncientWarfareCore.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ForgeAwsWorldGenerationCommands {
    private ForgeAwsWorldGenerationCommands() {}

    @SubscribeEvent
    public static void registerCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("awworldgen").requires(source -> source.hasPermission(2))
                .then(Commands.literal("generate").executes(context -> generate(context.getSource().getPlayerOrException())))
                .then(Commands.literal("town")
                        .then(Commands.argument("name", StringArgumentType.greedyString())
                                .suggests((context, builder) -> SharedSuggestionProvider.suggest(
                                        AwtWorldGenTemplateRegistry.templates().stream().map(AwtWorldGenTemplateRegistry.Template::name), builder))
                                .executes(context -> queueTown(context.getSource().getPlayerOrException(),
                                        StringArgumentType.getString(context, "name")))))
                .then(Commands.literal("locate")
                        .executes(context -> locate(context.getSource().getPlayerOrException(), ""))
                        .then(Commands.argument("name", StringArgumentType.greedyString())
                                .suggests((context, builder) -> SharedSuggestionProvider.suggest(
                                        Stream.concat(
                                                AwtWorldGenTemplateRegistry.templates().stream().map(AwtWorldGenTemplateRegistry.Template::name),
                                                AwsWorldGenTemplateRegistry.templates().stream().map(AwsWorldGenTemplateRegistry.Template::name)), builder))
                                .executes(context -> locate(context.getSource().getPlayerOrException(),
                                        StringArgumentType.getString(context, "name"))))));
    }

    private static int generate(ServerPlayer player) {
        ChunkPos center = player.chunkPosition();
        for (int radius = 1; radius <= 8; radius++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (Math.abs(dx) != radius && Math.abs(dz) != radius) {
                        continue;
                    }
                    if (AwsWorldGenerator.generateAt(player.serverLevel(), new ChunkPos(center.x + dx, center.z + dz), true)) {
                        player.sendSystemMessage(Component.literal("Generated an AWS structure nearby."));
                        return 1;
                    }
                }
            }
        }
        player.sendSystemMessage(Component.literal("No compatible AWS structure could be placed nearby."));
        return 0;
    }

    private static int queueTown(ServerPlayer player, String name) {
        ChunkPos center = player.chunkPosition();
        for (int radius = 8; radius <= 32; radius += 4) {
            for (int dx = -radius; dx <= radius; dx += 4) {
                for (int dz = -radius; dz <= radius; dz += 4) {
                    if ((Math.abs(dx) != radius && Math.abs(dz) != radius)) {
                        continue;
                    }
                    if (AwtWorldGenerator.queueAt(player.serverLevel(),
                            new ChunkPos(center.x + dx, center.z + dz), true, name)) {
                        player.sendSystemMessage(Component.literal("Queued phased AWT construction for " + name + ".")
                                .withStyle(ChatFormatting.GREEN));
                        return 1;
                    }
                }
            }
        }
        player.sendSystemMessage(Component.literal("No matching AWT template or suitable construction area was found.")
                .withStyle(ChatFormatting.YELLOW));
        return 0;
    }

    private static int locate(ServerPlayer player, String nameFilter) {
        String filter = normalize(nameFilter);
        AwsWorldGenerationData data = AwsWorldGenerationData.get(player.serverLevel());
        var nearestAws = nearest(data, player, filter);
        var nearestAwt = AwtWorldGenerationData.get(player.serverLevel()).towns().stream()
                .filter(town -> filter.isBlank() || normalize(town.name).contains(filter))
                .min(Comparator.comparingDouble(town -> town.distanceSquared(player.getBlockX(), player.getBlockZ())));
        boolean useAwt = nearestAwt.isPresent() && (nearestAws.isEmpty()
                || nearestAwt.get().distanceSquared(player.getBlockX(), player.getBlockZ())
                <= nearestAws.get().horizontalDistanceSquared(player.getBlockX(), player.getBlockZ()));
        if (!useAwt && nearestAws.isEmpty() && filter.isBlank() && generateNearby(player)) {
            nearestAws = nearest(data, player, filter);
            player.sendSystemMessage(Component.literal(
                    "No previous AWS record existed, so a compatible nearby structure was generated for this search.")
                    .withStyle(ChatFormatting.GRAY));
        }
        if (useAwt) {
            AwtWorldGenerationData.TownTask town = nearestAwt.get();
            return showLocation(player, town.name + " [AWT " + town.phase.name().toLowerCase(Locale.ROOT) + "]",
                    town.x, town.y, town.z, town.distanceSquared(player.getBlockX(), player.getBlockZ()));
        }
        if (nearestAws.isEmpty()) {
            player.sendSystemMessage(Component.literal(
                    (filter.isBlank() ? "No Ancient Warfare structure is recorded in this dimension."
                            : "No recorded Ancient Warfare structure matches: " + nameFilter))
                    .withStyle(ChatFormatting.YELLOW));
            return 0;
        }

        AwsWorldGenerationData.Entry entry = nearestAws.get();
        int x = (entry.minX() + entry.maxX()) / 2;
        int y = entry.minY() + 1;
        int z = (entry.minZ() + entry.maxZ()) / 2;
        return showLocation(player, displayName(entry.template()) + " [AWS]", x, y, z,
                entry.horizontalDistanceSquared(player.getBlockX(), player.getBlockZ()));
    }

    private static int showLocation(ServerPlayer player, String name, int x, int y, int z, double distanceSquared) {
        int distance = (int) Math.round(Math.sqrt(distanceSquared));
        String teleport = "/tp @s " + x + " " + y + " " + z;
        Component coordinates = Component.literal("[" + x + ", " + y + ", " + z + "]")
                .withStyle(style -> style.withColor(ChatFormatting.GREEN)
                        .withUnderlined(true)
                        .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, teleport))
                        .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT,
                                Component.literal("Click to teleport"))));
        player.sendSystemMessage(Component.literal("Nearest Ancient Warfare structure: ")
                .append(Component.literal(name).withStyle(ChatFormatting.GOLD))
                .append(Component.literal(" at "))
                .append(coordinates)
                .append(Component.literal(" (" + distance + " blocks away)")));
        return distance;
    }

    private static java.util.Optional<AwsWorldGenerationData.Entry> nearest(
            AwsWorldGenerationData data, ServerPlayer player, String filter) {
        return data.entries().stream()
                .filter(entry -> filter.isBlank() || normalize(displayName(entry.template())).contains(filter))
                .min(Comparator.comparingDouble(entry -> entry.horizontalDistanceSquared(
                        player.getBlockX(), player.getBlockZ())));
    }

    private static boolean generateNearby(ServerPlayer player) {
        ChunkPos center = player.chunkPosition();
        for (int radius = 1; radius <= 8; radius++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if ((Math.abs(dx) != radius && Math.abs(dz) != radius)
                            || !AwsWorldGenerator.isCandidateChunk(player.serverLevel().getSeed(),
                            new ChunkPos(center.x + dx, center.z + dz))) {
                        continue;
                    }
                    if (AwsWorldGenerator.generateAt(player.serverLevel(),
                            new ChunkPos(center.x + dx, center.z + dz), true)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static String displayName(String templatePath) {
        int slash = Math.max(templatePath.lastIndexOf('/'), templatePath.lastIndexOf('\\'));
        String name = slash >= 0 ? templatePath.substring(slash + 1) : templatePath;
        return name.toLowerCase().endsWith(".aws") ? name.substring(0, name.length() - 4) : name;
    }

    private static String normalize(String value) {
        return value == null ? "" : value.toLowerCase(Locale.ROOT).replace(" ", "")
                .replace("_", "").replace("-", "");
    }
}
