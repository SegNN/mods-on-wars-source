package com.irondrone.network;

import com.irondrone.IronDrone;
import com.irondrone.client.ClientHooks;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record ConcussionPayload(float suppressed, float stunned) implements CustomPacketPayload {
    public static final Type<ConcussionPayload> TYPE = new Type(IronDrone.id("concussion"));
    public static final StreamCodec<ByteBuf, ConcussionPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.FLOAT, ConcussionPayload::suppressed, ByteBufCodecs.FLOAT, ConcussionPayload::stunned, ConcussionPayload::new
    );

    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ConcussionPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientHooks.concussion(payload.suppressed(), payload.stunned()));
    }
}
