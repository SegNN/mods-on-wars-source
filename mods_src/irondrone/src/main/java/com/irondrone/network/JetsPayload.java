package com.irondrone.network;

import com.irondrone.IronDrone;
import com.irondrone.client.JetClient;
import com.irondrone.entity.F16Entity;
import com.irondrone.entity.Mig29Entity;
import com.irondrone.entity.Su24mEntity;
import com.irondrone.entity.Su25Entity;
import com.irondrone.entity.Tu95msEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record JetsPayload(List<JetsPayload.Jet> jets) implements CustomPacketPayload {
    public static final Type<JetsPayload> TYPE = new Type(IronDrone.id("jets"));
    public static final int MOST = 64;
    public static final byte SU24M = 0;
    public static final byte SU25 = 1;
    public static final byte TU95MS = 2;
    public static final byte MIG29 = 3;
    public static final byte F16 = 4;
    public static final StreamCodec<FriendlyByteBuf, JetsPayload> STREAM_CODEC = StreamCodec.of(
        (buf, p) -> {
            buf.writeVarInt(p.jets().size());

            for (JetsPayload.Jet j : p.jets()) {
                buf.writeVarInt(j.id());
                buf.writeFloat(j.x());
                buf.writeFloat(j.z());
                buf.writeFloat(j.yaw());
                buf.writeFloat(j.height());
                buf.writeFloat(j.speed());
                buf.writeVarInt(j.missiles());
                buf.writeBoolean(j.flying());
                buf.writeByte(j.kind());
            }
        },
        buf -> {
            int n = Math.min(buf.readVarInt(), 64);
            List<JetsPayload.Jet> jets = new ArrayList<>(n);

            for (int i = 0; i < n; i++) {
                jets.add(
                    new JetsPayload.Jet(
                        buf.readVarInt(),
                        buf.readFloat(),
                        buf.readFloat(),
                        buf.readFloat(),
                        buf.readFloat(),
                        buf.readFloat(),
                        buf.readVarInt(),
                        buf.readBoolean(),
                        buf.readByte()
                    )
                );
            }

            return new JetsPayload(jets);
        }
    );

    public static byte kindOf(Su24mEntity jet) {
        return (byte)(jet instanceof Tu95msEntity ? 2 : (jet instanceof Mig29Entity ? 3 : (jet instanceof F16Entity ? 4 : (jet instanceof Su25Entity ? 1 : 0))));
    }

    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(JetsPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> JetClient.accept(payload));
    }

    public record Jet(int id, float x, float z, float yaw, float height, float speed, int missiles, boolean flying, byte kind) {
    }
}
