package com.irondrone.network;

import com.irondrone.IronDrone;
import com.irondrone.entity.MunitionChunkLoader;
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
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record DroneCoursePayload(int drone, List<BlockPos> route, BlockPos target) implements CustomPacketPayload {
    public static final Type<DroneCoursePayload> TYPE = new Type(IronDrone.id("drone_course"));
    public static final StreamCodec<ByteBuf, DroneCoursePayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT,
        DroneCoursePayload::drone,
        BlockPos.STREAM_CODEC.apply(ByteBufCodecs.list(16)),
        DroneCoursePayload::route,
        BlockPos.STREAM_CODEC,
        DroneCoursePayload::target,
        DroneCoursePayload::new
    );

    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(DroneCoursePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer p && p.getCamera() instanceof OrionEntity own && own.getId() == payload.drone()) {
                if (Math.hypot(payload.target().getX() - own.getX(), payload.target().getZ() - own.getZ()) > 30000.0) {
                    p.displayClientMessage(Component.translatable("message.irondrone.too_far", new Object[]{30000}), true);
                    return;
                }

                MunitionChunkLoader.whenLoaded(p.serverLevel(), p.getUUID(), List.of(payload.target()), () -> order(payload, context));
            }
        });
    }

    private static void order(DroneCoursePayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player
            && !player.isRemoved()
            && player.getCamera() instanceof OrionEntity drone
            && drone.getId() == payload.drone()) {
            if (drone.linkJam() >= 0.7F) {
                player.displayClientMessage(Component.translatable("message.irondrone.jam.no_link").withStyle(ChatFormatting.RED), true);
            } else {
                Vec3 target = LaunchPayload.surface(player.serverLevel(), payload.target());
                if (Math.hypot(target.x - drone.getX(), target.z - drone.getZ()) > 30000.0) {
                    player.displayClientMessage(Component.translatable("message.irondrone.too_far", new Object[]{30000}), true);
                } else {
                    List<Vec3> route = payload.route().stream().map(p -> new Vec3(p.getX() + 0.5, 0.0, p.getZ() + 0.5)).toList();
                    if (drone.reroute(route, target)) {
                        player.displayClientMessage(Component.translatable("message.irondrone.course.set", new Object[]{route.size()}), true);
                    }
                }
            }
        }
    }
}
