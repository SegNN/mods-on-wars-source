package com.irondrone.network;

import com.irondrone.IronDrone;
import com.irondrone.entity.DroneOperatorEntity;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record OperatorPayload(int entityId, byte mode, byte targets) implements CustomPacketPayload {
    public static final Type<OperatorPayload> TYPE = new Type(IronDrone.id("operator"));
    public static final StreamCodec<ByteBuf, OperatorPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT,
        OperatorPayload::entityId,
        ByteBufCodecs.BYTE,
        OperatorPayload::mode,
        ByteBufCodecs.BYTE,
        OperatorPayload::targets,
        OperatorPayload::new
    );

    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(OperatorPayload payload, IPayloadContext context) {
        context.enqueueWork(
            () -> {
                if (context.player() instanceof ServerPlayer player
                    && player.level().getEntity(payload.entityId()) instanceof DroneOperatorEntity man
                    && man.isAlive()
                    && player.distanceToSqr(man) <= 64.0
                    && man.commandedBy(player)) {
                    if (payload.mode() < 0) {
                        man.takeBack(player);
                    } else {
                        man.order(payload.mode(), payload.targets());
                    }
                }
            }
        );
    }
}
