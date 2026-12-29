package com.irondrone.network;

import com.irondrone.IronDrone;
import com.irondrone.entity.CannonAirDefence;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record GunLeadPayload(int gun, int target, float dYaw, float dPitch) implements CustomPacketPayload {
    public static final Type<GunLeadPayload> TYPE = new Type(IronDrone.id("gun_lead"));
    public static final StreamCodec<ByteBuf, GunLeadPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT,
        GunLeadPayload::gun,
        ByteBufCodecs.VAR_INT,
        GunLeadPayload::target,
        ByteBufCodecs.FLOAT,
        GunLeadPayload::dYaw,
        ByteBufCodecs.FLOAT,
        GunLeadPayload::dPitch,
        GunLeadPayload::new
    );

    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(GunLeadPayload payload, IPayloadContext context) {
        context.enqueueWork(
            () -> {
                if (context.player() instanceof ServerPlayer player
                    && player.level().getEntity(payload.gun()) instanceof CannonAirDefence gun
                    && !gun.isWreck()
                    && gun.operator() == player) {
                    gun.sighted(payload.target(), payload.dYaw(), payload.dPitch());
                }
            }
        );
    }
}
