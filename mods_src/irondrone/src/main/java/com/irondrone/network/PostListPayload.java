package com.irondrone.network;

import com.irondrone.IronDrone;
import com.irondrone.client.RemoteConsole;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record PostListPayload(List<PostListPayload.Entry> posts) implements CustomPacketPayload {
    public static final Type<PostListPayload> TYPE = new Type(IronDrone.id("post_list"));
    public static final StreamCodec<FriendlyByteBuf, PostListPayload> STREAM_CODEC = StreamCodec.of((buf, p) -> {
        buf.writeVarInt(p.posts().size());

        for (PostListPayload.Entry e : p.posts()) {
            buf.writeUUID(e.uuid());
            buf.writeUtf(e.type());
            buf.writeVarInt(e.distance());
        }
    }, buf -> {
        int n = buf.readVarInt();
        List<PostListPayload.Entry> posts = new ArrayList<>(n);

        for (int i = 0; i < n; i++) {
            posts.add(new PostListPayload.Entry(buf.readUUID(), buf.readUtf(), buf.readVarInt()));
        }

        return new PostListPayload(posts);
    });

    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(PostListPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> RemoteConsole.list(payload.posts()));
    }

    public record Entry(UUID uuid, String type, int distance) {
    }
}
