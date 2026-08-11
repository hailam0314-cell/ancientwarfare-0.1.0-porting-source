package net.shadowmage.ancientwarfare.core.structure;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.shadowmage.ancientwarfare.core.AncientWarfareCore;
import net.shadowmage.ancientwarfare.core.common.platform.AWCorePlatform;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public final class LargeIslandWorldGenerator {
    private static final int LARGE_ISLAND_ROLL = 8;
    private static final int MIN_LARGE_ISLAND_DISTANCE = 640;
    private static final int MIN_INTERNAL_WATER_PERCENT = 75;
    private static final int MAX_REPLACEABLE_AQUATIC_AWS_AREA = 500;
    private static BlockPos forcedOwner;
    private static ChunkPos forcedChunk;

    private LargeIslandWorldGenerator() {}

    public static boolean active(ServerLevel level) {
        return LargeIslandWorldGenerationData.get(level).active() != null;
    }

    public static boolean tryQueue(ServerLevel level, int x, int waterY, int z, RandomSource random) {
        LargeIslandWorldGenerationData data = LargeIslandWorldGenerationData.get(level);
        if (data.active() != null || random.nextInt(LARGE_ISLAND_ROLL) != 0) {
            return false;
        }
        var biome = level.getBiome(new BlockPos(x, waterY, z));
        List<AwsWorldGenTemplateRegistry.Template> candidates = new ArrayList<>();
        for (var template : AwsWorldGenTemplateRegistry.largeAquaticTemplates()) {
            if (template.acceptsBiome(biome)) {
                candidates.add(template);
            }
        }
        if (candidates.isEmpty()) {
            return false;
        }
        AwsWorldGenTemplateRegistry.Template selected = removeWeighted(candidates, random);
        Direction facing = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        BlockPos origin = new BlockPos(x, waterY + 1, z);
        BlockPos min = selected.minFor(origin, facing);
        int maxX = min.getX() + selected.rotatedSizeX(facing) - 1;
        int maxZ = min.getZ() + selected.rotatedSizeZ(facing) - 1;
        for (AwtWorldGenerationData.TownTask town : AwtWorldGenerationData.get(level).towns()) {
            if (town.phase == AwtWorldGenerationData.Phase.FAILED) {
                continue;
            }
            AwtWorldGenTemplateRegistry.Template townTemplate = AwtWorldGenTemplateRegistry.templates().stream()
                    .filter(candidate -> candidate.path().equals(town.path)).findFirst().orElse(null);
            int halfSize = townTemplate == null ? 192 : townTemplate.chunks() * 8;
            if (min.getX() <= town.x + halfSize + 48 && maxX >= town.x - halfSize - 48
                    && min.getZ() <= town.z + halfSize + 48 && maxZ >= town.z - halfSize - 48) {
                return false;
            }
        }
        for (AwsWorldGenerationData.Entry entry : AwsWorldGenerationData.get(level).entries()) {
            if (isReplaceableSmallAquaticAws(entry)) {
                continue;
            }
            if (entry.intersects(min.getX(), min.getZ(), maxX, maxZ, Math.max(32, selected.border()))) {
                return false;
            }
            if (entry.horizontalDistanceSquared(x, z)
                    < (long) MIN_LARGE_ISLAND_DISTANCE * MIN_LARGE_ISLAND_DISTANCE) {
                return false;
            }
            if (entry.template().equals(selected.path())) {
                long distance = selected.minDuplicateDistance();
                if (entry.horizontalDistanceSquared(x, z) < distance * distance) {
                    return false;
                }
            }
        }
        LargeIslandWorldGenerationData.Task task = new LargeIslandWorldGenerationData.Task(
                selected.path(), selected.name(), min.getX(), min.getY(), min.getZ(), facing.get2DDataValue());
        data.setActive(task);
        AncientWarfareCore.LOG.info("Queued phased large island {} at {} facing {}", selected.name(), origin, facing);
        return true;
    }

    public static void tick(ServerLevel level) {
        LargeIslandWorldGenerationData data = LargeIslandWorldGenerationData.get(level);
        LargeIslandWorldGenerationData.Task task = data.active();
        if (task == null) {
            releaseForcedChunk(level);
            return;
        }
        AwsWorldGenTemplateRegistry.Template template = AwsWorldGenTemplateRegistry.largeAquaticTemplates().stream()
                .filter(candidate -> candidate.path().equals(task.path)).findFirst().orElse(null);
        if (template == null) {
            AncientWarfareCore.LOG.warn("Discarding missing phased island template {}", task.path);
            data.setActive(null);
            releaseForcedChunk(level);
            return;
        }
        Direction facing = Direction.from2DDataValue(task.facing);
        BlockPos min = new BlockPos(task.minX, task.minY, task.minZ);
        AwsTemplatePlacer.ChunkLayout layout = AwsTemplatePlacer.chunkLayout(min, task.path, facing);
        if (task.progress >= layout.count()) {
            if (task.phase == LargeIslandWorldGenerationData.Phase.SURVEY) {
                task.phase = LargeIslandWorldGenerationData.Phase.BUILD;
                task.progress = 0;
                removeSmallAquaticAws(level, task, template, min, facing);
                data.setDirty();
                AncientWarfareCore.LOG.info("Accepted large island survey for {}; starting {} chunk slices",
                        task.name, layout.count());
                return;
            }
            if (task.phase == LargeIslandWorldGenerationData.Phase.BUILD) {
                task.phase = LargeIslandWorldGenerationData.Phase.CONNECT;
                task.progress = 0;
                data.setDirty();
                return;
            }
            if (task.phase == LargeIslandWorldGenerationData.Phase.CONNECT) {
                task.phase = LargeIslandWorldGenerationData.Phase.CONFIGURE;
                task.progress = 0;
                data.setDirty();
                return;
            }
            AwsTemplatePlacer.finishPhasedPlacement(level, min, task.path, facing);
            int maxX = min.getX() + template.rotatedSizeX(facing) - 1;
            int maxZ = min.getZ() + template.rotatedSizeZ(facing) - 1;
            AwsWorldGenerationData.get(level).add(new AwsWorldGenerationData.Entry(task.path, min.getX(), min.getY(),
                    min.getZ(), maxX, min.getY() + template.sizeY() - 1, maxZ, facing.get2DDataValue()));
            AncientWarfareCore.LOG.info("Completed phased large island {} at {}", task.name, min);
            data.setActive(null);
            releaseForcedChunk(level);
            return;
        }
        ChunkPos chunk = layout.chunk(task.progress);
        if (!ensureLoaded(level, min, chunk)) {
            return;
        }
        if (task.phase == LargeIslandWorldGenerationData.Phase.SURVEY) {
            boolean boundary = isBoundaryChunk(layout, chunk);
            SurveyResult survey = surveyChunk(level, chunk, boundary);
            if (!survey.accepted()) {
                AncientWarfareCore.LOG.info(
                        "Rejected large island {}: chunk {} has {}/{} water samples ({}%); boundary={}",
                        task.name, chunk, survey.waterSamples(), survey.totalSamples(), survey.waterPercent(), boundary);
                data.setActive(null);
                releaseForcedChunk(level);
                return;
            }
        } else if (task.phase == LargeIslandWorldGenerationData.Phase.BUILD) {
            if (!AwsTemplatePlacer.placeChunk(level, min, task.path, facing, chunk)) {
                data.setActive(null);
                releaseForcedChunk(level);
                return;
            }
        } else if (task.phase == LargeIslandWorldGenerationData.Phase.CONNECT) {
            AwsTemplatePlacer.connectChunk(level, min, task.path, facing, chunk);
        } else {
            AwsTemplatePlacer.configureChunk(level, min, task.path, facing, chunk);
        }
        task.progress++;
        data.setDirty();
        releaseForcedChunk(level);
    }

    private static boolean isBoundaryChunk(AwsTemplatePlacer.ChunkLayout layout, ChunkPos chunk) {
        return chunk.x == layout.minChunkX() || chunk.x == layout.maxChunkX()
                || chunk.z == layout.minChunkZ() || chunk.z == layout.maxChunkZ();
    }

    private static SurveyResult surveyChunk(ServerLevel level, ChunkPos chunk, boolean boundary) {
        int samples = 0;
        int water = 0;
        for (int x = chunk.getMinBlockX() + 2; x <= chunk.getMaxBlockX(); x += 4) {
            for (int z = chunk.getMinBlockZ() + 2; z <= chunk.getMaxBlockZ(); z += 4) {
                samples++;
                int surface = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1;
                if (!level.getFluidState(new BlockPos(x, surface, z)).is(FluidTags.WATER)) {
                    continue;
                }
                water++;
            }
        }
        int waterPercent = samples == 0 ? 0 : water * 100 / samples;
        boolean accepted = boundary ? water == samples : waterPercent >= MIN_INTERNAL_WATER_PERCENT;
        return new SurveyResult(accepted, water, samples, waterPercent);
    }

    private record SurveyResult(boolean accepted, int waterSamples, int totalSamples, int waterPercent) {}

    private static boolean isReplaceableSmallAquaticAws(AwsWorldGenerationData.Entry entry) {
        AwsWorldGenTemplateRegistry.Template template = AwsWorldGenTemplateRegistry.templates().stream()
                .filter(candidate -> candidate.path().equals(entry.template()))
                .findFirst().orElse(null);
        return template != null && template.aquatic()
                && (long) template.sizeX() * template.sizeZ() <= MAX_REPLACEABLE_AQUATIC_AWS_AREA;
    }

    private static void removeSmallAquaticAws(ServerLevel level, LargeIslandWorldGenerationData.Task task,
                                              AwsWorldGenTemplateRegistry.Template island, BlockPos islandMin,
                                              Direction islandFacing) {
        AwsWorldGenerationData data = AwsWorldGenerationData.get(level);
        List<AwsWorldGenerationData.Entry> removed = new ArrayList<>();
        int islandMaxX = islandMin.getX() + island.rotatedSizeX(islandFacing) - 1;
        int islandMaxZ = islandMin.getZ() + island.rotatedSizeZ(islandFacing) - 1;
        for (AwsWorldGenerationData.Entry entry : List.copyOf(data.entries())) {
            if (!isReplaceableSmallAquaticAws(entry)
                    || !entry.intersects(islandMin.getX(), islandMin.getZ(), islandMaxX, islandMaxZ, 0)) {
                continue;
            }
            Direction facing = Direction.from2DDataValue(entry.facing());
            Set<Long> occupied = AwsTemplatePlacer.occupiedBlocks(
                    new BlockPos(entry.minX(), entry.minY(), entry.minZ()), entry.template(), facing);
            for (long packed : occupied) {
                BlockPos pos = BlockPos.of(packed);
                level.removeBlockEntity(pos);
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            }
            removed.add(entry);
            AncientWarfareCore.LOG.info("Removed small aquatic AWS {} for large island {}", entry.template(), task.name);
        }
        if (!removed.isEmpty()) {
            data.entries().removeAll(removed);
            data.setDirty();
        }
    }

    private static boolean ensureLoaded(ServerLevel level, BlockPos owner, ChunkPos chunk) {
        if (!owner.equals(forcedOwner) || !chunk.equals(forcedChunk)) {
            releaseForcedChunk(level);
            if (AWCorePlatform.setChunkForced(level, owner, chunk, true, true)) {
                forcedOwner = owner;
                forcedChunk = chunk;
            }
        }
        level.getChunk(chunk.x, chunk.z);
        return level.hasChunk(chunk.x, chunk.z);
    }

    private static void releaseForcedChunk(ServerLevel level) {
        if (forcedOwner != null && forcedChunk != null) {
            AWCorePlatform.setChunkForced(level, forcedOwner, forcedChunk, false, true);
        }
        forcedOwner = null;
        forcedChunk = null;
    }

    private static AwsWorldGenTemplateRegistry.Template removeWeighted(
            List<AwsWorldGenTemplateRegistry.Template> candidates, RandomSource random) {
        int total = candidates.stream().mapToInt(AwsWorldGenTemplateRegistry.Template::selectionWeight).sum();
        int selected = random.nextInt(Math.max(1, total));
        for (var candidate : candidates) {
            selected -= Math.max(1, candidate.selectionWeight());
            if (selected < 0) {
                return candidate;
            }
        }
        return candidates.get(candidates.size() - 1);
    }
}
