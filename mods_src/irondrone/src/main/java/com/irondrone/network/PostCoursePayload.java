package com.irondrone.network;

import com.irondrone.IronDrone;
import com.irondrone.entity.CommandPostEntity;
import com.irondrone.entity.GuidedMunition;
import com.irondrone.entity.MunitionChunkLoader;
import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.Nullable;

public record PostCoursePayload(int post, int drone, List<BlockPos> route, BlockPos target) implements CustomPacketPayload {
    public static final Type<PostCoursePayload> TYPE = new Type(IronDrone.id("post_course"));
    public static final StreamCodec<ByteBuf, PostCoursePayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT,
        PostCoursePayload::post,
        ByteBufCodecs.VAR_INT,
        PostCoursePayload::drone,
        BlockPos.STREAM_CODEC.apply(ByteBufCodecs.list(16)),
        PostCoursePayload::route,
        BlockPos.STREAM_CODEC,
        PostCoursePayload::target,
        PostCoursePayload::new
    );

    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(PostCoursePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer p && drone(payload, p) != null) {
                MunitionChunkLoader.whenLoaded(p.serverLevel(), p.getUUID(), List.of(payload.target()), () -> order(payload, p));
            }
        });
    }

    private static void order(PostCoursePayload payload, ServerPlayer player) {
        GuidedMunition drone = player.isRemoved() ? null : drone(payload, player);
        if (drone != null) {
            Vec3 target = LaunchPayload.surface(player.serverLevel(), payload.target());
            drone.reroute(payload.route().stream().map(p -> new Vec3(p.getX() + 0.5, 0.0, p.getZ() + 0.5)).toList(), target);
        }
    }

    @Nullable
    private static GuidedMunition drone(PostCoursePayload payload, ServerPlayer player) {
        return player.level().getEntity(payload.post()) instanceof CommandPostEntity post
                && !post.isRemoved()
                && !post.isWreck()
                && post.controlledBy(player)
                && GuidedMunition.entity(player.level(), payload.drone()) instanceof GuidedMunition drone
                && post.own(player, drone)
                && Math.hypot(payload.target().getX() - drone.getX(), payload.target().getZ() - drone.getZ()) <= 30000.0
            ? drone
            : null;
    }
}
