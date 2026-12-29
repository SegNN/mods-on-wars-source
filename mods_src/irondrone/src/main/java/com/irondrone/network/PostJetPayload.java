package com.irondrone.network;

import com.irondrone.IronDrone;
import com.irondrone.entity.CommandPostEntity;
import com.irondrone.entity.GuidedMunition;
import com.irondrone.entity.MunitionChunkLoader;
import com.irondrone.entity.Su24mEntity;
import io.netty.buffer.ByteBuf;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record PostJetPayload(int post, int jet, BlockPos target, boolean fire) implements CustomPacketPayload {
    public static final Type<PostJetPayload> TYPE = new Type(IronDrone.id("post_jet"));
    public static final StreamCodec<ByteBuf, PostJetPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT,
        PostJetPayload::post,
        ByteBufCodecs.VAR_INT,
        PostJetPayload::jet,
        BlockPos.STREAM_CODEC,
        PostJetPayload::target,
        ByteBufCodecs.BOOL,
        PostJetPayload::fire,
        PostJetPayload::new
    );

    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(PostJetPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer p && jet(payload, p) != null) {
                MunitionChunkLoader.whenLoaded(p.serverLevel(), p.getUUID(), List.of(payload.target()), () -> order(payload, p));
            }
        });
    }

    private static void order(PostJetPayload payload, ServerPlayer player) {
        Su24mEntity jet = player.isRemoved() ? null : jet(payload, player);
        if (jet != null) {
            Vec3 target = LaunchPayload.surface(player.serverLevel(), payload.target());
            if (Math.hypot(target.x - jet.getX(), target.z - jet.getZ()) <= 30000.0) {
                jet.order(target, payload.fire());
            }
        }
    }

    @Nullable
    private static Su24mEntity jet(PostJetPayload payload, ServerPlayer player) {
        return player.level().getEntity(payload.post()) instanceof CommandPostEntity post
                && !post.isRemoved()
                && !post.isWreck()
                && post.controlledBy(player)
                && GuidedMunition.entity(player.level(), payload.jet()) instanceof Su24mEntity jet
                && player.getUUID().equals(jet.owner())
                && Math.hypot(payload.target().getX() - jet.getX(), payload.target().getZ() - jet.getZ()) <= 30000.0
            ? jet
            : null;
    }
}
