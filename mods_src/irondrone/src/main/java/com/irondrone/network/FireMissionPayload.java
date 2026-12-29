package com.irondrone.network;

import com.irondrone.IronDrone;
import com.irondrone.entity.Artillery;
import io.netty.buffer.ByteBuf;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record FireMissionPayload(int vehicle, Optional<BlockPos> target, int rounds, int area) implements CustomPacketPayload {
    public static final Type<FireMissionPayload> TYPE = new Type(IronDrone.id("fire_mission"));
    public static final StreamCodec<ByteBuf, FireMissionPayload> STREAM_CODEC = StreamCodec.of((buf, p) -> {
        buf.writeInt(p.vehicle());
        buf.writeBoolean(p.target().isPresent());
        if (p.target().isPresent()) {
            buf.writeInt(p.target().get().getX());
            buf.writeInt(p.target().get().getZ());
        }

        buf.writeByte(p.rounds());
        buf.writeShort(p.area());
    }, buf -> {
        int vehicle = buf.readInt();
        Optional<BlockPos> target = buf.readBoolean() ? Optional.of(new BlockPos(buf.readInt(), 0, buf.readInt())) : Optional.empty();
        return new FireMissionPayload(vehicle, target, buf.readByte(), buf.readShort());
    });

    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(FireMissionPayload payload, IPayloadContext context) {
        context.enqueueWork(
            () -> {
                if (context.player() instanceof ServerPlayer player
                    && player.getVehicle() instanceof Artillery gun
                    && player.getVehicle().getId() == payload.vehicle()
                    && !gun.isWreck()) {
                    gun.order(player, payload.target().orElse(null), payload.rounds(), payload.area());
                }
            }
        );
    }
}
