package com.irondrone.network;

import com.irondrone.IronDrone;
import com.irondrone.client.FarDrones;
import com.irondrone.entity.GuidedMunition;
import com.irondrone.entity.Stores;
import com.irondrone.entity.StrelaMissileEntity;
import com.irondrone.entity.Su24mEntity;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record FarDronesPayload(long time, List<FarDronesPayload.Drone> drones) implements CustomPacketPayload {
    public static final Type<FarDronesPayload> TYPE = new Type(IronDrone.id("far_drones"));
    public static final int MOST = 512;
    public static final double RANGE = 2000.0;
    private static final int EVERY = 2;
    public static final byte MUNITION = 0;
    public static final byte JET = 1;
    public static final byte MISSILE = 2;
    public static final int HUNG_SHIFT = 4;
    public static final StreamCodec<FriendlyByteBuf, FarDronesPayload> STREAM_CODEC = StreamCodec.of(
        (buf, payload) -> {
            buf.writeVarLong(payload.time());
            buf.writeVarInt(payload.drones().size());

            for (FarDronesPayload.Drone d : payload.drones()) {
                buf.writeVarInt(d.id());
                buf.writeVarInt(d.type());
                buf.writeDouble(d.x());
                buf.writeFloat((float)d.y());
                buf.writeDouble(d.z());
                buf.writeFloat(d.vx());
                buf.writeFloat(d.vy());
                buf.writeFloat(d.vz());
                buf.writeFloat(d.yaw());
                buf.writeFloat(d.pitch());
                buf.writeFloat(d.roll());
                buf.writeByte(d.state());
                buf.writeByte(d.kind());
            }
        },
        buf -> {
            long time = buf.readVarLong();
            int n = Math.min(buf.readVarInt(), 512);
            List<FarDronesPayload.Drone> drones = new ArrayList<>(n);

            for (int i = 0; i < n; i++) {
                drones.add(
                    new FarDronesPayload.Drone(
                        buf.readVarInt(),
                        buf.readVarInt(),
                        buf.readDouble(),
                        buf.readFloat(),
                        buf.readDouble(),
                        buf.readFloat(),
                        buf.readFloat(),
                        buf.readFloat(),
                        buf.readFloat(),
                        buf.readFloat(),
                        buf.readFloat(),
                        buf.readByte(),
                        buf.readByte()
                    )
                );
            }

            return new FarDronesPayload(time, drones);
        }
    );
    private static final Set<UUID> sentTo = new HashSet<>();
    private static final Map<Entity, FarDronesPayload.Seen> seen = new WeakHashMap<>();

    private static Vec3 way(Entity e, long now) {
        FarDronesPayload.Seen was = seen.put(e, new FarDronesPayload.Seen(e.position(), now));
        if (!(e instanceof GuidedMunition m && !m.isPassenger() && m.getState() != GuidedMunition.State.TAKEOFF)) {
            return was != null && now > was.tick() && now - was.tick() <= 8L
                ? e.position().subtract(was.at()).scale(1.0 / (now - was.tick()))
                : e.getDeltaMovement();
        } else {
            return was != null && now > was.tick() && e.position().distanceToSqr(was.at()) < 1.0E-6 ? Vec3.ZERO : e.getDeltaMovement();
        }
    }

    private static boolean byMark() {
        for (GuidedMunition m : List.copyOf(GuidedMunition.TRACKED)) {
            if (!m.isRemoved() && m.isFlying() && m.byMark()) {
                return true;
            }
        }

        return false;
    }

    public static void tick(MinecraftServer server) {
        long now = server.getTickCount();
        if (now % 2L == 0L || byMark()) {
            List<GuidedMunition> flying = new ArrayList<>();

            for (GuidedMunition m : List.copyOf(GuidedMunition.TRACKED)) {
                if (!m.isRemoved() && m.isFlying()) {
                    flying.add(m);
                }
            }

            List<Su24mEntity> jets = new ArrayList<>();

            for (Su24mEntity jet : List.copyOf(Su24mEntity.LOADED)) {
                if (!jet.isRemoved() && !jet.isWreck() && jet.flying()) {
                    jets.add(jet);
                }
            }

            List<StrelaMissileEntity> missiles = new ArrayList<>();

            for (StrelaMissileEntity mx : List.copyOf(StrelaMissileEntity.FLYING)) {
                if (!mx.isRemoved()) {
                    missiles.add(mx);
                }
            }

            if (!flying.isEmpty() || !jets.isEmpty() || !missiles.isEmpty() || !sentTo.isEmpty()) {
                Map<Entity, Vec3> ways = new IdentityHashMap<>();

                for (GuidedMunition mxx : flying) {
                    ways.put(mxx, way(mxx, now));
                }

                for (Su24mEntity jetx : jets) {
                    ways.put(jetx, way(jetx, now));
                }

                for (StrelaMissileEntity mxx : missiles) {
                    ways.put(mxx, way(mxx, now));
                }

                for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                    List<FarDronesPayload.Drone> near = new ArrayList<>();

                    for (GuidedMunition mxx : flying) {
                        double dx = mxx.getX() - player.getX();
                        double dz = mxx.getZ() - player.getZ();
                        double d2 = dx * dx + dz * dz;
                        if (mxx.level() == player.level() && d2 <= 4000000.0) {
                            Vec3 v = ways.get(mxx);
                            near.add(
                                new FarDronesPayload.Drone(
                                    mxx.getId(),
                                    BuiltInRegistries.ENTITY_TYPE.getId(mxx.getType()),
                                    mxx.getX(),
                                    mxx.getY(),
                                    mxx.getZ(),
                                    (float)v.x,
                                    (float)v.y,
                                    (float)v.z,
                                    mxx.getYRot(),
                                    mxx.getXRot(),
                                    mxx.bank(),
                                    (byte)mxx.getState().ordinal(),
                                    (byte)(0 | Math.min(Stores.hung(mxx).size(), 7) << 4)
                                )
                            );
                        }
                    }

                    for (Su24mEntity jetx : jets) {
                        double dx = jetx.getX() - player.getX();
                        double dz = jetx.getZ() - player.getZ();
                        double d2 = dx * dx + dz * dz;
                        if (jetx.level() == player.level() && d2 <= 4000000.0) {
                            Vec3 v = ways.get(jetx);
                            near.add(
                                new FarDronesPayload.Drone(
                                    jetx.getId(),
                                    BuiltInRegistries.ENTITY_TYPE.getId(jetx.getType()),
                                    jetx.getX(),
                                    jetx.getY(),
                                    jetx.getZ(),
                                    (float)v.x,
                                    (float)v.y,
                                    (float)v.z,
                                    jetx.getYRot(),
                                    jetx.getXRot(),
                                    jetx.rollNow(),
                                    (byte)Math.round(Math.max(0.0F, Math.min(1.0F, jetx.throttleShown())) * 100.0F),
                                    (byte)1
                                )
                            );
                        }
                    }

                    for (StrelaMissileEntity mxxx : missiles) {
                        double dx = mxxx.getX() - player.getX();
                        double dz = mxxx.getZ() - player.getZ();
                        double d2 = dx * dx + dz * dz;
                        if (mxxx.level() == player.level() && d2 <= 4000000.0) {
                            Vec3 v = ways.get(mxxx);
                            near.add(
                                new FarDronesPayload.Drone(
                                    mxxx.getId(),
                                    BuiltInRegistries.ENTITY_TYPE.getId(mxxx.getType()),
                                    mxxx.getX(),
                                    mxxx.getY(),
                                    mxxx.getZ(),
                                    (float)v.x,
                                    (float)v.y,
                                    (float)v.z,
                                    mxxx.getYRot(),
                                    mxxx.getXRot(),
                                    0.0F,
                                    (byte)Math.min(mxxx.tickCount, 255),
                                    (byte)2
                                )
                            );
                        }
                    }

                    if (!near.isEmpty() || sentTo.remove(player.getUUID())) {
                        if (!near.isEmpty()) {
                            sentTo.add(player.getUUID());
                        }

                        PacketDistributor.sendToPlayer(
                            player,
                            new FarDronesPayload(now, Nearest.cut(near, 512, player, FarDronesPayload.Drone::x, FarDronesPayload.Drone::z)),
                            new CustomPacketPayload[0]
                        );
                    }
                }
            }
        }
    }

    public static void clear() {
        sentTo.clear();
        seen.clear();
    }

    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(FarDronesPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> FarDrones.accept(payload.time(), payload.drones()));
    }

    public record Drone(int id, int type, double x, double y, double z, float vx, float vy, float vz, float yaw, float pitch, float roll, byte state, byte kind) {
    }

    private record Seen(Vec3 at, long tick) {
    }
}
