package net.shadowmage.ancientwarfare.core.structure;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/** Server-wide settings for one-shot advanced spawners. */
public final class AdvancedSpawnerWorldData extends SavedData {
    private static final String DATA_NAME = "ancientwarfare_advanced_spawner_settings";
    private boolean creativePlayersActivateSpawners;

    public static AdvancedSpawnerWorldData get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(
                AdvancedSpawnerWorldData::load, AdvancedSpawnerWorldData::new, DATA_NAME);
    }

    public boolean creativePlayersActivateSpawners() {
        return creativePlayersActivateSpawners;
    }

    public void setCreativePlayersActivateSpawners(boolean enabled) {
        if (creativePlayersActivateSpawners != enabled) {
            creativePlayersActivateSpawners = enabled;
            setDirty();
        }
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putBoolean("CreativePlayersActivateSpawners", creativePlayersActivateSpawners);
        return tag;
    }

    private static AdvancedSpawnerWorldData load(CompoundTag tag) {
        AdvancedSpawnerWorldData data = new AdvancedSpawnerWorldData();
        data.creativePlayersActivateSpawners = tag.getBoolean("CreativePlayersActivateSpawners");
        return data;
    }
}
