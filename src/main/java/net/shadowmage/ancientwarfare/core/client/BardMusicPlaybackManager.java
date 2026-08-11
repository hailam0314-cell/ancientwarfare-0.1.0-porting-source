package net.shadowmage.ancientwarfare.core.client;

import java.io.File;
import java.util.List;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.shadowmage.ancientwarfare.core.common.npc.BardTrack;
import net.shadowmage.ancientwarfare.core.entity.BardNpcEntity;

public final class BardMusicPlaybackManager {
    private static final int STOP_EXTRA_RANGE = 6;
    private static BardNpcEntity activeBard;
    private static Clip activeClip;
    private static int trackIndex;
    private static int loopIndex;
    private static long nextStartMillis;

    private BardMusicPlaybackManager() {}

    public static void clientTick() {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (minecraft.level == null || player == null) {
            stop();
            return;
        }
        BardNpcEntity bard = nearestPlayableBard(player);
        if (bard == null) {
            stop();
            return;
        }
        if (activeBard == null || activeBard.getId() != bard.getId()) {
            stop();
            activeBard = bard;
            trackIndex = 0;
            loopIndex = 0;
            nextStartMillis = System.currentTimeMillis();
        }
        tickActiveBard();
    }

    private static BardNpcEntity nearestPlayableBard(LocalPlayer player) {
        double range = 26.0D;
        AABB search = player.getBoundingBox().inflate(range);
        BardNpcEntity best = null;
        double bestDistance = Double.MAX_VALUE;
        for (Entity entity : player.level().getEntities(player, search)) {
            if (!(entity instanceof BardNpcEntity bard) || bard.getBardTracks().isEmpty()) {
                continue;
            }
            double playRange = bard.getBardPlayRange();
            double distance = player.distanceToSqr(bard);
            if (distance <= playRange * playRange && distance < bestDistance) {
                best = bard;
                bestDistance = distance;
            }
        }
        return best;
    }

    private static void tickActiveBard() {
        if (activeBard == null || !activeBard.isAlive() || !withinStopRange(activeBard)) {
            stop();
            return;
        }
        List<BardTrack> tracks = activeBard.getBardTracks();
        if (tracks.isEmpty()) {
            stop();
            return;
        }
        long now = System.currentTimeMillis();
        if (activeClip != null && activeClip.isRunning()) {
            return;
        }
        if (activeClip != null) {
            activeClip.close();
            activeClip = null;
            advanceTrack(tracks.get(trackIndex));
            return;
        }
        if (now < nextStartMillis) {
            return;
        }
        BardTrack track = tracks.get(trackIndex % tracks.size());
        play(track);
    }

    private static boolean withinStopRange(BardNpcEntity bard) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return false;
        }
        double stopRange = bard.getBardPlayRange() + STOP_EXTRA_RANGE;
        return minecraft.player.distanceToSqr(bard) <= stopRange * stopRange;
    }

    private static void play(BardTrack track) {
        File file = BardMusicLibrary.file(track.fileName());
        if (!file.isFile()) {
            advanceTrack(track);
            return;
        }
        try {
            AudioInputStream stream = AudioSystem.getAudioInputStream(file);
            Clip clip = AudioSystem.getClip();
            clip.open(stream);
            activeClip = clip;
            clip.start();
            nextStartMillis = System.currentTimeMillis() + track.durationSeconds() * 1000L;
        } catch (Exception ignored) {
            activeClip = null;
            advanceTrack(track);
        }
    }

    private static void advanceTrack(BardTrack track) {
        loopIndex++;
        if (loopIndex >= track.loops()) {
            loopIndex = 0;
            trackIndex++;
        }
        if (activeBard != null && !activeBard.getBardTracks().isEmpty()) {
            trackIndex %= activeBard.getBardTracks().size();
        }
        nextStartMillis = System.currentTimeMillis() + (track.outroSilenceSeconds() + nextIntroSilence()) * 1000L;
    }

    private static int nextIntroSilence() {
        if (activeBard == null || activeBard.getBardTracks().isEmpty()) {
            return 0;
        }
        return activeBard.getBardTracks().get(trackIndex % activeBard.getBardTracks().size()).introSilenceSeconds();
    }

    private static void stop() {
        if (activeClip != null) {
            activeClip.stop();
            activeClip.close();
        }
        activeClip = null;
        activeBard = null;
        trackIndex = 0;
        loopIndex = 0;
        nextStartMillis = 0L;
    }
}
