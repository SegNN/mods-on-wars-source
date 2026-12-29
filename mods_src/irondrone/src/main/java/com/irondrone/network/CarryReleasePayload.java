package com.irondrone.network;

import com.irondrone.IronDrone;
import com.irondrone.entity.GuidedMunition;
import com.irondrone.entity.MunitionChunkLoader;
import com.irondrone.entity.MunitionTypes;
import com.irondrone.entity.OrionEntity;
import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record CarryReleasePayload(int drone, double x, double y, double z, int altitude) implements CustomPacketPayload {
    public static final Type<CarryReleasePayload> TYPE = new Type(IronDrone.id("carry_release"));
    public static final StreamCodec<ByteBuf, CarryReleasePayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT,
        CarryReleasePayload::drone,
        ByteBufCodecs.DOUBLE,
        CarryReleasePayload::x,
        ByteBufCodecs.DOUBLE,
        CarryReleasePayload::y,
        ByteBufCodecs.DOUBLE,
        CarryReleasePayload::z,
        ByteBufCodecs.VAR_INT,
        CarryReleasePayload::altitude,
        CarryReleasePayload::new
    );

    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(CarryReleasePayload payload, IPayloadContext context) {
        context.enqueueWork(
            () -> {
                if (context.player() instanceof ServerPlayer p
                    && p.getCamera() instanceof OrionEntity own
                    && own.getId() == payload.drone()
                    && LaunchPayload.sane(payload.x(), payload.y(), payload.z(), own.position(), 30000.0)) {
                    List<BlockPos> spots = Double.isNaN(payload.y()) ? List.of(BlockPos.containing(payload.x(), 0.0, payload.z())) : List.of();
                    MunitionChunkLoader.whenLoaded(p.serverLevel(), p.getUUID(), spots, () -> order(payload, context));
                }
            }
        );
    }

    private static void order(CarryReleasePayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player
            && !player.isRemoved()
            && player.getCamera() instanceof OrionEntity orion
            && orion.getId() == payload.drone()
            && !(Math.hypot(payload.x() - orion.getX(), payload.z() - orion.getZ()) > 30000.0)) {
            if (orion.linkJam() >= 0.7F) {
                player.displayClientMessage(Component.translatable("message.irondrone.jam.no_link").withStyle(ChatFormatting.RED), true);
            } else {
                Vec3 target = Double.isNaN(payload.y())
                    ? LaunchPayload.surface(player.serverLevel(), BlockPos.containing(payload.x(), 0.0, payload.z()))
                    : new Vec3(payload.x(), payload.y(), payload.z());
                int altitude = payload.altitude() <= 0 ? -1 : Mth.clamp(payload.altitude(), 50, 250);
                GuidedMunition carried = orion.carried();
                if (carried != null && LaunchPayload.dropTooClose(MunitionTypes.of(carried), orion.position(), target)) {
                    player.displayClientMessage(Component.translatable("message.irondrone.too_close", new Object[]{200}), true);
                } else {
                    if (orion.release(target, altitude)) {
                        player.displayClientMessage(Component.translatable("message.irondrone.carry.released"), true);
                    }
                }
            }
        }
    }
}
