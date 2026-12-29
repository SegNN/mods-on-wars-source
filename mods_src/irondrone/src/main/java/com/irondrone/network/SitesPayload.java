package com.irondrone.network;

import com.irondrone.IronDrone;
import com.irondrone.mission.ClientTracks;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SitesPayload(List<SitesPayload.Site> sites) implements CustomPacketPayload {
    public static final Type<SitesPayload> TYPE = new Type(IronDrone.id("sites"));
    public static final int MOST = 256;
    public static final StreamCodec<FriendlyByteBuf, SitesPayload> STREAM_CODEC = StreamCodec.of(
        (buf, payload) -> {
            buf.writeVarInt(payload.sites().size());

            for (SitesPayload.Site s : payload.sites()) {
                buf.writeVarInt(s.id());
                buf.writeByte(s.kind());
                buf.writeFloat(s.x());
                buf.writeFloat(s.z());
                buf.writeFloat(s.bearing());
                buf.writeShort(s.ammo());
                buf.writeByte(s.mode());
                buf.writeBoolean(s.manned());
                buf.writeBoolean(s.mine());
                buf.writeVarInt(s.seen() + 1);
                buf.writeFloat(s.heading());
                buf.writeVarInt(s.reserve());
            }
        },
        buf -> {
            int n = Math.min(buf.readVarInt(), 256);
            List<SitesPayload.Site> sites = new ArrayList<>(n);

            for (int i = 0; i < n; i++) {
                sites.add(
                    new SitesPayload.Site(
                        buf.readVarInt(),
                        buf.readByte(),
                        buf.readFloat(),
                        buf.readFloat(),
                        buf.readFloat(),
                        buf.readShort(),
                        buf.readByte(),
                        buf.readBoolean(),
                        buf.readBoolean(),
                        buf.readVarInt() - 1,
                        buf.readFloat(),
                        buf.readVarInt()
                    )
                );
            }

            return new SitesPayload(sites);
        }
    );

    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SitesPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientTracks.acceptSites(payload.sites()));
    }

    public record Site(
        int id, byte kind, float x, float z, float bearing, short ammo, byte mode, boolean manned, boolean mine, int seen, float heading, int reserve
    ) {
        public Site(int id, byte kind, float x, float z, float bearing, short ammo, byte mode, boolean manned, boolean mine, int seen, float heading) {
            this(id, kind, x, z, bearing, ammo, mode, manned, mine, seen, heading, 0);
        }

        public Site(int id, byte kind, float x, float z, float bearing, short ammo, byte mode, boolean manned, boolean mine) {
            this(id, kind, x, z, bearing, ammo, mode, manned, mine, -1, bearing, 0);
        }
    }
}
