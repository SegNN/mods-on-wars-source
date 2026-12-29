package com.irondrone.network;

import com.irondrone.IronDrone;
import com.irondrone.entity.Su24mEntity;
import com.irondrone.entity.Su25Entity;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record JetControlPayload(int jet, float throttle, float roll, float speed, byte flags) implements CustomPacketPayload {
    public static final byte GEAR = 1;
    public static final byte AIRBORNE = 2;
    public static final byte CRASH = 4;
    public static final byte FLARES = 8;
    public static final byte CHAFF = 16;
    public static final byte TRIGGER = 32;
    private static final int WEAPON_SHIFT = 6;
    public static final Type<JetControlPayload> TYPE = new Type(IronDrone.id("jet_control"));
    public static final StreamCodec<ByteBuf, JetControlPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT,
        JetControlPayload::jet,
        ByteBufCodecs.FLOAT,
        JetControlPayload::throttle,
        ByteBufCodecs.FLOAT,
        JetControlPayload::roll,
        ByteBufCodecs.FLOAT,
        JetControlPayload::speed,
        ByteBufCodecs.BYTE,
        JetControlPayload::flags,
        JetControlPayload::new
    );

    public static JetControlPayload of(Su24mEntity jet) {
        int armed = jet instanceof Su25Entity a ? (a.airborne && a.triggerKey ? 32 : 0) | (a.weapon & 3) << 6 : 0;
        byte flags = (byte)(
            (jet.gearCommand ? 1 : 0)
                | (jet.airborne ? 2 : 0)
                | (jet.crashed ? 4 : 0)
                | (jet.airborne && jet.flareKey ? 8 : 0)
                | (jet.airborne && jet.chaffKey ? 16 : 0)
                | armed
        );
        return new JetControlPayload(jet.getId(), jet.throttle, jet.roll, (float)jet.speed, flags);
    }

    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(JetControlPayload payload, IPayloadContext context) {
        context.enqueueWork(
            () -> {
                if (context.player() instanceof ServerPlayer player && player.getVehicle() instanceof Su24mEntity jet && jet.getId() == payload.jet()) {
                    jet.pilotSays(
                        player,
                        payload.throttle(),
                        payload.roll(),
                        payload.speed(),
                        (payload.flags() & 1) != 0,
                        (payload.flags() & 2) != 0,
                        (payload.flags() & 4) != 0,
                        (payload.flags() & 8) != 0,
                        (payload.flags() & 16) != 0
                    );
                    if (jet instanceof Su25Entity armed) {
                        armed.trigger(player, (payload.flags() & 32) != 0, (payload.flags() & 255) >> 6);
                    }
                }
            }
        );
    }
}
