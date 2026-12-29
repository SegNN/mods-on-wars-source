package com.irondrone.network;

import com.irondrone.IronDrone;
import com.irondrone.entity.GuidedMunition;
import com.irondrone.mission.OrionCamera;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record CameraPayload(int drone) implements CustomPacketPayload {
    public static final Type<CameraPayload> TYPE = new Type(IronDrone.id("camera"));
    public static final StreamCodec<ByteBuf, CameraPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, CameraPayload::drone, CameraPayload::new
    );

    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(CameraPayload payload, IPayloadContext context) {
        context.enqueueWork(
            () -> {
                if (context.player() instanceof ServerPlayer player
                    && GuidedMunition.entity(player.serverLevel(), payload.drone()) instanceof GuidedMunition drone) {
                    OrionCamera.watch(player, drone);
                } else if (context.player() instanceof ServerPlayer player) {
                    player.displayClientMessage(Component.translatable("message.irondrone.camera.unavailable"), true);
                }
            }
        );
    }
}
