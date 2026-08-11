package net.shadowmage.ancientwarfare.core.structure;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.List;

public final class AwsWorldGenerationData extends SavedData {
    private static final String DATA_NAME = "ancientwarfare_aws_worldgen";
    private final List<Entry> entries = new ArrayList<>();

    public static AwsWorldGenerationData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(AwsWorldGenerationData::load, AwsWorldGenerationData::new, DATA_NAME);
    }

    public List<Entry> entries() {
        return entries;
    }

    public void add(Entry entry) {
        entries.add(entry);
        setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (Entry entry : entries) {
            CompoundTag value = new CompoundTag();
            value.putString("Template", entry.template());
            value.putInt("MinX", entry.minX());
            value.putInt("MinY", entry.minY());
            value.putInt("MinZ", entry.minZ());
            value.putInt("MaxX", entry.maxX());
            value.putInt("MaxY", entry.maxY());
            value.putInt("MaxZ", entry.maxZ());
            value.putInt("Facing", entry.facing());
            list.add(value);
        }
        tag.put("Structures", list);
        return tag;
    }

    private static AwsWorldGenerationData load(CompoundTag tag) {
        AwsWorldGenerationData data = new AwsWorldGenerationData();
        for (Tag raw : tag.getList("Structures", Tag.TAG_COMPOUND)) {
            CompoundTag value = (CompoundTag) raw;
            data.entries.add(new Entry(value.getString("Template"), value.getInt("MinX"), value.getInt("MinY"),
                    value.getInt("MinZ"), value.getInt("MaxX"), value.getInt("MaxY"), value.getInt("MaxZ"),
                    value.contains("Facing") ? value.getInt("Facing") : 2));
        }
        return data;
    }

    public record Entry(String template, int minX, int minY, int minZ, int maxX, int maxY, int maxZ, int facing) {
        public boolean intersects(int otherMinX, int otherMinZ, int otherMaxX, int otherMaxZ, int border) {
            return minX - border <= otherMaxX && maxX + border >= otherMinX
                    && minZ - border <= otherMaxZ && maxZ + border >= otherMinZ;
        }

        public double horizontalDistanceSquared(int x, int z) {
            double centerX = (minX + maxX) * 0.5D;
            double centerZ = (minZ + maxZ) * 0.5D;
            double dx = centerX - x;
            double dz = centerZ - z;
            return dx * dx + dz * dz;
        }
    }
}
