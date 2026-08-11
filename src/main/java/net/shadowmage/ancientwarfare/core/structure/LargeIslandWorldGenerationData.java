package net.shadowmage.ancientwarfare.core.structure;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

public final class LargeIslandWorldGenerationData extends SavedData {
    private static final String DATA_NAME = "ancientwarfare_large_island_worldgen";
    private Task active;

    public static LargeIslandWorldGenerationData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(
                LargeIslandWorldGenerationData::load, LargeIslandWorldGenerationData::new, DATA_NAME);
    }

    public Task active() {
        return active;
    }

    public void setActive(Task active) {
        this.active = active;
        setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        if (active != null) {
            CompoundTag value = new CompoundTag();
            value.putString("Path", active.path);
            value.putString("Name", active.name);
            value.putInt("MinX", active.minX);
            value.putInt("MinY", active.minY);
            value.putInt("MinZ", active.minZ);
            value.putInt("Facing", active.facing);
            value.putString("Phase", active.phase.name());
            value.putInt("Progress", active.progress);
            tag.put("Active", value);
        }
        return tag;
    }

    private static LargeIslandWorldGenerationData load(CompoundTag tag) {
        LargeIslandWorldGenerationData data = new LargeIslandWorldGenerationData();
        if (tag.contains("Active")) {
            CompoundTag value = tag.getCompound("Active");
            data.active = new Task(value.getString("Path"), value.getString("Name"), value.getInt("MinX"),
                    value.getInt("MinY"), value.getInt("MinZ"), value.getInt("Facing"));
            try {
                data.active.phase = Phase.valueOf(value.getString("Phase"));
            } catch (IllegalArgumentException ignored) {
                data.active.phase = Phase.SURVEY;
            }
            data.active.progress = value.getInt("Progress");
        }
        return data;
    }

    public static final class Task {
        public final String path;
        public final String name;
        public final int minX;
        public final int minY;
        public final int minZ;
        public final int facing;
        public Phase phase = Phase.SURVEY;
        public int progress;

        public Task(String path, String name, int minX, int minY, int minZ, int facing) {
            this.path = path;
            this.name = name;
            this.minX = minX;
            this.minY = minY;
            this.minZ = minZ;
            this.facing = facing;
        }
    }

    public enum Phase { SURVEY, BUILD, CONNECT, CONFIGURE }
}
