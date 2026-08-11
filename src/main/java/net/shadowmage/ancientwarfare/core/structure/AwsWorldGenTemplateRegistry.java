package net.shadowmage.ancientwarfare.core.structure;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;
import net.shadowmage.ancientwarfare.core.AncientWarfareCore;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public final class AwsWorldGenTemplateRegistry {
    private static final String RESOURCE_ROOT = "/assets/" + AncientWarfareCore.MOD_ID + "/template/";
    private static final long MAX_AQUATIC_TEMPLATE_VOLUME = 500_000L;
    private static final Map<String, String> LEGACY_BIOMES = Map.ofEntries(
            Map.entry("minecraft:beaches", "minecraft:beach"),
            Map.entry("minecraft:stone_beach", "minecraft:stony_shore"),
            Map.entry("minecraft:cold_beach", "minecraft:snowy_beach"),
            Map.entry("minecraft:ice_flats", "minecraft:snowy_plains"),
            Map.entry("minecraft:taiga_cold", "minecraft:snowy_taiga"),
            Map.entry("minecraft:taiga_cold_hills", "minecraft:snowy_taiga"),
            Map.entry("minecraft:forest_hills", "minecraft:forest"),
            Map.entry("minecraft:birch_forest_hills", "minecraft:birch_forest"),
            Map.entry("minecraft:mutated_birch_forest", "minecraft:old_growth_birch_forest"),
            Map.entry("minecraft:mutated_birch_forest_hills", "minecraft:old_growth_birch_forest"),
            Map.entry("minecraft:roofed_forest", "minecraft:dark_forest"),
            Map.entry("minecraft:mutated_roofed_forest", "minecraft:dark_forest"),
            Map.entry("minecraft:swampland", "minecraft:swamp"),
            Map.entry("minecraft:extreme_hills", "minecraft:windswept_hills"),
            Map.entry("minecraft:smaller_extreme_hills", "minecraft:windswept_hills"),
            Map.entry("minecraft:mutated_extreme_hills", "minecraft:windswept_gravelly_hills"),
            Map.entry("minecraft:extreme_hills_with_trees", "minecraft:windswept_forest"),
            Map.entry("minecraft:ice_mountains", "minecraft:frozen_peaks"),
            Map.entry("minecraft:desert_hills", "minecraft:desert"),
            Map.entry("minecraft:jungle_hills", "minecraft:jungle"),
            Map.entry("minecraft:jungle_edge", "minecraft:sparse_jungle"),
            Map.entry("minecraft:redwood_taiga", "minecraft:old_growth_pine_taiga"),
            Map.entry("minecraft:redwood_taiga_hills", "minecraft:old_growth_spruce_taiga"),
            Map.entry("minecraft:mesa", "minecraft:badlands"),
            Map.entry("minecraft:mesa_rock", "minecraft:wooded_badlands"),
            Map.entry("minecraft:mesa_clear_rock", "minecraft:eroded_badlands"),
            Map.entry("minecraft:mutated_mesa", "minecraft:eroded_badlands"),
            Map.entry("minecraft:mutated_mesa_rock", "minecraft:wooded_badlands"),
            Map.entry("minecraft:mutated_mesa_clear_rock", "minecraft:eroded_badlands")
    );
    private static List<Template> templates;
    private static List<Template> largeAquaticTemplates;

    private AwsWorldGenTemplateRegistry() {}

    public static List<Template> templates() {
        if (templates == null) {
            templates = AwsTemplateIndex.allTemplates().stream()
                    .map(AwsWorldGenTemplateRegistry::load)
                    .filter(template -> template != null && template.worldGenEnabled())
                    .filter(template -> template.ground() || template.aquatic())
                    .filter(template -> !template.name().startsWith("EmptyWaterBalancingProxy"))
                    .filter(template -> template.mods().isBlank())
                    .filter(template -> template.overworldAllowed())
                    .filter(AwsWorldGenTemplateRegistry::safeNaturalGenerationSize)
                    .filter(template -> template.selectionWeight() > 0)
                    .toList();
            long aquatic = templates.stream().filter(Template::aquatic).count();
            AncientWarfareCore.LOG.info("Loaded {} compatible AWS world-generation templates ({} aquatic)",
                    templates.size(), aquatic);
        }
        return templates;
    }

    public static List<Template> largeAquaticTemplates() {
        if (largeAquaticTemplates == null) {
            largeAquaticTemplates = AwsTemplateIndex.allTemplates().stream()
                    .map(AwsWorldGenTemplateRegistry::load)
                    .filter(template -> template != null && template.worldGenEnabled() && template.aquatic())
                    .filter(template -> !template.name().startsWith("EmptyWaterBalancingProxy"))
                    .filter(template -> template.mods().isBlank() && template.overworldAllowed())
                    .filter(template -> !safeNaturalGenerationSize(template))
                    .filter(template -> template.selectionWeight() > 0)
                    .toList();
            AncientWarfareCore.LOG.info("Loaded {} large aquatic AWS templates for phased generation",
                    largeAquaticTemplates.size());
        }
        return largeAquaticTemplates;
    }

    private static Template load(String path) {
        try (InputStream stream = AwsWorldGenTemplateRegistry.class.getResourceAsStream(RESOURCE_ROOT + path)) {
            if (stream == null) {
                return null;
            }
            List<String> lines;
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                lines = reader.lines().takeWhile(line -> !line.startsWith("#### LAYERS")).toList();
            }
            Map<String, String> values = lines.stream()
                    .filter(line -> line.contains("=") && !line.startsWith("#"))
                    .map(line -> line.split("=", 2))
                    .collect(Collectors.toMap(parts -> parts[0].trim(), parts -> parts[1].trim(), (first, second) -> second));
            int[] size = triplet(values.getOrDefault("size", "1,1,1"));
            int[] offset = triplet(values.getOrDefault("offset", "0,0,0"));
            Set<String> biomes = csv(values.getOrDefault("biomeList", "")).stream()
                    .map(value -> LEGACY_BIOMES.getOrDefault(value, value)).collect(Collectors.toSet());
            Set<Integer> dimensions = csv(values.getOrDefault("dimensionList", "")).stream()
                    .map(AwsWorldGenTemplateRegistry::integer).collect(Collectors.toSet());
            return new Template(path, values.getOrDefault("name", path), values.getOrDefault("type", ""),
                    values.getOrDefault("mods", ""), size[0], size[1], size[2], offset[0], offset[1], offset[2],
                    bool(values, "worldGenEnabled", false), bool(values, "preserveBlocks", false),
                    bool(values, "unique", false), bool(values, "biomeWhiteList", true), biomes,
                    bool(values, "dimensionWhiteList", true), dimensions,
                    integer(values.getOrDefault("selectionWeight", "1")),
                    integer(values.getOrDefault("minDuplicateDistance", "1")),
                    integer(values.getOrDefault("border", "0")), integer(values.getOrDefault("leveling", "0")),
                    integer(values.getOrDefault("fill", "0")),
                    integer(values.getOrDefault("minWaterDepth", "0")),
                    integer(values.getOrDefault("maxWaterDepth", "255")));
        } catch (IOException | RuntimeException exception) {
            AncientWarfareCore.LOG.warn("Unable to read AWS world-generation metadata from {}", path, exception);
            return null;
        }
    }

    private static boolean safeNaturalGenerationSize(Template template) {
        if (template.ground()) {
            return template.sizeX() <= 64 && template.sizeZ() <= 64 && template.sizeY() <= 96;
        }
        long volume = (long) template.sizeX() * template.sizeY() * template.sizeZ();
        return template.sizeX() <= 128 && template.sizeZ() <= 128 && template.sizeY() <= 192
                && volume <= MAX_AQUATIC_TEMPLATE_VOLUME;
    }

    private static int[] triplet(String value) {
        int[] result = Arrays.stream(value.split(",")).map(String::trim).mapToInt(AwsWorldGenTemplateRegistry::integer).toArray();
        return result.length == 3 ? result : new int[]{1, 1, 1};
    }

    private static List<String> csv(String value) {
        if (value.isBlank()) {
            return List.of();
        }
        List<String> result = new ArrayList<>();
        for (String part : value.split(",")) {
            String normalized = part.trim().toLowerCase(Locale.ROOT);
            if (!normalized.isBlank()) {
                result.add(normalized);
            }
        }
        return result;
    }

    private static int integer(String value) {
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException ignored) {
            return 0;
        }
    }

    private static boolean bool(Map<String, String> values, String key, boolean fallback) {
        return values.containsKey(key) ? Boolean.parseBoolean(values.get(key)) : fallback;
    }

    public record Template(String path, String name, String type, String mods, int sizeX, int sizeY, int sizeZ,
                           int offsetX, int offsetY, int offsetZ, boolean worldGenEnabled, boolean preserveBlocks,
                           boolean unique, boolean biomeWhiteList, Set<String> biomes, boolean dimensionWhiteList,
                           Set<Integer> dimensions, int selectionWeight, int minDuplicateDistance, int border,
                           int leveling, int fill, int minWaterDepth, int maxWaterDepth) {
        public boolean ground() {
            return "ground".equals(type);
        }

        public boolean aquatic() {
            return "water".equals(type) || "island".equals(type);
        }
        public boolean overworldAllowed() {
            boolean listed = dimensions.contains(0);
            return dimensionWhiteList == listed;
        }

        public boolean acceptsBiome(Holder<Biome> biome) {
            ResourceLocation key = biome.unwrapKey().map(value -> value.location()).orElse(null);
            boolean listed = key != null && (biomes.contains(key.toString()) || matchesLegacyOceanFamily(key));
            return biomeWhiteList == listed;
        }

        private boolean matchesLegacyOceanFamily(ResourceLocation key) {
            if (!key.getNamespace().equals("minecraft")) {
                return false;
            }
            String path = key.getPath();
            if (biomes.contains("minecraft:deep_ocean") && path.contains("deep_") && path.endsWith("ocean")) {
                return true;
            }
            if (biomes.contains("minecraft:ocean") && path.endsWith("ocean") && !path.contains("deep_")) {
                return true;
            }
            return biomes.contains("minecraft:frozen_ocean") && path.equals("deep_frozen_ocean");
        }

        public BlockPos minFor(BlockPos origin, Direction facing) {
            BlockPos first = origin.relative(facing.getCounterClockWise(), offsetX).relative(facing, offsetZ).below(offsetY);
            BlockPos second = first.relative(facing.getClockWise(), sizeX - 1).relative(facing, -(sizeZ - 1)).above(sizeY - 1);
            return new BlockPos(Math.min(first.getX(), second.getX()), Math.min(first.getY(), second.getY()),
                    Math.min(first.getZ(), second.getZ()));
        }

        public int rotatedSizeX(Direction facing) {
            return facing.getAxis() == Direction.Axis.X ? sizeZ : sizeX;
        }

        public int rotatedSizeZ(Direction facing) {
            return facing.getAxis() == Direction.Axis.X ? sizeX : sizeZ;
        }
    }
}
