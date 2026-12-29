package com.irondrone.network;

import com.irondrone.IronDrone;
import com.irondrone.client.JetClient;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record F16RadarPayload(List<F16RadarPayload.Blip> blips) implements CustomPacketPayload {
    public static final Type<F16RadarPayload> TYPE = new Type(IronDrone.id("f16_radar"));
    public static final int MOST = 256;
    public static final StreamCodec<FriendlyByteBuf, F16RadarPayload> STREAM_CODEC = StreamCodec.of(
        (buf, p) -> {
            buf.writeVarInt(p.blips().size());

            for (F16RadarPayload.Blip b : p.blips()) {
                buf.writeVarInt(b.id());
                buf.writeFloat(b.x());
                buf.writeFloat(b.y());
                buf.writeFloat(b.z());
                buf.writeFloat(b.vx());
                buf.writeFloat(b.vy());
                buf.writeFloat(b.vz());
                buf.writeBoolean(b.jet());
            }
        },
        buf -> {
            int n = Math.min(buf.readVarInt(), 256);
            List<F16RadarPayload.Blip> blips = new ArrayList<>(n);

            for (int i = 0; i < n; i++) {
                blips.add(
                    new F16RadarPayload.Blip(
                        buf.readVarInt(),
                        buf.readFloat(),
                        buf.readFloat(),
                        buf.readFloat(),
                        buf.readFloat(),
                        buf.readFloat(),
                        buf.readFloat(),
                        buf.readBoolean()
                    )
                );
            }

            return new F16RadarPayload(blips);
        }
    );

    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(F16RadarPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> JetClient.accept(payload));
    }

    public record Blip(int id, float x, float y, float z, float vx, float vy, float vz, boolean jet) {
    }
}
