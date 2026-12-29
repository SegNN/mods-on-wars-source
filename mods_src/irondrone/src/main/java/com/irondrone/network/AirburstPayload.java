package com.irondrone.network;

import com.irondrone.IronDrone;
import com.irondrone.client.ClientHooks;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record AirburstPayload(double x, double y, double z, float size) implements CustomPacketPayload {
    public static final Type<AirburstPayload> TYPE = new Type(IronDrone.id("airburst"));
    public static final StreamCodec<ByteBuf, AirburstPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.DOUBLE,
        AirburstPayload::x,
        ByteBufCodecs.DOUBLE,
        AirburstPayload::y,
        ByteBufCodecs.DOUBLE,
        AirburstPayload::z,
        ByteBufCodecs.FLOAT,
        AirburstPayload::size,
        AirburstPayload::new
    );
    public static final double RANGE = 1500.0;

    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(AirburstPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientHooks.airburst(payload.x(), payload.y(), payload.z(), payload.size()));
    }
}
