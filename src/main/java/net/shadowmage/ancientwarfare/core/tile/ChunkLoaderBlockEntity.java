package net.shadowmage.ancientwarfare.core.tile;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.shadowmage.ancientwarfare.core.common.platform.AWCorePlatform;
import net.shadowmage.ancientwarfare.core.init.AWCoreBlockEntities;

import java.util.HashSet;
import java.util.Set;

public class ChunkLoaderBlockEntity extends BlockEntity {
    private static final int REFRESH_INTERVAL = 40;
    private static final int RADIUS = 1;

    private final Set<Long> forcedChunks = new HashSet<>();
    private int refreshCooldown;

    public ChunkLoaderBlockEntity(BlockPos pos, BlockState state) {
        super(AWCoreBlockEntities.CHUNK_LOADER_SIMPLE.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, ChunkLoaderBlockEntity chunkLoader) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        if (chunkLoader.refreshCooldown > 0) {
            chunkLoader.refreshCooldown--;
            return;
        }
        chunkLoader.refreshCooldown = REFRESH_INTERVAL;
        chunkLoader.refreshChunkLoading(serverLevel);
    }

    public void releaseChunkLoading() {
        if (level instanceof ServerLevel serverLevel) {
            setForcedChunks(serverLevel, Set.of());
        }
    }

    private void refreshChunkLoading(ServerLevel serverLevel) {
        setForcedChunks(serverLevel, desiredForcedChunks());
    }

    private void setForcedChunks(ServerLevel serverLevel, Set<Long> desired) {
        for (long chunk : Set.copyOf(forcedChunks)) {
            if (!desired.contains(chunk)) {
                AWCorePlatform.setChunkForced(serverLevel, worldPosition, new ChunkPos(chunk), false, true);
                forcedChunks.remove(chunk);
            }
        }
        for (long chunk : desired) {
            if (!forcedChunks.contains(chunk)
                    && AWCorePlatform.setChunkForced(serverLevel, worldPosition, new ChunkPos(chunk), true, true)) {
                forcedChunks.add(chunk);
            }
        }
    }

    private Set<Long> desiredForcedChunks() {
        Set<Long> chunks = new HashSet<>();
        ChunkPos center = new ChunkPos(worldPosition);
        for (int chunkX = center.x - RADIUS; chunkX <= center.x + RADIUS; chunkX++) {
            for (int chunkZ = center.z - RADIUS; chunkZ <= center.z + RADIUS; chunkZ++) {
                chunks.add(ChunkPos.asLong(chunkX, chunkZ));
            }
        }
        return chunks;
    }
}
