package com.irondrone.network;

import com.irondrone.IronDrone;
import com.irondrone.client.ClientHooks;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record FragmentsPayload(double x, double y, double z, long seed, byte kind) implements CustomPacketPayload {
    public static final Type<FragmentsPayload> TYPE = new Type(IronDrone.id("fragments"));
    public static final StreamCodec<ByteBuf, FragmentsPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.DOUBLE,
        FragmentsPayload::x,
        ByteBufCodecs.DOUBLE,
        FragmentsPayload::y,
        ByteBufCodecs.DOUBLE,
        FragmentsPayload::z,
        ByteBufCodecs.VAR_LONG,
        FragmentsPayload::seed,
        ByteBufCodecs.BYTE,
        FragmentsPayload::kind,
        FragmentsPayload::new
    );

    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(FragmentsPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientHooks.fragments(payload.x(), payload.y(), payload.z(), payload.seed(), payload.kind()));
    }
}
