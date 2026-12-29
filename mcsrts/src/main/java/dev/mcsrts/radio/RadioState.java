package dev.mcsrts.radio;

import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;

public record RadioState(
        UUID id,
        String videoId,
        boolean playing,
        long startTick,
        long pausedAtTick,
        boolean loop,
        int volume
) {
    public static final String NBT_KEY = "McsRtsRadio";

    public static RadioState empty() {
        return new RadioState(UUID.randomUUID(), "", false, 0L, 0L, false, 70);
    }

    public long currentTick(long gameTime) {
        return this.playing ? Math.max(0L, gameTime - this.startTick) : this.pausedAtTick;
    }

    public RadioState withTrack(String videoId, long gameTime) {
        return new RadioState(this.id, videoId, true, gameTime, 0L, this.loop, this.volume);
    }

    public RadioState play(long gameTime) {
        return !this.videoId.isEmpty() && !this.playing
                ? new RadioState(this.id, this.videoId, true, gameTime - this.pausedAtTick, this.pausedAtTick, this.loop, this.volume)
                : this;
    }

    public RadioState pause(long gameTime) {
        return this.playing
                ? new RadioState(this.id, this.videoId, false, this.startTick, this.currentTick(gameTime), this.loop, this.volume)
                : this;
    }

    public RadioState stop() {
        return new RadioState(this.id, this.videoId, false, 0L, 0L, this.loop, this.volume);
    }

    public RadioState restart(long gameTime) {
        return this.videoId.isEmpty()
                ? this
                : new RadioState(this.id, this.videoId, true, gameTime, 0L, this.loop, this.volume);
    }

    public RadioState withLoop(boolean loop) {
        return new RadioState(this.id, this.videoId, this.playing, this.startTick, this.pausedAtTick, loop, this.volume);
    }

    public RadioState withVolume(int volume) {
        return new RadioState(this.id, this.videoId, this.playing, this.startTick, this.pausedAtTick, this.loop, Math.max(0, Math.min(100, volume)));
    }

    public CompoundTag toNbt() {
        CompoundTag tag = new CompoundTag();
        tag.putUUID("id", this.id);
        tag.putString("video", this.videoId);
        tag.putBoolean("playing", this.playing);
        tag.putLong("start", this.startTick);
        tag.putLong("from", this.pausedAtTick);
        tag.putBoolean("loop", this.loop);
        tag.putByte("volume", (byte) this.volume);
        return tag;
    }

    public static RadioState fromNbt(CompoundTag root) {
        if (root != null && root.contains(NBT_KEY, 10)) {
            CompoundTag tag = root.getCompound(NBT_KEY);
            if (!tag.hasUUID("id")) {
                return null;
            }
            String video = tag.getString("video");
            if (!YouTubeLinks.isVideoId(video)) {
                video = "";
            }
            return new RadioState(
                    tag.getUUID("id"),
                    video,
                    tag.getBoolean("playing") && !video.isEmpty(),
                    tag.getLong("start"),
                    tag.getLong("from"),
                    tag.getBoolean("loop"),
                    Math.max(0, Math.min(100, tag.getByte("volume")))
            );
        }
        return null;
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeUUID(this.id);
        buf.writeUtf(this.videoId, 16);
        buf.writeBoolean(this.playing);
        buf.writeLong(this.startTick);
        buf.writeLong(this.pausedAtTick);
        buf.writeBoolean(this.loop);
        buf.writeByte(this.volume);
    }

    public static RadioState read(FriendlyByteBuf buf) {
        UUID id = buf.readUUID();
        String video = buf.readUtf(16);
        return new RadioState(
                id,
                YouTubeLinks.isVideoId(video) ? video : "",
                buf.readBoolean(),
                buf.readLong(),
                buf.readLong(),
                buf.readBoolean(),
                buf.readByte()
        );
    }
}
