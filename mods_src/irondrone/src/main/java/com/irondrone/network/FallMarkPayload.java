package com.irondrone.network;

import com.irondrone.IronDrone;
import com.irondrone.client.ClientHooks;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record FallMarkPayload(double x, double z) implements CustomPacketPayload {
    public static final Type<FallMarkPayload> TYPE = new Type(IronDrone.id("fall_mark"));
    public static final StreamCodec<ByteBuf, FallMarkPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.DOUBLE, FallMarkPayload::x, ByteBufCodecs.DOUBLE, FallMarkPayload::z, FallMarkPayload::new
    );
    private static final double REACH = 4500.0;

    public static void send(ServerLevel level, double x, double y, double z) {
        PacketDistributor.sendToPlayersNear(level, null, x, y, z, 4500.0, new FallMarkPayload(x, z), new CustomPacketPayload[0]);
    }

    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(FallMarkPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientHooks.fallMark(payload.x(), payload.z()));
    }
}
