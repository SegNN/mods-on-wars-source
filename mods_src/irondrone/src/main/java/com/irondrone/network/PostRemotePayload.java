package com.irondrone.network;

import com.irondrone.IronDrone;
import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record PostRemotePayload(byte action, UUID post, int id) implements CustomPacketPayload {
    public static final byte LIST = 0;
    public static final byte OPEN = 1;
    public static final byte KEEP = 2;
    public static final byte CLOSE = 3;
    private static final UUID NONE = new UUID(0L, 0L);
    public static final Type<PostRemotePayload> TYPE = new Type(IronDrone.id("post_remote"));
    public static final StreamCodec<FriendlyByteBuf, PostRemotePayload> STREAM_CODEC = StreamCodec.of((buf, p) -> {
        buf.writeByte(p.action());
        buf.writeUUID(p.post());
        buf.writeVarInt(p.id());
    }, buf -> new PostRemotePayload(buf.readByte(), buf.readUUID(), buf.readVarInt()));

    public static PostRemotePayload list() {
        return new PostRemotePayload((byte)0, NONE, -1);
    }

    public static PostRemotePayload open(UUID post) {
        return new PostRemotePayload((byte)1, post, -1);
    }

    public static PostRemotePayload keep(int id) {
        return new PostRemotePayload((byte)2, NONE, id);
    }

    public static PostRemotePayload close(int id) {
        return new PostRemotePayload((byte)3, NONE, id);
    }

    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(PostRemotePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                RemotePosts.handle(player, payload);
            }
        });
    }
}
