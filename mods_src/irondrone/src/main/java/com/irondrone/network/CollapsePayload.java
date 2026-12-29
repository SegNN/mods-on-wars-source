package com.irondrone.network;

import com.irondrone.IronDrone;
import com.irondrone.client.ClientHooks;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record CollapsePayload(double x, double y, double z, float hx, float hz, float fail, float height, int block) implements CustomPacketPayload {
    public static final Type<CollapsePayload> TYPE = new Type(IronDrone.id("collapse"));
    public static final StreamCodec<ByteBuf, CollapsePayload> STREAM_CODEC = StreamCodec.of(
        (buf, p) -> {
            buf.writeDouble(p.x());
            buf.writeDouble(p.y());
            buf.writeDouble(p.z());
            buf.writeFloat(p.hx());
            buf.writeFloat(p.hz());
            buf.writeFloat(p.fail());
            buf.writeFloat(p.height());
            ByteBufCodecs.VAR_INT.encode(buf, p.block());
        },
        buf -> new CollapsePayload(
            buf.readDouble(),
            buf.readDouble(),
            buf.readDouble(),
            buf.readFloat(),
            buf.readFloat(),
            buf.readFloat(),
            buf.readFloat(),
            (Integer)ByteBufCodecs.VAR_INT.decode(buf)
        )
    );
    public static final double RANGE = 640.0;

    public static void send(ServerLevel level, Vec3 foot, double hx, double hz, double fail, double height, BlockState dust) {
        PacketDistributor.sendToPlayersNear(
            level,
            null,
            foot.x,
            foot.y,
            foot.z,
            640.0,
            new CollapsePayload(foot.x, foot.y, foot.z, (float)hx, (float)hz, (float)fail, (float)height, Block.getId(dust)),
            new CustomPacketPayload[0]
        );
    }

    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(CollapsePayload p, IPayloadContext context) {
        context.enqueueWork(() -> ClientHooks.collapse(new Vec3(p.x(), p.y(), p.z()), p.hx(), p.hz(), p.fail(), p.height(), Block.stateById(p.block())));
    }
}
