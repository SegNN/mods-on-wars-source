package com.irondrone.network;

import com.irondrone.IronDrone;
import com.irondrone.entity.SamVehicle;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record BukOrderPayload(int entityId, int targetId, boolean launch) implements CustomPacketPayload {
    public static final Type<BukOrderPayload> TYPE = new Type(IronDrone.id("buk_order"));
    public static final StreamCodec<ByteBuf, BukOrderPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT,
        BukOrderPayload::entityId,
        ByteBufCodecs.VAR_INT,
        BukOrderPayload::targetId,
        ByteBufCodecs.BOOL,
        BukOrderPayload::launch,
        BukOrderPayload::new
    );

    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(BukOrderPayload payload, IPayloadContext context) {
        context.enqueueWork(
            () -> {
                if (context.player() instanceof ServerPlayer player
                    && player.level().getEntity(payload.entityId()) instanceof SamVehicle buk
                    && buk.hasConsole()
                    && !buk.isRemoved()
                    && !buk.isWreck()
                    && buk.operator() == player) {
                    buk.designate(payload.targetId());
                    if (payload.launch() && payload.targetId() >= 0) {
                        buk.trigger(player, true);
                    }
                }
            }
        );
    }
}
