package net.shadowmage.ancientwarfare.core.structure;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.shadowmage.ancientwarfare.core.AncientWarfareCore;
import net.shadowmage.ancientwarfare.core.common.platform.AWCorePlatform;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class AwtWorldGenerator {
    private static final int REGION_CHUNKS = 96;
    private static final int MAX_TOWN_RADIUS_CHUNKS = 11;
    private static final int SPAWN_DISTANCE = 1200;
    private static final int TOWN_DISTANCE = 1800;
    private static final int SURVEY_POINTS_PER_TICK = 32;
    private static final int CLEAR_COLUMNS_PER_TICK = 96;
    private static final int ROAD_BLOCKS_PER_TICK = 192;
    private static final int MAX_SURFACE_RANGE = 18;
    private static String cachedPlanKey = "";
    private static AwtTownPlacer.TownPlan cachedPlan;
    private static final Set<Long> FORCED_CHUNKS = new HashSet<>();
    private static BlockPos forcedOwner;

    private AwtWorldGenerator() {}

    public static ChunkPos candidateChunk(long seed, ChunkPos observedChunk) {
        int regionX = Math.floorDiv(observedChunk.x, REGION_CHUNKS);
        int regionZ = Math.floorDiv(observedChunk.z, REGION_CHUNKS);
        RandomSource random = RandomSource.create(seed ^ (long) regionX * 341873128712L
                ^ (long) regionZ * 132897987541L ^ 0xA77C17E5L);
        int x = regionX * REGION_CHUNKS + 16 + random.nextInt(REGION_CHUNKS - 32);
        int z = regionZ * REGION_CHUNKS + 16 + random.nextInt(REGION_CHUNKS - 32);
        return new ChunkPos(x, z);
    }

    public static boolean isCandidateChunk(long seed, ChunkPos chunk) {
        return candidateChunk(seed, chunk).equals(chunk);
    }

    public static boolean queueAt(ServerLevel level, ChunkPos chunk, boolean forced, String nameFilter) {
        if (level.dimension() != Level.OVERWORLD) {
            return false;
        }
        if (LargeIslandWorldGenerator.active(level)) {
            return false;
        }
        AwtWorldGenerationData data = AwtWorldGenerationData.get(level);
        if (data.active() != null) {
            return false;
        }
        int x = chunk.getMiddleBlockX();
        int z = chunk.getMiddleBlockZ();
        BlockPos spawn = level.getSharedSpawnPos();
        if (!forced && distanceSquared(x, z, spawn.getX(), spawn.getZ()) < (long) SPAWN_DISTANCE * SPAWN_DISTANCE) {
            return false;
        }
        if (!forced) {
            if (data.wasCandidateAttempted(chunk.x, chunk.z)) {
                return false;
            }
            data.markCandidateAttempted(chunk.x, chunk.z);
            AncientWarfareCore.LOG.info("Testing natural AWT candidate chunk {}, {}", chunk.x, chunk.z);
        } else {
            level.getChunk(chunk.x, chunk.z);
        }
        for (AwtWorldGenerationData.TownTask town : data.towns()) {
            if (town.distanceSquared(x, z) < (long) TOWN_DISTANCE * TOWN_DISTANCE) {
                AncientWarfareCore.LOG.info("Rejected natural AWT candidate {}, {}: too close to town {}", x, z, town.name);
                return false;
            }
        }
        int y = surface(level, x, z) + 1;
        var biome = level.getBiome(new BlockPos(x, y, z));
        List<AwtWorldGenTemplateRegistry.Template> candidates = new ArrayList<>();
        String filter = normalize(nameFilter);
        for (var template : AwtWorldGenTemplateRegistry.templates()) {
            if ((filter.isBlank() || normalize(template.name()).contains(filter)) && (forced || template.acceptsBiome(biome))) {
                candidates.add(template);
            }
        }
        if (candidates.isEmpty()) {
            AncientWarfareCore.LOG.info("Rejected natural AWT candidate {}, {}: no template accepts biome {}", x, z,
                    biome.unwrapKey().map(key -> key.location().toString()).orElse("unknown"));
            return false;
        }
        RandomSource random = RandomSource.create(level.getSeed() ^ chunk.toLong());
        int totalWeight = candidates.stream().mapToInt(AwtWorldGenTemplateRegistry.Template::weight).sum();
        int roll = random.nextInt(Math.max(1, totalWeight));
        AwtWorldGenTemplateRegistry.Template selected = candidates.get(0);
        for (var candidate : candidates) {
            roll -= Math.max(1, candidate.weight());
            if (roll < 0) {
                selected = candidate;
                break;
            }
        }
        int halfSize = selected.chunks() * 8;
        int townMinX = x - halfSize;
        int townMinZ = z - halfSize;
        int townMaxX = x + halfSize - 1;
        int townMaxZ = z + halfSize - 1;
        for (AwsWorldGenerationData.Entry entry : AwsWorldGenerationData.get(level).entries()) {
            if (entry.intersects(townMinX, townMinZ, townMaxX, townMaxZ, 24)) {
                AncientWarfareCore.LOG.info("AWT candidate {}, {} claims priority over existing AWS {}", x, z,
                        entry.template());
            }
        }
        data.add(new AwtWorldGenerationData.TownTask(selected.path(), selected.name(), x, y, z));
        AncientWarfareCore.LOG.info("Queued phased AWT town {} at {}, {}, {}", selected.name(), x, y, z);
        return true;
    }

    public static void tick(ServerLevel level) {
        AwtWorldGenerationData data = AwtWorldGenerationData.get(level);
        if (data.removeFailed()) {
            releaseForcedChunks(level);
        }
        AwtWorldGenerationData.TownTask task = data.active();
        if (task == null) {
            releaseForcedChunks(level);
            return;
        }
        AwtWorldGenTemplateRegistry.Template template = AwtWorldGenTemplateRegistry.templates().stream()
                .filter(candidate -> candidate.path().equals(task.path)).findFirst().orElse(null);
        AwtTownPlacer.TownPlan plan;
        try {
            plan = plan(task);
        } catch (RuntimeException exception) {
            task.phase = AwtWorldGenerationData.Phase.FAILED;
            data.setDirty();
            AncientWarfareCore.LOG.warn("Unable to rebuild phased AWT plan {}", task.path, exception);
            return;
        }
        switch (task.phase) {
            case SURVEY -> survey(level, data, task, plan);
            case CLEAR -> clear(level, data, task, plan);
            case ROADS -> roads(level, data, task, plan);
            case WALLS -> templates(level, data, task, plan, plan.walls(), AwtWorldGenerationData.Phase.BUILDINGS);
            case BUILDINGS -> templates(level, data, task, plan, plan.buildings(), AwtWorldGenerationData.Phase.COMPLETE);
            default -> {
            }
        }
    }

    private static AwtTownPlacer.TownPlan plan(AwtWorldGenerationData.TownTask task) {
        String key = task.path + "@" + task.x + "," + task.y + "," + task.z;
        if (!key.equals(cachedPlanKey) || cachedPlan == null) {
            cachedPlan = AwtTownPlacer.plan(new BlockPos(task.x, task.y, task.z), task.path, Direction.NORTH);
            cachedPlanKey = key;
        }
        return cachedPlan;
    }

    private static void survey(ServerLevel level, AwtWorldGenerationData data,
                               AwtWorldGenerationData.TownTask task, AwtTownPlacer.TownPlan plan) {
        int samplesPerSide = Math.max(4, plan.totalSize() / 8);
        int total = samplesPerSide * samplesPerSide;
        int end = Math.min(total, task.progress + SURVEY_POINTS_PER_TICK);
        for (int index = task.progress; index < end; index++) {
            int sx = index % samplesPerSide;
            int sz = index / samplesPerSide;
            int x = plan.min().getX() + Math.min(plan.totalSize() - 1, sx * 8);
            int z = plan.min().getZ() + Math.min(plan.totalSize() - 1, sz * 8);
            if (!ensureLoaded(level, task, Set.of(ChunkPos.asLong(x >> 4, z >> 4)))) {
                break;
            }
            int y = surface(level, x, z);
            task.minSurface = Math.min(task.minSurface, y);
            task.maxSurface = Math.max(task.maxSurface, y);
            task.surfaceSamples.add(y);
            task.progress = index + 1;
        }
        if (task.progress >= total) {
            task.surfaceSamples.sort(Integer::compareTo);
            int low = percentile(task.surfaceSamples, 0.10D);
            int median = percentile(task.surfaceSamples, 0.50D);
            int high = percentile(task.surfaceSamples, 0.90D);
            int representativeRange = high - low;
            if (representativeRange > MAX_SURFACE_RANGE) {
                task.phase = AwtWorldGenerationData.Phase.FAILED;
                AncientWarfareCore.LOG.info("Rejected queued AWT town {} at {}, {} during survey: representative surface range {} exceeds {} (raw {}..{})",
                        task.name, task.x, task.z, representativeRange, MAX_SURFACE_RANGE,
                        task.minSurface, task.maxSurface);
            } else {
                task.y = median + 1;
                task.phase = AwtWorldGenerationData.Phase.CLEAR;
                AncientWarfareCore.LOG.info("Accepted AWT terrain for {} at {}, {}: level {}, representative range {}, raw {}..{}",
                        task.name, task.x, task.z, task.y, representativeRange,
                        task.minSurface, task.maxSurface);
            }
            task.progress = 0;
            task.surfaceSamples.clear();
        }
        data.setDirty();
    }

    private static int percentile(List<Integer> sorted, double percentile) {
        if (sorted.isEmpty()) {
            return 0;
        }
        int index = (int) Math.round((sorted.size() - 1) * percentile);
        return sorted.get(Math.max(0, Math.min(sorted.size() - 1, index)));
    }

    private static void clear(ServerLevel level, AwtWorldGenerationData data,
                              AwtWorldGenerationData.TownTask task, AwtTownPlacer.TownPlan plan) {
        int total = plan.totalSize() * plan.totalSize();
        int end = Math.min(total, task.progress + CLEAR_COLUMNS_PER_TICK);
        int floorY = task.y - 1;
        for (int index = task.progress; index < end; index++) {
            int lx = index % plan.totalSize();
            int lz = index / plan.totalSize();
            int x = plan.min().getX() + lx;
            int z = plan.min().getZ() + lz;
            if (!ensureLoaded(level, task, Set.of(ChunkPos.asLong(x >> 4, z >> 4)))) {
                break;
            }
            int oldY = surface(level, x, z);
            int clearTopY = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
            BlockState terrain = terrainBelowFluid(level, x, oldY, z);
            BlockState top = terrain.is(Blocks.SAND) || terrain.is(Blocks.RED_SAND)
                    ? terrain : Blocks.GRASS_BLOCK.defaultBlockState();
            BlockState fill = top.is(Blocks.SAND) || top.is(Blocks.RED_SAND) ? top : Blocks.DIRT.defaultBlockState();
            for (int y = clearTopY; y > floorY; y--) {
                level.setBlock(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
            for (int y = Math.min(oldY + 1, floorY); y < floorY; y++) {
                level.setBlock(new BlockPos(x, y, z), fill, Block.UPDATE_CLIENTS);
            }
            supportFoundationColumn(level, x, floorY - 1, z);
            level.setBlock(new BlockPos(x, floorY, z), top, Block.UPDATE_CLIENTS);
            task.progress = index + 1;
        }
        if (task.progress >= total) {
            task.phase = AwtWorldGenerationData.Phase.ROADS;
            task.progress = 0;
        }
        data.setDirty();
    }

    private static void roads(ServerLevel level, AwtWorldGenerationData data,
                              AwtWorldGenerationData.TownTask task, AwtTownPlacer.TownPlan plan) {
        int end = Math.min(plan.roads().size(), task.progress + ROAD_BLOCKS_PER_TICK);
        for (int index = task.progress; index < end; index++) {
            BlockPos pos = plan.roads().get(index);
            if (!ensureLoaded(level, task, Set.of(ChunkPos.asLong(pos.getX() >> 4, pos.getZ() >> 4)))) {
                break;
            }
            level.setBlock(new BlockPos(pos.getX(), task.y - 1, pos.getZ()),
                    Blocks.GRAVEL.defaultBlockState(), Block.UPDATE_CLIENTS);
            task.progress = index + 1;
        }
        if (task.progress >= plan.roads().size()) {
            task.phase = AwtWorldGenerationData.Phase.WALLS;
            task.progress = 0;
        }
        data.setDirty();
    }

    private static void supportFoundationColumn(ServerLevel level, int x, int startY, int z) {
        BlockState support = Blocks.SANDSTONE.defaultBlockState();
        for (int y = startY; y >= level.getMinBuildHeight(); y--) {
            BlockPos pos = new BlockPos(x, y, z);
            BlockState state = level.getBlockState(pos);
            if (!state.isAir() && state.getFluidState().isEmpty()) {
                break;
            }
            level.setBlock(pos, support, Block.UPDATE_CLIENTS);
        }
    }

    private static void templates(ServerLevel level, AwtWorldGenerationData data,
                                  AwtWorldGenerationData.TownTask task, AwtTownPlacer.TownPlan plan,
                                  List<AwtTownPlacer.PlannedTemplate> placements,
                                  AwtWorldGenerationData.Phase next) {
        if (task.progress < placements.size()) {
            AwtTownPlacer.PlannedTemplate old = placements.get(task.progress);
            if (!ensureLoaded(level, task, AwsTemplatePlacer.requiredChunks(old.min(), old.templatePath(), old.facing()))) {
                return;
            }
            AwtTownPlacer.placePlannedTemplate(level, old, plan.occupiedBlocks());
            task.progress++;
        }
        if (task.progress >= placements.size()) {
            task.phase = next;
            task.progress = 0;
            if (next == AwtWorldGenerationData.Phase.COMPLETE) {
                AwsTemplatePlacer.refreshHorizontalConnections(level, plan.occupiedBlocks());
                configureTownFlags(level, plan);
                releaseForcedChunks(level);
                AncientWarfareCore.LOG.info("Completed phased AWT town {} at {}, {}, {}", task.name, task.x, task.y, task.z);
            }
        }
        data.setDirty();
    }

    private static void configureTownFlags(ServerLevel level, AwtTownPlacer.TownPlan plan) {
        BlockPos min = new BlockPos(plan.min().getX(), level.getMinBuildHeight(), plan.min().getZ());
        BlockPos max = new BlockPos(plan.min().getX() + plan.totalSize() - 1,
                level.getMaxBuildHeight() - 1, plan.min().getZ() + plan.totalSize() - 1);
        for (AwtTownPlacer.PlannedTemplate placement : concat(plan.walls(), plan.buildings())) {
            for (long packed : AwsTemplatePlacer.occupiedBlocks(
                    placement.min(), placement.templatePath(), placement.facing())) {
                BlockPos pos = BlockPos.of(packed);
                if (level.getBlockEntity(pos) instanceof net.shadowmage.ancientwarfare.core.tile.ProtectionFlagBlockEntity flag) {
                    flag.configureTerritory(min, max);
                }
            }
        }
    }

    private static List<AwtTownPlacer.PlannedTemplate> concat(List<AwtTownPlacer.PlannedTemplate> first,
                                                               List<AwtTownPlacer.PlannedTemplate> second) {
        List<AwtTownPlacer.PlannedTemplate> result = new java.util.ArrayList<>(first.size() + second.size());
        result.addAll(first);
        result.addAll(second);
        return result;
    }

    private static int surface(ServerLevel level, int x, int z) {
        return level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1;
    }

    private static BlockState terrainBelowFluid(ServerLevel level, int x, int startY, int z) {
        for (int y = startY; y >= level.getMinBuildHeight(); y--) {
            BlockState state = level.getBlockState(new BlockPos(x, y, z));
            if (!state.isAir() && state.getFluidState().isEmpty()) {
                return state;
            }
        }
        return Blocks.GRASS_BLOCK.defaultBlockState();
    }

    private static boolean ensureLoaded(ServerLevel level, AwtWorldGenerationData.TownTask task, Set<Long> chunks) {
        BlockPos owner = new BlockPos(task.x, task.y, task.z);
        if (!owner.equals(forcedOwner) || !FORCED_CHUNKS.equals(chunks)) {
            releaseForcedChunks(level);
            forcedOwner = owner;
            for (long value : chunks) {
                ChunkPos chunk = new ChunkPos(value);
                if (AWCorePlatform.setChunkForced(level, owner, chunk, true, true)) {
                    FORCED_CHUNKS.add(value);
                }
            }
        }
        for (long value : chunks) {
            ChunkPos chunk = new ChunkPos(value);
            if (!level.hasChunk(chunk.x, chunk.z)) {
                return false;
            }
        }
        return true;
    }

    private static void releaseForcedChunks(ServerLevel level) {
        if (forcedOwner != null) {
            for (long value : Set.copyOf(FORCED_CHUNKS)) {
                AWCorePlatform.setChunkForced(level, forcedOwner, new ChunkPos(value), false, true);
            }
        }
        FORCED_CHUNKS.clear();
        forcedOwner = null;
    }

    private static long distanceSquared(int x1, int z1, int x2, int z2) {
        long dx = (long) x1 - x2;
        long dz = (long) z1 - z2;
        return dx * dx + dz * dz;
    }

    private static String normalize(String value) {
        return value == null ? "" : value.toLowerCase().replace(" ", "").replace("_", "").replace("-", "");
    }
}
