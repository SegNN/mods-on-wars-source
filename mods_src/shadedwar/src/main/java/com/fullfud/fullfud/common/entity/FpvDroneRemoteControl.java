package com.fullfud.fullfud.common.entity;

import com.fullfud.fullfud.common.item.FpvGogglesItem;
import com.fullfud.fullfud.core.ChunkLoadManager;
import com.fullfud.fullfud.core.RemoteControlFailsafe;
import com.fullfud.fullfud.core.RemotePlayerProtection;
import com.fullfud.fullfud.core.network.packet.FpvControlPacket;
import dev.lazurite.lattice.api.player.LatticeServerPlayer;
import dev.lazurite.lattice.api.point.ViewPoint;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetChunkCacheCenterPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

final class FpvDroneRemoteControl {
   private static final String PLAYER_TAG_DRONE = "Drone";
   private static final String PLAYER_TAG_ORIGIN_DIM = "OriginDim";
   private static final String PLAYER_TAG_ORIGIN_X = "OriginX";
   private static final String PLAYER_TAG_ORIGIN_Y = "OriginY";
   private static final String PLAYER_TAG_ORIGIN_Z = "OriginZ";
   private static final String PLAYER_TAG_ORIGIN_YAW = "OriginYaw";
   private static final String PLAYER_TAG_ORIGIN_PITCH = "OriginPitch";
   private static final String PLAYER_TAG_ORIGIN_GM = "OriginGM";
   private static final int FPV_CHUNK_RADIUS = 3;
   private static final int MAX_FPV_CHUNK_TICKET_RADIUS = 8;
   private static final double REMOTE_PROTECTION_RADIUS = 16.0;

   private FpvDroneRemoteControl() {
   }

   static void applyControl(FpvDroneEntity drone, FpvControlPacket packet, ServerPlayer sender) {
      if (!drone.isController(sender)
         && packet.armAction() == 1
         && ((Optional)drone.getEntityData().get(FpvDroneEntity.DATA_CONTROLLER)).isEmpty()
         && drone.holdsLinkedController(sender)
         && hasLinkedGoggles(drone, sender)) {
         drone.beginControl(sender);
      }

      if (drone.isController(sender)) {
         if (isRemoteStateValidFor(drone, sender)) {
            if (drone.checkAntiCheatRateLimit()) {
               drone.controlTimeoutTicks = 40;
               if (hasLinkedGoggles(drone, sender)) {
                  if (Float.isFinite(packet.pitchInput())
                     && Float.isFinite(packet.rollInput())
                     && Float.isFinite(packet.yawInput())
                     && Float.isFinite(packet.rollRate())
                     && Float.isFinite(packet.rollSuper())
                     && Float.isFinite(packet.rollExpo())
                     && Float.isFinite(packet.pitchRate())
                     && Float.isFinite(packet.pitchSuper())
                     && Float.isFinite(packet.pitchExpo())
                     && Float.isFinite(packet.yawRate())
                     && Float.isFinite(packet.yawSuper())
                     && Float.isFinite(packet.yawExpo())
                     && Float.isFinite(packet.mousePitchDelta())
                     && Float.isFinite(packet.mouseRollDelta())
                     && Float.isFinite(packet.throttle())) {
                     if (packet.sequence() > drone.lastControlSequence) {
                        drone.lastControlSequence = packet.sequence();
                        if (!(drone.getSignalQuality() < 0.05F)) {
                           drone.inputPitch = Mth.clamp(packet.pitchInput(), -1.0F, 1.0F);
                           drone.inputRoll = Mth.clamp(packet.rollInput(), -1.0F, 1.0F);
                           drone.inputYaw = Mth.clamp(packet.yawInput(), -1.0F, 1.0F);
                           drone.dronePhysics
                              .setControlRates(
                                 packet.rollRate(),
                                 packet.rollSuper(),
                                 packet.rollExpo(),
                                 packet.pitchRate(),
                                 packet.pitchSuper(),
                                 packet.pitchExpo(),
                                 packet.yawRate(),
                                 packet.yawSuper(),
                                 packet.yawExpo()
                              );
                           drone.inputMousePitchDelta = FpvControlPacket.accumulateMouse(drone.inputMousePitchDelta, packet.mousePitchDelta());
                           drone.inputMouseRollDelta = FpvControlPacket.accumulateMouse(drone.inputMouseRollDelta, packet.mouseRollDelta());
                           drone.targetThrottle = Mth.clamp(packet.throttle(), 0.0F, 1.0F);
                           if (packet.armAction() == 1) {
                              if (!drone.isArmed() && drone.armBlock(packet.throttle()) == null) {
                                 drone.arm();
                              }
                           } else if (packet.armAction() == 2) {
                              drone.setArmed(false);
                              drone.inputMousePitchDelta = 0.0F;
                              drone.inputMouseRollDelta = 0.0F;
                              drone.targetThrottle = 0.0F;
                           } else if (packet.armAction() == 3) {
                              FpvDroneImpact.fireLauncher(drone, sender);
                           }

                           FpvDroneFlight.stepAttitude(drone);
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static boolean isRemoteStateValidFor(FpvDroneEntity drone, ServerPlayer sender) {
      if (sender == null) {
         return false;
      } else {
         CompoundTag root = sender.getPersistentData();
         if (!root.contains("fullfud_fpv_remote", 10)) {
            return tryRestoreRemoteTag(drone, sender);
         } else {
            CompoundTag tag = root.getCompound("fullfud_fpv_remote");
            if (!tag.hasUUID("Drone")) {
               return tryRestoreRemoteTag(drone, sender);
            } else {
               return !tag.getUUID("Drone").equals(drone.getUUID()) ? tryRestoreRemoteTag(drone, sender) : true;
            }
         }
      }
   }

   static boolean beginControl(FpvDroneEntity drone, ServerPlayer player) {
      if (((Optional)drone.getEntityData().get(FpvDroneEntity.DATA_CONTROLLER)).isPresent() && !drone.isController(player)) {
         return false;
      } else if (drone.owner != null && !drone.owner.equals(player.getUUID())) {
         return false;
      } else {
         if (drone.owner == null) {
            drone.owner = player.getUUID();
         }

         CompoundTag root = player.getPersistentData();
         if (root.contains("fullfud_fpv_remote", 10)) {
            CompoundTag tag = root.getCompound("fullfud_fpv_remote");
            if (!tag.hasUUID("Drone") || !drone.getUUID().equals(tag.getUUID("Drone"))) {
               forceReleaseFromPersistentData(player.getServer(), player.getUUID(), tag);
            }
         }

         if (!isWithinPlayerChunkRange(drone, player)) {
            player.displayClientMessage(Component.translatable("message.fullfud.fpv.out_of_range"), true);
            return false;
         } else if (!hasLinkedGoggles(drone, player)) {
            player.displayClientMessage(Component.translatable("message.fullfud.fpv.need_goggles"), true);
            return false;
         } else {
            drone.getEntityData().set(FpvDroneEntity.DATA_CONTROLLER, Optional.of(player.getUUID()));
            drone.controlTimeoutTicks = 40;
            drone.session = new FpvDroneRemoteControl.ControlSession(
               player.level().dimension(), player.position(), player.getYRot(), player.getXRot(), player.gameMode.getGameModeForPlayer()
            );
            drone.syncRemoteActiveState();
            writeRemoteTag(drone, player);
            RemoteControlFailsafe.restoreLegacyRemotePlayerState(player);
            RemotePlayerProtection.touch(player, drone, 16.0);
            setViewPoint(player, drone);
            syncRemoteController(drone, player);
            drone.lastSentViewCenter = null;
            syncViewCenter(drone, player);
            return true;
         }
      }
   }

   private static boolean isWithinPlayerChunkRange(FpvDroneEntity drone, ServerPlayer player) {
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

   static ServerPlayer resolvePlayer(FpvDroneEntity drone, UUID playerId) {
      if (playerId == null) {
         return null;
      } else {
         return drone.level() instanceof ServerLevel serverLevel ? serverLevel.getServer().getPlayerList().getPlayer(playerId) : null;
      }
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

   static void syncViewCenter(FpvDroneEntity drone, ServerPlayer player) {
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

   private static void resetViewCenter(FpvDroneEntity drone, ServerPlayer player) {
      if (player != null) {
         ChunkPos chunkPos = player.chunkPosition();
         player.connection.send(new ClientboundSetChunkCacheCenterPacket(chunkPos.x, chunkPos.z));
         drone.lastSentViewCenter = null;
         RemoteControlFailsafe.forceChunkTracking(player);
         RemoteControlFailsafe.forceChunkRefresh(player);
         RemoteControlFailsafe.resetViewpointChunksToPlayer(player);
      }
   }

   static void syncRemoteController(FpvDroneEntity drone, ServerPlayer player) {
      if (player != null) {
         RemotePlayerProtection.touch(player, drone, 16.0);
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

   static void restoreRemoteController(FpvDroneEntity drone, ServerPlayer player, FpvDroneRemoteControl.ControlSession controlSession) {
      if (player != null && controlSession != null) {
         clearViewPoint(player);
         RemoteControlFailsafe.restoreLegacyRemotePlayerState(player);
         RemotePlayerProtection.clear(player);
         MinecraftServer server = player.getServer();
         ServerLevel targetLevel = server != null ? server.getLevel(controlSession.dimension()) : player.serverLevel();
         if (targetLevel != null) {
            ChunkPos chunkPos = new ChunkPos(BlockPos.containing(controlSession.origin()));
            targetLevel.getChunkSource().addRegionTicket(TicketType.POST_TELEPORT, chunkPos, 1, player.getId());
            Vec3 origin = controlSession.origin();
            player.teleportTo(targetLevel, origin.x, origin.y, origin.z, controlSession.yaw(), controlSession.pitch());
            player.fallDistance = 0.0F;
         }

         resetViewCenter(drone, player);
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
               ChunkPos chunkPos = new ChunkPos(BlockPos.containing(x, y, z));
               targetLevel.getChunkSource().addRegionTicket(TicketType.POST_TELEPORT, chunkPos, 1, player.getId());
               player.teleportTo(targetLevel, x, y, z, yaw, pitch);
               player.fallDistance = 0.0F;
            }
         }

         ChunkPos chunkPos = player.chunkPosition();
         player.connection.send(new ClientboundSetChunkCacheCenterPacket(chunkPos.x, chunkPos.z));
         RemoteControlFailsafe.forceChunkTracking(player);
         RemoteControlFailsafe.forceChunkRefresh(player);
         RemoteControlFailsafe.resetViewpointChunksToPlayer(player);
      }
   }

   private static void writeRemoteTag(FpvDroneEntity drone, ServerPlayer player) {
      FpvDroneRemoteControl.ControlSession session = drone.session;
      if (player != null && session != null) {
         CompoundTag tag = new CompoundTag();
         tag.putUUID("Drone", drone.getUUID());
         tag.putString("OriginDim", session.dimension.location().toString());
         tag.putDouble("OriginX", session.origin.x);
         tag.putDouble("OriginY", session.origin.y);
         tag.putDouble("OriginZ", session.origin.z);
         tag.putFloat("OriginYaw", session.yaw);
         tag.putFloat("OriginPitch", session.pitch);
         if (session.gameType != null) {
            tag.putInt("OriginGM", session.gameType.getId());
         }

         player.getPersistentData().put("fullfud_fpv_remote", tag);
      }
   }

   static void clearRemoteTag(ServerPlayer player) {
      if (player != null) {
         CompoundTag root = player.getPersistentData();
         root.remove("fullfud_fpv_remote");
      }
   }

   static void forceReleaseFromPersistentData(MinecraftServer server, UUID playerId, CompoundTag tag) {
      if (server != null && playerId != null && tag != null && tag.hasUUID("Drone")) {
         UUID droneId = tag.getUUID("Drone");

         for (ServerLevel level : server.getAllLevels()) {
            if (level.getEntity(droneId) instanceof FpvDroneEntity drone) {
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

   static boolean isRemoteControlActive(MinecraftServer server, UUID playerId, CompoundTag tag) {
      if (server != null && playerId != null && tag != null && tag.hasUUID("Drone")) {
         UUID droneId = tag.getUUID("Drone");

         for (ServerLevel level : server.getAllLevels()) {
            if (level.getEntity(droneId) instanceof FpvDroneEntity drone) {
               return playerId.equals(drone.getControllerId()) && drone.session != null;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   static boolean hasLinkedGoggles(FpvDroneEntity drone, ServerPlayer player) {
      ItemStack head = player.getItemBySlot(EquipmentSlot.HEAD);
      return !(head.getItem() instanceof FpvGogglesItem) ? false : FpvGogglesItem.getLinked(head).filter(id -> id.equals(drone.getUUID())).isPresent();
   }

   private static boolean tryRestoreRemoteTag(FpvDroneEntity drone, ServerPlayer sender) {
      if (sender == null || !drone.isController(sender)) {
         return false;
      } else if (drone.session == null) {
         return false;
      } else {
         writeRemoteTag(drone, sender);
         return true;
      }
   }

   static void updateControllerBinding(FpvDroneEntity drone) {
      ServerPlayer player = drone.getController();
      if (player != null) {
         if (!hasLinkedGoggles(drone, player)) {
            drone.endRemoteControl(player);
         }
      }
   }

   static void ensureChunkTicket(FpvDroneEntity drone) {
      if (drone.level() instanceof ServerLevel serverLevel) {
         int radius = ((Optional)drone.getEntityData().get(FpvDroneEntity.DATA_CONTROLLER)).isPresent() ? Mth.clamp(drone.getDistance() + 1, 3, 8) : 2;
         ChunkLoadManager.ensureChunksLoaded(serverLevel, drone.getId(), drone.chunkPosition(), radius);
      }
   }

   static void releaseChunkTicket(FpvDroneEntity drone) {
      if (drone.level() instanceof ServerLevel serverLevel) {
         ChunkLoadManager.releaseChunks(serverLevel, drone.getId());
      }
   }

   record ControlSession(ResourceKey<Level> dimension, Vec3 origin, float yaw, float pitch, GameType gameType) {
   }
}
