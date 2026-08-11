package net.shadowmage.ancientwarfare.core.structure;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

public final class TerritoryProtectionData extends SavedData {
    private static final String DATA_NAME = "ancientwarfare_territories";
    private final List<Territory> territories = new ArrayList<>();

    public static TerritoryProtectionData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(
                TerritoryProtectionData::load, TerritoryProtectionData::new, DATA_NAME);
    }

    public void register(BlockPos flagPos, BlockPos min, BlockPos max) {
        Territory replacement = new Territory(flagPos.immutable(), min.immutable(), max.immutable(), false, null, "");
        for (int i = 0; i < territories.size(); i++) {
            if (territories.get(i).flagPos().equals(flagPos)) {
                Territory old = territories.get(i);
                territories.set(i, new Territory(replacement.flagPos(), replacement.min(), replacement.max(),
                        old.claimed(), old.owner(), old.ownerName()));
                setDirty();
                return;
            }
        }
        territories.add(replacement);
        setDirty();
    }

    public boolean isProtected(BlockPos pos) {
        return territories.stream().anyMatch(territory -> !territory.claimed() && territory.contains(pos));
    }

    public void claim(BlockPos flagPos, UUID owner, String ownerName) {
        Territory selected = territories.stream().filter(value -> value.flagPos().equals(flagPos)).findFirst().orElse(null);
        if (selected == null) {
            return;
        }
        for (int i = 0; i < territories.size(); i++) {
            Territory territory = territories.get(i);
            if (territory.sameBounds(selected)) {
                territories.set(i, new Territory(territory.flagPos(), territory.min(), territory.max(),
                        true, owner, ownerName));
            }
        }
        setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (Territory territory : territories) {
            CompoundTag value = new CompoundTag();
            value.putLong("Flag", territory.flagPos().asLong());
            value.putLong("Min", territory.min().asLong());
            value.putLong("Max", territory.max().asLong());
            value.putBoolean("Claimed", territory.claimed());
            if (territory.owner() != null) {
                value.putUUID("Owner", territory.owner());
                value.putString("OwnerName", territory.ownerName());
            }
            list.add(value);
        }
        tag.put("Territories", list);
        return tag;
    }

    private static TerritoryProtectionData load(CompoundTag tag) {
        TerritoryProtectionData data = new TerritoryProtectionData();
        for (Tag raw : tag.getList("Territories", Tag.TAG_COMPOUND)) {
            CompoundTag value = (CompoundTag) raw;
            data.territories.add(new Territory(BlockPos.of(value.getLong("Flag")), BlockPos.of(value.getLong("Min")),
                    BlockPos.of(value.getLong("Max")), value.getBoolean("Claimed"),
                    value.hasUUID("Owner") ? value.getUUID("Owner") : null, value.getString("OwnerName")));
        }
        return data;
    }

    public record Territory(BlockPos flagPos, BlockPos min, BlockPos max, boolean claimed,
                            UUID owner, String ownerName) {
        public boolean contains(BlockPos pos) {
            return pos.getX() >= min.getX() && pos.getX() <= max.getX()
                    && pos.getY() >= min.getY() && pos.getY() <= max.getY()
                    && pos.getZ() >= min.getZ() && pos.getZ() <= max.getZ();
        }

        public boolean sameBounds(Territory other) {
            return min.equals(other.min) && max.equals(other.max);
        }
    }
}
