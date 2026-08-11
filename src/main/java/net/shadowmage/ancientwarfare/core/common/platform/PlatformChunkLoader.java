package net.shadowmage.ancientwarfare.core.common.platform;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;

public interface PlatformChunkLoader {
    boolean setForced(ServerLevel level, BlockPos owner, ChunkPos chunk, boolean forced, boolean ticking);
}
