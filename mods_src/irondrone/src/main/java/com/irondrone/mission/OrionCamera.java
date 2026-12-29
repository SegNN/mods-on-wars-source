package com.irondrone.mission;

import com.irondrone.IronDrone;
import com.irondrone.entity.GuidedMunition;
import com.irondrone.entity.MunitionChunkLoader;
import com.irondrone.entity.PilotBodyEntity;
import com.irondrone.network.CameraWatchPayload;
import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.PlayerChunkSender;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.StopTracking;
import net.neoforged.neoforge.event.tick.PlayerTickEvent.Post;
import net.neoforged.neoforge.network.PacketDistributor;

public final class OrionCamera {
    private static final String KEY = "irondrone_camera";
    private static final int AHEAD_SECONDS = 5;
    private static final int AHEAD_RADIUS = 6;
    private static final Map<UUID, Set<Long>> ahead = new HashMap<>();

    private OrionCamera() {
    }

    public static void watch(ServerPlayer player, GuidedMunition orion) {
        boolean theirs = player.getUUID().equals(orion.ownerId()) || player.getAbilities().instabuild;
        if (theirs && orion.isFlying() && orion.getState() != GuidedMunition.State.DETONATED && orion.level() == player.level()) {
            begin(player);
            loadAhead(player, orion);
            player.setCamera(orion);
        } else {
            player.displayClientMessage(Component.translatable("message.irondrone.camera.unavailable"), true);
        }
    }

    private static void begin(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        if (!data.contains("irondrone_camera")) {
            CompoundTag saved = new CompoundTag();
            saved.putString("Dimension", player.level().dimension().location().toString());
            saved.putDouble("X", player.getX());
            saved.putDouble("Y", player.getY());
            saved.putDouble("Z", player.getZ());
            saved.putFloat("Yaw", player.getYRot());
            saved.putFloat("Pitch", player.getXRot());
            saved.putInt("Mode", player.gameMode.getGameModeForPlayer().getId());
            data.put("irondrone_camera", saved);
            boolean flying = player.getAbilities().flying;
            Entity vehicle = player.getVehicle();
            player.setGameMode(GameType.SPECTATOR);
            PilotBodyEntity body = PilotBodyEntity.standIn(player, flying);
            if (body != null) {
                saved.putUUID("Body", body.getUUID());
                if (vehicle != null && vehicle.isAlive() && !"irondrone".equals(BuiltInRegistries.ENTITY_TYPE.getKey(vehicle.getType()).getNamespace())) {
                    body.startRiding(vehicle, true);
                }
            }
        }
    }

    public static boolean watching(ServerPlayer player) {
        return player.getPersistentData().contains("irondrone_camera");
    }

    public static boolean standsFor(ServerPlayer player, PilotBodyEntity body) {
        CompoundTag data = player.getPersistentData();
        if (!data.contains("irondrone_camera")) {
            return false;
        } else {
            CompoundTag saved = data.getCompound("irondrone_camera");
            return saved.hasUUID("Body") && saved.getUUID("Body").equals(body.getUUID());
        }
    }

    public static void leave(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        if (data.contains("irondrone_camera")) {
            CompoundTag saved = data.getCompound("irondrone_camera");
            data.remove("irondrone_camera");
            letGoAhead(player);
            if (player.getCamera() != player) {
                player.setCamera(player);
            }

            ResourceKey<Level> dimension = ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(saved.getString("Dimension")));
            ServerLevel level = player.server.getLevel(dimension);
            if (level == null) {
                level = player.serverLevel();
            }

            double x = saved.getDouble("X");
            double y = saved.getDouble("Y");
            double z = saved.getDouble("Z");
            PilotBodyEntity body = saved.hasUUID("Body") && level.getEntity(saved.getUUID("Body")) instanceof PilotBodyEntity b && !b.isRemoved() ? b : null;
            Entity seat = body != null ? body.getVehicle() : null;
            if (body != null) {
                x = body.getX();
                y = body.getY();
                z = body.getZ();
            }

            player.teleportTo(level, x, y, z, saved.getFloat("Yaw"), saved.getFloat("Pitch"));
            player.setGameMode(GameType.byId(saved.getInt("Mode")));
            if (body != null) {
                body.discard();
            }

            if (seat != null && seat.isAlive() && seat.level() == player.level()) {
                player.startRiding(seat, true);
            }
        }
    }

    public static void onPlayerTick(Post event) {
        if (event.getEntity() instanceof ServerPlayer player && watching(player)) {
            if (player.getCamera() == player) {
                leave(player);
            } else {
                if (player.tickCount % 5 == 0) {
                    PacketDistributor.sendToPlayer(player, new CameraWatchPayload(player.getCamera().getId()), new CustomPacketPayload[0]);
                }

                if (player.tickCount % 20 == 0) {
                    loadAhead(player, player.getCamera());
                    diag(player);
                }
            }
        }
    }

    private static void diag(ServerPlayer player) {
        Entity d = player.getCamera();
        ChunkPos c = d.chunkPosition();
        IronDrone.LOGGER
            .info(
                "Orion camera (server): {} {} at {}, player {} off, chunk in view {}, still to send {}, loaded {}, {} chunks to send, removed {}",
                new Object[]{
                    d.getType().toShortString(),
                    d.getId(),
                    d.blockPosition().toShortString(),
                    Math.round(player.distanceTo(d)),
                    player.getChunkTrackingView().contains(c.x, c.z),
                    player.connection.chunkSender.isPending(c.toLong()),
                    player.serverLevel().getChunkSource().getChunkNow(c.x, c.z) != null,
                    ((Set)pendingChunks(player)).size(),
                    d.isRemoved()
                }
            );
    }

    public static void onStopTracking(StopTracking event) {
        if (event.getEntity() instanceof ServerPlayer player && player.getCamera() == event.getTarget() && watching(player)) {
            Entity d = event.getTarget();
            ChunkPos c = d.chunkPosition();
            IronDrone.LOGGER
                .info(
                    "Orion camera (server): {} {} taken from its watcher at {}: chunk loaded {}, entity ticking {}, in view {}, still to send {}, player {} off, removed {}",
                    new Object[]{
                        d.getType().toShortString(),
                        d.getId(),
                        d.blockPosition().toShortString(),
                        player.serverLevel().getChunkSource().getChunkNow(c.x, c.z) != null,
                        player.serverLevel().isPositionEntityTicking(d.blockPosition()),
                        player.getChunkTrackingView().contains(c.x, c.z),
                        player.connection.chunkSender.isPending(c.toLong()),
                        Math.round(player.distanceTo(d)),
                        d.isRemoved()
                    }
                );
        }
    }

    private static Object pendingChunks(ServerPlayer player) {
        try {
            Field f = PlayerChunkSender.class.getDeclaredField("pendingChunks");
            f.setAccessible(true);
            return f.get(player.connection.chunkSender);
        } catch (ReflectiveOperationException var2) {
            return Set.of();
        }
    }

    private static void loadAhead(ServerPlayer player, Entity drone) {
        ServerLevel level = player.serverLevel();
        Vec3 v = drone.getDeltaMovement();
        ChunkPos c = new ChunkPos(BlockPos.containing(drone.getX() + v.x * 20.0 * 5.0, drone.getY(), drone.getZ() + v.z * 20.0 * 5.0));
        Set<Long> want = new HashSet<>();

        for (int dx = -6; dx <= 6; dx++) {
            for (int dz = -6; dz <= 6; dz++) {
                if (dx * dx + dz * dz <= 36) {
                    want.add(ChunkPos.asLong(c.x + dx, c.z + dz));
                }
            }
        }

        Set<Long> had = ahead.getOrDefault(player.getUUID(), Set.of());

        for (long chunk : had) {
            if (!want.contains(chunk)) {
                MunitionChunkLoader.letGoRead(level, player.getUUID(), chunk);
            }
        }

        for (long chunkx : want) {
            if (!had.contains(chunkx)) {
                MunitionChunkLoader.holdToRead(level, player.getUUID(), chunkx);
            }
        }

        ahead.put(player.getUUID(), want);
    }

    private static void letGoAhead(ServerPlayer player) {
        Set<Long> had = ahead.remove(player.getUUID());
        if (had != null) {
            for (long chunk : had) {
                MunitionChunkLoader.letGoRead(player.serverLevel(), player.getUUID(), chunk);
            }
        }
    }

    public static void onLogout(PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            letGoAhead(player);
        }
    }

    static void clear() {
        ahead.clear();
    }

    public static void onLogin(PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            leave(player);
        }
    }
}
