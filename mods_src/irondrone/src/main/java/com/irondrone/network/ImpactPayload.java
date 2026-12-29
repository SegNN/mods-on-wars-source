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
import org.jetbrains.annotations.Nullable;

public record ImpactPayload(double x, double y, double z, byte nx, byte ny, byte nz, boolean metal, boolean explosive, int block, float size)
    implements CustomPacketPayload {
    public static final Type<ImpactPayload> TYPE = new Type(IronDrone.id("impact"));
    public static final StreamCodec<ByteBuf, ImpactPayload> STREAM_CODEC = StreamCodec.of((buf, p) -> {
        buf.writeDouble(p.x());
        buf.writeDouble(p.y());
        buf.writeDouble(p.z());
        buf.writeByte(p.nx());
        buf.writeByte(p.ny());
        buf.writeByte(p.nz());
        buf.writeByte((p.metal() ? 1 : 0) | (p.explosive() ? 2 : 0));
        ByteBufCodecs.VAR_INT.encode(buf, p.block());
        buf.writeFloat(p.size());
    }, buf -> {
        double x = buf.readDouble();
        double y = buf.readDouble();
        double z = buf.readDouble();
        byte nx = buf.readByte();
        byte ny = buf.readByte();
        byte nz = buf.readByte();
        int flags = buf.readByte();
        return new ImpactPayload(x, y, z, nx, ny, nz, (flags & 1) != 0, (flags & 2) != 0, (Integer)ByteBufCodecs.VAR_INT.decode(buf), buf.readFloat());
    });
    public static final double RANGE = 420.0;
    @Nullable
    private static Vec3 last;

    @Nullable
    public static Vec3 last() {
        return last;
    }

    public static void send(ServerLevel level, Vec3 at, Vec3 normal, @Nullable BlockState ground, boolean explosive, float size) {
        last = at;
        Vec3 n = normal.lengthSqr() < 1.0E-6 ? new Vec3(0.0, 1.0, 0.0) : normal.normalize();
        PacketDistributor.sendToPlayersNear(
            level,
            null,
            at.x,
            at.y,
            at.z,
            420.0,
            new ImpactPayload(
                at.x,
                at.y,
                at.z,
                (byte)Math.round(n.x * 127.0),
                (byte)Math.round(n.y * 127.0),
                (byte)Math.round(n.z * 127.0),
                ground == null,
                explosive,
                ground == null ? 0 : Block.getId(ground),
                size
            ),
            new CustomPacketPayload[0]
        );
    }

    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ImpactPayload p, IPayloadContext context) {
        context.enqueueWork(
            () -> ClientHooks.impact(
                new Vec3(p.x(), p.y(), p.z()),
                new Vec3(p.nx(), p.ny(), p.nz()).scale(0.007874015748031496),
                p.metal(),
                p.explosive(),
                p.metal() ? null : Block.stateById(p.block()),
                p.size()
            )
        );
    }
}
