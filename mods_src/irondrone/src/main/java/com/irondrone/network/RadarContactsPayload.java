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

public record RadarContactsPayload(List<RadarContactsPayload.Contact> contacts, List<RadarContactsPayload.Radar> radars) implements CustomPacketPayload {
    public static final Type<RadarContactsPayload> TYPE = new Type(IronDrone.id("radar_contacts"));
    public static final int MOST = 512;
    public static final int MOST_RADARS = 64;
    public static final StreamCodec<FriendlyByteBuf, RadarContactsPayload> STREAM_CODEC = StreamCodec.of(
        (buf, p) -> {
            buf.writeVarInt(p.contacts().size());

            for (RadarContactsPayload.Contact c : p.contacts()) {
                buf.writeVarInt(c.id());
                buf.writeUtf(c.type(), 32);
                buf.writeFloat(c.x());
                buf.writeFloat(c.y());
                buf.writeFloat(c.z());
                buf.writeFloat(c.yaw());
            }

            buf.writeVarInt(p.radars().size());

            for (RadarContactsPayload.Radar r : p.radars()) {
                buf.writeByte(r.type());
                buf.writeFloat(r.x());
                buf.writeFloat(r.z());
                buf.writeFloat(r.yaw());
                buf.writeFloat(r.range());
                buf.writeBoolean(r.up());
            }
        },
        buf -> {
            int n = Math.min(buf.readVarInt(), 512);
            List<RadarContactsPayload.Contact> contacts = new ArrayList<>(n);

            for (int i = 0; i < n; i++) {
                contacts.add(
                    new RadarContactsPayload.Contact(buf.readVarInt(), buf.readUtf(32), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat())
                );
            }

            int m = Math.min(buf.readVarInt(), 64);
            List<RadarContactsPayload.Radar> radars = new ArrayList<>(m);

            for (int i = 0; i < m; i++) {
                radars.add(
                    new RadarContactsPayload.Radar(buf.readByte(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readBoolean())
                );
            }

            return new RadarContactsPayload(contacts, radars);
        }
    );

    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(RadarContactsPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> RadarClient.accept(payload));
    }

    public record Contact(int id, String type, float x, float y, float z, float yaw) {
    }

    public record Radar(byte type, float x, float z, float yaw, float range, boolean up) {
    }
}
