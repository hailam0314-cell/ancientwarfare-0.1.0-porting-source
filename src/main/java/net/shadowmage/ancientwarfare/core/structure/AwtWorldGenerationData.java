package net.shadowmage.ancientwarfare.core.structure;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class AwtWorldGenerationData extends SavedData {
    private static final String DATA_NAME = "ancientwarfare_awt_worldgen";
    private static final int GENERATION_RULE_VERSION = 7;
    private final List<TownTask> towns = new ArrayList<>();
    private final Set<Long> attemptedCandidates = new HashSet<>();

    public static AwtWorldGenerationData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(AwtWorldGenerationData::load, AwtWorldGenerationData::new, DATA_NAME);
    }

    public List<TownTask> towns() {
        return towns;
    }

    public void add(TownTask task) {
        towns.add(task);
        setDirty();
    }

    public boolean markCandidateAttempted(int chunkX, int chunkZ) {
        boolean added = attemptedCandidates.add(candidateKey(chunkX, chunkZ));
        if (added) {
            setDirty();
        }
        return added;
    }

    public boolean wasCandidateAttempted(int chunkX, int chunkZ) {
        return attemptedCandidates.contains(candidateKey(chunkX, chunkZ));
    }

    public boolean removeFailed() {
        boolean removed = towns.removeIf(task -> task.phase == Phase.FAILED);
        if (removed) {
            setDirty();
        }
        return removed;
    }

    public TownTask active() {
        return towns.stream().filter(task -> task.phase != Phase.COMPLETE && task.phase != Phase.FAILED)
                .findFirst().orElse(null);
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (TownTask town : towns) {
            if (town.phase == Phase.FAILED) {
                continue;
            }
            CompoundTag value = new CompoundTag();
            value.putString("Path", town.path);
            value.putString("Name", town.name);
            value.putInt("X", town.x);
            value.putInt("Y", town.y);
            value.putInt("Z", town.z);
            value.putString("Phase", town.phase.name());
            value.putInt("Progress", town.progress);
            value.putInt("MinSurface", town.minSurface);
            value.putInt("MaxSurface", town.maxSurface);
            value.putIntArray("SurfaceSamples", town.surfaceSamples);
            list.add(value);
        }
        tag.put("Towns", list);
        tag.putInt("GenerationRuleVersion", GENERATION_RULE_VERSION);
        tag.putLongArray("AttemptedCandidates", attemptedCandidates.stream().mapToLong(Long::longValue).toArray());
        return tag;
    }

    private static AwtWorldGenerationData load(CompoundTag tag) {
        AwtWorldGenerationData data = new AwtWorldGenerationData();
        for (Tag raw : tag.getList("Towns", Tag.TAG_COMPOUND)) {
            CompoundTag value = (CompoundTag) raw;
            TownTask town = new TownTask(value.getString("Path"), value.getString("Name"), value.getInt("X"),
                    value.getInt("Y"), value.getInt("Z"));
            try {
                town.phase = Phase.valueOf(value.getString("Phase"));
            } catch (IllegalArgumentException ignored) {
                town.phase = Phase.SURVEY;
            }
            town.progress = value.getInt("Progress");
            town.minSurface = value.getInt("MinSurface");
            town.maxSurface = value.getInt("MaxSurface");
            for (int sample : value.getIntArray("SurfaceSamples")) {
                town.surfaceSamples.add(sample);
            }
            if (town.phase == Phase.SURVEY && town.progress > town.surfaceSamples.size()) {
                town.progress = 0;
                town.minSurface = Integer.MAX_VALUE;
                town.maxSurface = Integer.MIN_VALUE;
            }
            if (town.phase != Phase.FAILED) {
                data.towns.add(town);
            }
        }
        if (tag.getInt("GenerationRuleVersion") == GENERATION_RULE_VERSION) {
            for (long candidate : tag.getLongArray("AttemptedCandidates")) {
                data.attemptedCandidates.add(candidate);
            }
        }
        return data;
    }

    private static long candidateKey(int x, int z) {
        return ((long) x << 32) ^ (z & 0xffffffffL);
    }

    public enum Phase { SURVEY, CLEAR, ROADS, WALLS, BUILDINGS, COMPLETE, FAILED }

    public static final class TownTask {
        public final String path;
        public final String name;
        public final int x;
        public int y;
        public final int z;
        public Phase phase = Phase.SURVEY;
        public int progress;
        public int minSurface = Integer.MAX_VALUE;
        public int maxSurface = Integer.MIN_VALUE;
        public final List<Integer> surfaceSamples = new ArrayList<>();

        public TownTask(String path, String name, int x, int y, int z) {
            this.path = path;
            this.name = name;
            this.x = x;
            this.y = y;
            this.z = z;
        }

        public double distanceSquared(int px, int pz) {
            double dx = x - px;
            double dz = z - pz;
            return dx * dx + dz * dz;
        }
    }
}
