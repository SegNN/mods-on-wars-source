package com.irondrone.network;

import com.irondrone.IronDrone;
import com.irondrone.client.SirenSound;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SirenAlertsPayload(List<SirenAlertsPayload.Entry> sirens) implements CustomPacketPayload {
    public static final Type<SirenAlertsPayload> TYPE = new Type(IronDrone.id("siren_alerts"));
    public static final StreamCodec<FriendlyByteBuf, SirenAlertsPayload> STREAM_CODEC = StreamCodec.of((buf, p) -> {
        buf.writeVarInt(p.sirens().size());

        for (SirenAlertsPayload.Entry e : p.sirens()) {
            buf.writeUUID(e.id());
            buf.writeDouble(e.x());
            buf.writeDouble(e.y());
            buf.writeDouble(e.z());
            buf.writeByte(e.alert());
            buf.writeByte(e.voice());
        }
    }, buf -> {
        int n = buf.readVarInt();
        List<SirenAlertsPayload.Entry> sirens = new ArrayList<>(n);

        for (int i = 0; i < n; i++) {
            sirens.add(new SirenAlertsPayload.Entry(buf.readUUID(), buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readByte(), buf.readByte()));
        }

        return new SirenAlertsPayload(sirens);
    });

    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SirenAlertsPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> SirenSound.heard(payload.sirens()));
    }

    public record Entry(UUID id, double x, double y, double z, byte alert, byte voice) {
    }
}
