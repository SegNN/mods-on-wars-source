package com.irondrone.network;

import com.irondrone.IronDrone;
import com.irondrone.entity.GuidedMunition;
import com.irondrone.entity.PilotedMunition;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record HornetControlPayload(int drone, float yaw, float pitch, boolean detonate, int lock) implements CustomPacketPayload {
    public static final int KEEP = -2;
    public static final int UNLOCK = -1;
    public static final Type<HornetControlPayload> TYPE = new Type(IronDrone.id("hornet_control"));
    public static final StreamCodec<ByteBuf, HornetControlPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT,
        HornetControlPayload::drone,
        ByteBufCodecs.FLOAT,
        HornetControlPayload::yaw,
        ByteBufCodecs.FLOAT,
        HornetControlPayload::pitch,
        ByteBufCodecs.BOOL,
        HornetControlPayload::detonate,
        ByteBufCodecs.VAR_INT,
        HornetControlPayload::lock,
        HornetControlPayload::new
    );

    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(HornetControlPayload payload, IPayloadContext context) {
        context.enqueueWork(
            () -> {
                if (context.player() instanceof ServerPlayer player
                    && player.getCamera() instanceof GuidedMunition hornet
                    && hornet.pilotable()
                    && hornet.getId() == payload.drone()
                    && hornet.isFlying()) {
                    if (hornet instanceof PilotedMunition seeker) {
                        if (payload.lock() == -1) {
                            seeker.unlock();
                        } else if (payload.lock() >= 0) {
                            seeker.lockOn(payload.lock());
                        }
                    }

                    if (payload.detonate()) {
                        hornet.detonate();
                    } else {
                        hornet.pilot(payload.yaw(), payload.pitch(), player.position());
                    }
                }
            }
        );
    }
}
