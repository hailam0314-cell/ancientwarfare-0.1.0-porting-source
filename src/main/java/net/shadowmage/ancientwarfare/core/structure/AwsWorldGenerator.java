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
import net.minecraft.tags.FluidTags;
import net.shadowmage.ancientwarfare.core.AncientWarfareCore;

import java.util.ArrayList;
import java.util.List;

public final class AwsWorldGenerator {
    public static final double GENERATION_CHANCE = 1.0D / 144.0D;
    // One AWS candidate per 12x12 chunk region keeps exploration useful without crowding the world.
    private static final int CANDIDATE_REGION_SIZE = 12;
    private static final int MIN_AWS_DISTANCE = 192;
    private static final int MIN_AQUATIC_AWS_DISTANCE = 320;
    private static final int SPAWN_PROTECTION_RANGE = 400;
    private static final int MAX_TEMPLATE_ATTEMPTS = 16;
    private static boolean generating;

    private AwsWorldGenerator() {}

    public static boolean isGenerating() {
        return generating;
    }

    public static boolean generateAt(ServerLevel level, ChunkPos chunk, boolean forced) {
        if (level.dimension() != Level.OVERWORLD) {
            return false;
        }
        long seed = level.getSeed() ^ (long) chunk.x * 341873128712L ^ (long) chunk.z * 132897987541L;
        RandomSource random = RandomSource.create(seed);
        if (!forced && !isCandidateChunk(level.getSeed(), chunk)) {
            return false;
        }

        int x = chunk.getMinBlockX() + random.nextInt(16);
        int z = chunk.getMinBlockZ() + random.nextInt(16);
        BlockPos spawn = level.getSharedSpawnPos();
        long dx = (long) x - spawn.getX();
        long dz = (long) z - spawn.getZ();
        if (!forced && dx * dx + dz * dz < (long) SPAWN_PROTECTION_RANGE * SPAWN_PROTECTION_RANGE) {
            return false;
        }

        int surfaceY = surfaceY(level, x, z);
        if (surfaceY <= level.getMinBuildHeight()) {
            return false;
        }
        var biome = level.getBiome(new BlockPos(x, surfaceY, z));
        boolean waterSite = level.getFluidState(new BlockPos(x, surfaceY, z)).is(FluidTags.WATER);
        if (waterSite && !forced && LargeIslandWorldGenerator.tryQueue(level, x, surfaceY, z, random)) {
            return true;
        }
        List<AwsWorldGenTemplateRegistry.Template> candidates = new ArrayList<>();
        for (var template : AwsWorldGenTemplateRegistry.templates()) {
            if (template.acceptsBiome(biome) && template.aquatic() == waterSite) {
                candidates.add(template);
            }
        }
        AwsWorldGenerationData data = AwsWorldGenerationData.get(level);
        Direction facing = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        for (int attempt = 0; attempt < MAX_TEMPLATE_ATTEMPTS && !candidates.isEmpty(); attempt++) {
            var template = removeWeighted(candidates, random);
            BlockPos origin = new BlockPos(x, surfaceY + 1, z);
            BlockPos min = template.minFor(origin, facing);
            int maxX = min.getX() + template.rotatedSizeX(facing) - 1;
            int maxZ = min.getZ() + template.rotatedSizeZ(facing) - 1;
            if (!canPlace(level, data, template, min, maxX, maxZ, x, z)
                    || !terrainAcceptable(level, template, min, maxX, maxZ, surfaceY)) {
                continue;
            }
            generating = true;
            try {
                level.getChunk(min);
                level.getChunk(new BlockPos(maxX, min.getY(), maxZ));
                if (template.ground()) {
                    levelTerrain(level, template, min, maxX, maxZ, surfaceY);
                }
                boolean clearAir = template.ground() && !template.preserveBlocks();
                if (!AwsTemplatePlacer.placeAtMin(level, min, template.path(), facing, clearAir)) {
                    continue;
                }
            } finally {
                generating = false;
            }
            data.add(new AwsWorldGenerationData.Entry(template.path(), min.getX(), min.getY(), min.getZ(), maxX,
                    min.getY() + template.sizeY() - 1, maxZ, facing.get2DDataValue()));
            AncientWarfareCore.LOG.info("Naturally generated AWS {} at {} facing {}", template.path(), origin, facing);
            return true;
        }
        return false;
    }

    public static boolean isCandidateChunk(long worldSeed, ChunkPos chunk) {
        int regionX = Math.floorDiv(chunk.x, CANDIDATE_REGION_SIZE);
        int regionZ = Math.floorDiv(chunk.z, CANDIDATE_REGION_SIZE);
        long regionSeed = worldSeed ^ (long) regionX * 341873128712L ^ (long) regionZ * 132897987541L
                ^ 0x41A7C1E57A9DL;
        RandomSource random = RandomSource.create(regionSeed);
        int candidateX = regionX * CANDIDATE_REGION_SIZE + random.nextInt(CANDIDATE_REGION_SIZE);
        int candidateZ = regionZ * CANDIDATE_REGION_SIZE + random.nextInt(CANDIDATE_REGION_SIZE);
        return chunk.x == candidateX && chunk.z == candidateZ;
    }

    private static AwsWorldGenTemplateRegistry.Template removeWeighted(
            List<AwsWorldGenTemplateRegistry.Template> candidates, RandomSource random) {
        int total = candidates.stream().mapToInt(AwsWorldGenTemplateRegistry.Template::selectionWeight).sum();
        int selected = random.nextInt(Math.max(1, total));
        for (int i = 0; i < candidates.size(); i++) {
            selected -= candidates.get(i).selectionWeight();
            if (selected < 0) {
                return candidates.remove(i);
            }
        }
        return candidates.remove(candidates.size() - 1);
    }

    private static boolean canPlace(ServerLevel level, AwsWorldGenerationData data, AwsWorldGenTemplateRegistry.Template template,
                                    BlockPos min, int maxX, int maxZ, int x, int z) {
        for (AwtWorldGenerationData.TownTask town : AwtWorldGenerationData.get(level).towns()) {
            if (town.phase == AwtWorldGenerationData.Phase.FAILED) {
                continue;
            }
            AwtWorldGenTemplateRegistry.Template townTemplate = AwtWorldGenTemplateRegistry.templates().stream()
                    .filter(candidate -> candidate.path().equals(town.path)).findFirst().orElse(null);
            int halfSize = townTemplate == null ? 192 : townTemplate.chunks() * 8;
            if (min.getX() <= town.x + halfSize + 32 && maxX >= town.x - halfSize - 32
                    && min.getZ() <= town.z + halfSize + 32 && maxZ >= town.z - halfSize - 32) {
                return false;
            }
        }
        for (AwsWorldGenerationData.Entry entry : data.entries()) {
            if (entry.intersects(min.getX(), min.getZ(), maxX, maxZ, Math.max(4, template.border()))) {
                return false;
            }
            int minimumDistance = template.aquatic() ? MIN_AQUATIC_AWS_DISTANCE : MIN_AWS_DISTANCE;
            if (entry.horizontalDistanceSquared(x, z) < (long) minimumDistance * minimumDistance) {
                return false;
            }
            if (entry.template().equals(template.path())) {
                long distance = template.minDuplicateDistance();
                if (entry.horizontalDistanceSquared(x, z) < distance * distance) {
                    return false;
                }
            }
            if (template.unique() && entry.template().equals(template.path())) {
                return false;
            }
        }
        return true;
    }

    private static boolean terrainAcceptable(ServerLevel level, AwsWorldGenTemplateRegistry.Template template,
                                             BlockPos min, int maxX, int maxZ, int targetY) {
        if (template.aquatic()) {
            return aquaticTerrainAcceptable(level, template, min, maxX, maxZ, targetY);
        }
        int minSurface = Integer.MAX_VALUE;
        int maxSurface = Integer.MIN_VALUE;
        int step = Math.max(1, Math.min(maxX - min.getX() + 1, maxZ - min.getZ() + 1) / 8);
        for (int x = min.getX(); x <= maxX; x += step) {
            for (int z = min.getZ(); z <= maxZ; z += step) {
                int surface = surfaceY(level, x, z);
                minSurface = Math.min(minSurface, surface);
                maxSurface = Math.max(maxSurface, surface);
                if (!level.getFluidState(new BlockPos(x, surface, z)).isEmpty()) {
                    return false;
                }
            }
        }
        int leveling = Math.max(2, template.leveling());
        int fill = Math.max(2, template.fill());
        return maxSurface - targetY <= leveling && targetY - minSurface <= fill
                && maxSurface - minSurface <= Math.max(leveling, fill);
    }

    private static boolean aquaticTerrainAcceptable(ServerLevel level, AwsWorldGenTemplateRegistry.Template template,
                                                     BlockPos min, int maxX, int maxZ, int waterY) {
        int step = Math.max(2, Math.min(maxX - min.getX() + 1, maxZ - min.getZ() + 1) / 8);
        int samples = 0;
        int waterSamples = 0;
        int minDepth = Integer.MAX_VALUE;
        int maxDepth = Integer.MIN_VALUE;
        for (int x = min.getX(); x <= maxX; x += step) {
            for (int z = min.getZ(); z <= maxZ; z += step) {
                samples++;
                int localSurface = surfaceY(level, x, z);
                if (!level.getFluidState(new BlockPos(x, localSurface, z)).is(FluidTags.WATER)
                        || Math.abs(localSurface - waterY) > 1) {
                    continue;
                }
                waterSamples++;
                int floor = level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z) - 1;
                int depth = localSurface - floor;
                minDepth = Math.min(minDepth, depth);
                maxDepth = Math.max(maxDepth, depth);
            }
        }
        if (waterSamples * 4 < samples * 3) {
            return false;
        }
        int requiredMin = Math.max(1, template.minWaterDepth());
        int requiredMax = Math.max(requiredMin, template.maxWaterDepth());
        return minDepth >= requiredMin && maxDepth <= requiredMax;
    }

    private static void levelTerrain(ServerLevel level, AwsWorldGenTemplateRegistry.Template template,
                                     BlockPos min, int maxX, int maxZ, int targetY) {
        BlockState top = level.getBlockState(new BlockPos(min.getX(), targetY, min.getZ()));
        if (top.isAir() || !top.getFluidState().isEmpty()) {
            top = Blocks.GRASS_BLOCK.defaultBlockState();
        }
        BlockState fill = top.is(Blocks.SAND) || top.is(Blocks.RED_SAND) ? top : Blocks.DIRT.defaultBlockState();
        int clearTop = Math.min(level.getMaxBuildHeight() - 1, targetY + Math.max(8, template.leveling()));
        for (int x = min.getX(); x <= maxX; x++) {
            for (int z = min.getZ(); z <= maxZ; z++) {
                int oldSurface = surfaceY(level, x, z);
                for (int y = oldSurface; y > targetY && y <= clearTop; y--) {
                    level.setBlock(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
                for (int y = Math.min(oldSurface + 1, targetY); y < targetY; y++) {
                    level.setBlock(new BlockPos(x, y, z), fill, Block.UPDATE_CLIENTS);
                }
                level.setBlock(new BlockPos(x, targetY, z), top, Block.UPDATE_CLIENTS);
            }
        }
    }

    private static int surfaceY(ServerLevel level, int x, int z) {
        return level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1;
    }
}
