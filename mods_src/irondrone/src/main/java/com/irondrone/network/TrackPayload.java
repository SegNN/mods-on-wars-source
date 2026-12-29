package com.irondrone.network;

import com.irondrone.IronDrone;
import com.irondrone.mission.ClientTracks;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record TrackPayload(List<TrackPayload.Track> tracks) implements CustomPacketPayload {
    public static final Type<TrackPayload> TYPE = new Type(IronDrone.id("tracks"));
    public static final int MOST = 512;
    public static final StreamCodec<FriendlyByteBuf, TrackPayload> STREAM_CODEC = StreamCodec.of(
        (buf, payload) -> {
            buf.writeVarInt(payload.tracks().size());

            for (TrackPayload.Track t : payload.tracks()) {
                buf.writeVarInt(t.id());
                buf.writeUtf(t.type(), 32);
                buf.writeFloat(t.x());
                buf.writeFloat(t.y());
                buf.writeFloat(t.z());
                buf.writeFloat(t.yaw());
                buf.writeByte(t.state());
                buf.writeFloat(t.targetX());
                buf.writeFloat(t.targetZ());
            }
        },
        buf -> {
            int n = Math.min(buf.readVarInt(), 512);
            List<TrackPayload.Track> tracks = new ArrayList<>(n);

            for (int i = 0; i < n; i++) {
                tracks.add(
                    new TrackPayload.Track(
                        buf.readVarInt(),
                        buf.readUtf(32),
                        buf.readFloat(),
                        buf.readFloat(),
                        buf.readFloat(),
                        buf.readFloat(),
                        buf.readByte(),
                        buf.readFloat(),
                        buf.readFloat()
                    )
                );
            }

            return new TrackPayload(tracks);
        }
    );

    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(TrackPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientTracks.accept(payload.tracks()));
    }

    public record Track(int id, String type, float x, float y, float z, float yaw, byte state, float targetX, float targetZ) {
    }
}
