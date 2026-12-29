package dev.mcsrts.client;

import dev.mcsrts.McsRts;
import dev.mcsrts.net.RtsNetwork;
import dev.mcsrts.radio.RadioState;
import dev.mcsrts.radio.Radios;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.AudioStream;
import net.minecraft.client.sounds.SoundBufferLibrary;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

final class RadioAudioManager {
    private static final double HEAR_RADIUS = 40.0;
    private static final double DROP_RADIUS = 56.0;
    private static final int MAX_ACTIVE = 4;
    private static final double PREBUFFER_SECONDS = 5.0;

    private static final Map<UUID, Playback> PLAYBACKS = new HashMap<>();

    private RadioAudioManager() {
    }

    static void stopAll() {
        PLAYBACKS.values().forEach(Playback::stopAndClose);
        PLAYBACKS.clear();
    }

    private static Map<UUID, SourceCandidate> scanSources(Minecraft mc, Vec3 listenerPos) {
        Map<UUID, SourceCandidate> sources = new HashMap<>();
        for (Entity entity : mc.level.entitiesForRendering()) {
            RadioState state = RtsNetwork.radios.get(entity.getId());
            if (state != null) {
                mergeCandidate(sources, listenerPos, state, entity.position().add(0.0, 0.25, 0.0));
            }
            if (entity instanceof ItemEntity itemEntity) {
                mergeItemCandidate(sources, listenerPos, itemEntity.getItem(), entity.position());
            }
        }
        for (Player player : mc.level.players()) {
            mergeItemCandidate(sources, listenerPos, player.getMainHandItem(), player.position().add(0.0, 0.9, 0.0));
            mergeItemCandidate(sources, listenerPos, player.getOffhandItem(), player.position().add(0.0, 0.9, 0.0));
        }
        return sources;
    }

    private static void mergeItemCandidate(
            Map<UUID, SourceCandidate> sources, Vec3 listenerPos, ItemStack stack, Vec3 pos) {
        if (!Radios.isRadioItem(stack)) {
            return;
        }
        RadioState state = RadioState.fromNbt(stack.getTag());
        if (state != null) {
            mergeCandidate(sources, listenerPos, state, pos);
        }
    }

    private static void mergeCandidate(
            Map<UUID, SourceCandidate> sources, Vec3 listenerPos, RadioState state, Vec3 pos) {
        sources.merge(
                state.id(),
                new SourceCandidate(state, pos),
                (a, b) -> a.pos.distanceToSqr(listenerPos) <= b.pos.distanceToSqr(listenerPos) ? a : b);
    }

    static void tick(Minecraft mc) {
        if (mc.level == null || mc.player == null) {
            stopAll();
            return;
        }
        if (mc.isPaused()) {
            return;
        }
        if (isGameMuted(mc)) {
            stopAll();
            return;
        }

        Vec3 listenerPos = mc.gameRenderer.getMainCamera().getPosition();
        Map<UUID, SourceCandidate> sources = scanSources(mc, listenerPos);
        long gameTime = mc.level.getGameTime();

        Iterator<Map.Entry<UUID, Playback>> iterator = PLAYBACKS.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, Playback> entry = iterator.next();
            SourceCandidate source = sources.get(entry.getKey());
            Playback pb = entry.getValue();
            boolean shouldDrop = source == null
                    ? ++pb.missingTicks > 10
                    : !source.state.playing() || source.pos.distanceTo(listenerPos) > DROP_RADIUS;
            if (source != null) {
                pb.missingTicks = 0;
            }
            if (shouldDrop) {
                pb.stopAndClose();
                iterator.remove();
            }
        }

        sources.values().stream()
                .filter(s -> s.state.playing() && s.pos.distanceTo(listenerPos) < HEAR_RADIUS)
                .sorted(Comparator.comparingDouble(s -> s.pos.distanceToSqr(listenerPos)))
                .limit(MAX_ACTIVE)
                .forEach(s -> tickSource(mc, s, gameTime));
    }

    static boolean isGameMuted(Minecraft mc) {
        return mc.options.getSoundSourceVolume(SoundSource.MASTER) <= 0.0F
                || mc.options.getSoundSourceVolume(SoundSource.RECORDS) <= 0.0F;
    }

    private static void tickSource(Minecraft mc, SourceCandidate candidate, long gameTime) {
        RadioState state = candidate.state;
        String sessionKey = state.videoId() + "|" + state.startTick();
        Playback pb = PLAYBACKS.get(state.id());
        if (pb == null || !pb.sessionKey.equals(sessionKey)) {
            if (!RadioToolsDownloader.getTools().ready()) {
                return;
            }
            if (pb != null) {
                pb.stopAndClose();
            }
            pb = new Playback(sessionKey);
            PLAYBACKS.put(state.id(), pb);
        }

        float gain = state.volume() / 100.0F;
        if (pb.soundInstance != null) {
            pb.soundInstance.update(candidate.pos, gain);
        }
        if (pb.stream != null) {
            pb.stream.loop = state.loop();
        }

        switch (pb.status) {
            case LOADING -> {
                if (pb.stream == null) {
                    startStream(pb, state, gameTime);
                } else if (pb.stream.error() != null) {
                    failPlayback(pb, pb.stream.error());
                } else if (gameTime >= pb.startPlayAfterTick
                        && (pb.stream.bufferedSeconds() >= PREBUFFER_SECONDS || pb.stream.isFinished())) {
                    pb.soundInstance = new RadioSoundInstance(pb.stream, candidate.pos, gain);
                    mc.getSoundManager().play(pb.soundInstance);
                    pb.status = Status.PLAYING;
                    pb.playTicks = 0;
                    McsRts.LOGGER.info("Radio playing {} from {} s", state.videoId(), String.format("%.0f", pb.seekSeconds));
                }
            }
            case PLAYING -> {
                ++pb.playTicks;
                if (pb.stream.error() != null) {
                    failPlayback(pb, pb.stream.error());
                } else if (mc.getSoundManager().isActive(pb.soundInstance)) {
                    pb.soundWasActive = true;
                } else if (pb.playTicks > 40) {
                    if (pb.stream.isFinished() && pb.soundWasActive) {
                        pb.stopAndClose();
                        pb.status = Status.ENDED;
                        McsRts.LOGGER.info("Radio finished {}", state.videoId());
                    } else if (++pb.retryCount > 2) {
                        failPlayback(pb, RadioClient.tr("mcsrts.radio.no_output"));
                    } else {
                        pb.stopAndClose();
                        pb.status = Status.LOADING;
                        pb.soundWasActive = false;
                    }
                }
            }
            case ENDED, ERROR -> {}
        }
    }

    private static void startStream(Playback pb, RadioState state, long gameTime) {
        CompletableFuture<RadioResolver.ResolvedTrack> future = RadioResolver.resolveAsync(state.videoId());
        if (!future.isDone()) {
            return;
        }
        if (future.isCompletedExceptionally()) {
            failPlayback(pb, RadioResolver.errorMessage(future));
            return;
        }
        RadioResolver.ResolvedTrack track = future.join();
        double totalSeconds = state.currentTick(gameTime) / 20.0;
        double baseOffsetSeconds = state.pausedAtTick() / 20.0;
        boolean freshStart = totalSeconds - baseOffsetSeconds < 20.0;
        double seekSec = freshStart ? baseOffsetSeconds : totalSeconds + PREBUFFER_SECONDS + 1.0;

        if (track.live()) {
            seekSec = 0.0;
        } else if (track.durationSeconds() > 0L) {
            if (state.loop()) {
                seekSec %= track.durationSeconds();
            } else if (freshStart) {
                if (totalSeconds - baseOffsetSeconds > track.durationSeconds()) {
                    pb.status = Status.ENDED;
                    return;
                }
            } else if (seekSec >= track.durationSeconds() - 1L) {
                pb.status = Status.ENDED;
                return;
            }
        }

        pb.seekSeconds = seekSec;
        pb.startPlayAfterTick = !freshStart && !track.live() ? gameTime + 120L : 0L;
        pb.stream = new FfmpegAudioStream(state.videoId(), seekSec, state.loop());
    }

    private static void failPlayback(Playback pb, String message) {
        pb.stopAndClose();
        pb.status = Status.ERROR;
        pb.errorMessage = message;
    }

    static Status getStatus(UUID radioId) {
        Playback pb = PLAYBACKS.get(radioId);
        return pb == null ? null : pb.status;
    }

    static String getError(UUID radioId) {
        Playback pb = PLAYBACKS.get(radioId);
        return pb == null ? null : pb.errorMessage;
    }

    static double estimatedSeconds(RadioState state, long gameTime) {
        double seconds = state.currentTick(gameTime) / 20.0;
        Playback pb = PLAYBACKS.get(state.id());
        if (pb != null && state.playing()) {
            if (pb.status == Status.PLAYING) {
                seconds = pb.seekSeconds + pb.playTicks / 20.0;
            } else if (pb.status == Status.LOADING && seconds - state.pausedAtTick() / 20.0 < 20.0) {
                seconds = state.pausedAtTick() / 20.0;
            }
        }
        RadioResolver.ResolvedTrack track = RadioResolver.getCached(state.videoId());
        if (track != null && !track.live() && track.durationSeconds() > 0L) {
            seconds = state.loop() ? seconds % track.durationSeconds() : Math.min(seconds, track.durationSeconds());
        }
        return seconds;
    }

    enum Status {
        LOADING,
        PLAYING,
        ENDED,
        ERROR
    }

    private record SourceCandidate(RadioState state, Vec3 pos) {
    }

    private static final class Playback {
        final String sessionKey;
        Status status = Status.LOADING;
        String errorMessage;
        FfmpegAudioStream stream;
        RadioSoundInstance soundInstance;
        double seekSeconds;
        long startPlayAfterTick;
        int playTicks;
        int missingTicks;
        int retryCount;
        boolean soundWasActive;

        Playback(String sessionKey) {
            this.sessionKey = sessionKey;
        }

        void stopAndClose() {
            if (this.soundInstance != null) {
                Minecraft.getInstance().getSoundManager().stop(this.soundInstance);
                this.soundInstance = null;
            }
            if (this.stream != null) {
                this.stream.close();
                this.stream = null;
            }
        }
    }

    private static final class RadioSoundInstance extends AbstractTickableSoundInstance {
        private final AudioStream stream;

        RadioSoundInstance(AudioStream stream, Vec3 pos, float volume) {
            super(SoundEvent.createVariableRangeEvent(new ResourceLocation(McsRts.MOD_ID, "radio")), SoundSource.RECORDS, SoundInstance.createUnseededRandom());
            this.stream = stream;
            this.update(pos, volume);
        }

        void update(Vec3 pos, float volume) {
            this.x = pos.x;
            this.y = pos.y;
            this.z = pos.z;
            this.volume = volume;
        }

        @Override
        public void tick() {
        }

        @Override
        public boolean canStartSilent() {
            return true;
        }

        @Override
        public CompletableFuture<AudioStream> getStream(SoundBufferLibrary library, Sound sound, boolean looping) {
            return CompletableFuture.completedFuture(this.stream);
        }
    }
}
