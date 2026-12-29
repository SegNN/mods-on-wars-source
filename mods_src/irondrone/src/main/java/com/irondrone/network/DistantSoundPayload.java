package com.irondrone.network;

import com.irondrone.IronDrone;
import com.irondrone.client.ClientHooks;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record DistantSoundPayload(byte kind, double x, double y, double z, float power, int source, float dx, float dy, float dz) implements CustomPacketPayload {
    public static final byte EXPLOSION = 0;
    public static final byte LAUNCH = 1;
    public static final byte CANNON_35 = 2;
    public static final byte CANNON_57 = 3;
    public static final byte DRONE_LAUNCH = 4;
    public static final byte CANNON_SKYNEX = 5;
    public static final byte HIMARS_LAUNCH = 6;
    public static final byte HOWITZER = 7;
    public static final byte SHELL_BLAST = 8;
    public static final byte TOR_LAUNCH = 9;
    public static final byte ROLAND_LAUNCH = 10;
    public static final byte STINGER_LAUNCH = 11;
    public static final byte INTERCEPT = 12;
    public static final byte MG_50 = 13;
    public static final Type<DistantSoundPayload> TYPE = new Type(IronDrone.id("distant_sound"));
    public static final StreamCodec<FriendlyByteBuf, DistantSoundPayload> STREAM_CODEC = StreamCodec.of(
        (buf, p) -> {
            buf.writeByte(p.kind());
            buf.writeDouble(p.x());
            buf.writeDouble(p.y());
            buf.writeDouble(p.z());
            buf.writeFloat(p.power());
            buf.writeVarInt(p.source());
            buf.writeFloat(p.dx());
            buf.writeFloat(p.dy());
            buf.writeFloat(p.dz());
        },
        buf -> new DistantSoundPayload(
            buf.readByte(),
            buf.readDouble(),
            buf.readDouble(),
            buf.readDouble(),
            buf.readFloat(),
            buf.readVarInt(),
            buf.readFloat(),
            buf.readFloat(),
            buf.readFloat()
        )
    );
    public static final double HEARING_RANGE = 3200.0;

    public static DistantSoundPayload explosion(double x, double y, double z, float power) {
        return new DistantSoundPayload((byte)0, x, y, z, power, -1, 0.0F, 0.0F, 0.0F);
    }

    public static DistantSoundPayload explosion(Entity source, double x, double y, double z, float power) {
        return new DistantSoundPayload((byte)0, x, y, z, power, source.getId(), 0.0F, onGround(source, x, y, z) ? 1.0F : 0.0F, 0.0F);
    }

    public static DistantSoundPayload missileExplosion(Entity source, double x, double y, double z, float power) {
        return missileExplosion(source, x, y, z, power, false);
    }

    public static DistantSoundPayload missileExplosion(Entity source, double x, double y, double z, float power, boolean building) {
        return new DistantSoundPayload((byte)0, x, y, z, power, source.getId(), building ? 2.0F : 1.0F, onGround(source, x, y, z) ? 1.0F : 0.0F, 0.0F);
    }

    public static DistantSoundPayload intercept(Entity source, double x, double y, double z, float power) {
        return new DistantSoundPayload((byte)12, x, y, z, power, source.getId(), 0.0F, 0.0F, 0.0F);
    }

    public static DistantSoundPayload blast(double x, double y, double z, float power, boolean onGround) {
        return new DistantSoundPayload((byte)0, x, y, z, power, Integer.MAX_VALUE, 0.0F, onGround ? 1.0F : 0.0F, 0.0F);
    }

    public static DistantSoundPayload rocketBlast(double x, double y, double z, float power) {
        return rocketBlast(x, y, z, power, false);
    }

    public static DistantSoundPayload rocketBlast(double x, double y, double z, float power, boolean pop) {
        return rocketBlast(x, y, z, power, pop, false);
    }

    public static DistantSoundPayload rocketBlast(double x, double y, double z, float power, boolean pop, boolean building) {
        return new DistantSoundPayload((byte)0, x, y, z, power, Integer.MAX_VALUE, pop ? (building ? 2.0F : 1.0F) : 0.0F, 1.0F, 1.0F);
    }

    private static boolean onGround(Entity source, double x, double y, double z) {
        int top = source.level().getHeight(Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(x), Mth.floor(z));
        return y - top < 8.0;
    }

    public static DistantSoundPayload launch(double x, double y, double z) {
        return new DistantSoundPayload((byte)1, x, y, z, 0.0F, -1, 0.0F, 0.0F, 0.0F);
    }

    public static DistantSoundPayload himarsLaunch(double x, double y, double z) {
        return new DistantSoundPayload((byte)6, x, y, z, 0.0F, -1, 0.0F, 0.0F, 0.0F);
    }

    public static DistantSoundPayload shellBlast(double x, double y, double z, float power) {
        return new DistantSoundPayload((byte)8, x, y, z, power, Integer.MAX_VALUE, 0.0F, 1.0F, 0.0F);
    }

    public static DistantSoundPayload torLaunch(double x, double y, double z) {
        return new DistantSoundPayload((byte)9, x, y, z, 0.0F, -1, 0.0F, 0.0F, 0.0F);
    }

    public static DistantSoundPayload rolandLaunch(double x, double y, double z) {
        return new DistantSoundPayload((byte)10, x, y, z, 0.0F, -1, 0.0F, 0.0F, 0.0F);
    }

    public static DistantSoundPayload stingerLaunch(double x, double y, double z) {
        return new DistantSoundPayload((byte)11, x, y, z, 0.0F, -1, 0.0F, 0.0F, 0.0F);
    }

    public static DistantSoundPayload howitzer(double x, double y, double z, float pitch) {
        return new DistantSoundPayload((byte)7, x, y, z, pitch, -1, 0.0F, 0.0F, 0.0F);
    }

    public static DistantSoundPayload droneLaunch(double x, double y, double z) {
        return new DistantSoundPayload((byte)4, x, y, z, 0.0F, -1, 0.0F, 0.0F, 0.0F);
    }

    public static void shot(Entity gun, Vec3 muzzle, Vec3 dir, boolean tracer, byte kind) {
        ServerLevel level = (ServerLevel)gun.level();
        double seen = Math.max(32.0, tracked(gun) - 24.0);
        DistantSoundPayload round = null;

        for (ServerPlayer p : level.players()) {
            double flat2 = Mth.square(p.getX() - muzzle.x) + Mth.square(p.getZ() - muzzle.z);
            if (flat2 > seen * seen && p.distanceToSqr(muzzle) < 1.024E7) {
                if (round == null) {
                    round = new DistantSoundPayload(
                        kind, muzzle.x, muzzle.y, muzzle.z, tracer ? 1.0F : 0.0F, gun.getId(), (float)dir.x, (float)dir.y, (float)dir.z
                    );
                }

                PacketDistributor.sendToPlayer(p, round, new CustomPacketPayload[0]);
            }
        }
    }

    public static double tracked(Entity entity) {
        ServerLevel level = (ServerLevel)entity.level();
        int range = level.getServer().getScaledTrackingDistance(entity.getType().clientTrackingRange() * 16);
        return Math.min(range, level.getServer().getPlayerList().getViewDistance() * 16);
    }

    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(DistantSoundPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientHooks.distantSound(payload));
    }
}
