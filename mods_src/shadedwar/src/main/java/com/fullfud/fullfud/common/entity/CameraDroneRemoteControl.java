package com.fullfud.fullfud.common.entity;

import com.fullfud.fullfud.core.ChunkLoadManager;
import com.fullfud.fullfud.core.RemoteControlFailsafe;
import dev.lazurite.lattice.api.player.LatticeServerPlayer;
import dev.lazurite.lattice.api.point.ViewPoint;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetChunkCacheCenterPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;

final class CameraDroneRemoteControl {
   private static final int CHUNK_RADIUS = 2;
   private static final Map<ServerPlayer, ChunkPos> LAST_CENTER = new WeakHashMap<>();

   private CameraDroneRemoteControl() {
   }

   static boolean beginControl(CameraDroneEntity drone, ServerPlayer player) {
      if (player.level() != drone.level()) {
         return false;
      } else if (!drone.holdsLinkedRemote(player)) {
         player.displayClientMessage(Component.translatable("message.fullfud.camera_drone.need_remote"), true);
         return false;
      } else {
         LAST_CENTER.remove(player);
         setViewPoint(player, drone);
         syncPilot(drone, player);
         return true;
      }
   }

   static void endControl(CameraDroneEntity drone, ServerPlayer player) {
      if (player != null) {
         if (player instanceof LatticeServerPlayer lattice) {
            lattice.removeViewPoint();
            lattice.setCameraWithoutViewPoint(player);
            RemoteControlFailsafe.ensureLatticePlayerRegistered(player);
         } else {
            player.setCamera(player);
         }

         LAST_CENTER.remove(player);
         ChunkPos chunkPos = player.chunkPosition();
         player.connection.send(new ClientboundSetChunkCacheCenterPacket(chunkPos.x, chunkPos.z));
         RemoteControlFailsafe.forceChunkTracking(player);
         RemoteControlFailsafe.forceChunkRefresh(player);
         RemoteControlFailsafe.resetViewpointChunksToPlayer(player);
      }
   }

   static void syncPilot(CameraDroneEntity drone, ServerPlayer player) {
      if (player instanceof LatticeServerPlayer lattice && lattice.getViewPoint() != drone && drone.tickCount % 20 == 0) {
         setViewPoint(player, drone);
         RemoteControlFailsafe.forceChunkRefresh(player);
      }

      ChunkPos chunkPos = drone.chunkPosition();
      boolean moved = !chunkPos.equals(LAST_CENTER.get(player));
      if (moved) {
         player.connection.send(new ClientboundSetChunkCacheCenterPacket(chunkPos.x, chunkPos.z));
         LAST_CENTER.put(player, chunkPos);
      }

      if (moved || drone.tickCount % 20 == 0) {
         RemoteControlFailsafe.forceChunkTracking(player);
      }
   }

   private static void setViewPoint(ServerPlayer player, CameraDroneEntity drone) {
      if (player instanceof LatticeServerPlayer lattice) {
         if (drone instanceof ViewPoint viewPoint) {
            lattice.setViewPoint(viewPoint);
         }

         lattice.setCameraWithoutViewPoint(drone);
      }
   }

   static void ensureChunkTicket(CameraDroneEntity drone) {
      if (drone.level() instanceof ServerLevel serverLevel) {
         ChunkLoadManager.ensureChunksLoaded(serverLevel, drone.getId(), drone.chunkPosition(), 2);
      }
   }

   static void releaseChunkTicket(CameraDroneEntity drone) {
      if (drone.level() instanceof ServerLevel serverLevel) {
         ChunkLoadManager.releaseChunks(serverLevel, drone.getId());
      }
   }
}
