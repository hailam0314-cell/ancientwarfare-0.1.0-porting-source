package net.shadowmage.ancientwarfare.core.common.npc;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;

public record BardTrack(String fileName, String displayName, int durationSeconds, int introSilenceSeconds, int outroSilenceSeconds, int loops) {
    public static final int DEFAULT_DURATION_SECONDS = 120;
    public static final int DEFAULT_SILENCE_SECONDS = 2;

    public BardTrack {
        fileName = clean(fileName);
        displayName = clean(displayName);
        durationSeconds = clamp(durationSeconds, 1, 3600);
        introSilenceSeconds = clamp(introSilenceSeconds, 0, 300);
        outroSilenceSeconds = clamp(outroSilenceSeconds, 0, 300);
        loops = clamp(loops, 1, 99);
    }

    public static BardTrack blank() {
        return new BardTrack("", "", DEFAULT_DURATION_SECONDS, DEFAULT_SILENCE_SECONDS, DEFAULT_SILENCE_SECONDS, 1);
    }

    public static BardTrack fromNetwork(FriendlyByteBuf buffer) {
        return new BardTrack(buffer.readUtf(128), buffer.readUtf(128), buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt());
    }

    public void toNetwork(FriendlyByteBuf buffer) {
        buffer.writeUtf(fileName, 128);
        buffer.writeUtf(displayName, 128);
        buffer.writeVarInt(durationSeconds);
        buffer.writeVarInt(introSilenceSeconds);
        buffer.writeVarInt(outroSilenceSeconds);
        buffer.writeVarInt(loops);
    }

    public static BardTrack load(CompoundTag tag) {
        return new BardTrack(
                tag.getString("File"),
                tag.getString("Name"),
                tag.contains("Duration") ? tag.getInt("Duration") : DEFAULT_DURATION_SECONDS,
                tag.contains("Intro") ? tag.getInt("Intro") : DEFAULT_SILENCE_SECONDS,
                tag.contains("Outro") ? tag.getInt("Outro") : DEFAULT_SILENCE_SECONDS,
                tag.contains("Loops") ? tag.getInt("Loops") : 1);
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putString("File", fileName);
        tag.putString("Name", displayName);
        tag.putInt("Duration", durationSeconds);
        tag.putInt("Intro", introSilenceSeconds);
        tag.putInt("Outro", outroSilenceSeconds);
        tag.putInt("Loops", loops);
        return tag;
    }

    public String label() {
        return displayName.isBlank() ? fileName : displayName;
    }

    private static String clean(String value) {
        return value == null ? "" : value.trim();
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
