package com.irondrone.network;

import com.irondrone.IronDrone;
import com.irondrone.client.JamClient;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record JammersPayload(List<JammersPayload.Site> jammers) implements CustomPacketPayload {
    public static final Type<JammersPayload> TYPE = new Type(IronDrone.id("jammers"));
    public static final int MOST = 256;
    public static final StreamCodec<FriendlyByteBuf, JammersPayload> STREAM_CODEC = StreamCodec.of(
        (buf, p) -> {
            buf.writeVarInt(p.jammers().size());

            for (JammersPayload.Site s : p.jammers()) {
                buf.writeUtf(s.kind(), 32);
                buf.writeFloat(s.x());
                buf.writeFloat(s.z());
                buf.writeFloat(s.yaw());
                buf.writeFloat(s.link());
                buf.writeFloat(s.gnss());
                buf.writeBoolean(s.on());
            }
        },
        buf -> {
            int n = Math.min(buf.readVarInt(), 256);
            List<JammersPayload.Site> sites = new ArrayList<>(n);

            for (int i = 0; i < n; i++) {
                sites.add(
                    new JammersPayload.Site(
                        buf.readUtf(32), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readBoolean()
                    )
                );
            }

            return new JammersPayload(sites);
        }
    );

    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(JammersPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> JamClient.accept(payload));
    }

    public record Site(String kind, float x, float z, float yaw, float link, float gnss, boolean on) {
    }
}
