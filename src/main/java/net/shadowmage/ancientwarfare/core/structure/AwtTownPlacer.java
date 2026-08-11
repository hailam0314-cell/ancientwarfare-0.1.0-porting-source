package net.shadowmage.ancientwarfare.core.structure;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.shadowmage.ancientwarfare.core.AncientWarfareCore;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;

public final class AwtTownPlacer {
    private static final String RESOURCE_ROOT = "/assets/" + AncientWarfareCore.MOD_ID + "/template/";
    private static final int ROAD_SETBACK = 1;
    private static final Map<String, String> LEGACY_TEMPLATE_ALIASES = Map.ofEntries(
            Map.entry("empirecitywallballstaewalltower", "EmpireCityWallBallistaeWallTower"),
            Map.entry("empirecitygenwatchcommanderstower", "EmpireCityGenWatchCommanderTower"),
            Map.entry("empiretownstockbarn", "EmpireTownGenStockBarn"),
            Map.entry("noggtowngenruinedhouse", "NoggRuinedHouse"),
            Map.entry("smingoltowngenlargeinvasionforce", "NoggTownGenSmingolLargeInvasionForce"),
            Map.entry("norskatowngencraftsmanglasworker", "NorskaTownGenCraftsmanGlassWorker"),
            Map.entry("norskatowngentaverntheragnorok", "NorskaTownGenTavernBaldursBladdered"),
            Map.entry("sarkonidtowngenbank", "SarkonidTownGenInn")
    );
    private static Map<String, AwsTemplateRef> awsByName;

    private AwtTownPlacer() {}

    public static boolean place(Level level, BlockPos origin, String townPath, Direction facing) {
        if (townPath == null || townPath.isBlank()) {
            return false;
        }
        try {
            TownTemplate template = TownTemplate.load(townPath);
            new Runtime(template, level, origin, facing).place();
            return true;
        } catch (RuntimeException exception) {
            AncientWarfareCore.LOG.warn("Unable to place AWT town {}", townPath, exception);
            return false;
        }
    }

    public static TownPlan plan(BlockPos origin, String townPath, Direction facing) {
        if (townPath == null || townPath.isBlank()) {
            throw new IllegalArgumentException("Missing AWT template path");
        }
        TownTemplate template = TownTemplate.load(townPath);
        return new Runtime(template, null, origin, facing, true).plan(townPath);
    }

    public static boolean placePlannedTemplate(Level level, PlannedTemplate placement, Set<Long> protectedBlocks) {
        return AwsTemplatePlacer.placeAtMinPreserving(
                level, placement.min(), placement.templatePath(), placement.facing(), protectedBlocks);
    }

    public record TownPlan(String path, String name, BlockPos origin, BlockPos min, int totalSize,
                           List<BlockPos> roads, List<PlannedTemplate> walls, List<PlannedTemplate> buildings,
                           Set<Long> occupiedBlocks) {}

    public record PlannedTemplate(String templatePath, BlockPos min, Direction facing) {}

    private static AwsTemplateRef awsTemplate(String templateName) {
        if (awsByName == null) {
            awsByName = buildAwsNameIndex();
        }
        String normalized = normalizeTemplateName(templateName);
        String alias = LEGACY_TEMPLATE_ALIASES.get(normalized);
        return awsByName.get(normalizeTemplateName(alias == null ? templateName : alias));
    }

    private static Map<String, AwsTemplateRef> buildAwsNameIndex() {
        Map<String, AwsTemplateRef> result = new HashMap<>();
        for (String path : AwsTemplateIndex.allTemplates()) {
            try {
                AwsTemplateRef ref = AwsTemplateRef.load(path);
                putPreferredAwtTemplate(result, normalizeTemplateName(ref.name()), ref);
                String fileName = path.substring(path.lastIndexOf('/') + 1);
                if (fileName.endsWith(".aws")) {
                    putPreferredAwtTemplate(result, normalizeTemplateName(fileName.substring(0, fileName.length() - 4)), ref);
                }
            } catch (RuntimeException exception) {
                AncientWarfareCore.LOG.debug("Unable to index AWS template {}", path, exception);
            }
        }
        return result;
    }

    private static void putPreferredAwtTemplate(Map<String, AwsTemplateRef> result, String name, AwsTemplateRef candidate) {
        AwsTemplateRef current = result.get(name);
        if (current == null || awtPathPriority(candidate.path()) > awtPathPriority(current.path())) {
            result.put(name, candidate);
        }
    }

    private static int awtPathPriority(String path) {
        String normalized = path.toLowerCase(Locale.ROOT).replace('\\', '/');
        if (normalized.contains("/towns/town structures/")) {
            return 3;
        }
        if (normalized.contains("/towns/unique/") || normalized.contains("/towns/wall/")) {
            return 2;
        }
        if (normalized.contains("/towns/")) {
            return 1;
        }
        return 0;
    }

    private static String normalizeTemplateName(String name) {
        return name.toLowerCase(Locale.ROOT).replace(" ", "").replace("_", "").replace("-", "");
    }

    private static List<String> readLines(String templatePath) {
        String resource = RESOURCE_ROOT + templatePath;
        try (InputStream stream = AwtTownPlacer.class.getResourceAsStream(resource)) {
            if (stream == null) {
                throw new IllegalArgumentException("Missing template resource: " + resource);
            }
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                return reader.lines().toList();
            }
        } catch (IOException exception) {
            throw new IllegalArgumentException("Unable to read template: " + templatePath, exception);
        }
    }

    private record AwsTemplateRef(String path, String name, int sizeX, int sizeY, int sizeZ, int offsetX, int offsetY, int offsetZ) {
        static AwsTemplateRef load(String path) {
            String name = "";
            int[] size = new int[]{1, 1, 1};
            int[] offset = new int[]{0, 0, 0};
            for (String line : readLines(path)) {
                if (line.startsWith("name=")) {
                    name = line.substring("name=".length()).trim();
                } else if (line.startsWith("size=")) {
                    size = parseTriplet(line.substring("size=".length()));
                } else if (line.startsWith("offset=")) {
                    offset = parseTriplet(line.substring("offset=".length()));
                }
            }
            if (name.isBlank()) {
                String fileName = path.substring(path.lastIndexOf('/') + 1);
                name = fileName.endsWith(".aws") ? fileName.substring(0, fileName.length() - 4) : fileName;
            }
            return new AwsTemplateRef(path, name, size[0], size[1], size[2], offset[0], offset[1], offset[2]);
        }

        int rotatedWidth(Direction facing) {
            return facing.getAxis() == Direction.Axis.Z ? sizeX : sizeZ;
        }

        int rotatedLength(Direction facing) {
            return facing.getAxis() == Direction.Axis.Z ? sizeZ : sizeX;
        }
    }

    private record TownTemplate(String name, int minSize, int maxSize, int townBlockSize, int townPlotSize,
                                int buildingExpansion, int wallStyle, int wallSize, int exteriorSize,
                                int exteriorPlotSize, int interiorEmptyPlotChance, List<String> roadBlocks,
                                Map<Integer, TownWallEntry> wallIds, List<TownWallEntry> corners,
                                List<TownWallEntry> walls, List<TownWallEntry> gates,
                                List<TownWallEntry> leftGates, List<TownWallEntry> rightGates,
                                Map<Integer, int[]> wallPatterns, TownStructureEntry lamp,
                                List<TownStructureEntry> uniqueStructures, List<TownStructureEntry> mainStructures,
                                List<TownStructureEntry> houseStructures, List<TownStructureEntry> cosmeticStructures,
                                List<TownStructureEntry> exteriorStructures) {
        static TownTemplate load(String path) {
            Builder builder = new Builder();
            List<String> lines = readLines(path);
            for (int i = 0; i < lines.size(); i++) {
                String line = lines.get(i).trim();
                String lower = line.toLowerCase(Locale.ROOT);
                if (lower.startsWith("header:")) {
                    i = parseHeader(lines, i + 1, builder);
                } else if (lower.startsWith("walls:")) {
                    i = parseWalls(lines, i + 1, builder);
                } else if (lower.startsWith("wallpatterns:")) {
                    i = parseWallPatterns(lines, i + 1, builder);
                } else if (lower.startsWith("uniquestructures:")) {
                    i = parseStructures(lines, i + 1, ":enduniquestructures", builder.uniqueStructures, false);
                } else if (lower.startsWith("mainstructures:")) {
                    i = parseStructures(lines, i + 1, ":endmainstructures", builder.mainStructures, false);
                } else if (lower.startsWith("housestructures:")) {
                    i = parseStructures(lines, i + 1, ":endhousestructures", builder.houseStructures, true);
                } else if (lower.startsWith("cosmeticstructures:")) {
                    i = parseStructures(lines, i + 1, ":endcosmeticstructures", builder.cosmeticStructures, true);
                } else if (lower.startsWith("exteriorstructures:")) {
                    i = parseStructures(lines, i + 1, ":endexteriorstructures", builder.exteriorStructures, true);
                }
            }
            return builder.build();
        }
    }

    private static int parseHeader(List<String> lines, int start, Builder builder) {
        int i = start;
        for (; i < lines.size(); i++) {
            String line = lines.get(i).trim();
            String lower = line.toLowerCase(Locale.ROOT);
            if (lower.startsWith(":endheader")) {
                break;
            }
            int equals = line.indexOf('=');
            if (equals < 0) {
                continue;
            }
            String key = line.substring(0, equals).trim().toLowerCase(Locale.ROOT);
            String value = line.substring(equals + 1).trim();
            switch (key) {
                case "name" -> builder.name = value;
                case "minsize" -> builder.minSize = parseInt(value, builder.minSize);
                case "maxsize" -> builder.maxSize = parseInt(value, builder.maxSize);
                case "townblocksize" -> builder.townBlockSize = parseInt(value, builder.townBlockSize);
                case "townplotsize" -> builder.townPlotSize = parseInt(value, builder.townPlotSize);
                case "buildingexpansion" -> builder.buildingExpansion = parseInt(value, builder.buildingExpansion);
                case "wallstyle" -> builder.wallStyle = parseInt(value, builder.wallStyle);
                case "wallsize" -> builder.wallSize = parseInt(value, builder.wallSize);
                case "exteriorsize" -> builder.exteriorSize = parseInt(value, builder.exteriorSize);
                case "exteriorplotsize" -> builder.exteriorPlotSize = parseInt(value, builder.exteriorPlotSize);
                case "interioremptyplotchance" -> builder.interiorEmptyPlotChance = parseInt(value, builder.interiorEmptyPlotChance);
                case "roadblocks" -> builder.roadBlocks = List.of(value.split("\\|"));
                case "lamp" -> builder.lamp = parseStructure(value, true);
                default -> {
                }
            }
        }
        return i;
    }

    private static int parseWalls(List<String> lines, int start, Builder builder) {
        int i = start;
        for (; i < lines.size(); i++) {
            String line = lines.get(i).trim();
            if (line.toLowerCase(Locale.ROOT).startsWith(":endwalls")) {
                break;
            }
            String[] bits = line.split(":", -1);
            if (bits.length < 4) {
                continue;
            }
            TownWallEntry entry = new TownWallEntry(bits[0], bits[1], parseInt(bits[2], 0), parseInt(bits[3], 1));
            builder.wallIds.put(entry.id(), entry);
            switch (entry.type().toLowerCase(Locale.ROOT)) {
                case "corner" -> builder.corners.add(entry);
                case "wall" -> builder.walls.add(entry);
                case "gate" -> builder.gates.add(entry);
                case "lgate" -> builder.leftGates.add(entry);
                case "rgate" -> builder.rightGates.add(entry);
                default -> {
                }
            }
        }
        return i;
    }

    private static int parseWallPatterns(List<String> lines, int start, Builder builder) {
        int i = start;
        for (; i < lines.size(); i++) {
            String line = lines.get(i).trim();
            String lower = line.toLowerCase(Locale.ROOT);
            if (lower.startsWith(":endwallpatterns") || lower.startsWith(":endwallpaterns")) {
                break;
            }
            String[] bits = line.split(":", -1);
            if (bits.length < 2) {
                continue;
            }
            builder.wallPatterns.put(parseInt(bits[0], 0), parseWallPattern(bits[1]));
        }
        return i;
    }

    private static int parseStructures(List<String> lines, int start, String end, List<TownStructureEntry> entries, boolean weighted) {
        int i = start;
        for (; i < lines.size(); i++) {
            String line = lines.get(i).trim();
            if (line.toLowerCase(Locale.ROOT).startsWith(end)) {
                break;
            }
            entries.add(parseStructure(line, weighted));
        }
        return i;
    }

    private static TownStructureEntry parseStructure(String line, boolean weighted) {
        String[] bits = line.split(":", -1);
        if (bits[0].isBlank() || "0".equals(bits[0])) {
            return new TownStructureEntry("", 0);
        }
        int weight = weighted && bits.length > 1 ? parseInt(bits[1], 1) : 1;
        return new TownStructureEntry(bits[0], Math.max(1, weight));
    }

    private static int[] parseWallPattern(String line) {
        String[] bits = line.split("-", -1);
        int[] pattern = new int[bits.length];
        for (int i = 0; i < bits.length; i++) {
            pattern[i] = parseInt(bits[i], 0);
        }
        return pattern;
    }

    private static int[] parseTriplet(String value) {
        String[] parts = value.split(",");
        return new int[]{parseInt(parts[0], 1), parseInt(parts[1], 1), parseInt(parts[2], 1)};
    }

    private static int parseInt(String value, int fallback) {
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException exception) {
            return fallback;
        }
    }

    private record TownStructureEntry(String templateName, int weight) {}

    private record TownWallEntry(String templateName, String type, int id, int weight) {}

    private static final class Builder {
        private String name = "";
        private int minSize = 3;
        private int maxSize = 9;
        private int townBlockSize = 24;
        private int townPlotSize = 12;
        private int buildingExpansion = 0;
        private int wallStyle = 0;
        private int wallSize = 0;
        private int exteriorSize = 0;
        private int exteriorPlotSize = 12;
        private int interiorEmptyPlotChance = 0;
        private List<String> roadBlocks = List.of();
        private final Map<Integer, TownWallEntry> wallIds = new LinkedHashMap<>();
        private final List<TownWallEntry> corners = new ArrayList<>();
        private final List<TownWallEntry> walls = new ArrayList<>();
        private final List<TownWallEntry> gates = new ArrayList<>();
        private final List<TownWallEntry> leftGates = new ArrayList<>();
        private final List<TownWallEntry> rightGates = new ArrayList<>();
        private final Map<Integer, int[]> wallPatterns = new HashMap<>();
        private TownStructureEntry lamp;
        private final List<TownStructureEntry> uniqueStructures = new ArrayList<>();
        private final List<TownStructureEntry> mainStructures = new ArrayList<>();
        private final List<TownStructureEntry> houseStructures = new ArrayList<>();
        private final List<TownStructureEntry> cosmeticStructures = new ArrayList<>();
        private final List<TownStructureEntry> exteriorStructures = new ArrayList<>();

        private TownTemplate build() {
            return new TownTemplate(name, minSize, maxSize, townBlockSize, townPlotSize, buildingExpansion,
                    wallStyle, wallSize, exteriorSize, exteriorPlotSize, interiorEmptyPlotChance, roadBlocks,
                    wallIds, corners, walls, gates, leftGates, rightGates, wallPatterns, lamp,
                    uniqueStructures, mainStructures, houseStructures, cosmeticStructures, exteriorStructures);
        }
    }

    private static final class Runtime {
        private final TownTemplate town;
        private final Level level;
        private final BlockPos origin;
        private final Direction facing;
        private final Random random;
        private final boolean planning;
        private final List<BlockPos> plannedRoads = new ArrayList<>();
        private final List<PlannedTemplate> plannedWalls = new ArrayList<>();
        private final List<PlannedTemplate> plannedBuildings = new ArrayList<>();

        private Runtime(TownTemplate town, Level level, BlockPos origin, Direction facing) {
            this(town, level, origin, facing, false);
        }

        private Runtime(TownTemplate town, Level level, BlockPos origin, Direction facing, boolean planning) {
            this.town = town;
            this.level = level;
            this.origin = origin;
            this.facing = facing;
            this.random = new Random(origin.asLong());
            this.planning = planning;
        }

        private TownPlan plan(String path) {
            int chunks = Math.max(town.minSize(), town.maxSize());
            int totalSize = chunks * 16;
            int y = origin.getY();
            BlockPos min = origin.offset(-totalSize / 2, 0, -totalSize / 2);
            List<TownBlock> blocks = townBlocks(min, totalSize, y);
            List<TownBlock> exteriorBlocks = exteriorTownBlocks(min, totalSize, y);
            placeRoads(min, totalSize, y, blocks);
            placeWalls(min, totalSize, y);
            placeBuildings(min, totalSize, y, blocks, exteriorBlocks);
            Set<Long> occupiedBlocks = new java.util.HashSet<>();
            for (PlannedTemplate placement : plannedWalls) {
                occupiedBlocks.addAll(AwsTemplatePlacer.occupiedBlocks(
                        placement.min(), placement.templatePath(), placement.facing()));
            }
            for (PlannedTemplate placement : plannedBuildings) {
                occupiedBlocks.addAll(AwsTemplatePlacer.occupiedBlocks(
                        placement.min(), placement.templatePath(), placement.facing()));
            }
            return new TownPlan(path, town.name(), origin, min, totalSize, List.copyOf(plannedRoads),
                    List.copyOf(plannedWalls), List.copyOf(plannedBuildings), Set.copyOf(occupiedBlocks));
        }

        private void place() {
            level.removeBlock(origin, false);
            int chunks = Math.max(town.minSize(), town.maxSize());
            int totalSize = chunks * 16;
            int y = origin.getY();
            BlockPos min = origin.offset(-totalSize / 2, 0, -totalSize / 2);
            List<TownBlock> blocks = townBlocks(min, totalSize, y);
            List<TownBlock> exteriorBlocks = exteriorTownBlocks(min, totalSize, y);
            clearAndFloor(min, totalSize, y);
            placeRoads(min, totalSize, y, blocks);
            placeWalls(min, totalSize, y);
            placeBuildings(min, totalSize, y, blocks, exteriorBlocks);
        }

        private void clearAndFloor(BlockPos min, int totalSize, int y) {
            for (int x = 0; x < totalSize; x++) {
                for (int z = 0; z < totalSize; z++) {
                    BlockPos floor = min.offset(x, -1, z);
                    if (level.getBlockState(floor).isAir()) {
                        level.setBlock(floor, Blocks.GRASS_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
                    }
                    int clearTopY = level.getHeight(Heightmap.Types.WORLD_SURFACE,
                            floor.getX(), floor.getZ()) - 1;
                    for (int clearY = clearTopY; clearY >= y; clearY--) {
                        level.removeBlock(new BlockPos(floor.getX(), clearY, floor.getZ()), false);
                    }
                }
            }
        }

        private void placeRoads(BlockPos min, int totalSize, int y, List<TownBlock> blocks) {
            int center = totalSize / 2;
            for (int i = 0; i < totalSize; i++) {
                for (int w = -1; w <= 1; w++) {
                    BlockPos northSouth = min.offset(center + w, -1, i);
                    BlockPos eastWest = min.offset(i, -1, center + w);
                    roadBlock(northSouth.getX(), northSouth.getY(), northSouth.getZ());
                    roadBlock(eastWest.getX(), eastWest.getY(), eastWest.getZ());
                }
            }
            for (TownBlock block : blocks) {
                placeRoads(block);
            }
        }

        private void placeRoads(TownBlock block) {
            int minX = block.bb.minX;
            int maxX = block.bb.maxX;
            if (block.hasRoadBorder(GridDir.WEST)) {
                minX--;
            }
            if (block.hasRoadBorder(GridDir.EAST)) {
                maxX++;
            }
            for (int x = minX; x <= maxX; x++) {
                if (block.hasRoadBorder(GridDir.NORTH)) {
                    roadBlock(x, block.bb.minY - 1, block.bb.minZ - 1);
                }
                if (block.hasRoadBorder(GridDir.SOUTH)) {
                    roadBlock(x, block.bb.minY - 1, block.bb.maxZ + 1);
                }
            }
            int minZ = block.bb.minZ;
            int maxZ = block.bb.maxZ;
            if (block.hasRoadBorder(GridDir.NORTH)) {
                minZ--;
            }
            if (block.hasRoadBorder(GridDir.SOUTH)) {
                maxZ++;
            }
            for (int z = minZ; z <= maxZ; z++) {
                if (block.hasRoadBorder(GridDir.WEST)) {
                    roadBlock(block.bb.minX - 1, block.bb.minY - 1, z);
                }
                if (block.hasRoadBorder(GridDir.EAST)) {
                    roadBlock(block.bb.maxX + 1, block.bb.minY - 1, z);
                }
            }
        }

        private void roadBlock(int x, int y, int z) {
            BlockPos pos = new BlockPos(x, y, z);
            if (planning) {
                plannedRoads.add(pos);
            } else {
                level.setBlock(pos, Blocks.GRAVEL.defaultBlockState(), Block.UPDATE_ALL);
            }
        }

        private void placeWalls(BlockPos min, int totalSize, int y) {
            if (town.wallStyle() <= 0 || town.corners().isEmpty()) {
                return;
            }
            int wallInset = 7 + town.exteriorSize() * 16;
            int wallMin = wallInset;
            int wallMax = totalSize - 10 - town.exteriorSize() * 16;
            if (wallMax <= wallMin) {
                return;
            }
            placeWallTemplate(weightedWall(town.corners()), min.offset(wallMin, 0, wallMin), Direction.SOUTH);
            placeWallTemplate(weightedWall(town.corners()), min.offset(wallMax, 0, wallMin), Direction.WEST);
            placeWallTemplate(weightedWall(town.corners()), min.offset(wallMax, 0, wallMax), Direction.NORTH);
            placeWallTemplate(weightedWall(town.corners()), min.offset(wallMin, 0, wallMax), Direction.EAST);

            if (town.wallStyle() <= 1 || town.walls().isEmpty()) {
                return;
            }
            int chunks = Math.max(1, (wallMax - wallMin + 1) / 16);
            for (int i = 1; i < chunks - 1; i++) {
                placeWallTemplate(wallFor(i, chunks), min.offset(wallMin + i * 16, 0, wallMin), Direction.SOUTH);
                placeWallTemplate(wallFor(i, chunks), min.offset(wallMax, 0, wallMin + i * 16), Direction.WEST);
                placeWallTemplate(wallFor(i, chunks), min.offset(wallMax - i * 16, 0, wallMax), Direction.NORTH);
                placeWallTemplate(wallFor(i, chunks), min.offset(wallMin, 0, wallMax - i * 16), Direction.EAST);
            }
        }

        private TownWallEntry wallFor(int index, int chunks) {
            if (town.wallStyle() == 3) {
                int[] pattern = town.wallPatterns().get(chunks);
                if (pattern != null && index < pattern.length) {
                    TownWallEntry patterned = town.wallIds().get(pattern[index]);
                    if (patterned != null) {
                        return patterned;
                    }
                }
            }
            if (chunks % 2 == 0) {
                int middle = chunks / 2;
                if (index == middle && !town.leftGates().isEmpty()) {
                    return weightedWall(town.leftGates());
                }
                if (index == middle - 1 && !town.rightGates().isEmpty()) {
                    return weightedWall(town.rightGates());
                }
            } else if (index == chunks / 2 && !town.gates().isEmpty()) {
                return weightedWall(town.gates());
            }
            return weightedWall(town.walls());
        }

        private void placeWallTemplate(TownWallEntry entry, BlockPos pos, Direction wallFacing) {
            AwsTemplateRef ref = awsTemplate(entry.templateName());
            if (ref == null) {
                AncientWarfareCore.LOG.debug("Skipping unresolved AWT wall template {}", entry.templateName());
                return;
            }
            BlockPos buildOrigin = pos.relative(wallFacing.getCounterClockWise(), 15 - ref.offsetX());
            if (planning) {
                plannedWalls.add(new PlannedTemplate(ref.path(), structureMin(buildOrigin, ref, wallFacing), wallFacing));
            } else {
                AwsTemplatePlacer.place(level, buildOrigin, ref.path(), wallFacing);
            }
        }

        private TownWallEntry weightedWall(List<TownWallEntry> entries) {
            int total = entries.stream().mapToInt(entry -> Math.max(1, entry.weight())).sum();
            int roll = random.nextInt(total);
            for (TownWallEntry entry : entries) {
                roll -= Math.max(1, entry.weight());
                if (roll < 0) {
                    return entry;
                }
            }
            return entries.get(0);
        }

        private void placeBuildings(BlockPos min, int totalSize, int y, List<TownBlock> blocks, List<TownBlock> exteriorBlocks) {
            blocks.sort((first, second) -> Float.compare(first.distanceFromCenter, second.distanceFromCenter));
            placeFixedStructures(blocks, town.uniqueStructures(), true);
            placeFixedStructures(blocks, town.mainStructures(), false);
            placeWeightedStructures(blocks, town.houseStructures(), false);
            placeWeightedStructures(blocks, town.cosmeticStructures(), true);
            placeExteriorStructures(exteriorBlocks, town.exteriorStructures(), min, totalSize);
            if (town.lamp() != null) {
                placeLampLine(min, totalSize, totalSize / 2);
            }
        }

        private List<TownBlock> exteriorTownBlocks(BlockPos min, int totalSize, int y) {
            if (town.exteriorSize() <= 0 || town.exteriorStructures().isEmpty()) {
                return List.of();
            }
            int maxX = min.getX() + totalSize - 1;
            int maxZ = min.getZ() + totalSize - 1;
            int centerX = min.getX() + totalSize / 2 - 1;
            int centerZ = min.getZ() + totalSize / 2 - 1;
            int exteriorMinX = min.getX() + 7;
            int exteriorMinZ = min.getZ() + 7;
            int exteriorMaxX = maxX - 9;
            int exteriorMaxZ = maxZ - 9;
            int wallMinX = exteriorMinX + town.exteriorSize() * 16;
            int wallMinZ = exteriorMinZ + town.exteriorSize() * 16;
            int wallMaxX = exteriorMaxX - town.exteriorSize() * 16;
            int wallMaxZ = exteriorMaxZ - town.exteriorSize() * 16;
            int blockSize = Math.max(8, town.exteriorSize() * 16);
            int plotSize = Math.max(1, town.exteriorPlotSize());
            List<TownBlock> result = new ArrayList<>();

            addExteriorRegion(result, GridDir.WEST, GridDir.NORTH,
                    new Box(exteriorMinX, y, exteriorMinZ, centerX - 2, y + 20, wallMinZ - 1),
                    blockSize, plotSize, centerX, centerZ);
            addExteriorRegion(result, GridDir.EAST, GridDir.NORTH,
                    new Box(centerX + 1, y, exteriorMinZ, exteriorMaxX, y + 20, wallMinZ - 1),
                    blockSize, plotSize, centerX, centerZ);
            addExteriorRegion(result, GridDir.WEST, GridDir.NORTH,
                    new Box(exteriorMinX, y, wallMinZ, wallMinX - 1, y + 20, centerZ - 2),
                    blockSize, plotSize, centerX, centerZ);
            addExteriorRegion(result, GridDir.EAST, GridDir.NORTH,
                    new Box(wallMaxX + 1, y, wallMinZ, exteriorMaxX, y + 20, centerZ - 2),
                    blockSize, plotSize, centerX, centerZ);
            addExteriorRegion(result, GridDir.WEST, GridDir.NORTH,
                    new Box(exteriorMinX, y, centerZ + 1, wallMinX - 1, y + 20, wallMaxZ),
                    blockSize, plotSize, centerX, centerZ);
            addExteriorRegion(result, GridDir.EAST, GridDir.NORTH,
                    new Box(wallMaxX + 1, y, centerZ + 1, exteriorMaxX, y + 20, wallMaxZ),
                    blockSize, plotSize, centerX, centerZ);
            addExteriorRegion(result, GridDir.WEST, GridDir.SOUTH,
                    new Box(exteriorMinX, y, wallMaxZ + 1, centerX - 2, y + 20, exteriorMaxZ),
                    blockSize, plotSize, centerX, centerZ);
            addExteriorRegion(result, GridDir.EAST, GridDir.SOUTH,
                    new Box(centerX + 1, y, wallMaxZ + 1, exteriorMaxX, y + 20, exteriorMaxZ),
                    blockSize, plotSize, centerX, centerZ);
            return result;
        }

        private void addExteriorRegion(List<TownBlock> result, GridDir xDir, GridDir zDir, Box bounds,
                                       int blockSize, int plotSize, int centerX, int centerZ) {
            if (bounds.maxX < bounds.minX || bounds.maxZ < bounds.minZ) {
                return;
            }
            addQuadrantBlocks(result, xDir, zDir, bounds, new boolean[4], centerX, centerZ,
                    blockSize, plotSize, false);
        }

        private List<TownBlock> townBlocks(BlockPos min, int totalSize, int y) {
            int maxX = min.getX() + totalSize - 1;
            int maxZ = min.getZ() + totalSize - 1;
            int centerX = min.getX() + totalSize / 2 - 1;
            int centerZ = min.getZ() + totalSize / 2 - 1;
            int townMinX = min.getX() + 7 + town.exteriorSize() * 16 + town.wallSize();
            int townMinZ = min.getZ() + 7 + town.exteriorSize() * 16 + town.wallSize();
            int townMaxX = maxX - 9 - town.exteriorSize() * 16 - town.wallSize();
            int townMaxZ = maxZ - 9 - town.exteriorSize() * 16 - town.wallSize();
            List<TownBlock> blocks = new ArrayList<>();
            addQuadrantBlocks(blocks, GridDir.WEST, GridDir.NORTH,
                    new Box(townMinX, y, townMinZ, centerX - 2, y + 20, centerZ - 2),
                    new boolean[]{true, false, false, true}, centerX, centerZ);
            addQuadrantBlocks(blocks, GridDir.EAST, GridDir.NORTH,
                    new Box(centerX + 1, y, townMinZ, townMaxX, y + 20, centerZ - 2),
                    new boolean[]{true, true, false, false}, centerX, centerZ);
            addQuadrantBlocks(blocks, GridDir.EAST, GridDir.SOUTH,
                    new Box(centerX + 1, y, centerZ + 1, townMaxX, y + 20, townMaxZ),
                    new boolean[]{false, true, true, false}, centerX, centerZ);
            addQuadrantBlocks(blocks, GridDir.WEST, GridDir.SOUTH,
                    new Box(townMinX, y, centerZ + 1, centerX - 2, y + 20, townMaxZ),
                    new boolean[]{false, false, true, true}, centerX, centerZ);
            return blocks;
        }

        private void addQuadrantBlocks(List<TownBlock> result, GridDir xDir, GridDir zDir, Box bounds, boolean[] roadBorders,
                                       int centerX, int centerZ) {
            int blockSize = Math.max(8, town.townBlockSize());
            int plotSize = Math.max(4, town.townPlotSize());
            addQuadrantBlocks(result, xDir, zDir, bounds, roadBorders, centerX, centerZ, blockSize, plotSize, true);
        }

        private void addQuadrantBlocks(List<TownBlock> result, GridDir xDir, GridDir zDir, Box bounds, boolean[] roadBorders,
                                       int centerX, int centerZ, int blockSize, int plotSize, boolean gridRoads) {
            int totalWidth = bounds.maxX - bounds.minX;
            int totalLength = bounds.maxZ - bounds.minZ;
            int widthToUse = totalWidth - 1;
            int lengthToUse = totalLength - 1;
            int xDivs = 0;
            int zDivs = 0;
            while (widthToUse > 0) {
                widthToUse -= blockSize + 2;
                xDivs++;
            }
            while (lengthToUse > 0) {
                lengthToUse -= blockSize + 2;
                zDivs++;
            }
            if (xDivs <= 0 || zDivs <= 0) {
                return;
            }

            widthToUse = totalWidth;
            int xStart = xDir.x < 0 ? bounds.maxX - 1 : bounds.minX + 1;
            for (int x = 0; x < xDivs; x++) {
                int xSize = Math.min(widthToUse, blockSize);
                int xEnd = xStart + xDir.x * (xSize - 1);
                int xIndex = xDir == GridDir.WEST ? xDivs - 1 - x : x;
                int zStart = zDir.z < 0 ? bounds.maxZ - 1 : bounds.minZ + 1;
                lengthToUse = totalLength;
                for (int z = 0; z < zDivs; z++) {
                    int zSize = Math.min(lengthToUse, blockSize);
                    int zEnd = zStart + zDir.z * (zSize - 1);
                    int zIndex = zDir == GridDir.NORTH ? zDivs - 1 - z : z;
                    Box blockBox = new Box(xStart, bounds.minY, zStart, xEnd, bounds.maxY, zEnd).normalized();
                    boolean[] borders = gridRoads ? gridBorders(xDir, zDir, xIndex, zIndex, xDivs, zDivs) : new boolean[4];
                    float distance = distance(blockBox.centerX(), blockBox.centerZ(), centerX, centerZ);
                    result.add(new TownBlock(xDir, zDir, blockBox, xIndex, zIndex, borders, distance, plotSize));
                    lengthToUse -= blockSize + 2;
                    zStart = zEnd + zDir.z * 3;
                }
                widthToUse -= blockSize + 2;
                xStart = xEnd + xDir.x * 3;
            }
        }

        private boolean[] gridBorders(GridDir xDir, GridDir zDir, int x, int z, int xDivs, int zDivs) {
            boolean[] borders = new boolean[4];
            if (zDir == GridDir.NORTH) {
                borders[GridDir.SOUTH.ordinal()] = true;
                borders[GridDir.NORTH.ordinal()] = z > 0;
            } else {
                borders[GridDir.NORTH.ordinal()] = true;
                borders[GridDir.SOUTH.ordinal()] = z < zDivs - 1;
            }
            if (xDir == GridDir.WEST) {
                borders[GridDir.EAST.ordinal()] = true;
                borders[GridDir.WEST.ordinal()] = x > 0;
            } else {
                borders[GridDir.WEST.ordinal()] = true;
                borders[GridDir.EAST.ordinal()] = x < xDivs - 1;
            }
            return borders;
        }

        private float distance(int x1, int z1, int x2, int z2) {
            int x = x1 - x2;
            int z = z1 - z2;
            return (float) Math.sqrt(x * x + z * z);
        }

        private void placeFixedStructures(List<TownBlock> blocks, List<TownStructureEntry> entries, boolean singleRandom) {
            List<TownStructureEntry> remaining = entries.stream()
                    .filter(entry -> !entry.templateName().isBlank() && entry.weight() > 0).collect(java.util.stream.Collectors.toCollection(ArrayList::new));
            for (TownBlock block : blocks) {
                for (TownPlot plot : block.plots) {
                    if (plot.closed || !plot.hasRoadBorder() || remaining.isEmpty()) {
                        continue;
                    }
                    int index = singleRandom ? random.nextInt(remaining.size()) : 0;
                    if (placeBuildingOnPlot(remaining.get(index), plot, false)) {
                        remaining.remove(index);
                        if (singleRandom) {
                            return;
                        }
                    }
                }
            }
        }

        private void placeWeightedStructures(List<TownBlock> blocks, List<TownStructureEntry> entries, boolean center) {
            if (entries.isEmpty()) {
                return;
            }
            List<TownStructureEntry> expanded = weightedCopies(entries);
            for (TownBlock block : spreadBlocks(blocks)) {
                for (TownPlot plot : block.plots) {
                    if (plot.closed || plot.skipped || !plot.hasRoadBorder()) {
                        continue;
                    }
                    if (!center && town.interiorEmptyPlotChance() > 0 && random.nextInt(100) < town.interiorEmptyPlotChance()) {
                        plot.skipped = true;
                        continue;
                    }
                    placeBuildingOnPlot(expanded.get(random.nextInt(expanded.size())), plot, center);
                }
            }
        }

        private void placeExteriorStructures(List<TownBlock> blocks, List<TownStructureEntry> entries,
                                             BlockPos min, int totalSize) {
            if (blocks.isEmpty() || entries.isEmpty()) {
                return;
            }
            List<TownStructureEntry> expanded = weightedCopies(entries);
            double exteriorHalf = Math.hypot(totalSize / 2.0D - 7.0D, totalSize / 2.0D - 7.0D);
            double wallHalf = Math.max(0.0D, totalSize / 2.0D - 7.0D - town.exteriorSize() * 16.0D);
            double distanceRange = Math.max(1.0D, exteriorHalf - wallHalf);
            int centerX = min.getX() + totalSize / 2 - 1;
            int centerZ = min.getZ() + totalSize / 2 - 1;
            for (TownBlock block : blocks) {
                for (TownPlot plot : block.plots) {
                    if (plot.closed) {
                        continue;
                    }
                    double plotDistance = distance(plot.bb.centerX(), plot.bb.centerZ(), centerX, centerZ) - wallHalf;
                    double chance = 1.0D - Math.max(0.0D, Math.min(1.0D, plotDistance / distanceRange));
                    chance *= chance;
                    if (random.nextDouble() < chance) {
                        placeBuildingOnPlot(expanded.get(random.nextInt(expanded.size())), plot, true);
                    }
                }
            }
        }

        private List<TownStructureEntry> weightedCopies(List<TownStructureEntry> entries) {
            List<TownStructureEntry> result = new ArrayList<>();
            for (TownStructureEntry entry : entries) {
                if (entry.templateName().isBlank() || entry.weight() <= 0) {
                    continue;
                }
                int copies = Math.max(1, entry.weight());
                for (int i = 0; i < copies; i++) {
                    result.add(entry);
                }
            }
            return result;
        }

        private List<TownBlock> spreadBlocks(List<TownBlock> blocks) {
            List<TownBlock> result = new ArrayList<>(blocks);
            result.sort((first, second) -> {
                int bucketCompare = Integer.compare(Math.round(first.distanceFromCenter / 16.0F), Math.round(second.distanceFromCenter / 16.0F));
                if (bucketCompare != 0) {
                    return bucketCompare;
                }
                long firstHash = blockOrderHash(first);
                long secondHash = blockOrderHash(second);
                return Long.compare(firstHash, secondHash);
            });
            return result;
        }

        private long blockOrderHash(TownBlock block) {
            long value = origin.asLong();
            value ^= (long) block.x * 341873128712L;
            value ^= (long) block.z * 132897987541L;
            value ^= (long) block.xDir.ordinal() * 42317861L;
            value ^= (long) block.zDir.ordinal() * 374761393L;
            value ^= value >>> 33;
            value *= 0xff51afd7ed558ccdL;
            value ^= value >>> 33;
            return value;
        }

        private boolean placeBuildingOnPlot(TownStructureEntry entry, TownPlot plot, boolean center) {
            AwsTemplateRef ref = awsTemplate(entry.templateName());
            if (ref == null) {
                AncientWarfareCore.LOG.debug("Skipping unresolved AWT structure template {}", entry.templateName());
                return false;
            }
            Direction buildingFacing = faceForPlot(plot).getOpposite();
            int width = ref.rotatedWidth(buildingFacing);
            int length = ref.rotatedLength(buildingFacing);
            int expansion = Math.max(0, town.buildingExpansion());
            int expandedWidth = width;
            int expandedLength = length;
            if (buildingFacing.getAxis() == Direction.Axis.Z) {
                expandedWidth += expansion;
                if (!center) {
                    expandedLength += ROAD_SETBACK;
                }
            } else {
                expandedLength += expansion;
                if (!center) {
                    expandedWidth += ROAD_SETBACK;
                }
            }
            if ((plot.width() < expandedWidth || plot.length() < expandedLength) && !plot.expand(expandedWidth, expandedLength)) {
                return false;
            }
            plot.markClosed();
            BlockPos min = placementMinForPlot(plot, ref, buildingFacing, width, length, center);
            if (planning) {
                plannedBuildings.add(new PlannedTemplate(ref.path(), min, buildingFacing));
            } else {
                AwsTemplatePlacer.placeAtMin(level, min, ref.path(), buildingFacing);
            }
            return true;
        }

        private Direction faceForPlot(TownPlot plot) {
            Direction face = Direction.from2DDataValue(random.nextInt(4));
            for (int i = 0; i < 4; i++) {
                face = face.getClockWise();
                if (plot.roadBorders[gridOrdinal(face)]) {
                    return face;
                }
            }
            return face;
        }

        private int gridOrdinal(Direction direction) {
            return switch (direction) {
                case SOUTH -> GridDir.SOUTH.ordinal();
                case WEST -> GridDir.WEST.ordinal();
                case NORTH -> GridDir.NORTH.ordinal();
                case EAST -> GridDir.EAST.ordinal();
                default -> GridDir.SOUTH.ordinal();
            };
        }

        private BlockPos placementMinForPlot(TownPlot plot, AwsTemplateRef ref, Direction face, int width, int length, boolean center) {
            int extraWidth = Math.max(0, plot.width() - width);
            int extraLength = Math.max(0, plot.length() - length);
            int wAdj;
            int lAdj;

            if (center) {
                wAdj = extraWidth / 2;
                lAdj = extraLength / 2;
            } else {
                if (face.getAxis() == Direction.Axis.Z) {
                    wAdj = extraWidth / 2;
                } else {
                    wAdj = face == Direction.WEST ? extraWidth : 0;
                }
                if (face.getAxis() == Direction.Axis.X) {
                    lAdj = extraLength / 2;
                } else {
                    lAdj = face == Direction.NORTH ? extraLength : 0;
                }
                switch (face) {
                    case SOUTH -> lAdj += ROAD_SETBACK;
                    case NORTH -> lAdj -= ROAD_SETBACK;
                    case EAST -> wAdj += ROAD_SETBACK;
                    case WEST -> wAdj -= ROAD_SETBACK;
                    default -> {
                    }
                }
            }

            return new BlockPos(plot.bb.minX + wAdj, plot.bb.minY - ref.offsetY(), plot.bb.minZ + lAdj);
        }

        private BlockPos rearLeftCorner(BlockPos min, BlockPos max, Direction face) {
            return switch (face) {
                case SOUTH -> new BlockPos(max.getX(), min.getY(), max.getZ());
                case WEST -> new BlockPos(min.getX(), min.getY(), max.getZ());
                case NORTH -> min;
                case EAST -> new BlockPos(max.getX(), min.getY(), min.getZ());
                default -> min;
            };
        }

        private Direction directionTowardCenter(BlockPos pos) {
            int dx = origin.getX() - pos.getX();
            int dz = origin.getZ() - pos.getZ();
            if (Math.abs(dx) > Math.abs(dz)) {
                return dx > 0 ? Direction.EAST : Direction.WEST;
            }
            return dz > 0 ? Direction.SOUTH : Direction.NORTH;
        }

        private void placeLampLine(BlockPos min, int totalSize, int center) {
            AwsTemplateRef ref = awsTemplate(town.lamp().templateName());
            if (ref == null) {
                return;
            }
            for (int i = 8; i < totalSize - 8; i += 12) {
                placeBuildingOrigin(ref, min.offset(center + 3, 0, i), Direction.SOUTH);
                placeBuildingOrigin(ref, min.offset(i, 0, center + 3), Direction.EAST);
            }
        }

        private void placeBuildingOrigin(AwsTemplateRef ref, BlockPos pos, Direction direction) {
            if (planning) {
                plannedBuildings.add(new PlannedTemplate(ref.path(), structureMin(pos, ref, direction), direction));
            } else {
                AwsTemplatePlacer.place(level, pos, ref.path(), direction);
            }
        }

        private BlockPos structureMin(BlockPos origin, AwsTemplateRef ref, Direction direction) {
            BlockPos first = origin.relative(direction.getCounterClockWise(), ref.offsetX())
                    .relative(direction, ref.offsetZ()).below(ref.offsetY());
            BlockPos second = first.relative(direction.getClockWise(), ref.sizeX() - 1)
                    .relative(direction, -(ref.sizeZ() - 1)).above(ref.sizeY() - 1);
            return new BlockPos(Math.min(first.getX(), second.getX()), Math.min(first.getY(), second.getY()),
                    Math.min(first.getZ(), second.getZ()));
        }
    }

    private enum GridDir {
        SOUTH(0, 1), WEST(-1, 0), NORTH(0, -1), EAST(1, 0);

        private final int x;
        private final int z;

        GridDir(int x, int z) {
            this.x = x;
            this.z = z;
        }
    }

    private static final class Box {
        private int minX;
        private int minY;
        private int minZ;
        private int maxX;
        private int maxY;
        private int maxZ;

        private Box(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
            this.minX = minX;
            this.minY = minY;
            this.minZ = minZ;
            this.maxX = maxX;
            this.maxY = maxY;
            this.maxZ = maxZ;
        }

        private Box normalized() {
            return new Box(Math.min(minX, maxX), Math.min(minY, maxY), Math.min(minZ, maxZ),
                    Math.max(minX, maxX), Math.max(minY, maxY), Math.max(minZ, maxZ));
        }

        private Box copy() {
            return new Box(minX, minY, minZ, maxX, maxY, maxZ);
        }

        private int width() {
            return maxX - minX + 1;
        }

        private int length() {
            return maxZ - minZ + 1;
        }

        private int centerX() {
            return minX + width() / 2 - 1;
        }

        private int centerZ() {
            return minZ + length() / 2 - 1;
        }
    }

    private static final class TownBlock {
        private final GridDir xDir;
        private final GridDir zDir;
        private final Box bb;
        private final int x;
        private final int z;
        private final boolean[] roadBorders;
        private final float distanceFromCenter;
        private final List<TownPlot> plots = new ArrayList<>();
        private TownPlot[] plotArray;
        private int plotsWidth;
        private int plotsLength;

        private TownBlock(GridDir xDir, GridDir zDir, Box bb, int x, int z, boolean[] roadBorders, float distanceFromCenter, int plotSize) {
            this.xDir = xDir;
            this.zDir = zDir;
            this.bb = bb;
            this.x = x;
            this.z = z;
            this.roadBorders = roadBorders;
            this.distanceFromCenter = distanceFromCenter;
            subdivide(plotSize);
        }

        private void subdivide(int plotSize) {
            int xWidth = bb.width();
            int zLength = bb.length();
            plotsWidth = xWidth / plotSize + (xWidth % plotSize == 0 ? 0 : 1);
            plotsLength = zLength / plotSize + (zLength % plotSize == 0 ? 0 : 1);
            plotArray = new TownPlot[plotsWidth * plotsLength];

            int xStart = xDir == GridDir.WEST ? bb.maxX : bb.minX;
            int widthToUse = xWidth;
            for (int px = 0; px < plotsWidth; px++) {
                int xSize = Math.min(widthToUse, plotSize);
                int xEnd = xStart + (xSize - 1) * xDir.x;
                int xIndex = xDir == GridDir.WEST ? plotsWidth - 1 - px : px;

                int zStart = zDir == GridDir.NORTH ? bb.maxZ : bb.minZ;
                int lengthToUse = zLength;
                for (int pz = 0; pz < plotsLength; pz++) {
                    int zSize = Math.min(lengthToUse, plotSize);
                    int zEnd = zStart + (zSize - 1) * zDir.z;
                    int zIndex = zDir == GridDir.NORTH ? plotsLength - 1 - pz : pz;
                    TownPlot plot = new TownPlot(this, new Box(xStart, bb.minY, zStart, xEnd, bb.maxY, zEnd).normalized(), xIndex, zIndex);
                    setRoadBorders(plot);
                    plots.add(plot);
                    plotArray[index(xIndex, zIndex)] = plot;
                    lengthToUse -= plotSize;
                    zStart = zEnd + zDir.z;
                }
                widthToUse -= plotSize;
                xStart = xEnd + xDir.x;
            }
        }

        private int index(int x, int z) {
            return z * plotsWidth + x;
        }

        private boolean hasRoadBorder(GridDir direction) {
            return roadBorders[direction.ordinal()];
        }

        private TownPlot plot(int x, int z) {
            if (x < 0 || z < 0 || x >= plotsWidth || z >= plotsLength) {
                return null;
            }
            return plotArray[index(x, z)];
        }

        private void setRoadBorders(TownPlot plot) {
            if (roadBorders[GridDir.NORTH.ordinal()] && plot.z == 0) {
                plot.roadBorders[GridDir.NORTH.ordinal()] = true;
            }
            if (roadBorders[GridDir.SOUTH.ordinal()] && plot.z == plotsLength - 1) {
                plot.roadBorders[GridDir.SOUTH.ordinal()] = true;
            }
            if (roadBorders[GridDir.WEST.ordinal()] && plot.x == 0) {
                plot.roadBorders[GridDir.WEST.ordinal()] = true;
            }
            if (roadBorders[GridDir.EAST.ordinal()] && plot.x == plotsWidth - 1) {
                plot.roadBorders[GridDir.EAST.ordinal()] = true;
            }
        }
    }

    private static final class TownPlot {
        private final TownBlock block;
        private Box bb;
        private final int x;
        private final int z;
        private int minX;
        private int minZ;
        private int maxX;
        private int maxZ;
        private final boolean[] roadBorders = new boolean[4];
        private boolean closed;
        private boolean skipped;

        private TownPlot(TownBlock block, Box bb, int x, int z) {
            this.block = block;
            this.bb = bb;
            this.x = x;
            this.z = z;
            reseatMinMax();
        }

        private boolean hasRoadBorder() {
            for (boolean roadBorder : roadBorders) {
                if (roadBorder) {
                    return true;
                }
            }
            return false;
        }

        private int width() {
            return bb.width();
        }

        private int length() {
            return bb.length();
        }

        private void markClosed() {
            for (int px = minX; px <= maxX; px++) {
                for (int pz = minZ; pz <= maxZ; pz++) {
                    TownPlot plot = block.plot(px, pz);
                    if (plot != null) {
                        plot.closed = true;
                    }
                }
            }
        }

        private boolean expand(int xSize, int zSize) {
            Box oldBox = bb.copy();
            int oldMinX = minX;
            int oldMinZ = minZ;
            int oldMaxX = maxX;
            int oldMaxZ = maxZ;
            if (tryExpand(xSize, zSize)) {
                return true;
            }
            bb = oldBox;
            minX = oldMinX;
            minZ = oldMinZ;
            maxX = oldMaxX;
            maxZ = oldMaxZ;
            return false;
        }

        private boolean tryExpand(int xSize, int zSize) {
            while (width() < xSize) {
                if (!expandEast() && !expandWest()) {
                    return false;
                }
            }
            while (length() < zSize) {
                if (!expandNorth() && !expandSouth()) {
                    return false;
                }
            }
            return true;
        }

        private boolean expandNorth() {
            if (minZ <= 0) {
                return false;
            }
            for (int px = minX; px <= maxX; px++) {
                TownPlot plot = block.plot(px, minZ - 1);
                if (plot == null || plot.closed) {
                    return false;
                }
            }
            minZ--;
            TownPlot plot = block.plot(x, minZ);
            bb.minZ = plot.bb.minZ;
            return true;
        }

        private boolean expandSouth() {
            if (maxZ + 1 >= block.plotsLength) {
                return false;
            }
            for (int px = minX; px <= maxX; px++) {
                TownPlot plot = block.plot(px, maxZ + 1);
                if (plot == null || plot.closed) {
                    return false;
                }
            }
            maxZ++;
            TownPlot plot = block.plot(x, maxZ);
            bb.maxZ = plot.bb.maxZ;
            return true;
        }

        private boolean expandEast() {
            if (minX <= 0) {
                return false;
            }
            for (int pz = minZ; pz <= maxZ; pz++) {
                TownPlot plot = block.plot(minX - 1, pz);
                if (plot == null || plot.closed) {
                    return false;
                }
            }
            minX--;
            TownPlot plot = block.plot(minX, z);
            bb.minX = plot.bb.minX;
            return true;
        }

        private boolean expandWest() {
            if (maxX + 1 >= block.plotsWidth) {
                return false;
            }
            for (int pz = minZ; pz <= maxZ; pz++) {
                TownPlot plot = block.plot(maxX + 1, pz);
                if (plot == null || plot.closed) {
                    return false;
                }
            }
            maxX++;
            TownPlot plot = block.plot(maxX, z);
            bb.maxX = plot.bb.maxX;
            return true;
        }

        private void reseatMinMax() {
            minX = x;
            minZ = z;
            maxX = x;
            maxZ = z;
        }
    }
}
