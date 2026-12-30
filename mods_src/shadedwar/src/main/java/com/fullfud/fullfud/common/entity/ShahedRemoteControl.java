package com.fullfud.fullfud.common.entity;

import com.fullfud.fullfud.common.menu.ShahedMonitorMenu;
import com.fullfud.fullfud.core.ChunkLoadManager;
import com.fullfud.fullfud.core.RebJamming;
import com.fullfud.fullfud.core.RemoteControlFailsafe;
import com.fullfud.fullfud.core.RemotePlayerProtection;
import com.fullfud.fullfud.core.data.ShahedLinkData;
import com.fullfud.fullfud.core.network.packet.ShahedControlPacket;
import dev.lazurite.lattice.api.player.LatticeServerPlayer;
import dev.lazurite.lattice.api.point.ViewPoint;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundSetChunkCacheCenterPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

final class ShahedRemoteControl {
   private static final String PLAYER_TAG_DRONE = "Drone";
   private static final String PLAYER_TAG_ORIGIN_DIM = "OriginDim";
   private static final String PLAYER_TAG_ORIGIN_X = "OriginX";
   private static final String PLAYER_TAG_ORIGIN_Y = "OriginY";
   private static final String PLAYER_TAG_ORIGIN_Z = "OriginZ";
   private static final String PLAYER_TAG_ORIGIN_YAW = "OriginYaw";
   private static final String PLAYER_TAG_ORIGIN_PITCH = "OriginPitch";
   private static final String PLAYER_TAG_ORIGIN_GM = "OriginGM";
   private static final int CONTROL_TIMEOUT_TICKS = 20;
   private static final double REMOTE_PROTECTION_RADIUS = 24.0;
   private static final int SHAHED_CHUNK_RADIUS = 3;

   private ShahedRemoteControl() {
   }

   static void applyControl(ShahedDroneEntity drone, ShahedControlPacket packet, ServerPlayer sender) {
      if (sender != null && drone.controllingPlayer != null && drone.controllingPlayer.equals(sender.getUUID())) {
         if (isRemoteStateValidFor(drone, sender)) {
            if (sender.containerMenu instanceof ShahedMonitorMenu menu && menu.getDroneId() != null && menu.getDroneId().equals(drone.getUUID())) {
               if (packet.thrustDelta() == Float.NEGATIVE_INFINITY) {
                  drone.inputMousePitchDelta = 0.0F;
                  drone.inputMouseRollDelta = 0.0F;
                  releaseCameraFor(sender);
               } else if (Float.isFinite(packet.forward())
                  && Float.isFinite(packet.strafe())
                  && Float.isFinite(packet.vertical())
                  && Float.isFinite(packet.thrustDelta())
                  && Float.isFinite(packet.mousePitchDelta())
                  && Float.isFinite(packet.mouseRollDelta())) {
                  if (canReceiveControl(drone) && !drone.isSignalLostFor(sender)) {
                     if (drone.mission != null
                        && (packet.forward() != 0.0F || packet.strafe() != 0.0F || packet.mousePitchDelta() != 0.0F || packet.mouseRollDelta() != 0.0F)) {
                        drone.mission = null;
                     }

                     drone.controlForward = Mth.clamp(packet.forward(), -1.0F, 1.0F);
                     drone.controlStrafe = Mth.clamp(packet.strafe(), -1.0F, 1.0F);
                     drone.controlVertical = Mth.clamp(packet.vertical(), -1.0F, 1.0F);
                     drone.inputMousePitchDelta = Mth.clamp(drone.inputMousePitchDelta + packet.mousePitchDelta(), -0.5F, 0.5F);
                     drone.inputMouseRollDelta = Mth.clamp(drone.inputMouseRollDelta + packet.mouseRollDelta(), -0.5F, 0.5F);
                     drone.controlTimeout = 20;
                     float thrustDelta = Mth.clamp(packet.thrustDelta(), -0.05F, 0.05F);
                     float newThrust = Mth.clamp(drone.getThrust() + thrustDelta, 0.0F, 1.0F);
                     drone.setThrust(newThrust);
                  }
               }
            }
         }
      }
   }

   private static boolean isRemoteStateValidFor(ShahedDroneEntity drone, ServerPlayer sender) {
      if (sender == null) {
         return false;
      } else {
         CompoundTag root = sender.getPersistentData();
         if (!root.contains("fullfud_shahed_remote", 10)) {
            return tryRestoreRemoteTag(drone, sender);
         } else {
            CompoundTag tag = root.getCompound("fullfud_shahed_remote");
            if (!tag.hasUUID("Drone")) {
               return tryRestoreRemoteTag(drone, sender);
            } else {
               return !tag.getUUID("Drone").equals(drone.getUUID()) ? tryRestoreRemoteTag(drone, sender) : true;
            }
         }
      }
   }

   private static boolean tryRestoreRemoteTag(ShahedDroneEntity drone, ServerPlayer sender) {
      if (sender == null || drone.controllingPlayer == null || !drone.controllingPlayer.equals(sender.getUUID())) {
         return false;
      } else if (drone.controlSession == null) {
         return false;
      } else {
         writeRemoteTag(drone, sender);
         return true;
      }
   }

   private static boolean canReceiveControl(ShahedDroneEntity drone) {
      return !drone.jammerSuppressControls;
   }

   static void updateJammerState(ShahedDroneEntity drone) {
      drone.jammerOverride = 0.0F;
      drone.jammerSuppressControls = false;
      Vec3 operator = operatorPosition(drone);
      if (operator != null) {
         drone.jammerOverride = RebJamming.severityAt(drone.level(), drone.position(), operator.distanceTo(drone.position()), 25.0);
         drone.jammerSuppressControls = drone.jammerOverride >= 1.0F;
      }
   }

   @Nullable
   private static Vec3 operatorPosition(ShahedDroneEntity drone) {
      if (drone.controllingPlayer != null && drone.level() instanceof ServerLevel serverLevel) {
         ShahedRemoteControl.ControlSession controlSession = drone.controlSession;
         if (controlSession != null) {
            return controlSession.originPos != null && drone.level().dimension().equals(controlSession.originDimension) ? controlSession.originPos : null;
         } else {
            ServerPlayer operator = serverLevel.getServer().getPlayerList().getPlayer(drone.controllingPlayer);
            return operator != null && operator.level() == drone.level() ? operator.position() : null;
         }
      } else {
         return null;
      }
   }

   static boolean beginRemoteControl(ShahedDroneEntity drone, ServerPlayer player) {
      if (player == null) {
         return false;
      } else if (drone.ownerUUID != null && !drone.ownerUUID.equals(player.getUUID())) {
         return false;
      } else if (drone.ownerUUID == null && !drone.assignOwner(player)) {
         return false;
      } else if (drone.controllingPlayer != null && !drone.controllingPlayer.equals(player.getUUID())) {
         return false;
      } else {
         if (drone.isOnLauncher()) {
            ShahedLauncherEntity launcher = ShahedLauncherMount.resolveLauncher(drone);
            if (launcher != null) {
               drone.launchFromLauncher(launcher);
            } else {
               drone.getEntityData().set(ShahedDroneEntity.DATA_ON_LAUNCHER, false);
            }
         }

         if (drone.controlSession == null) {
            drone.controlSession = new ShahedRemoteControl.ControlSession(
               player.level().dimension(), player.position(), player.getYRot(), player.getXRot(), player.gameMode.getGameModeForPlayer()
            );
         }

         if (!drone.remoteInitialized) {
            ShahedLauncherMount.launchFromGround(drone);
         }

         drone.controllingPlayer = player.getUUID();
         drone.menuGraceTicks = 40;
         writeRemoteTag(drone, player);
         RemoteControlFailsafe.restoreLegacyRemotePlayerState(player);
         RemoteControlFailsafe.keepShahedOperatorAnchored(player, player.getPersistentData().getCompound("fullfud_shahed_remote"));
         RemotePlayerProtection.touch(player, drone, 24.0);
         setViewPoint(player, drone);
         syncRemoteController(drone, player);
         syncViewCenter(drone, player);
         return true;
      }
   }

   private static boolean isWithinPlayerChunkRange(ShahedDroneEntity drone, ServerPlayer player) {
      if (!(player != null && drone.level() instanceof ServerLevel serverLevel)) {
         return false;
      } else if (player.level() != drone.level()) {
         return false;
      } else {
         int viewDistance = Math.max(2, serverLevel.getServer().getPlayerList().getViewDistance());
         ChunkPos playerChunk = player.chunkPosition();
         ChunkPos droneChunk = drone.chunkPosition();
         int dx = Math.abs(playerChunk.x - droneChunk.x);
         int dz = Math.abs(playerChunk.z - droneChunk.z);
         return Math.max(dx, dz) <= viewDistance;
      }
   }

   static void endRemoteControl(ShahedDroneEntity drone, ServerPlayer player) {
      if (drone.controlSession == null) {
         if (player != null) {
            RemoteControlFailsafe.releaseShahedOperatorChunk(player, player.getPersistentData().getCompound("fullfud_shahed_remote"));
            RemoteControlFailsafe.restoreLegacyRemotePlayerState(player);
            RemotePlayerProtection.clear(player);
            clearRemoteTag(player);
         }
      } else if (player == null || drone.controllingPlayer == null || drone.controllingPlayer.equals(player.getUUID())) {
         ShahedRemoteControl.ControlSession endedSession = drone.controlSession;
         drone.controlForward = 0.0F;
         drone.controlStrafe = 0.0F;
         drone.controlVertical = 0.0F;
         drone.inputMousePitchDelta = 0.0F;
         drone.inputMouseRollDelta = 0.0F;
         drone.controlTimeout = 0;
         if (player != null) {
            restoreRemoteController(drone, player, endedSession);
            clearRemoteTag(player);
         }

         drone.controllingPlayer = null;
         drone.controlSession = null;
      }
   }

   private static void writeRemoteTag(ShahedDroneEntity drone, ServerPlayer player) {
      ShahedRemoteControl.ControlSession controlSession = drone.controlSession;
      if (player != null && controlSession != null) {
         CompoundTag tag = new CompoundTag();
         tag.putUUID("Drone", drone.getUUID());
         tag.putString("OriginDim", controlSession.originDimension.location().toString());
         tag.putDouble("OriginX", controlSession.originPos.x);
         tag.putDouble("OriginY", controlSession.originPos.y);
         tag.putDouble("OriginZ", controlSession.originPos.z);
         tag.putFloat("OriginYaw", controlSession.originYaw);
         tag.putFloat("OriginPitch", controlSession.originPitch);
         if (controlSession.originalGameType != null) {
            tag.putInt("OriginGM", controlSession.originalGameType.getId());
         }

         player.getPersistentData().put("fullfud_shahed_remote", tag);
      }
   }

   private static void clearRemoteTag(ServerPlayer player) {
      if (player != null) {
         CompoundTag root = player.getPersistentData();
         root.remove("fullfud_shahed_remote");
      }
   }

   static void forceReleaseFromPersistentData(MinecraftServer server, UUID playerId, CompoundTag tag) {
      if (server != null && playerId != null && tag != null && tag.hasUUID("Drone")) {
         UUID droneId = tag.getUUID("Drone");

         for (ServerLevel level : server.getAllLevels()) {
            if (level.getEntity(droneId) instanceof ShahedDroneEntity drone) {
               drone.forceReleaseControlFor(playerId);
               return;
            }
         }
      }
   }

   static void forceRestoreFromPersistentData(ServerPlayer player, CompoundTag tag) {
      if (player != null && player.getServer() != null && tag != null) {
         forceReleaseFromPersistentData(player.getServer(), player.getUUID(), tag);
         restorePlayerFromRemoteTag(player, tag);
      }
   }

   static void releaseCameraFor(ServerPlayer player) {
      clearViewPoint(player);
   }

   static void forceReturnCamera(ServerPlayer player) {
      if (player != null) {
         clearViewPoint(player);
      }
   }

   private static void setViewPoint(ServerPlayer player, Entity entity) {
      if (player != null && entity != null && player instanceof LatticeServerPlayer lattice) {
         if (entity instanceof ViewPoint viewPoint) {
            lattice.setViewPoint(viewPoint);
         }

         lattice.setCameraWithoutViewPoint(entity);
      }
   }

   private static void clearViewPoint(ServerPlayer player) {
      if (player != null) {
         if (player instanceof LatticeServerPlayer lattice) {
            lattice.removeViewPoint();
            lattice.setCameraWithoutViewPoint(player);
            RemoteControlFailsafe.ensureLatticePlayerRegistered(player);
         } else {
            player.setCamera(player);
         }
      }
   }

   static void syncViewCenter(ShahedDroneEntity drone, ServerPlayer player) {
      if (player != null && drone.level() instanceof ServerLevel) {
         ChunkPos chunkPos = drone.chunkPosition();
         boolean centerChanged = drone.lastSentViewCenter == null || !drone.lastSentViewCenter.equals(chunkPos);
         if (centerChanged) {
            player.connection.send(new ClientboundSetChunkCacheCenterPacket(chunkPos.x, chunkPos.z));
            drone.lastSentViewCenter = chunkPos;
         }

         if (centerChanged || drone.tickCount % 20 == 0) {
            RemoteControlFailsafe.forceChunkTracking(player);
         }
      }
   }

   private static void resetViewCenter(ShahedDroneEntity drone, ServerPlayer player) {
      if (player != null) {
         ChunkPos chunkPos = player.chunkPosition();
         player.connection.send(new ClientboundSetChunkCacheCenterPacket(chunkPos.x, chunkPos.z));
         drone.lastSentViewCenter = null;
         RemoteControlFailsafe.forceChunkTracking(player);
         RemoteControlFailsafe.resetViewpointChunksToPlayer(player);
      }
   }

   static void syncRemoteController(ShahedDroneEntity drone, ServerPlayer player) {
      if (player != null) {
         RemotePlayerProtection.touch(player, drone, 24.0);
         if (player instanceof LatticeServerPlayer lattice) {
            if (drone.viewPointResyncCooldown > 0) {
               drone.viewPointResyncCooldown--;
            }

            ViewPoint current = lattice.getViewPoint();
            if (current != drone && drone.viewPointResyncCooldown <= 0) {
               setViewPoint(player, drone);
               drone.lastSentViewCenter = null;
               RemoteControlFailsafe.forceChunkRefresh(player);
               drone.viewPointResyncCooldown = 20;
            }
         }
      }
   }

   private static void restoreRemoteController(ShahedDroneEntity drone, ServerPlayer player, ShahedRemoteControl.ControlSession session) {
      if (player != null && session != null) {
         clearViewPoint(player);
         RemoteControlFailsafe.restoreLegacyRemotePlayerState(player);
         RemotePlayerProtection.clear(player);
         MinecraftServer server = player.getServer();
         ServerLevel targetLevel = server != null ? server.getLevel(session.originDimension) : player.serverLevel();
         if (targetLevel != null) {
            ChunkPos chunkPos = new ChunkPos(BlockPos.containing(session.originPos));
            targetLevel.getChunkSource().addRegionTicket(TicketType.POST_TELEPORT, chunkPos, 1, player.getId());
            player.teleportTo(
               targetLevel, session.originPos.x, session.originPos.y, session.originPos.z, session.originYaw, session.originPitch
            );
            player.setDeltaMovement(Vec3.ZERO);
            player.fallDistance = 0.0F;
         }

         resetViewCenter(drone, player);
         RemoteControlFailsafe.forceChunkRefresh(player);
         RemoteControlFailsafe.releaseShahedOperatorChunk(player, player.getPersistentData().getCompound("fullfud_shahed_remote"));
      }
   }

   private static void restorePlayerFromRemoteTag(ServerPlayer player, CompoundTag tag) {
      if (player != null && tag != null) {
         clearViewPoint(player);
         RemoteControlFailsafe.restoreLegacyRemotePlayerState(player);
         RemotePlayerProtection.clear(player);
         if (player.getServer() != null && tag.contains("OriginDim", 8)) {
            ResourceLocation dimensionId = ResourceLocation.tryParse(tag.getString("OriginDim"));
            ServerLevel targetLevel = dimensionId != null ? player.getServer().getLevel(ResourceKey.create(Registries.DIMENSION, dimensionId)) : null;
            if (targetLevel != null) {
               double x = tag.getDouble("OriginX");
               double y = tag.getDouble("OriginY");
               double z = tag.getDouble("OriginZ");
               float yaw = tag.getFloat("OriginYaw");
               float pitch = tag.getFloat("OriginPitch");
               ChunkPos ticketChunk = new ChunkPos(BlockPos.containing(x, y, z));
               targetLevel.getChunkSource().addRegionTicket(TicketType.POST_TELEPORT, ticketChunk, 1, player.getId());
               player.teleportTo(targetLevel, x, y, z, yaw, pitch);
               player.setDeltaMovement(Vec3.ZERO);
               player.fallDistance = 0.0F;
            }
         }

         ChunkPos chunkPos = player.chunkPosition();
         player.connection.send(new ClientboundSetChunkCacheCenterPacket(chunkPos.x, chunkPos.z));
         RemoteControlFailsafe.forceChunkTracking(player);
         RemoteControlFailsafe.forceChunkRefresh(player);
         RemoteControlFailsafe.resetViewpointChunksToPlayer(player);
         RemoteControlFailsafe.releaseShahedOperatorChunk(player, tag);
      }
   }

   static void updateControllerBinding(ShahedDroneEntity drone) {
      ServerPlayer player = drone.getControllingPlayer();
      if (player != null) {
         if (!(player.containerMenu instanceof ShahedMonitorMenu menu && menu.getDroneId() != null && menu.getDroneId().equals(drone.getUUID()))) {
            if (drone.menuGraceTicks <= 0) {
               drone.endRemoteControl(player);
            }
         }
      }
   }

   static void addViewer(ShahedDroneEntity drone, ServerPlayer player) {
      if (player != null) {
         if (drone.ownerUUID == null || drone.ownerUUID.equals(player.getUUID())) {
            drone.viewerDistances.put(player.getUUID(), resolveViewDistance(player));
            ShahedBroadcast.sendStatusTo(drone, player);
            recalcDesiredChunkRadius(drone);
            ensureChunkTicket(drone);
         }
      }
   }

   static void removeViewer(ShahedDroneEntity drone, ServerPlayer player) {
      drone.viewerDistances.remove(player.getUUID());
      recalcDesiredChunkRadius(drone);
      ensureChunkTicket(drone);
   }

   static int resolveViewDistance(ServerPlayer player) {
      return Math.max(2, player.serverLevel().getServer().getPlayerList().getViewDistance());
   }

   static void recalcDesiredChunkRadius(ShahedDroneEntity drone) {
      if (drone.level() instanceof ServerLevel serverLevel) {
         int var6 = Math.max(2, serverLevel.getServer().getPlayerList().getViewDistance());
         int desired = 0;

         for (int distance : drone.viewerDistances.values()) {
            desired = Math.max(desired, Mth.clamp(distance, 2, var6));
         }

         if (drone.ownerUUID != null) {
            desired = Math.max(desired, Mth.clamp(drone.ownerViewDistance, 2, var6));
         }

         if (desired == 0) {
            desired = var6;
         }

         drone.desiredChunkRadius = desired;
      }
   }

   static void ensureChunkTicket(ShahedDroneEntity drone) {
      if (drone.level() instanceof ServerLevel serverLevel) {
         if (!shouldKeepChunksLoaded(drone)) {
            releaseChunkTicket(drone);
         } else {
            ShahedLinkData.get(serverLevel).updateChunk(drone.getUUID(), drone.chunkPosition());
            ChunkLoadManager.ensureChunksLoaded(serverLevel, drone.getId(), drone.chunkPosition(), 3);
         }
      }
   }

   static void releaseChunkTicket(ShahedDroneEntity drone) {
      if (drone.level() instanceof ServerLevel serverLevel) {
         ChunkLoadManager.releaseChunks(serverLevel, drone.getId());
      }
   }

   private static boolean shouldKeepChunksLoaded(ShahedDroneEntity drone) {
      return drone.isOnLauncher()
         || drone.keepChunksLoadedWithoutPlayer
         || drone.controllingPlayer != null
         || drone.armed
         || drone.mission != null
         || !drone.viewerDistances.isEmpty()
         || drone.stationaryTicks < 200;
   }

   static final class ControlSession {
      final ResourceKey<Level> originDimension;
      final Vec3 originPos;
      final float originYaw;
      final float originPitch;
      final GameType originalGameType;

      ControlSession(ResourceKey<Level> originDimension, Vec3 originPos, float originYaw, float originPitch, GameType originalGameType) {
         this.originDimension = originDimension;
         this.originPos = originPos;
         this.originYaw = originYaw;
         this.originPitch = originPitch;
         this.originalGameType = originalGameType;
      }
   }
}
