package com.irondrone.network;

import com.irondrone.IronDrone;
import com.irondrone.mission.ClientKillLog;
import com.irondrone.mission.KillLog;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record KillLogPayload(byte mode, List<KillLog.Entry> entries) implements CustomPacketPayload {
    public static final byte FULL = 0;
    public static final byte NEW = 1;
    public static final byte MORE = 2;
    public static final Type<KillLogPayload> TYPE = new Type(IronDrone.id("kill_log"));
    public static final StreamCodec<FriendlyByteBuf, KillLogPayload> STREAM_CODEC = StreamCodec.of(
        (buf, payload) -> {
            buf.writeByte(payload.mode());
            buf.writeVarInt(payload.entries().size());

            for (KillLog.Entry e : payload.entries()) {
                buf.writeVarLong(e.id());
                buf.writeByte(e.kind());
                buf.writeVarLong(e.time());
                buf.writeUtf(e.name(), 128);
                buf.writeUtf(e.who(), 128);
                buf.writeUtf(e.weapon(), 128);
                buf.writeFloat(e.x());
                buf.writeFloat(e.y());
                buf.writeFloat(e.z());
                buf.writeFloat(e.sx());
                buf.writeFloat(e.sz());
            }
        },
        buf -> {
            byte mode = buf.readByte();
            int n = Math.min(buf.readVarInt(), 500);
            List<KillLog.Entry> entries = new ArrayList<>(n);

            for (int i = 0; i < n; i++) {
                entries.add(
                    new KillLog.Entry(
                        buf.readVarLong(),
                        buf.readByte(),
                        buf.readVarLong(),
                        buf.readUtf(128),
                        buf.readUtf(128),
                        buf.readUtf(128),
                        buf.readFloat(),
                        buf.readFloat(),
                        buf.readFloat(),
                        buf.readFloat(),
                        buf.readFloat(),
                        "",
                        null
                    )
                );
            }

            return new KillLogPayload(mode, entries);
        }
    );

    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(KillLogPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientKillLog.accept(payload.mode(), payload.entries()));
    }
}
