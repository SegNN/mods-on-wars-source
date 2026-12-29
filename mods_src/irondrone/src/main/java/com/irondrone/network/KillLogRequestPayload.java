package com.irondrone.network;

import com.irondrone.IronDrone;
import com.irondrone.mission.KillLog;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record KillLogRequestPayload(boolean clear) implements CustomPacketPayload {
    public static final Type<KillLogRequestPayload> TYPE = new Type(IronDrone.id("kill_log_request"));
    public static final StreamCodec<ByteBuf, KillLogRequestPayload> STREAM_CODEC = ByteBufCodecs.BOOL
        .map(KillLogRequestPayload::new, KillLogRequestPayload::clear);

    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(KillLogRequestPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                if (payload.clear()) {
                    KillLog.clear(player);
                } else {
                    KillLog.send(player);
                }
            }
        });
    }
}
