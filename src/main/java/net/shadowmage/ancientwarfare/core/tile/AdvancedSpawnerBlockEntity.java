package net.shadowmage.ancientwarfare.core.tile;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreIds;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreRegistryAccess;
import net.shadowmage.ancientwarfare.core.AncientWarfareCore;
import net.shadowmage.ancientwarfare.core.entity.FactionNpcEntity;
import net.shadowmage.ancientwarfare.core.menu.AdvancedSpawnerMenu;
import net.shadowmage.ancientwarfare.core.structure.AdvancedSpawnerWorldData;
import org.jetbrains.annotations.Nullable;

public class AdvancedSpawnerBlockEntity extends BlockEntity implements MenuProvider {
    private static final String SETTINGS_TAG = "spawnerSettings";
    private static final String ENTITY_ID_TAG = "entityId";
    private static final String SPAWN_GROUPS_TAG = "spawnGroups";
    private static final String SETTINGS_LIST_TAG = "settingsList";
    private static final String ENTITY_NBT_TAG = "entityNbt";
    private static final String MIN_DELAY_TAG = "minDelay";
    private static final String MAX_DELAY_TAG = "maxDelay";
    private static final String SPAWN_DELAY_TAG = "spawnDelay";
    private static final String PLAYER_RANGE_TAG = "playerRange";
    private static final String MOB_RANGE_TAG = "mobRange";
    private static final String SPAWN_RANGE_TAG = "spawnRange";
    private static final String MAX_NEARBY_TAG = "maxNearbyMonsters";
    private static final String MIN_TO_SPAWN_TAG = "minToSpawn";
    private static final String MAX_TO_SPAWN_TAG = "maxToSpawn";
    private static final String CUSTOM_TAG = "customTag";
    private static final String FACTION_NAME_TAG = "factionName";
    private static final String LIGHT_SENSITIVE_TAG = "lightSensitive";
    private static final String REDSTONE_SENSITIVE_TAG = "redstoneSensitive";
    private static final String REDSTONE_MODE_TAG = "redstoneMode";
    private static final String TRANSPARENT_TAG = "transparent";
    private static final String DEBUG_MODE_TAG = "debugMode";
    private static final String SPAWN_Y_OFFSET_TAG = "spawnYOffset";

    private static final Map<String, ResourceLocation> LEGACY_ENTITY_IDS = new HashMap<>();

    static {
        LEGACY_ENTITY_IDS.put("ancientwarfarenpc:faction.soldier", AWCoreIds.FACTION_SOLDIER_NPC);
        LEGACY_ENTITY_IDS.put("ancientwarfarenpc:faction.soldier.elite", AWCoreIds.FACTION_SOLDIER_ELITE_NPC);
        LEGACY_ENTITY_IDS.put("ancientwarfarenpc:faction.archer", AWCoreIds.FACTION_ARCHER_NPC);
        LEGACY_ENTITY_IDS.put("ancientwarfarenpc:faction.archer.elite", AWCoreIds.FACTION_ARCHER_ELITE_NPC);
        LEGACY_ENTITY_IDS.put("ancientwarfarenpc:faction.cavalry", AWCoreIds.FACTION_CAVALRY_NPC);
        LEGACY_ENTITY_IDS.put("ancientwarfarenpc:faction.mounted_archer", AWCoreIds.FACTION_MOUNTED_ARCHER_NPC);
        LEGACY_ENTITY_IDS.put("ancientwarfarenpc:faction.leader", AWCoreIds.FACTION_LEADER_NPC);
        LEGACY_ENTITY_IDS.put("ancientwarfarenpc:faction.leader.elite", AWCoreIds.FACTION_LEADER_ELITE_NPC);
        LEGACY_ENTITY_IDS.put("ancientwarfarenpc:faction.siege.engineer", AWCoreIds.FACTION_SIEGE_ENGINEER_NPC);
        LEGACY_ENTITY_IDS.put("ancientwarfarenpc:faction.siege_engineer", AWCoreIds.FACTION_SIEGE_ENGINEER_NPC);
        LEGACY_ENTITY_IDS.put("ancientwarfarenpc:faction.civilian.male", AWCoreIds.FACTION_CIVILIAN_MALE_NPC);
        LEGACY_ENTITY_IDS.put("ancientwarfarenpc:faction.civilian.female", AWCoreIds.FACTION_CIVILIAN_FEMALE_NPC);
        LEGACY_ENTITY_IDS.put("ancientwarfarenpc:faction.priest", AWCoreIds.FACTION_PRIEST_NPC);
        LEGACY_ENTITY_IDS.put("ancientwarfarenpc:faction.spellcaster", AWCoreIds.FACTION_SPELLCASTER_NPC);
        LEGACY_ENTITY_IDS.put("ancientwarfarenpc:faction.bard", AWCoreIds.FACTION_BARD_NPC);
        LEGACY_ENTITY_IDS.put("ancientwarfarenpc:faction.trader", AWCoreIds.FACTION_TRADER_NPC);
        LEGACY_ENTITY_IDS.put("ancientwarfarenpc:aw_npc_worker", AWCoreIds.WORKER_NPC);
        LEGACY_ENTITY_IDS.put("minecraft:evocation_illager", vanilla("evoker"));
        LEGACY_ENTITY_IDS.put("minecraft:vindication_illager", vanilla("vindicator"));
        LEGACY_ENTITY_IDS.put("minecraft:illusion_illager", vanilla("illusioner"));
        LEGACY_ENTITY_IDS.put("minecraft:villager_golem", vanilla("iron_golem"));
        LEGACY_ENTITY_IDS.put("minecraft:zombie_pigman", vanilla("zombified_piglin"));
    }

    private CompoundTag spawnerSettings = new CompoundTag();
    private ResourceLocation entityId;
    private String factionName = "";
    private String entityNbt = "";
    private int minDelay = 200;
    private int spawnDelay = 200;
    private int playerRange = 16;
    private int mobRange = 4;
    private int spawnRange;
    private int maxNearby = 8;
    private int minToSpawn = 1;
    private int maxToSpawn = 1;
    private int spawnYOffset;
    private boolean lightSensitive;
    private boolean redstoneSensitive;
    private boolean redstoneMode = true;
    private boolean transparent;
    private boolean debugMode;
    private boolean hasConfiguredSpawn;

    public AdvancedSpawnerBlockEntity(BlockPos pos, BlockState state) {
        super(AWCoreRegistryAccess.blockEntityType(AWCoreIds.ADVANCED_SPAWNER), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, AdvancedSpawnerBlockEntity spawner) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        if (spawner.spawnDelay > 0) {
            spawner.spawnDelay--;
            return;
        }
        if (!spawner.hasConfiguredSpawn) {
            return;
        }
        if (!spawner.hasRequiredPlayer(serverLevel) || spawner.tooManyNearbyMobs(serverLevel)
                || !spawner.hasRequiredRedstone(serverLevel) || !spawner.hasRequiredLight(serverLevel)) {
            return;
        }
        if (spawner.spawnEntities(serverLevel)) {
            serverLevel.removeBlock(pos, false);
        }
    }

    public Component statusMessage() {
        return hasConfiguredSpawn
                ? Component.literal("One-shot spawner: " + entityId)
                : Component.literal("One-shot spawner: no spawn configured");
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.ancientwarfare.advanced_spawner");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new AdvancedSpawnerMenu(containerId, inventory, worldPosition);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        writeSettingsToTag(tag);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        readSettingsFromTag(tag);
    }

    private void readSettingsFromTag(CompoundTag tag) {
        if (tag.contains(SETTINGS_TAG, Tag.TAG_COMPOUND)) {
            spawnerSettings = tag.getCompound(SETTINGS_TAG).copy();
        } else {
            spawnerSettings = new CompoundTag();
        }
        applySettings(spawnerSettings);
    }

    private void writeSettingsToTag(CompoundTag tag) {
        if (!spawnerSettings.isEmpty()) {
            tag.put(SETTINGS_TAG, spawnerSettings.copy());
        }
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = super.getUpdateTag();
        writeSettingsToTag(tag);
        return tag;
    }

    @Override
    public void handleUpdateTag(CompoundTag tag) {
        super.handleUpdateTag(tag);
        readSettingsFromTag(tag);
    }

    @Nullable
    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    private void applySettings(CompoundTag settings) {
        hasConfiguredSpawn = false;
        entityId = null;
        factionName = "";
        entityNbt = "";
        minDelay = positiveOrDefault(settings, MIN_DELAY_TAG, minDelay);
        spawnDelay = positiveOrDefault(settings, SPAWN_DELAY_TAG, spawnDelay);
        playerRange = positiveOrDefault(settings, PLAYER_RANGE_TAG, playerRange);
        mobRange = positiveOrDefault(settings, MOB_RANGE_TAG, mobRange);
        spawnRange = Math.max(0, settings.getInt(SPAWN_RANGE_TAG));
        maxNearby = positiveOrDefault(settings, MAX_NEARBY_TAG, maxNearby);
        spawnYOffset = settings.getInt(SPAWN_Y_OFFSET_TAG);
        lightSensitive = settings.getBoolean(LIGHT_SENSITIVE_TAG);
        redstoneSensitive = settings.getBoolean(REDSTONE_SENSITIVE_TAG);
        redstoneMode = !settings.contains(REDSTONE_MODE_TAG) || settings.getBoolean(REDSTONE_MODE_TAG);
        transparent = settings.getBoolean(TRANSPARENT_TAG);
        debugMode = settings.getBoolean(DEBUG_MODE_TAG);
        readFirstSpawnSettings(settings).ifPresent(first -> {
            entityId = normalizeEntityId(first.getString(ENTITY_ID_TAG));
            minToSpawn = positiveOrDefault(first, MIN_TO_SPAWN_TAG, minToSpawn);
            maxToSpawn = Math.max(minToSpawn, positiveOrDefault(first, MAX_TO_SPAWN_TAG, maxToSpawn));
            hasConfiguredSpawn = BuiltInRegistries.ENTITY_TYPE.containsKey(entityId);
            entityNbt = first.getString(ENTITY_NBT_TAG);
            if (first.contains(CUSTOM_TAG, Tag.TAG_COMPOUND)) {
                factionName = first.getCompound(CUSTOM_TAG).getString(FACTION_NAME_TAG);
            }
        });
    }

    public AdvancedSpawnerConfig getConfig() {
        String id = entityId == null ? "" : entityId.toString();
        return new AdvancedSpawnerConfig(id, factionName, entityNbt, minToSpawn, maxToSpawn, spawnDelay, playerRange, mobRange,
                spawnRange, maxNearby, spawnYOffset, lightSensitive, redstoneSensitive, redstoneMode, transparent, debugMode);
    }

    public void applyConfig(AdvancedSpawnerConfig config) {
        CompoundTag settings = new CompoundTag();
        settings.putInt(MIN_DELAY_TAG, Math.max(0, config.spawnDelay()));
        settings.putInt(MAX_DELAY_TAG, Math.max(0, config.spawnDelay()));
        settings.putInt(SPAWN_DELAY_TAG, Math.max(0, config.spawnDelay()));
        settings.putInt(PLAYER_RANGE_TAG, Math.max(0, config.playerRange()));
        settings.putInt(MOB_RANGE_TAG, Math.max(0, config.mobRange()));
        settings.putInt(SPAWN_RANGE_TAG, 0);
        settings.putInt(MAX_NEARBY_TAG, Math.max(0, config.maxNearby()));
        settings.putInt(SPAWN_Y_OFFSET_TAG, config.spawnYOffset());
        settings.putBoolean(LIGHT_SENSITIVE_TAG, config.lightSensitive());
        settings.putBoolean(REDSTONE_SENSITIVE_TAG, config.redstoneSensitive());
        settings.putBoolean(REDSTONE_MODE_TAG, config.redstoneMode());
        settings.putBoolean(TRANSPARENT_TAG, config.transparent());
        settings.putBoolean(DEBUG_MODE_TAG, config.debugMode());

        CompoundTag entitySettings = new CompoundTag();
        entitySettings.putString(ENTITY_ID_TAG, config.entityId().trim());
        entitySettings.putString(ENTITY_NBT_TAG, config.entityNbt().trim());
        entitySettings.putInt(MIN_TO_SPAWN_TAG, Math.max(1, config.minToSpawn()));
        entitySettings.putInt(MAX_TO_SPAWN_TAG, Math.max(Math.max(1, config.minToSpawn()), config.maxToSpawn()));
        CompoundTag customTag = new CompoundTag();
        if (!config.factionName().isBlank()) {
            customTag.putString(FACTION_NAME_TAG, config.factionName().trim());
        }
        entitySettings.put(CUSTOM_TAG, customTag);

        ListTag settingsList = new ListTag();
        settingsList.add(entitySettings);
        CompoundTag group = new CompoundTag();
        group.putInt("groupWeight", 1);
        group.put(SETTINGS_LIST_TAG, settingsList);
        ListTag groups = new ListTag();
        groups.add(group);
        settings.put(SPAWN_GROUPS_TAG, groups);

        spawnerSettings = settings;
        applySettings(spawnerSettings);
        setChanged();
        if (level instanceof ServerLevel serverLevel) {
            serverLevel.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    public void loadFromOldTemplateData(String data) {
        try {
            int jsonStart = data.indexOf("JSON:");
            String snbt = jsonStart >= 0 ? data.substring(jsonStart + "JSON:".length()) : data;
            CompoundTag root = TagParser.parseTag(snbt);
            if (!root.contains("teData", Tag.TAG_COMPOUND)) {
                return;
            }
            CompoundTag tileData = root.getCompound("teData");
            if (!tileData.contains(SETTINGS_TAG, Tag.TAG_COMPOUND)) {
                return;
            }
            spawnerSettings = tileData.getCompound(SETTINGS_TAG).copy();
            applySettings(spawnerSettings);
            setChanged();
            if (level instanceof ServerLevel serverLevel) {
                serverLevel.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
            }
        } catch (Exception exception) {
            net.shadowmage.ancientwarfare.core.AncientWarfareCore.LOG.warn(
                    "Unable to read legacy advanced spawner data at {}", worldPosition, exception);
        }
    }

    private Optional<CompoundTag> readFirstSpawnSettings(CompoundTag settings) {
        if (!settings.contains(SPAWN_GROUPS_TAG, Tag.TAG_LIST)) {
            return Optional.empty();
        }
        ListTag groups = settings.getList(SPAWN_GROUPS_TAG, Tag.TAG_COMPOUND);
        if (groups.isEmpty()) {
            return Optional.empty();
        }
        CompoundTag group = groups.getCompound(0);
        if (!group.contains(SETTINGS_LIST_TAG, Tag.TAG_LIST)) {
            return Optional.empty();
        }
        ListTag settingsList = group.getList(SETTINGS_LIST_TAG, Tag.TAG_COMPOUND);
        return settingsList.isEmpty() ? Optional.empty() : Optional.of(settingsList.getCompound(0));
    }

    private int positiveOrDefault(CompoundTag tag, String key, int fallback) {
        int value = tag.getInt(key);
        return value > 0 ? value : fallback;
    }

    private ResourceLocation normalizeEntityId(String rawId) {
        if (rawId == null || rawId.isBlank()) {
            return null;
        }
        ResourceLocation mapped = LEGACY_ENTITY_IDS.get(rawId);
        if (mapped != null) {
            return mapped;
        }
        ResourceLocation id = ResourceLocation.tryParse(rawId);
        if (id == null) {
            return null;
        }
        if (BuiltInRegistries.ENTITY_TYPE.containsKey(id)) {
            return id;
        }
        return legacyFallback(id);
    }

    private ResourceLocation legacyFallback(ResourceLocation oldId) {
        String path = oldId.getPath().toLowerCase(java.util.Locale.ROOT);

        if (containsAny(path, "wizard", "spellcaster", "summoner", "beholder", "lich", "necromancer", "illithid")) {
            return vanilla("evoker");
        }
        if (containsAny(path, "goblin", "orc", "pirate", "brigand", "trollager", "inquisitor", "barakoana", "barakoaya")) {
            return vanilla("pillager");
        }
        if (containsAny(path, "troll", "cyclops", "minotaur", "umberhulk", "wroughtnaut", "golem", "hydra", "manticore")) {
            return vanilla("ravager");
        }
        if (containsAny(path, "skeleton", "bone", "dread_knight", "dread_thrall", "fossil")) {
            return vanilla("skeleton");
        }
        if (containsAny(path, "ghoul", "zombie", "undead", "vampire", "mummy", "unburied", "undertaker", "scarecrow")) {
            return vanilla("husk");
        }
        if (containsAny(path, "ghost", "wraith", "banshee", "specter", "spirit", "foglet")) {
            return vanilla("vex");
        }
        if (containsAny(path, "spider", "scuttler", "cavefisher", "ant_hill")) {
            return vanilla("cave_spider");
        }
        if (containsAny(path, "slime", "gelatinous")) {
            return vanilla("slime");
        }
        if (containsAny(path, "mimic", "chest", "haunted_tool", "cursed_armor")) {
            return vanilla("shulker");
        }
        if (containsAny(path, "dragon", "amphithere", "gryphon", "harpy", "phoenix")) {
            return vanilla("phantom");
        }
        if (containsAny(path, "shark", "serpent", "guardian", "jellyfish", "nautilus", "eel", "ray", "orca", "mermaid", "siren", "selkie")) {
            return vanilla("guardian");
        }
        if (containsAny(path, "fish", "cod", "piranha")) {
            return vanilla("salmon");
        }
        if (containsAny(path, "crab", "horseshoecrab")) {
            return vanilla("turtle");
        }
        if (containsAny(path, "croc", "alligator", "komodo", "naga", "snake", "anaconda", "rattlesnake", "lizard")) {
            return vanilla("zoglin");
        }
        if (containsAny(path, "deer", "gazelle", "bison", "hippo", "goat")) {
            return vanilla("goat");
        }
        if (containsAny(path, "wolf", "werewolf", "feralwolf")) {
            return vanilla("wolf");
        }
        if (containsAny(path, "owl", "goose", "pheasant", "turkey", "seagull", "albatross", "roadrunner", "dodo", "parrot")) {
            return vanilla("parrot");
        }
        if (containsAny(path, "rat")) {
            return vanilla("silverfish");
        }
        if (containsAny(path, "pixie", "sprite", "fairy")) {
            return vanilla("allay");
        }
        if (containsAny(path, "villager", "trader", "butler", "dwarf")) {
            return vanilla("villager");
        }
        if (containsAny(path, "bear", "yeti", "frostmaw")) {
            return vanilla("polar_bear");
        }
        AncientWarfareCore.LOG.warn("No direct 1.20 entity for legacy spawner id {}; using zombie", oldId);
        return vanilla("zombie");
    }

    private static boolean containsAny(String value, String... needles) {
        for (String needle : needles) {
            if (value.contains(needle)) {
                return true;
            }
        }
        return false;
    }

    private static ResourceLocation vanilla(String path) {
        return new ResourceLocation("minecraft", path);
    }

    private boolean hasRequiredPlayer(ServerLevel level) {
        double rangeSquared = (double) playerRange * playerRange;
        boolean allowCreative = AdvancedSpawnerWorldData.get(level).creativePlayersActivateSpawners();
        return level.players().stream().anyMatch(player -> (allowCreative || !player.isCreative()) && !player.isSpectator()
                && player.isAlive() && player.distanceToSqr(worldPosition.getX() + 0.5D,
                worldPosition.getY() + 0.5D, worldPosition.getZ() + 0.5D) <= rangeSquared);
    }

    private boolean tooManyNearbyMobs(ServerLevel level) {
        if (maxNearby <= 0 || mobRange <= 0) {
            return false;
        }
        return level.getEntitiesOfClass(Mob.class, new net.minecraft.world.phys.AABB(worldPosition).inflate(mobRange)).size() >= maxNearby;
    }

    private boolean hasRequiredRedstone(ServerLevel level) {
        if (!redstoneSensitive) {
            return true;
        }
        boolean powered = level.hasNeighborSignal(worldPosition);
        return redstoneMode == powered;
    }

    private boolean hasRequiredLight(ServerLevel level) {
        return !lightSensitive || level.getMaxLocalRawBrightness(worldPosition) <= 7;
    }

    private boolean spawnEntities(ServerLevel level) {
        if (entityId == null || !BuiltInRegistries.ENTITY_TYPE.containsKey(entityId)) {
            return false;
        }
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(entityId);
        int count = minToSpawn + level.random.nextInt(Math.max(1, maxToSpawn - minToSpawn + 1));
        boolean spawnedAny = false;
        for (int i = 0; i < count; i++) {
            Entity entity = type.create(level);
            if (entity == null) {
                continue;
            }
            BlockPos spawnPos = exactSpawnPos();
            applyEntityNbt(entity);
            entity.moveTo(spawnPos.getX() + 0.5D, spawnPos.getY(), spawnPos.getZ() + 0.5D, level.random.nextFloat() * 360.0F, 0.0F);
            if (entity instanceof Mob mob) {
                mob.finalizeSpawn(level, level.getCurrentDifficultyAt(spawnPos), MobSpawnType.SPAWNER, null, null);
                if (!factionName.isBlank()) {
                    if (mob instanceof FactionNpcEntity factionNpc) {
                        factionNpc.setFactionName(factionName);
                    } else {
                        mob.getPersistentData().putString(FACTION_NAME_TAG, factionName);
                    }
                }
            }
            spawnedAny |= level.addFreshEntity(entity);
        }
        return spawnedAny;
    }

    private void applyEntityNbt(Entity entity) {
        if (entityNbt.isBlank()) {
            return;
        }
        try {
            CompoundTag saved = new CompoundTag();
            entity.saveWithoutId(saved);
            saved.merge(TagParser.parseTag(entityNbt));
            entity.load(saved);
        } catch (Exception ignored) {
        }
    }

    private BlockPos exactSpawnPos() {
        return worldPosition.offset(0, spawnYOffset, 0);
    }

    public record AdvancedSpawnerConfig(
            String entityId,
            String factionName,
            String entityNbt,
            int minToSpawn,
            int maxToSpawn,
            int spawnDelay,
            int playerRange,
            int mobRange,
            int spawnRange,
            int maxNearby,
            int spawnYOffset,
            boolean lightSensitive,
            boolean redstoneSensitive,
            boolean redstoneMode,
            boolean transparent,
            boolean debugMode) {
    }
}
