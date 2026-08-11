package net.shadowmage.ancientwarfare.core.structure;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SkullBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.shadowmage.ancientwarfare.core.AncientWarfareCore;
import net.shadowmage.ancientwarfare.core.block.TallStructureDecorBlock;
import net.shadowmage.ancientwarfare.core.block.StructureDecorBlock;
import net.shadowmage.ancientwarfare.core.entity.GateEntity;
import net.shadowmage.ancientwarfare.core.init.AWCoreEntityTypes;
import net.shadowmage.ancientwarfare.core.tile.ProtectionFlagBlockEntity;
import net.shadowmage.ancientwarfare.core.tile.AdvancedSpawnerBlockEntity;
import net.shadowmage.ancientwarfare.core.tile.StructureContainerBlockEntity;
import net.shadowmage.ancientwarfare.core.block.AdvancedLootChestBlock;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public final class AwsTemplatePlacer {
    private static final String RESOURCE_ROOT = "/assets/" + AncientWarfareCore.MOD_ID + "/template/";
    private static String cachedTemplatePath = "";
    private static AwsTemplate cachedTemplate;

    private AwsTemplatePlacer() {}

    public static List<TemplateInfo> survivalTemplates() {
        return AwsTemplateIndex.allTemplates().stream().map(path -> {
            try {
                AwsTemplate template = AwsTemplate.load(path);
                return template.survival ? new TemplateInfo(template.name, path, template.resources()) : null;
            } catch (RuntimeException exception) {
                AncientWarfareCore.LOG.warn("Unable to index survival AWS template {}", path, exception);
                return null;
            }
        }).filter(java.util.Objects::nonNull).sorted(java.util.Comparator.comparing(TemplateInfo::name, String.CASE_INSENSITIVE_ORDER)).toList();
    }

    public record TemplateInfo(String name, String path, List<ResourceInfo> resources) {}
    public record ResourceInfo(ResourceLocation itemId, int count) {}

    public static boolean place(Level level, BlockPos origin, String templatePath, Direction facing) {
        if (templatePath == null || templatePath.isBlank()) {
            return false;
        }
        try {
            AwsTemplate template = template(templatePath);
            template.place(level, origin, facing);
            return true;
        } catch (RuntimeException exception) {
            AncientWarfareCore.LOG.warn("Unable to place AWS template {}", templatePath, exception);
            return false;
        }
    }

    public static boolean placeAtMin(Level level, BlockPos min, String templatePath, Direction facing) {
        return placeAtMin(level, min, templatePath, facing, true);
    }

    public static boolean placeAtMin(Level level, BlockPos min, String templatePath, Direction facing, boolean clearAir) {
        if (templatePath == null || templatePath.isBlank()) {
            return false;
        }
        try {
            AwsTemplate template = template(templatePath);
            template.placeAtMin(level, min, facing, clearAir);
            return true;
        } catch (RuntimeException exception) {
            AncientWarfareCore.LOG.warn("Unable to place AWS template {} at explicit min", templatePath, exception);
            return false;
        }
    }

    public static boolean placeAtMinPreserving(Level level, BlockPos min, String templatePath, Direction facing,
                                               Set<Long> protectedBlocks) {
        if (templatePath == null || templatePath.isBlank()) {
            return false;
        }
        try {
            AwsTemplate template = template(templatePath);
            template.placeAtMinPreserving(level, min, facing, protectedBlocks);
            return true;
        } catch (RuntimeException exception) {
            AncientWarfareCore.LOG.warn("Unable to place protected AWS template {} at explicit min", templatePath, exception);
            return false;
        }
    }

    public static Set<Long> occupiedBlocks(BlockPos min, String templatePath, Direction facing) {
        AwsTemplate template = template(templatePath);
        return template.occupiedBlocks(min, facing);
    }

    public static Set<Long> requiredChunks(BlockPos min, String templatePath, Direction facing) {
        AwsTemplate template = template(templatePath);
        int sizeX = facing.getAxis() == Direction.Axis.X ? template.sizeZ() : template.sizeX();
        int sizeZ = facing.getAxis() == Direction.Axis.X ? template.sizeX() : template.sizeZ();
        int minChunkX = Math.floorDiv(min.getX(), 16);
        int maxChunkX = Math.floorDiv(min.getX() + sizeX - 1, 16);
        int minChunkZ = Math.floorDiv(min.getZ(), 16);
        int maxChunkZ = Math.floorDiv(min.getZ() + sizeZ - 1, 16);
        Set<Long> chunks = new HashSet<>();
        for (int chunkX = minChunkX; chunkX <= maxChunkX; chunkX++) {
            for (int chunkZ = minChunkZ; chunkZ <= maxChunkZ; chunkZ++) {
                chunks.add(ChunkPos.asLong(chunkX, chunkZ));
            }
        }
        return chunks;
    }

    public static ChunkLayout chunkLayout(BlockPos min, String templatePath, Direction facing) {
        AwsTemplate template = template(templatePath);
        int sizeX = facing.getAxis() == Direction.Axis.X ? template.sizeZ() : template.sizeX();
        int sizeZ = facing.getAxis() == Direction.Axis.X ? template.sizeX() : template.sizeZ();
        return new ChunkLayout(Math.floorDiv(min.getX(), 16), Math.floorDiv(min.getZ(), 16),
                Math.floorDiv(min.getX() + sizeX - 1, 16), Math.floorDiv(min.getZ() + sizeZ - 1, 16));
    }

    public static boolean placeChunk(ServerLevel level, BlockPos min, String templatePath, Direction facing,
                                     ChunkPos chunk) {
        try {
            template(templatePath).placeChunk(level, min, facing, chunk);
            return true;
        } catch (RuntimeException exception) {
            AncientWarfareCore.LOG.warn("Unable to place phased AWS chunk {} for {}", chunk, templatePath, exception);
            return false;
        }
    }

    public static void finishPhasedPlacement(ServerLevel level, BlockPos min, String templatePath, Direction facing) {
        AwsTemplate template = template(templatePath);
        template.finishPhasedPlacement(level, min, facing);
    }

    public static void connectChunk(ServerLevel level, BlockPos min, String templatePath, Direction facing,
                                    ChunkPos chunk) {
        template(templatePath).connectChunk(level, min, facing, chunk);
    }

    public static void configureChunk(ServerLevel level, BlockPos min, String templatePath, Direction facing,
                                      ChunkPos chunk) {
        template(templatePath).configureChunk(level, min, facing, chunk);
    }

    private static AwsTemplate template(String templatePath) {
        if (!templatePath.equals(cachedTemplatePath) || cachedTemplate == null) {
            cachedTemplate = AwsTemplate.load(templatePath);
            cachedTemplatePath = templatePath;
        }
        return cachedTemplate;
    }

    public record ChunkLayout(int minChunkX, int minChunkZ, int maxChunkX, int maxChunkZ) {
        public int width() { return maxChunkX - minChunkX + 1; }
        public int depth() { return maxChunkZ - minChunkZ + 1; }
        public int count() { return width() * depth(); }
        public ChunkPos chunk(int index) {
            return new ChunkPos(minChunkX + index % width(), minChunkZ + index / width());
        }
    }

    public static void refreshHorizontalConnections(Level level, Set<Long> occupiedBlocks) {
        Set<BlockPos> refreshPositions = new HashSet<>();
        for (long packed : occupiedBlocks) {
            BlockPos pos = BlockPos.of(packed);
            refreshPositions.add(pos);
            for (Direction direction : Direction.Plane.HORIZONTAL) {
                refreshPositions.add(pos.relative(direction));
            }
        }
        for (BlockPos pos : refreshPositions) {
            BlockState state = level.getBlockState(pos);
            if (!hasHorizontalConnections(state)) {
                continue;
            }
            BlockState connected = state;
            for (Direction direction : Direction.Plane.HORIZONTAL) {
                BlockPos neighborPos = pos.relative(direction);
                connected = connected.updateShape(direction, level.getBlockState(neighborPos), level, pos, neighborPos);
            }
            if (connected != state) {
                level.setBlock(pos, connected, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        }
    }

    private static boolean hasHorizontalConnections(BlockState state) {
        return state.getBlock() instanceof WallBlock || state.getBlock() instanceof FenceBlock
                || state.getBlock() instanceof IronBarsBlock
                || state.hasProperty(net.minecraft.world.level.block.state.properties.BlockStateProperties.NORTH)
                && state.hasProperty(net.minecraft.world.level.block.state.properties.BlockStateProperties.EAST)
                && state.hasProperty(net.minecraft.world.level.block.state.properties.BlockStateProperties.SOUTH)
                && state.hasProperty(net.minecraft.world.level.block.state.properties.BlockStateProperties.WEST);
    }

    private static Rotation rotationFor(Direction facing) {
        return switch (facing) {
            case EAST -> Rotation.CLOCKWISE_90;
            case SOUTH -> Rotation.CLOCKWISE_180;
            case WEST -> Rotation.COUNTERCLOCKWISE_90;
            default -> Rotation.NONE;
        };
    }

    private record AwsTemplate(int sizeX, int sizeY, int sizeZ, int offsetX, int offsetY, int offsetZ,
                               int[][][] layers, Map<Integer, RuleState> rules, List<EntityRule> entities,
                               boolean survival, String name) {
        static AwsTemplate load(String templatePath) {
            List<String> lines = readLines(templatePath);
            int[] size = new int[]{1, 1, 1};
            int[] offset = new int[]{0, 0, 0};
            for (String line : lines) {
                if (line.startsWith("size=")) {
                    size = parseTriplet(line.substring("size=".length()));
                } else if (line.startsWith("offset=")) {
                    offset = parseTriplet(line.substring("offset=".length()));
                }
            }

            int[][][] layers = new int[size[1]][size[2]][size[0]];
            parseLayers(lines, size, layers);
            Map<Integer, RuleState> rules = parseRules(lines);
            List<EntityRule> entities = parseEntities(lines);
            boolean survival = lines.stream().anyMatch(line -> line.trim().equalsIgnoreCase("survival=true"));
            String name = lines.stream().filter(line -> line.startsWith("name=")).map(line -> line.substring(5).trim()).findFirst().orElse(templatePath);
            return new AwsTemplate(size[0], size[1], size[2], offset[0], offset[1], offset[2], layers, rules, entities, survival, name);
        }

        List<ResourceInfo> resources() {
            Map<ResourceLocation, Integer> counts = new HashMap<>();
            for (int[][] layer : layers) for (int[] row : layer) for (int rule : row) {
                RuleState ruleState = rules.get(rule);
                if (ruleState == null || ruleState.state().isAir() || ruleState.isInvisibleProxy()) continue;
                net.minecraft.world.item.Item item = ruleState.state().getBlock().asItem();
                if (item != net.minecraft.world.item.Items.AIR) counts.merge(BuiltInRegistries.ITEM.getKey(item), 1, Integer::sum);
            }
            return counts.entrySet().stream().sorted(Map.Entry.comparingByKey(java.util.Comparator.comparing(ResourceLocation::toString)))
                    .map(entry -> new ResourceInfo(entry.getKey(), entry.getValue())).toList();
        }

        void place(Level level, BlockPos origin, Direction facing) {
            placeAtMin(level, structureMin(origin, facing), facing, true);
        }

        void placeAtMin(Level level, BlockPos min, Direction facing, boolean clearAir) {
            placeAtMin(level, min, facing, clearAir, Set.of(), false);
        }

        void placeAtMinPreserving(Level level, BlockPos min, Direction facing, Set<Long> protectedBlocks) {
            placeAtMin(level, min, facing, true, protectedBlocks, true);
        }

        private void placeAtMin(Level level, BlockPos min, Direction facing, boolean clearAir,
                                Set<Long> protectedBlocks, boolean templateAirOnly) {
            int turns = (facing.get2DDataValue() + 2) % 4;
            Rotation rotation = rotationFor(facing);
            List<PlacedRule> placedRules = new ArrayList<>();
            if (clearAir) {
                clearTemplateVolume(level, min, turns, protectedBlocks, templateAirOnly);
            }
            for (int y = 0; y < sizeY; y++) {
                for (int z = 0; z < sizeZ; z++) {
                    for (int x = 0; x < sizeX; x++) {
                        int rule = layers[y][z][x];
                        if (rule == 0) {
                            continue;
                        }
                        RuleState ruleState = rules.get(rule);
                        if (ruleState == null || ruleState.state().isAir() || ruleState.isInvisibleProxy()) {
                            continue;
                        }
                        BlockState state = ruleState.state();
                        BlockPos local = new BlockPos(x, y, z);
                        BlockPos target = rotateInArea(local, turns).offset(min);
                        level.setBlock(target, state.rotate(rotation), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                        placedRules.add(new PlacedRule(target, ruleState));
                    }
                }
            }
            refreshHorizontalConnections(level, placedRules);
            normalizeDoors(level, placedRules);
            // Connect double chests before writing temporary loot metadata. The
            // state change can recreate the block entity, so doing it afterward
            // would discard the pending table, rolls, and seed.
            connectStructureChests(level, min, turns);
            for (PlacedRule placed : placedRules) {
                BlockPos target = placed.pos();
                RuleState ruleState = placed.rule();
                if (level.getBlockEntity(target) instanceof ProtectionFlagBlockEntity flag) {
                    flag.loadFromOldTemplateData(ruleState.data());
                    flag.configureTerritory(min, structureMax(min, facing));
                } else if (level.getBlockEntity(target) instanceof AdvancedSpawnerBlockEntity spawner) {
                    spawner.loadFromOldTemplateData(ruleState.data());
                } else {
                    configureStructureLoot(level, target, ruleState.data());
                }
            }
            if (!entities.isEmpty() && level instanceof ServerLevel serverLevel) {
                List<EntityRule> pendingEntities = List.copyOf(entities);
                serverLevel.getServer().execute(() -> {
                    AncientWarfareCore.LOG.info("Placing {} AWS entity rules", pendingEntities.size());
                    for (EntityRule entity : pendingEntities) {
                        entity.place(serverLevel, min, turns, sizeX, sizeZ);
                    }
                });
            }
        }

        private void placeChunk(ServerLevel level, BlockPos min, Direction facing, ChunkPos chunk) {
            int turns = (facing.get2DDataValue() + 2) % 4;
            Rotation rotation = rotationFor(facing);
            List<PlacedRule> placedRules = new ArrayList<>();
            int chunkMinX = chunk.getMinBlockX();
            int chunkMaxX = chunk.getMaxBlockX();
            int chunkMinZ = chunk.getMinBlockZ();
            int chunkMaxZ = chunk.getMaxBlockZ();
            for (int z = 0; z < sizeZ; z++) {
                for (int x = 0; x < sizeX; x++) {
                    BlockPos column = rotateInArea(new BlockPos(x, 0, z), turns).offset(min);
                    if (column.getX() < chunkMinX || column.getX() > chunkMaxX
                            || column.getZ() < chunkMinZ || column.getZ() > chunkMaxZ) {
                        continue;
                    }
                    for (int y = 0; y < sizeY; y++) {
                        int rule = layers[y][z][x];
                        if (rule == 0) {
                            continue;
                        }
                        RuleState ruleState = rules.get(rule);
                        if (ruleState == null || ruleState.state().isAir() || ruleState.isInvisibleProxy()) {
                            continue;
                        }
                        BlockPos target = rotateInArea(new BlockPos(x, y, z), turns).offset(min);
                        level.setBlock(target, ruleState.state().rotate(rotation),
                                Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                        placedRules.add(new PlacedRule(target, ruleState));
                    }
                }
            }
            refreshHorizontalConnections(level, placedRules);
            normalizeDoors(level, placedRules);
        }

        private void finishPhasedPlacement(ServerLevel level, BlockPos min, Direction facing) {
            int turns = (facing.get2DDataValue() + 2) % 4;
            for (EntityRule entity : entities) {
                entity.place(level, min, turns, sizeX, sizeZ);
            }
        }

        private void connectChunk(ServerLevel level, BlockPos min, Direction facing, ChunkPos chunk) {
            int turns = (facing.get2DDataValue() + 2) % 4;
            int chunkMinX = chunk.getMinBlockX();
            int chunkMaxX = chunk.getMaxBlockX();
            int chunkMinZ = chunk.getMinBlockZ();
            int chunkMaxZ = chunk.getMaxBlockZ();
            Set<Long> refresh = new HashSet<>();
            for (int z = 0; z < sizeZ; z++) {
                for (int x = 0; x < sizeX; x++) {
                    BlockPos column = rotateInArea(new BlockPos(x, 0, z), turns).offset(min);
                    if (column.getX() < chunkMinX || column.getX() > chunkMaxX
                            || column.getZ() < chunkMinZ || column.getZ() > chunkMaxZ) {
                        continue;
                    }
                    for (int y = 0; y < sizeY; y++) {
                        BlockPos target = rotateInArea(new BlockPos(x, y, z), turns).offset(min);
                        refresh.add(target.asLong());
                        BlockState state = level.getBlockState(target);
                        if (!(state.getBlock() instanceof ChestBlock)
                                || state.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
                            continue;
                        }
                        Direction partnerDirection = state.getValue(ChestBlock.FACING).getClockWise();
                        BlockPos partnerPos = target.relative(partnerDirection);
                        BlockState partner = level.getBlockState(partnerPos);
                        if (partner.is(state.getBlock()) && partner.getValue(ChestBlock.TYPE) == ChestType.SINGLE
                                && partner.getValue(ChestBlock.FACING) == state.getValue(ChestBlock.FACING)) {
                            level.setBlock(target, state.setValue(ChestBlock.TYPE, ChestType.LEFT), Block.UPDATE_CLIENTS);
                            level.setBlock(partnerPos, partner.setValue(ChestBlock.TYPE, ChestType.RIGHT), Block.UPDATE_CLIENTS);
                        }
                    }
                }
            }
            AwsTemplatePlacer.refreshHorizontalConnections(level, refresh);
        }

        private void configureChunk(ServerLevel level, BlockPos min, Direction facing, ChunkPos chunk) {
            int turns = (facing.get2DDataValue() + 2) % 4;
            int chunkMinX = chunk.getMinBlockX();
            int chunkMaxX = chunk.getMaxBlockX();
            int chunkMinZ = chunk.getMinBlockZ();
            int chunkMaxZ = chunk.getMaxBlockZ();
            for (int z = 0; z < sizeZ; z++) {
                for (int x = 0; x < sizeX; x++) {
                    BlockPos column = rotateInArea(new BlockPos(x, 0, z), turns).offset(min);
                    if (column.getX() < chunkMinX || column.getX() > chunkMaxX
                            || column.getZ() < chunkMinZ || column.getZ() > chunkMaxZ) {
                        continue;
                    }
                    for (int y = 0; y < sizeY; y++) {
                        RuleState ruleState = rules.get(layers[y][z][x]);
                        if (ruleState == null || ruleState.state().isAir() || ruleState.isInvisibleProxy()) {
                            continue;
                        }
                        BlockPos target = rotateInArea(new BlockPos(x, y, z), turns).offset(min);
                        if (level.getBlockEntity(target) instanceof ProtectionFlagBlockEntity flag) {
                            flag.loadFromOldTemplateData(ruleState.data());
                            flag.configureTerritory(min, structureMax(min, facing));
                        } else if (level.getBlockEntity(target) instanceof AdvancedSpawnerBlockEntity spawner) {
                            spawner.loadFromOldTemplateData(ruleState.data());
                        } else {
                            configureStructureLoot(level, target, ruleState.data());
                        }
                    }
                }
            }
        }

        private BlockPos structureMax(BlockPos min, Direction facing) {
            return min.offset(rotatedSizeX(facing) - 1, sizeY - 1, rotatedSizeZ(facing) - 1);
        }

        private int rotatedSizeX(Direction facing) {
            return facing.getAxis() == Direction.Axis.X ? sizeZ : sizeX;
        }

        private int rotatedSizeZ(Direction facing) {
            return facing.getAxis() == Direction.Axis.X ? sizeX : sizeZ;
        }

        private static void refreshHorizontalConnections(Level level, List<PlacedRule> placedRules) {
            Set<Long> refreshPositions = new HashSet<>();
            for (PlacedRule placed : placedRules) {
                BlockPos pos = placed.pos();
                refreshPositions.add(pos.asLong());
            }
            AwsTemplatePlacer.refreshHorizontalConnections(level, refreshPositions);
        }

        private static void normalizeDoors(Level level, List<PlacedRule> placedRules) {
            Set<BlockPos> lowerDoors = new HashSet<>();
            for (PlacedRule placed : placedRules) {
                BlockState state = level.getBlockState(placed.pos());
                if (state.getBlock() instanceof DoorBlock && state.hasProperty(DoorBlock.HALF)) {
                    lowerDoors.add(state.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER
                            ? placed.pos() : placed.pos().below());
                }
            }
            for (BlockPos lowerPos : lowerDoors) {
                BlockPos upperPos = lowerPos.above();
                BlockState lower = level.getBlockState(lowerPos);
                BlockState upper = level.getBlockState(upperPos);
                if (!(lower.getBlock() instanceof DoorBlock) || !upper.is(lower.getBlock())
                        || lower.getValue(DoorBlock.HALF) != DoubleBlockHalf.LOWER
                        || upper.getValue(DoorBlock.HALF) != DoubleBlockHalf.UPPER) {
                    continue;
                }
                BlockState normalizedLower = lower
                        .setValue(DoorBlock.HINGE, upper.getValue(DoorBlock.HINGE));
                BlockState normalizedUpper = upper
                        .setValue(DoorBlock.FACING, lower.getValue(DoorBlock.FACING))
                        .setValue(DoorBlock.OPEN, lower.getValue(DoorBlock.OPEN))
                        .setValue(DoorBlock.POWERED, lower.getValue(DoorBlock.POWERED));
                level.setBlock(lowerPos, normalizedLower, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                level.setBlock(upperPos, normalizedUpper, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        }

        private Set<Long> occupiedBlocks(BlockPos min, Direction facing) {
            int turns = (facing.get2DDataValue() + 2) % 4;
            Set<Long> occupied = new HashSet<>();
            for (int y = 0; y < sizeY; y++) {
                for (int z = 0; z < sizeZ; z++) {
                    for (int x = 0; x < sizeX; x++) {
                        if (isSolidRule(layers[y][z][x])) {
                            occupied.add(rotateInArea(new BlockPos(x, y, z), turns).offset(min).asLong());
                        }
                    }
                }
            }
            return occupied;
        }

        private void connectStructureChests(Level level, BlockPos min, int turns) {
            Set<Long> templateChestPositions = new HashSet<>();
            for (int y = 0; y < sizeY; y++) {
                for (int z = 0; z < sizeZ; z++) {
                    for (int x = 0; x < sizeX; x++) {
                        BlockPos pos = rotateInArea(new BlockPos(x, y, z), turns).offset(min);
                        if (level.getBlockState(pos).getBlock() instanceof ChestBlock) {
                            templateChestPositions.add(pos.asLong());
                        }
                    }
                }
            }
            for (int y = 0; y < sizeY; y++) {
                for (int z = 0; z < sizeZ; z++) {
                    for (int x = 0; x < sizeX; x++) {
                        BlockPos pos = rotateInArea(new BlockPos(x, y, z), turns).offset(min);
                        BlockState state = level.getBlockState(pos);
                        if (!(state.getBlock() instanceof ChestBlock)
                                || state.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
                            continue;
                        }
                        Direction partnerDirection = state.getValue(ChestBlock.FACING).getClockWise();
                        BlockPos partnerPos = pos.relative(partnerDirection);
                        if (!templateChestPositions.contains(partnerPos.asLong())) {
                            continue;
                        }
                        BlockState partner = level.getBlockState(partnerPos);
                        if (partner.is(state.getBlock())
                                && partner.getValue(ChestBlock.TYPE) == ChestType.SINGLE
                                && partner.getValue(ChestBlock.FACING) == state.getValue(ChestBlock.FACING)) {
                            level.setBlock(pos, state.setValue(ChestBlock.TYPE, ChestType.LEFT), Block.UPDATE_CLIENTS);
                            level.setBlock(partnerPos, partner.setValue(ChestBlock.TYPE, ChestType.RIGHT), Block.UPDATE_CLIENTS);
                        }
                    }
                }
            }
        }

        private static void configureStructureLoot(Level level, BlockPos target, String data) {
            LootDefinition loot = LootDefinition.fromOldTemplate(data);
            if (level.getBlockEntity(target) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity chest) {
                if (loot != null) {
                    AdvancedLootChestBlock.configureLoot(chest, loot.table(), loot.rolls(), level.random.nextLong());
                } else {
                    restoreFixedChestContents(chest, data);
                }
            } else if (level.getBlockEntity(target) instanceof StructureContainerBlockEntity container) {
                if (loot != null) {
                    container.configureStructureLoot(loot.table(), loot.rolls(), level.random.nextLong());
                }
            }
        }

        private static void restoreFixedChestContents(net.minecraft.world.level.block.entity.ChestBlockEntity chest,
                                                      String data) {
            String teData = extractBalanced(data, "teData:", '{', '}');
            if (teData.isBlank() || !teData.contains("Items:[")) {
                return;
            }
            try {
                String normalized = teData
                        .replace("ancientwarfarenpc:", "ancientwarfare:")
                        .replace("ancientwarfarestructure:", "ancientwarfare:")
                        .replace("ancientwarfarevehicle:", "ancientwarfare:")
                        .replace("ancientwarfareautomation:", "ancientwarfare:");
                CompoundTag tag = TagParser.parseTag(normalized);
                ListTag items = tag.getList("Items", Tag.TAG_COMPOUND);
                chest.clearContent();
                for (int index = 0; index < items.size(); index++) {
                    CompoundTag itemTag = items.getCompound(index);
                    ItemStack stack = ItemStack.of(itemTag);
                    if (stack.isEmpty()) {
                        continue;
                    }
                    insertFixedStack(chest, stack, Math.max(1, stack.getCount() * 3));
                }
                chest.setChanged();
            } catch (Exception exception) {
                AncientWarfareCore.LOG.warn("Unable to restore fixed AWS chest contents at {}", chest.getBlockPos(), exception);
            }
        }

        private static void insertFixedStack(net.minecraft.world.level.block.entity.ChestBlockEntity chest,
                                             ItemStack source, int count) {
            int remaining = count;
            for (int slot = 0; slot < chest.getContainerSize() && remaining > 0; slot++) {
                ItemStack existing = chest.getItem(slot);
                if (!existing.isEmpty() && ItemStack.isSameItemSameTags(existing, source)
                        && existing.getCount() < existing.getMaxStackSize()) {
                    int moved = Math.min(remaining, existing.getMaxStackSize() - existing.getCount());
                    existing.grow(moved);
                    remaining -= moved;
                }
            }
            for (int slot = 0; slot < chest.getContainerSize() && remaining > 0; slot++) {
                if (chest.getItem(slot).isEmpty()) {
                    ItemStack split = source.copy();
                    split.setCount(Math.min(remaining, split.getMaxStackSize()));
                    chest.setItem(slot, split);
                    remaining -= split.getCount();
                }
            }
        }

        private record LootDefinition(ResourceLocation table, int rolls) {
            private static final ResourceLocation TIER_LOW = StructureLootTierResolver.LOW;
            private static final ResourceLocation TIER_MEDIUM = StructureLootTierResolver.MEDIUM;
            private static final ResourceLocation TIER_HIGH = StructureLootTierResolver.HIGH;

            static LootDefinition fromOldTemplate(String data) {
                int level = parseSimpleInt(data, "lootLevel", 0);
                String oldTable = extract(data, "lootTableName:\"", "\"");
                if (oldTable.isBlank()) {
                    oldTable = extract(data, "LootTable:\"", "\"");
                }
                boolean hasLoot = data.contains("hasLoot:1b") || data.contains("hasLoot:true");
                if (!oldTable.isBlank() && !oldTable.equals("minecraft:")
                        && (hasLoot || data.contains("LootTable:\""))) {
                    int rolls = Math.max(1, parseSimpleInt(data, "lootRolls", 1));
                    return new LootDefinition(mapOldTable(oldTable), rolls);
                }
                return switch (level) {
                    case 1 -> new LootDefinition(TIER_LOW, 1);
                    case 2 -> new LootDefinition(TIER_MEDIUM, 1);
                    case 3 -> new LootDefinition(TIER_HIGH, 1);
                    default -> legacyMarkerLoot(data);
                };
            }

            private static LootDefinition legacyMarkerLoot(String data) {
                if (data.contains("id:\"minecraft:emerald\"")) {
                    return new LootDefinition(TIER_HIGH, 1);
                }
                if (data.contains("id:\"minecraft:diamond\"")) {
                    return new LootDefinition(TIER_MEDIUM, 1);
                }
                if (data.contains("id:\"minecraft:gold_ingot\"")) {
                    return new LootDefinition(TIER_LOW, 1);
                }
                return null;
            }

            private static ResourceLocation mapOldTable(String oldTable) {
                return StructureLootTierResolver.resolveLegacyTable(oldTable);
            }

            private static int parseSimpleInt(String text, String key, int fallback) {
                int start = text.indexOf(key + ":");
                if (start < 0) {
                    return fallback;
                }
                start += key.length() + 1;
                int end = start;
                while (end < text.length() && Character.isDigit(text.charAt(end))) {
                    end++;
                }
                try {
                    return Integer.parseInt(text.substring(start, end));
                } catch (NumberFormatException exception) {
                    return fallback;
                }
            }
        }

        private void clearTemplateVolume(Level level, BlockPos min, int turns, Set<Long> protectedBlocks,
                                         boolean templateAirOnly) {
            BlockState air = Blocks.AIR.defaultBlockState();
            for (int y = 0; y < sizeY; y++) {
                for (int z = 0; z < sizeZ; z++) {
                    for (int x = 0; x < sizeX; x++) {
                        if (templateAirOnly && isSolidRule(layers[y][z][x])) {
                            continue;
                        }
                        BlockPos target = rotateInArea(new BlockPos(x, y, z), turns).offset(min);
                        if (protectedBlocks.contains(target.asLong())) {
                            continue;
                        }
                        if (!level.getBlockState(target).isAir()) {
                            level.setBlock(target, air, Block.UPDATE_ALL);
                        }
                    }
                }
            }
        }

        private boolean isSolidRule(int rule) {
            if (rule == 0) {
                return false;
            }
            RuleState ruleState = rules.get(rule);
            return ruleState != null && !ruleState.state().isAir() && !ruleState.isInvisibleProxy();
        }

        private static List<EntityRule> parseEntities(List<String> lines) {
            List<EntityRule> entities = new ArrayList<>();
            for (int i = 0; i < lines.size(); i++) {
                if (!lines.get(i).equals("entity:")) {
                    continue;
                }
                String plugin = "";
                StringBuilder data = new StringBuilder();
                boolean inData = false;
                i++;
                while (i < lines.size() && !lines.get(i).equals(":endentity")) {
                    String line = lines.get(i).trim();
                    if (line.startsWith("plugin=")) {
                        plugin = line.substring("plugin=".length());
                    } else if (line.equals("data:")) {
                        inData = true;
                    } else if (line.equals(":enddata")) {
                        inData = false;
                    } else if (inData) {
                        data.append(line);
                    }
                    i++;
                }
                if ("awGate".equals(plugin) || "AWVehicle".equals(plugin)) {
                    entities.add(new EntityRule(plugin, data.toString()));
                }
            }
            return entities;
        }

        private BlockPos structureMin(BlockPos origin, Direction facing) {
            BlockPos c1 = origin.relative(facing.getCounterClockWise(), offsetX).relative(facing, offsetZ).above(-offsetY);
            BlockPos c2 = c1.relative(facing.getClockWise(), sizeX - 1).relative(facing, -(sizeZ - 1)).above(sizeY - 1);
            return new BlockPos(Math.min(c1.getX(), c2.getX()), Math.min(c1.getY(), c2.getY()), Math.min(c1.getZ(), c2.getZ()));
        }

        private BlockPos rotateInArea(BlockPos pos, int turns) {
            int currentXSize = sizeX;
            int currentZSize = sizeZ;
            int nextXSize = currentXSize;
            int nextZSize = currentZSize;
            int x = pos.getX();
            int z = pos.getZ();
            int nextX = x;
            int nextZ = z;
            int positiveTurns = turns > 0 ? turns : 4 + turns;
            for (int i = 0; i < positiveTurns; i++) {
                x = currentZSize - 1 - nextZ;
                z = nextX;
                nextX = x;
                nextZ = z;
                currentXSize = nextZSize;
                currentZSize = nextXSize;
                nextXSize = currentXSize;
                nextZSize = currentZSize;
            }
            return new BlockPos(x, pos.getY(), z);
        }

        private static List<String> readLines(String templatePath) {
            String resource = RESOURCE_ROOT + templatePath;
            try (InputStream stream = AwsTemplatePlacer.class.getResourceAsStream(resource)) {
                if (stream == null) {
                    throw new IllegalArgumentException("Missing AWS template resource: " + resource);
                }
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                    return reader.lines().toList();
                }
            } catch (IOException exception) {
                throw new IllegalArgumentException("Unable to read AWS template: " + templatePath, exception);
            }
        }

        private static int[] parseTriplet(String value) {
            String[] parts = value.split(",");
            return new int[]{Integer.parseInt(parts[0].trim()), Integer.parseInt(parts[1].trim()), Integer.parseInt(parts[2].trim())};
        }

        private static void parseLayers(List<String> lines, int[] size, int[][][] layers) {
            for (int i = 0; i < lines.size(); i++) {
                String line = lines.get(i);
                if (!line.startsWith("layer:")) {
                    continue;
                }
                List<Integer> ys = parseLayerRange(line.substring("layer:".length()).trim());
                List<String> layerLines = new ArrayList<>();
                i++;
                while (i < lines.size() && !lines.get(i).equals(":endlayer")) {
                    String dataLine = lines.get(i).trim();
                    if (!dataLine.isBlank()) {
                        layerLines.add(dataLine);
                    }
                    i++;
                }
                for (int y : ys) {
                    if (y < 0 || y >= size[1]) {
                        continue;
                    }
                    List<List<Integer>> rows = parseLayerRows(layerLines);
                    for (int z = 0; z < Math.min(rows.size(), size[2]); z++) {
                        List<Integer> row = rows.get(z);
                        for (int x = 0; x < Math.min(row.size(), size[0]); x++) {
                            layers[y][z][x] = row.get(x);
                        }
                    }
                }
            }
        }

        private static List<Integer> parseLayerRange(String value) {
            List<Integer> result = new ArrayList<>();
            if (value.contains("-")) {
                String[] parts = value.split("-");
                int start = Integer.parseInt(parts[0].trim());
                int end = Integer.parseInt(parts[1].trim());
                for (int y = start; y <= end; y++) {
                    result.add(y);
                }
            } else {
                result.add(Integer.parseInt(value.trim()));
            }
            return result;
        }

        private static List<List<Integer>> parseLayerRows(List<String> layerLines) {
            List<List<Integer>> rows = new ArrayList<>();
            for (String line : layerLines) {
                String row = line.trim();
                if (row.isBlank()) {
                    continue;
                }
                int repeat = 1;
                int repeatIndex = row.indexOf('x');
                if (repeatIndex > 0) {
                    repeat = Integer.parseInt(row.substring(0, repeatIndex));
                    row = row.substring(repeatIndex + 1);
                }
                List<Integer> blocks = parseBlocks(row);
                for (int i = 0; i < repeat; i++) {
                    rows.add(blocks);
                }
            }
            return rows;
        }

        private static List<Integer> parseBlocks(String row) {
            List<Integer> blocks = new ArrayList<>();
            for (String token : row.split(",")) {
                String blockPart = token.trim();
                if (blockPart.isBlank()) {
                    continue;
                }
                String[] blockDef = blockPart.split("\\|");
                int value = Integer.parseInt(blockDef[0]);
                int repeats = blockDef.length > 1 ? Integer.parseInt(blockDef[1]) : 1;
                for (int i = 0; i < repeats; i++) {
                    blocks.add(value);
                }
            }
            return blocks;
        }

        private static Map<Integer, RuleState> parseRules(List<String> lines) {
            Map<Integer, RuleState> rules = new HashMap<>();
            for (int i = 0; i < lines.size(); i++) {
                if (!lines.get(i).equals("rule:")) {
                    continue;
                }
                String plugin = "";
                int number = 0;
                StringBuilder data = new StringBuilder();
                boolean inData = false;
                i++;
                while (i < lines.size() && !lines.get(i).equals(":endrule")) {
                    String line = lines.get(i).trim();
                    if (line.startsWith("plugin=")) {
                        plugin = line.substring("plugin=".length());
                    } else if (line.startsWith("number=")) {
                        number = Integer.parseInt(line.substring("number=".length()));
                    } else if (line.equals("data:")) {
                        inData = true;
                    } else if (line.equals(":enddata")) {
                        inData = false;
                    } else if (inData) {
                        data.append(line);
                    }
                    i++;
                }
                String ruleData = data.toString();
                BlockState state = parseRuleState(plugin, ruleData);
                if (number > 0 && state != null) {
                    rules.put(number, new RuleState(state, ruleData, plugin));
                }
            }
            return rules;
        }

        private static BlockState parseRuleState(String plugin, String data) {
            if (!isBlockStatePlugin(plugin)) {
                return null;
            }
            String blockName = extract(data, "blockName:\"", "\"");
            if (blockName.isBlank()) {
                return null;
            }
            String properties = extract(data, "properties:{", "}");
            BlockState state = blockState(blockName, properties);
            if (state.isAir()) {
                return state;
            }
            if (!properties.isBlank()) {
                state = applyProperties(state, properties);
                state = applyLegacyFurnitureFacing(state, data);
                state = applyLegacySlabProperties(state, properties);
                state = applyLegacyMultipartProperties(state, properties);
            }
            if ("vanillaSkull".equals(plugin)) {
                String rotation = extract(data, "skullRotation:", ",");
                if (!rotation.isBlank() && state.hasProperty(SkullBlock.ROTATION)) {
                    state = state.setValue(SkullBlock.ROTATION, Integer.parseInt(rotation));
                }
            }
            return state;
        }

        private static BlockState applyLegacyFurnitureFacing(BlockState state, String data) {
            if (!(state.getBlock() instanceof StructureDecorBlock || state.getBlock() instanceof TallStructureDecorBlock)
                    || !state.hasProperty(HorizontalDirectionalBlock.FACING)) {
                return state;
            }
            String facing = extract(data, "},facing:\"", "\"");
            try {
                Direction direction = Direction.byName(facing);
                return direction != null && direction.getAxis().isHorizontal()
                        ? state.setValue(HorizontalDirectionalBlock.FACING, direction)
                        : state;
            } catch (IllegalArgumentException exception) {
                return state;
            }
        }

        private static BlockState applyLegacySlabProperties(BlockState state, String properties) {
            if (!(state.getBlock() instanceof SlabBlock) || !state.hasProperty(SlabBlock.TYPE)) {
                return state;
            }
            return switch (propertyValue(properties, "half")) {
                case "top" -> state.setValue(SlabBlock.TYPE, SlabType.TOP);
                case "bottom" -> state.setValue(SlabBlock.TYPE, SlabType.BOTTOM);
                default -> state;
            };
        }

        private static BlockState applyLegacyMultipartProperties(BlockState state, String properties) {
            if (state.getBlock() instanceof TallStructureDecorBlock && state.hasProperty(TallStructureDecorBlock.HALF)) {
                String part = propertyValue(properties, "part");
                String visible = propertyValue(properties, "visible");
                boolean upper = "top".equals(part) || "false".equals(visible);
                return state.setValue(TallStructureDecorBlock.HALF,
                        upper ? DoubleBlockHalf.UPPER : DoubleBlockHalf.LOWER);
            }
            return state;
        }

        private static boolean isBlockStatePlugin(String plugin) {
            return switch (plugin) {
                case "vanillaBlocks", "vanillaSkull", "blockTile", "inventory", "doors", "bed", "vine",
                        "vanillaSign", "vanillaFlowerPot", "banner", "fluid", "coffin", "flag" -> true;
                default -> false;
            };
        }

        private static BlockState blockState(String oldName, String properties) {
            String name = remapBlockName(oldName, properties);
            ResourceLocation id = ResourceLocation.tryParse(name);
            if (id == null || !BuiltInRegistries.BLOCK.containsKey(id)) {
                AncientWarfareCore.LOG.debug("Skipping unmapped AWS block {}", oldName);
                return Blocks.AIR.defaultBlockState();
            }
            return BuiltInRegistries.BLOCK.get(id).defaultBlockState();
        }

        private static String remapBlockName(String name, String properties) {
            if (name.startsWith("ancientwarfarestructure:")) {
                return remapAncientWarfareBlock(name);
            }
            return switch (name) {
                case "minecraft:chest", "minecraft:trapped_chest" -> "minecraft:chest";
                case "minecraft:grass" -> "minecraft:grass_block";
                case "minecraft:grass_path" -> "minecraft:dirt_path";
                case "minecraft:skull" -> "minecraft:skeleton_skull";
                case "minecraft:fence" -> "minecraft:oak_fence";
                case "minecraft:fence_gate" -> "minecraft:oak_fence_gate";
                case "minecraft:planks" -> "minecraft:oak_planks";
                case "minecraft:wooden_door" -> "minecraft:oak_door";
                case "minecraft:trapdoor" -> "minecraft:oak_trapdoor";
                case "minecraft:wooden_button" -> "minecraft:oak_button";
                case "minecraft:wooden_pressure_plate" -> "minecraft:oak_pressure_plate";
                case "minecraft:wall_sign" -> "minecraft:oak_wall_sign";
                case "minecraft:standing_sign" -> "minecraft:oak_sign";
                case "minecraft:bed" -> "minecraft:red_bed";
                case "minecraft:lit_pumpkin" -> "minecraft:jack_o_lantern";
                case "minecraft:lit_redstone_lamp" -> "minecraft:redstone_lamp";
                case "minecraft:web" -> "minecraft:cobweb";
                case "minecraft:waterlily" -> "minecraft:lily_pad";
                case "minecraft:deadbush" -> "minecraft:dead_bush";
                case "minecraft:torch" -> wallMounted(properties) ? "minecraft:wall_torch" : "minecraft:torch";
                case "minecraft:redstone_torch" -> wallMounted(properties) ? "minecraft:redstone_wall_torch" : "minecraft:redstone_torch";
                case "minecraft:stonebrick" -> stoneBrick(properties);
                case "minecraft:monster_egg" -> infestedStoneBrick(properties);
                case "minecraft:log" -> woodBlock(properties, false);
                case "minecraft:log2" -> woodBlock(properties, true);
                case "minecraft:leaves" -> leavesBlock(properties, false);
                case "minecraft:leaves2" -> leavesBlock(properties, true);
                case "minecraft:wooden_slab" -> woodenSlab(properties);
                case "minecraft:double_wooden_slab" -> woodenPlanks(properties);
                case "minecraft:stone_slab" -> stoneSlab(properties);
                case "minecraft:stone_slab2" -> redSandstoneSlab(properties);
                case "minecraft:double_stone_slab" -> doubleStoneSlab(properties);
                case "minecraft:double_stone_slab2" -> "minecraft:red_sandstone";
                case "minecraft:hardened_clay" -> "minecraft:terracotta";
                case "minecraft:stained_hardened_clay" -> coloredBlock(properties, "terracotta");
                case "minecraft:concrete" -> coloredBlock(properties, "concrete");
                case "minecraft:concrete_powder" -> coloredBlock(properties, "concrete_powder");
                case "minecraft:wool" -> coloredBlock(properties, "wool");
                case "minecraft:carpet" -> coloredBlock(properties, "carpet");
                case "minecraft:stained_glass" -> coloredBlock(properties, "stained_glass");
                case "minecraft:stained_glass_pane" -> coloredBlock(properties, "stained_glass_pane");
                case "minecraft:tallgrass" -> tallGrass(properties);
                case "minecraft:red_flower" -> redFlower(properties);
                case "minecraft:yellow_flower" -> "minecraft:dandelion";
                case "minecraft:double_plant" -> doublePlant(properties);
                default -> name;
            };
        }

        private static boolean wallMounted(String properties) {
            String facing = propertyValue(properties, "facing");
            return !facing.isBlank() && !"up".equals(facing);
        }

        private static String remapAncientWarfareBlock(String name) {
            String path = name.substring("ancientwarfarestructure:".length());
            return switch (path) {
                case "gravestone" -> "ancientwarfare:gravestone_1";
                case "urn" -> "ancientwarfare:urn";
                case "advanced_spawner" -> "ancientwarfare:advanced_spawner";
                case "protection_flag" -> "ancientwarfare:protection_flag";
                case "gate_proxy" -> "minecraft:air";
                case "advanced_loot_chest" -> "minecraft:chest";
                case "loot_basket" -> "ancientwarfare:loot_basket";
                case "wooden_coffin" -> "ancientwarfare:wooden_coffin";
                case "stone_coffin" -> "ancientwarfare:stone_coffin";
                default -> "ancientwarfare:" + path;
            };
        }

        private static String stoneBrick(String properties) {
            return switch (propertyValue(properties, "variant")) {
                case "mossy_stonebrick" -> "minecraft:mossy_stone_bricks";
                case "cracked_stonebrick" -> "minecraft:cracked_stone_bricks";
                case "chiseled_stonebrick" -> "minecraft:chiseled_stone_bricks";
                default -> "minecraft:stone_bricks";
            };
        }

        private static String infestedStoneBrick(String properties) {
            return switch (propertyValue(properties, "variant")) {
                case "mossy_brick" -> "minecraft:infested_mossy_stone_bricks";
                case "cracked_brick" -> "minecraft:infested_cracked_stone_bricks";
                case "chiseled_brick" -> "minecraft:infested_chiseled_stone_bricks";
                case "stone" -> "minecraft:infested_stone";
                case "cobblestone" -> "minecraft:infested_cobblestone";
                default -> "minecraft:infested_stone_bricks";
            };
        }

        private static String woodBlock(String properties, boolean secondSet) {
            return switch (propertyValue(properties, "variant")) {
                case "spruce" -> "minecraft:spruce_log";
                case "birch" -> "minecraft:birch_log";
                case "jungle" -> "minecraft:jungle_log";
                case "acacia" -> "minecraft:acacia_log";
                case "dark_oak" -> "minecraft:dark_oak_log";
                default -> secondSet ? "minecraft:acacia_log" : "minecraft:oak_log";
            };
        }

        private static String leavesBlock(String properties, boolean secondSet) {
            return switch (propertyValue(properties, "variant")) {
                case "spruce" -> "minecraft:spruce_leaves";
                case "birch" -> "minecraft:birch_leaves";
                case "jungle" -> "minecraft:jungle_leaves";
                case "acacia" -> "minecraft:acacia_leaves";
                case "dark_oak" -> "minecraft:dark_oak_leaves";
                default -> secondSet ? "minecraft:acacia_leaves" : "minecraft:oak_leaves";
            };
        }

        private static String woodenSlab(String properties) {
            return "minecraft:" + woodPrefix(properties) + "_slab";
        }

        private static String woodenPlanks(String properties) {
            return "minecraft:" + woodPrefix(properties) + "_planks";
        }

        private static String woodPrefix(String properties) {
            return switch (propertyValue(properties, "variant")) {
                case "spruce" -> "spruce";
                case "birch" -> "birch";
                case "jungle" -> "jungle";
                case "acacia" -> "acacia";
                case "dark_oak" -> "dark_oak";
                default -> "oak";
            };
        }

        private static String stoneSlab(String properties) {
            return switch (propertyValue(properties, "variant")) {
                case "cobblestone" -> "minecraft:cobblestone_slab";
                case "stone_brick" -> "minecraft:stone_brick_slab";
                case "brick" -> "minecraft:brick_slab";
                case "nether_brick" -> "minecraft:nether_brick_slab";
                case "quartz" -> "minecraft:quartz_slab";
                case "sandstone" -> "minecraft:sandstone_slab";
                case "wood_old" -> "minecraft:oak_slab";
                case "wood_new" -> "minecraft:acacia_slab";
                default -> "minecraft:smooth_stone_slab";
            };
        }

        private static String redSandstoneSlab(String properties) {
            return "minecraft:red_sandstone_slab";
        }

        private static String doubleStoneSlab(String properties) {
            return switch (propertyValue(properties, "variant")) {
                case "cobblestone" -> "minecraft:cobblestone";
                case "stone_brick" -> "minecraft:stone_bricks";
                case "brick" -> "minecraft:bricks";
                case "nether_brick" -> "minecraft:nether_bricks";
                case "quartz" -> "minecraft:quartz_block";
                case "sandstone" -> "minecraft:sandstone";
                case "wood_old" -> "minecraft:oak_planks";
                case "wood_new" -> "minecraft:acacia_planks";
                default -> "minecraft:smooth_stone";
            };
        }

        private static String coloredBlock(String properties, String suffix) {
            String color = propertyValue(properties, "color");
            if ("silver".equals(color)) {
                color = "light_gray";
            }
            if (color.isBlank()) {
                color = "white";
            }
            return "minecraft:" + color + "_" + suffix;
        }

        private static String tallGrass(String properties) {
            return switch (propertyValue(properties, "type")) {
                case "dead_bush" -> "minecraft:dead_bush";
                case "fern" -> "minecraft:fern";
                default -> "minecraft:grass";
            };
        }

        private static String redFlower(String properties) {
            return switch (propertyValue(properties, "type")) {
                case "blue_orchid" -> "minecraft:blue_orchid";
                case "allium" -> "minecraft:allium";
                case "houstonia" -> "minecraft:azure_bluet";
                case "red_tulip" -> "minecraft:red_tulip";
                case "orange_tulip" -> "minecraft:orange_tulip";
                case "white_tulip" -> "minecraft:white_tulip";
                case "pink_tulip" -> "minecraft:pink_tulip";
                case "oxeye_daisy" -> "minecraft:oxeye_daisy";
                default -> "minecraft:poppy";
            };
        }

        private static String doublePlant(String properties) {
            return switch (propertyValue(properties, "variant")) {
                case "syringa" -> "minecraft:lilac";
                case "double_grass" -> "minecraft:tall_grass";
                case "double_fern" -> "minecraft:large_fern";
                case "rose" -> "minecraft:rose_bush";
                case "paeonia" -> "minecraft:peony";
                default -> "minecraft:sunflower";
            };
        }

        private static BlockState applyProperties(BlockState state, String properties) {
            for (String entry : properties.split(",")) {
                String[] parts = entry.split(":", 2);
                if (parts.length != 2) {
                    continue;
                }
                String name = parts[0].replace("\"", "").trim().toLowerCase(Locale.ROOT);
                String value = parts[1].replace("\"", "").trim().toLowerCase(Locale.ROOT);
                if ("variant".equals(name) || "type".equals(name) || "color".equals(name) || "decayable".equals(name) || "check_decay".equals(name) || "occupied".equals(name)) {
                    continue;
                }
                state = applyProperty(state, name, value);
            }
            return state;
        }

        private static String propertyValue(String properties, String name) {
            for (String entry : properties.split(",")) {
                String[] parts = entry.split(":", 2);
                if (parts.length == 2 && parts[0].replace("\"", "").trim().equals(name)) {
                    return parts[1].replace("\"", "").trim().toLowerCase(Locale.ROOT);
                }
            }
            return "";
        }

        private static <T extends Comparable<T>> BlockState applyProperty(BlockState state, String name, String value) {
            Property<T> property = property(state, name);
            if (property == null) {
                return state;
            }
            return property.getValue(value).map(v -> state.setValue(property, v)).orElse(state);
        }

        @SuppressWarnings("unchecked")
        private static <T extends Comparable<T>> Property<T> property(BlockState state, String name) {
            for (Property<?> property : state.getProperties()) {
                if (property.getName().equals(name)) {
                    return (Property<T>) property;
                }
            }
            return null;
        }

        private static String extract(String text, String start, String end) {
            int startIndex = text.indexOf(start);
            if (startIndex < 0) {
                return "";
            }
            startIndex += start.length();
            int endIndex = text.indexOf(end, startIndex);
            if (endIndex < 0) {
                return text.substring(startIndex);
            }
            return text.substring(startIndex, endIndex);
        }

        private static String extractBalanced(String text, String marker, char open, char close) {
            int markerIndex = text.indexOf(marker);
            if (markerIndex < 0) {
                return "";
            }
            int start = text.indexOf(open, markerIndex + marker.length());
            if (start < 0) {
                return "";
            }
            int depth = 0;
            boolean quoted = false;
            boolean escaped = false;
            for (int index = start; index < text.length(); index++) {
                char current = text.charAt(index);
                if (quoted) {
                    if (escaped) {
                        escaped = false;
                    } else if (current == '\\') {
                        escaped = true;
                    } else if (current == '"') {
                        quoted = false;
                    }
                    continue;
                }
                if (current == '"') {
                    quoted = true;
                } else if (current == open) {
                    depth++;
                } else if (current == close && --depth == 0) {
                    return text.substring(start, index + 1);
                }
            }
            return "";
        }

        private record EntityRule(String plugin, String data) {
            void place(Level level, BlockPos min, int turns, int sizeX, int sizeZ) {
                BlockPos anchor = rotateAnchor(decodeLegacyBlockPos(parseLong(data, "position", 0L)), turns, sizeX, sizeZ).offset(min);
                if ("awGate".equals(plugin)) {
                    placeGate(level, anchor, turns);
                } else if ("AWVehicle".equals(plugin)) {
                    placeVehicle(level, anchor, turns);
                }
            }

            private void placeGate(Level level, BlockPos anchor, int turns) {
                BlockPos first = rotateOffset(parseRelativePos(data, "pos1"), turns).offset(anchor);
                BlockPos second = rotateOffset(parseRelativePos(data, "pos2"), turns).offset(anchor);
                Direction facing = Direction.from3DDataValue(parseInt(data, "orientation", Direction.NORTH.ordinal()));
                for (int i = 0; i < turns; i++) {
                    facing = facing.getClockWise();
                }

                GateEntity gate = AWCoreEntityTypes.DYNAMIC_GATE.get().create(level);
                if (gate == null) {
                    return;
                }
                String gateType = extract(data, "gateType:\"", "\"");
                gate.configure(first, second, facing);
                gate.setMaterial(gateType.toLowerCase(Locale.ROOT).contains("iron") ? GateEntity.Material.IRON : GateEntity.Material.WOOD);
                gate.setOpeningStyle(gateOpeningStyle(gateType));
                clearGateArea(level, first, second);
                level.addFreshEntity(gate);
                gate.ensureProxyBlocks();
                AncientWarfareCore.LOG.info("Placed AWS gate {} from {} to {}", gateType, first, second);
            }

            private void placeVehicle(Level level, BlockPos anchor, int turns) {
                int vehicleType = parseInt(data, "vehType", -1);
                EntityType<?> type = vehicleEntityType(vehicleType);
                if (type == null) {
                    AncientWarfareCore.LOG.debug("Skipping unsupported AWS vehicle type {}", vehicleType);
                    return;
                }
                Entity vehicle = type.create(level);
                if (vehicle == null) {
                    return;
                }
                double xOffset = parseDouble(data, "xOffset", 0.5D);
                double yOffset = parseDouble(data, "yOffset", 0.0D);
                double zOffset = parseDouble(data, "zOffset", 0.5D);
                double rotatedX = xOffset;
                double rotatedZ = zOffset;
                for (int i = 0; i < turns; i++) {
                    double previousX = rotatedX;
                    rotatedX = 1.0D - rotatedZ;
                    rotatedZ = previousX;
                }
                float yaw = (float) (parseDouble(data, "rotation", 0.0D) - 90.0D * turns);
                vehicle.moveTo(anchor.getX() + rotatedX, anchor.getY() + yOffset, anchor.getZ() + rotatedZ, yaw, 0.0F);
                if (level.addFreshEntity(vehicle)) {
                    AncientWarfareCore.LOG.info("Placed AWS vehicle type {} as {} at {}", vehicleType,
                            BuiltInRegistries.ENTITY_TYPE.getKey(type), vehicle.position());
                } else {
                    AncientWarfareCore.LOG.warn("Failed to add AWS vehicle type {} at {}", vehicleType, vehicle.position());
                }
            }

            private static GateEntity.OpeningStyle gateOpeningStyle(String gateType) {
                return switch (gateType) {
                    case "gate.singleWood", "gate.singleIron" -> GateEntity.OpeningStyle.SINGLE_SLIDING;
                    case "gate.doubleWood", "gate.doubleIron" -> GateEntity.OpeningStyle.DOUBLE_SLIDING;
                    case "gate.drawbridge" -> GateEntity.OpeningStyle.DRAWBRIDGE;
                    default -> GateEntity.OpeningStyle.VERTICAL;
                };
            }

            private static EntityType<?> vehicleEntityType(int oldType) {
                return switch (oldType) {
                    case 0, 1 -> AWCoreEntityTypes.CATAPULT_TURRET_STAND.get();
                    case 2, 3 -> AWCoreEntityTypes.CATAPULT_MOBILE.get();
                    case 4 -> AWCoreEntityTypes.BALLISTA_STAND_FIXED.get();
                    case 5 -> AWCoreEntityTypes.BALLISTA_TURRET_STAND.get();
                    case 6, 7 -> AWCoreEntityTypes.BALLISTA_MOBILE.get();
                    case 8 -> AWCoreEntityTypes.BATTERING_RAM.get();
                    case 9, 10 -> AWCoreEntityTypes.CANNON_TURRET_STAND.get();
                    case 11 -> AWCoreEntityTypes.CANNON_MOBILE.get();
                    case 12 -> AWCoreEntityTypes.HWACHA.get();
                    case 13 -> AWCoreEntityTypes.TREBUCHET_FIXED.get();
                    case 14 -> AWCoreEntityTypes.TREBUCHET_TURRET.get();
                    case 15 -> AWCoreEntityTypes.TREBUCHET_MOBILE.get();
                    case 16 -> AWCoreEntityTypes.GIANT_TREBUCHET.get();
                    case 17 -> AWCoreEntityTypes.CHEST_PUSHCART.get();
                    case 18 -> AWCoreEntityTypes.BALLISTA_BOAT.get();
                    case 19 -> AWCoreEntityTypes.CATAPULT_BOAT.get();
                    case 20 -> AWCoreEntityTypes.TRANSPORT_BOAT.get();
                    default -> null;
                };
            }

            private static void clearGateArea(Level level, BlockPos first, BlockPos second) {
                BlockPos min = new BlockPos(Math.min(first.getX(), second.getX()), Math.min(first.getY(), second.getY()), Math.min(first.getZ(), second.getZ()));
                BlockPos max = new BlockPos(Math.max(first.getX(), second.getX()), Math.max(first.getY(), second.getY()), Math.max(first.getZ(), second.getZ()));
                for (BlockPos pos : BlockPos.betweenClosed(min, max)) {
                    level.removeBlock(pos, false);
                }
            }

            private static BlockPos parseRelativePos(String text, String key) {
                String value = extract(text, key + ":{", "}");
                return new BlockPos(parseInt(value, "x", 0), parseInt(value, "y", 0), parseInt(value, "z", 0));
            }

            private static BlockPos rotateOffset(BlockPos pos, int turns) {
                for (int i = 0; i < turns; i++) {
                    pos = new BlockPos(-pos.getZ(), pos.getY(), pos.getX());
                }
                return pos;
            }

            private static BlockPos rotateAnchor(BlockPos pos, int turns, int sizeX, int sizeZ) {
                int currentXSize = sizeX;
                int currentZSize = sizeZ;
                int x = pos.getX();
                int z = pos.getZ();
                for (int i = 0; i < turns; i++) {
                    int nextX = currentZSize - 1 - z;
                    z = x;
                    x = nextX;
                    int oldXSize = currentXSize;
                    currentXSize = currentZSize;
                    currentZSize = oldXSize;
                }
                return new BlockPos(x, pos.getY(), z);
            }

            private static BlockPos decodeLegacyBlockPos(long packed) {
                int x = (int) (packed >> 38);
                int y = (int) ((packed >> 26) & 0xFFFL);
                int z = (int) (packed & 0x3FFFFFFL);
                if (y >= 0x800) {
                    y -= 0x1000;
                }
                if (z >= 0x2000000) {
                    z -= 0x4000000;
                }
                return new BlockPos(x, y, z);
            }

            private static int parseInt(String text, String key, int fallback) {
                return (int) parseLong(text, key, fallback);
            }

            private static long parseLong(String text, String key, long fallback) {
                String value = numberValue(text, key);
                if (value.isBlank()) {
                    return fallback;
                }
                try {
                    return Long.parseLong(value.replace("L", "").replace("b", ""));
                } catch (NumberFormatException exception) {
                    return fallback;
                }
            }

            private static double parseDouble(String text, String key, double fallback) {
                String value = numberValue(text, key);
                if (value.isBlank()) {
                    return fallback;
                }
                try {
                    return Double.parseDouble(value.replace("f", "").replace("d", ""));
                } catch (NumberFormatException exception) {
                    return fallback;
                }
            }

            private static String numberValue(String text, String key) {
                int start = text.indexOf(key + ":");
                if (start < 0) {
                    return "";
                }
                start += key.length() + 1;
                int end = start;
                while (end < text.length() && "-+.0123456789EeLfbds".indexOf(text.charAt(end)) >= 0) {
                    end++;
                }
                return text.substring(start, end);
            }
        }

    private record RuleState(BlockState state, String data, String plugin) {
        boolean isInvisibleProxy() {
            if (!data.contains("mainBlockPos:") || data.contains("mainBlock:1b")) {
                return "coffin".equals(plugin) && data.contains("invisible:\"true\"");
            }
            // 1.12 stored the second cell of ordinary furniture as an invisible
            // tile proxy. Only the ported tall blocks need that cell as a real
            // upper half; all other furniture must keep a single block.
            return !(state.getBlock() instanceof TallStructureDecorBlock);
        }
    }

    private record PlacedRule(BlockPos pos, RuleState rule) {}
    }
}
