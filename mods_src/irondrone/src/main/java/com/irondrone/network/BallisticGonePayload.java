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

public record BallisticGonePayload(int id) implements CustomPacketPayload {
    public static final Type<BallisticGonePayload> TYPE = new Type(IronDrone.id("ballistic_gone"));
    public static final StreamCodec<ByteBuf, BallisticGonePayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, BallisticGonePayload::id, BallisticGonePayload::new
    );

    public static void send(ServerLevel level, int id) {
        PacketDistributor.sendToPlayersInDimension(level, new BallisticGonePayload(id), new CustomPacketPayload[0]);
    }

    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(BallisticGonePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientHooks.ballisticGone(payload.id()));
    }
}
