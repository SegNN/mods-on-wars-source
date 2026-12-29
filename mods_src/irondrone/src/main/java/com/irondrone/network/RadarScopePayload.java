package com.irondrone.network;

import com.irondrone.IronDrone;
import com.irondrone.client.RadarClient;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record RadarScopePayload(int radar, List<RadarScopePayload.Blip> blips) implements CustomPacketPayload {
    public static final Type<RadarScopePayload> TYPE = new Type(IronDrone.id("radar_scope"));
    public static final int MOST = 512;
    public static final StreamCodec<FriendlyByteBuf, RadarScopePayload> STREAM_CODEC = StreamCodec.of((buf, p) -> {
        buf.writeVarInt(p.radar());
        buf.writeVarInt(p.blips().size());

        for (RadarScopePayload.Blip b : p.blips()) {
            buf.writeVarInt(b.id());
            buf.writeUtf(b.type(), 32);
            buf.writeFloat(b.x());
            buf.writeFloat(b.y());
            buf.writeFloat(b.z());
            buf.writeBoolean(b.own());
        }
    }, buf -> {
        int radar = buf.readVarInt();
        int n = Math.min(buf.readVarInt(), 512);
        List<RadarScopePayload.Blip> blips = new ArrayList<>(n);

        for (int i = 0; i < n; i++) {
            blips.add(new RadarScopePayload.Blip(buf.readVarInt(), buf.readUtf(32), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readBoolean()));
        }

        return new RadarScopePayload(radar, blips);
    });

    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(RadarScopePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> RadarClient.scope(payload));
    }

    public record Blip(int id, String type, float x, float y, float z, boolean own) {
    }
}
