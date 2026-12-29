package com.irondrone.network;

import com.irondrone.IronDrone;
import com.irondrone.client.RemoteConsole;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record PostLinkPayload(
    int id,
    String kind,
    double x,
    double y,
    double z,
    float yRot,
    boolean auto,
    long rules,
    long[] own,
    boolean autoAlerts,
    byte alert,
    byte voice,
    boolean ownAlerts,
    boolean open
) implements CustomPacketPayload {
    public static final Type<PostLinkPayload> TYPE = new Type(IronDrone.id("post_link"));
    public static final StreamCodec<FriendlyByteBuf, PostLinkPayload> STREAM_CODEC = StreamCodec.of(
        (buf, p) -> {
            buf.writeVarInt(p.id());
            buf.writeUtf(p.kind());
            buf.writeDouble(p.x());
            buf.writeDouble(p.y());
            buf.writeDouble(p.z());
            buf.writeFloat(p.yRot());
            buf.writeBoolean(p.auto());
            buf.writeLong(p.rules());
            buf.writeLongArray(p.own());
            buf.writeBoolean(p.autoAlerts());
            buf.writeByte(p.alert());
            buf.writeByte(p.voice());
            buf.writeBoolean(p.ownAlerts());
            buf.writeBoolean(p.open());
        },
        buf -> new PostLinkPayload(
            buf.readVarInt(),
            buf.readUtf(),
            buf.readDouble(),
            buf.readDouble(),
            buf.readDouble(),
            buf.readFloat(),
            buf.readBoolean(),
            buf.readLong(),
            buf.readLongArray(),
            buf.readBoolean(),
            buf.readByte(),
            buf.readByte(),
            buf.readBoolean(),
            buf.readBoolean()
        )
    );

    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(PostLinkPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> RemoteConsole.link(payload));
    }
}
