package com.irondrone.network;

import com.irondrone.IronDrone;
import com.irondrone.client.BukClient;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SamContactsPayload(int sam, List<SamContactsPayload.Contact> contacts) implements CustomPacketPayload {
    public static final Type<SamContactsPayload> TYPE = new Type(IronDrone.id("sam_contacts"));
    public static final int MOST = 512;
    public static final StreamCodec<FriendlyByteBuf, SamContactsPayload> STREAM_CODEC = StreamCodec.of(
        (buf, p) -> {
            buf.writeVarInt(p.sam());
            buf.writeVarInt(p.contacts().size());

            for (SamContactsPayload.Contact c : p.contacts()) {
                buf.writeVarInt(c.id());
                buf.writeVarInt(c.entity());
                buf.writeUtf(c.type(), 32);
                buf.writeFloat(c.x());
                buf.writeFloat(c.y());
                buf.writeFloat(c.z());
                buf.writeFloat(c.vx());
                buf.writeFloat(c.vy());
                buf.writeFloat(c.vz());
                buf.writeFloat(c.yaw());
            }
        },
        buf -> {
            int sam = buf.readVarInt();
            int n = Math.min(buf.readVarInt(), 512);
            List<SamContactsPayload.Contact> contacts = new ArrayList<>(n);

            for (int i = 0; i < n; i++) {
                contacts.add(
                    new SamContactsPayload.Contact(
                        buf.readVarInt(),
                        buf.readVarInt(),
                        buf.readUtf(32),
                        buf.readFloat(),
                        buf.readFloat(),
                        buf.readFloat(),
                        buf.readFloat(),
                        buf.readFloat(),
                        buf.readFloat(),
                        buf.readFloat()
                    )
                );
            }

            return new SamContactsPayload(sam, contacts);
        }
    );

    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SamContactsPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> BukClient.told(payload));
    }

    public record Contact(int id, int entity, String type, float x, float y, float z, float vx, float vy, float vz, float yaw) {
    }
}
