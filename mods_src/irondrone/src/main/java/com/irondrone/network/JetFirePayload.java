package com.irondrone.network;

import com.irondrone.IronDrone;
import com.irondrone.entity.MunitionChunkLoader;
import com.irondrone.entity.Su24mEntity;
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

public record JetFirePayload(int jet, double x, double y, double z) implements CustomPacketPayload {
    public static final Type<JetFirePayload> TYPE = new Type(IronDrone.id("jet_fire"));
    public static final StreamCodec<ByteBuf, JetFirePayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT,
        JetFirePayload::jet,
        ByteBufCodecs.DOUBLE,
        JetFirePayload::x,
        ByteBufCodecs.DOUBLE,
        JetFirePayload::y,
        ByteBufCodecs.DOUBLE,
        JetFirePayload::z,
        JetFirePayload::new
    );

    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(JetFirePayload payload, IPayloadContext context) {
        context.enqueueWork(
            () -> {
                if (context.player() instanceof ServerPlayer p
                    && p.getVehicle() instanceof Su24mEntity own
                    && own.getId() == payload.jet()
                    && LaunchPayload.sane(payload.x(), payload.y(), payload.z(), own.position(), 40000.0)) {
                    List<BlockPos> spots = Double.isNaN(payload.y()) ? List.of(BlockPos.containing(payload.x(), 0.0, payload.z())) : List.of();
                    MunitionChunkLoader.whenLoaded(
                        p.serverLevel(),
                        p.getUUID(),
                        spots,
                        () -> {
                            if (context.player() instanceof ServerPlayer player
                                && !player.isRemoved()
                                && player.getVehicle() instanceof Su24mEntity jet
                                && jet.getId() == payload.jet()) {
                                Vec3 target = Double.isNaN(payload.y())
                                    ? LaunchPayload.surface(player.serverLevel(), BlockPos.containing(payload.x(), 0.0, payload.z()))
                                    : new Vec3(payload.x(), payload.y(), payload.z());
                                jet.launch(player, target);
                            }
                        }
                    );
                }
            }
        );
    }
}
