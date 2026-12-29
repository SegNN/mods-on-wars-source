package com.irondrone.network;

import com.irondrone.IronDrone;
import com.irondrone.client.ClientAirPicture;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record AirPicturePayload(
    int post,
    List<AirPicturePayload.Blip> blips,
    List<AirPicturePayload.Unit> units,
    List<AirPicturePayload.Radar> radars,
    List<AirPicturePayload.Depot> depots,
    List<AirPicturePayload.Battery> batteries,
    List<AirPicturePayload.Jammer> jammers,
    List<AirPicturePayload.Operator> operators,
    List<AirPicturePayload.Gone> gone
) implements CustomPacketPayload {
    public static final Type<AirPicturePayload> TYPE = new Type(IronDrone.id("air_picture"));
    public static final int BLIPS = 512;
    public static final int UNITS = 256;
    public static final int RADARS = 64;
    public static final int DEPOTS = 128;
    public static final int BATTERIES = 128;
    public static final int JAMMERS = 128;
    public static final int OPERATORS = 128;
    public static final int GONE = 256;
    public static final byte READY = 0;
    public static final byte STOWED = 1;
    public static final byte WRECK = 2;
    public static final StreamCodec<FriendlyByteBuf, AirPicturePayload> STREAM_CODEC = StreamCodec.of(
        (buf, payload) -> {
            buf.writeVarInt(payload.post());
            buf.writeVarInt(payload.blips().size());

            for (AirPicturePayload.Blip b : payload.blips()) {
                buf.writeVarInt(b.id());
                buf.writeUtf(b.type(), 32);
                buf.writeFloat(b.x());
                buf.writeFloat(b.y());
                buf.writeFloat(b.z());
                buf.writeFloat(b.yaw());
                buf.writeFloat(b.speed());
                buf.writeBoolean(b.own());
                buf.writeBoolean(b.diving());
                buf.writeFloat(b.altitude());
                buf.writeVarInt(b.course().length / 2);

                for (float f : b.course()) {
                    buf.writeFloat(f);
                }
            }

            buf.writeVarInt(payload.units().size());

            for (AirPicturePayload.Unit u : payload.units()) {
                buf.writeVarInt(u.id());
                buf.writeByte(u.kind());
                buf.writeFloat(u.x());
                buf.writeFloat(u.z());
                buf.writeFloat(u.bearing());
                buf.writeShort(u.ammo());
                buf.writeShort(u.maxAmmo());
                buf.writeByte(u.mode());
                buf.writeByte(u.status());
                buf.writeBoolean(u.manned());
                buf.writeFloat(u.reach());
                buf.writeInt(u.target());
                buf.writeInt(u.designated());
                buf.writeVarInt(u.reserve());
            }

            buf.writeVarInt(payload.radars().size());

            for (AirPicturePayload.Radar r : payload.radars()) {
                buf.writeVarInt(r.id());
                buf.writeByte(r.type());
                buf.writeFloat(r.x());
                buf.writeFloat(r.z());
                buf.writeFloat(r.range());
                buf.writeBoolean(r.up());
            }

            buf.writeVarInt(payload.depots().size());

            for (AirPicturePayload.Depot d : payload.depots()) {
                buf.writeInt(d.key());
                buf.writeFloat(d.x());
                buf.writeFloat(d.z());
                buf.writeFloat(d.yaw());
                buf.writeVarInt(d.crates());
                buf.writeVarInt(d.range());
            }

            buf.writeVarInt(payload.batteries().size());

            for (AirPicturePayload.Battery b : payload.batteries()) {
                buf.writeInt(b.key());
                buf.writeByte(b.kind());
                buf.writeFloat(b.x());
                buf.writeFloat(b.z());
                buf.writeFloat(b.yaw());
                buf.writeShort(b.rounds());
                buf.writeShort(b.capacity());
                buf.writeBoolean(b.ready());
                buf.writeBoolean(b.loaded());
                buf.writeFloat(b.minRange());
                buf.writeFloat(b.maxRange());
                buf.writeShort(b.maxSalvo());
            }

            buf.writeVarInt(payload.jammers().size());

            for (AirPicturePayload.Jammer j : payload.jammers()) {
                buf.writeVarInt(j.id());
                buf.writeUtf(j.kind(), 32);
                buf.writeFloat(j.x());
                buf.writeFloat(j.z());
                buf.writeFloat(j.link());
                buf.writeFloat(j.gnss());
                buf.writeBoolean(j.on());
            }

            buf.writeVarInt(payload.operators().size());

            for (AirPicturePayload.Operator o : payload.operators()) {
                buf.writeInt(o.key());
                buf.writeFloat(o.x());
                buf.writeFloat(o.z());
                buf.writeFloat(o.yaw());
                buf.writeByte(o.mode());
                buf.writeBoolean(o.flying());
                buf.writeByte(o.unit());
                buf.writeFloat(o.reach());
            }

            buf.writeVarInt(payload.gone().size());

            for (AirPicturePayload.Gone g : payload.gone()) {
                buf.writeVarInt(g.id());
                buf.writeByte(g.cause());
                buf.writeInt(g.by());
            }
        },
        buf -> {
            int post = buf.readVarInt();
            int n = Math.min(buf.readVarInt(), 512);
            List<AirPicturePayload.Blip> blips = new ArrayList<>(n);

            for (int i = 0; i < n; i++) {
                int id = buf.readVarInt();
                String type = buf.readUtf(32);
                float x = buf.readFloat();
                float y = buf.readFloat();
                float z = buf.readFloat();
                float yaw = buf.readFloat();
                float speed = buf.readFloat();
                boolean own = buf.readBoolean();
                boolean diving = buf.readBoolean();
                float altitude = buf.readFloat();
                float[] course = new float[Math.min(buf.readVarInt(), 64) * 2];

                for (int c = 0; c < course.length; c++) {
                    course[c] = buf.readFloat();
                }

                blips.add(new AirPicturePayload.Blip(id, type, x, y, z, yaw, speed, own, diving, altitude, course));
            }

            int m = Math.min(buf.readVarInt(), 256);
            List<AirPicturePayload.Unit> units = new ArrayList<>(m);

            for (int i = 0; i < m; i++) {
                units.add(
                    new AirPicturePayload.Unit(
                        buf.readVarInt(),
                        buf.readByte(),
                        buf.readFloat(),
                        buf.readFloat(),
                        buf.readFloat(),
                        buf.readShort(),
                        buf.readShort(),
                        buf.readByte(),
                        buf.readByte(),
                        buf.readBoolean(),
                        buf.readFloat(),
                        buf.readInt(),
                        buf.readInt(),
                        buf.readVarInt()
                    )
                );
            }

            int r = Math.min(buf.readVarInt(), 64);
            List<AirPicturePayload.Radar> radars = new ArrayList<>(r);

            for (int i = 0; i < r; i++) {
                radars.add(new AirPicturePayload.Radar(buf.readVarInt(), buf.readByte(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readBoolean()));
            }

            int s = Math.min(buf.readVarInt(), 128);
            List<AirPicturePayload.Depot> depots = new ArrayList<>(s);

            for (int i = 0; i < s; i++) {
                depots.add(new AirPicturePayload.Depot(buf.readInt(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readVarInt(), buf.readVarInt()));
            }

            int bt = Math.min(buf.readVarInt(), 128);
            List<AirPicturePayload.Battery> batteries = new ArrayList<>(bt);

            for (int i = 0; i < bt; i++) {
                batteries.add(
                    new AirPicturePayload.Battery(
                        buf.readInt(),
                        buf.readByte(),
                        buf.readFloat(),
                        buf.readFloat(),
                        buf.readFloat(),
                        buf.readShort(),
                        buf.readShort(),
                        buf.readBoolean(),
                        buf.readBoolean(),
                        buf.readFloat(),
                        buf.readFloat(),
                        buf.readShort()
                    )
                );
            }

            int jn = Math.min(buf.readVarInt(), 128);
            List<AirPicturePayload.Jammer> jammers = new ArrayList<>(jn);

            for (int i = 0; i < jn; i++) {
                jammers.add(
                    new AirPicturePayload.Jammer(
                        buf.readVarInt(), buf.readUtf(32), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readBoolean()
                    )
                );
            }

            int on = Math.min(buf.readVarInt(), 128);
            List<AirPicturePayload.Operator> operators = new ArrayList<>(on);

            for (int i = 0; i < on; i++) {
                operators.add(
                    new AirPicturePayload.Operator(
                        buf.readInt(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readByte(), buf.readBoolean(), buf.readByte(), buf.readFloat()
                    )
                );
            }

            int gn = Math.min(buf.readVarInt(), 256);
            List<AirPicturePayload.Gone> gone = new ArrayList<>(gn);

            for (int i = 0; i < gn; i++) {
                gone.add(new AirPicturePayload.Gone(buf.readVarInt(), buf.readByte(), buf.readInt()));
            }

            return new AirPicturePayload(post, blips, units, radars, depots, batteries, jammers, operators, gone);
        }
    );

    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(AirPicturePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientAirPicture.accept(payload));
    }

    public record Battery(
        int key,
        byte kind,
        float x,
        float z,
        float yaw,
        short rounds,
        short capacity,
        boolean ready,
        boolean loaded,
        float minRange,
        float maxRange,
        short maxSalvo
    ) {
    }

    public record Blip(int id, String type, float x, float y, float z, float yaw, float speed, boolean own, boolean diving, float altitude, float[] course) {
        public static final float[] NO_COURSE = new float[0];

        public Blip(int id, String type, float x, float y, float z, float yaw, float speed, boolean own, boolean diving) {
            this(id, type, x, y, z, yaw, speed, own, diving, 0.0F, NO_COURSE);
        }
    }

    public record Depot(int key, float x, float z, float yaw, int crates, int range) {
    }

    public record Gone(int id, byte cause, int by) {
    }

    public record Jammer(int id, String kind, float x, float z, float link, float gnss, boolean on) {
    }

    public record Operator(int key, float x, float z, float yaw, byte mode, boolean flying, byte unit, float reach) {
    }

    public record Radar(int id, byte type, float x, float z, float range, boolean up) {
    }

    public record Unit(
        int id,
        byte kind,
        float x,
        float z,
        float bearing,
        short ammo,
        short maxAmmo,
        byte mode,
        byte status,
        boolean manned,
        float reach,
        int target,
        int designated,
        int reserve
    ) {
    }
}
