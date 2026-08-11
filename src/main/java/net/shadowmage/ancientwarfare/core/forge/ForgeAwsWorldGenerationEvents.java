package net.shadowmage.ancientwarfare.core.forge;

import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.shadowmage.ancientwarfare.core.AncientWarfareCore;
import net.shadowmage.ancientwarfare.core.structure.AwtWorldGenerator;
import net.shadowmage.ancientwarfare.core.structure.AwtWorldGenerationData;
import net.shadowmage.ancientwarfare.core.structure.AwsWorldGenerator;
import net.shadowmage.ancientwarfare.core.structure.LargeIslandWorldGenerator;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.shadowmage.ancientwarfare.core.block.AdvancedLootChestBlock;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = AncientWarfareCore.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ForgeAwsWorldGenerationEvents {
    private static final Deque<PendingChunk> PENDING = new ArrayDeque<>();
    private static final Set<PendingChunk> QUEUED = new HashSet<>();
    private static final Set<PendingChunk> ATTEMPTED = new HashSet<>();
    private static final Map<UUID, ChunkPos> LAST_PLAYER_CHUNKS = new HashMap<>();
    private static int cooldown;

    private ForgeAwsWorldGenerationEvents() {}

    @SubscribeEvent
    public static void onChunkLoad(ChunkEvent.Load event) {
        if (AwsWorldGenerator.isGenerating() || !event.isNewChunk()
                || !(event.getLevel() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD) {
            return;
        }
        ChunkPos chunk = event.getChunk().getPos();
        queue(level, chunk);
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)
                || player.serverLevel().dimension() != Level.OVERWORLD || player.tickCount % 20 != 0) {
            return;
        }
        ChunkPos current = player.chunkPosition();
        ChunkPos previous = LAST_PLAYER_CHUNKS.put(player.getUUID(), current);
        AwtWorldGenerator.queueAt(player.serverLevel(), current, false, "");
        if (!current.equals(previous)) {
            queue(player.serverLevel(), current);
        }
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        ServerLevel overworld = event.getServer().overworld();
        LargeIslandWorldGenerator.tick(overworld);
        if (LargeIslandWorldGenerator.active(overworld)) {
            return;
        }
        AwtWorldGenerator.tick(overworld);
        if (AwtWorldGenerationData.get(overworld).active() != null) {
            return;
        }
        if (PENDING.isEmpty() || cooldown-- > 0) {
            return;
        }
        cooldown = 4;
        PendingChunk pending = PENDING.removeFirst();
        QUEUED.remove(pending);
        ATTEMPTED.add(pending);
        ServerLevel level = event.getServer().getLevel(pending.dimension());
        if (level != null) {
            AwsWorldGenerator.generateAt(level, new ChunkPos(pending.x(), pending.z()), false);
        }
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().isClientSide) {
            return;
        }
        if (event.getLevel().getBlockEntity(event.getPos()) instanceof ChestBlockEntity) {
            AdvancedLootChestBlock.generateConnectedLoot(
                    (net.minecraft.world.level.Level) event.getLevel(), event.getPos(), event.getEntity());
        }
    }

    private static void queue(ServerLevel level, ChunkPos chunk) {
        if (!AwsWorldGenerator.isCandidateChunk(level.getSeed(), chunk)) {
            return;
        }
        PendingChunk pending = new PendingChunk(level.dimension(), chunk.x, chunk.z);
        if (!ATTEMPTED.contains(pending) && QUEUED.add(pending)) {
            PENDING.addLast(pending);
            AncientWarfareCore.LOG.info("Queued AWS world-generation candidate chunk {}, {}", chunk.x, chunk.z);
        }
    }

    private record PendingChunk(ResourceKey<Level> dimension, int x, int z) {}
}
