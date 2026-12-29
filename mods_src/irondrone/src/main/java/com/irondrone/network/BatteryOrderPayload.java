package com.irondrone.network;

import com.irondrone.IronDrone;
import com.irondrone.entity.CommandPostEntity;
import io.netty.buffer.ByteBuf;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record BatteryOrderPayload(int post, int battery, Optional<BlockPos> target, int rounds, int area) implements CustomPacketPayload {
    public static final Type<BatteryOrderPayload> TYPE = new Type(IronDrone.id("battery_order"));
    public static final StreamCodec<ByteBuf, BatteryOrderPayload> STREAM_CODEC = StreamCodec.of((buf, p) -> {
        buf.writeInt(p.post());
        buf.writeInt(p.battery());
        buf.writeBoolean(p.target().isPresent());
        if (p.target().isPresent()) {
            buf.writeInt(p.target().get().getX());
            buf.writeInt(p.target().get().getZ());
        }

        buf.writeByte(p.rounds());
        buf.writeShort(p.area());
    }, buf -> {
        int post = buf.readInt();
        int battery = buf.readInt();
        Optional<BlockPos> target = buf.readBoolean() ? Optional.of(new BlockPos(buf.readInt(), 0, buf.readInt())) : Optional.empty();
        return new BatteryOrderPayload(post, battery, target, buf.readByte(), buf.readShort());
    });

    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(BatteryOrderPayload payload, IPayloadContext context) {
        context.enqueueWork(
            () -> {
                if (context.player() instanceof ServerPlayer player
                    && player.level().getEntity(payload.post()) instanceof CommandPostEntity post
                    && !post.isRemoved()
                    && !post.isWreck()
                    && post.controlledBy(player)) {
                    post.orderBattery(player, payload.battery(), payload.target().orElse(null), payload.rounds(), payload.area());
                }
            }
        );
    }
}
