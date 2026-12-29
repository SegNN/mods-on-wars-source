package com.irondrone.network;

import com.irondrone.IronDrone;
import com.irondrone.client.ClientHooks;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record BlastShardsPayload(Vec3 from, List<BlockPos> windows, List<Integer> blocks) implements CustomPacketPayload {
    public static final int MOST = 512;
    public static final Type<BlastShardsPayload> TYPE = new Type(IronDrone.id("blast_shards"));
    public static final StreamCodec<ByteBuf, BlastShardsPayload> STREAM_CODEC = StreamCodec.of((buf, p) -> {
        buf.writeDouble(p.from().x);
        buf.writeDouble(p.from().y);
        buf.writeDouble(p.from().z);
        ByteBufCodecs.VAR_INT.encode(buf, p.windows().size());

        for (int i = 0; i < p.windows().size(); i++) {
            BlockPos.STREAM_CODEC.encode(buf, p.windows().get(i));
            ByteBufCodecs.VAR_INT.encode(buf, p.blocks().get(i));
        }
    }, buf -> {
        Vec3 from = new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble());
        int n = Math.min((Integer)ByteBufCodecs.VAR_INT.decode(buf), 512);
        List<BlockPos> windows = new ArrayList<>(n);
        List<Integer> blocks = new ArrayList<>(n);

        for (int i = 0; i < n; i++) {
            windows.add((BlockPos)BlockPos.STREAM_CODEC.decode(buf));
            blocks.add((Integer)ByteBufCodecs.VAR_INT.decode(buf));
        }

        return new BlastShardsPayload(from, windows, blocks);
    });

    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(BlastShardsPayload p, IPayloadContext context) {
        context.enqueueWork(() -> {
            for (int i = 0; i < p.windows().size(); i++) {
                ClientHooks.shards(p.from(), p.windows().get(i), Block.stateById(p.blocks().get(i)), p.windows().size());
            }
        });
    }
}
