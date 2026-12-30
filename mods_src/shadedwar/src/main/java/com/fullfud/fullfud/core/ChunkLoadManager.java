package com.fullfud.fullfud.core;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;

public final class ChunkLoadManager {
   private static final TicketType<Integer> DRONE_TICKET = TicketType.create("fullfud_drone", Integer::compareTo, 40);
   private static final long STALE_THRESHOLD_MS = 5000L;
   private static final Map<ChunkLoadManager.TicketKey, ChunkLoadManager.TicketData> ACTIVE_TICKETS = new ConcurrentHashMap<>();

   private ChunkLoadManager() {
   }

   public static void ensureChunksLoaded(ServerLevel level, int entityId, ChunkPos pos, int radius) {
      if (level != null && pos != null) {
         int safeRadius = Math.max(1, radius);
         ServerChunkCache chunkSource = level.getChunkSource();
         ChunkLoadManager.TicketKey key = new ChunkLoadManager.TicketKey(level, entityId);
         ChunkLoadManager.TicketData existing = ACTIVE_TICKETS.get(key);
         if (existing != null) {
            existing.lastUpdate = System.currentTimeMillis();
            if (existing.level == level && existing.pos.equals(pos) && existing.radius == safeRadius) {
               chunkSource.addRegionTicket(DRONE_TICKET, pos, safeRadius, entityId);
               return;
            }

            chunkSource.addRegionTicket(DRONE_TICKET, pos, safeRadius, entityId);
            removeTicket(existing.level, existing.pos, existing.radius, entityId);
         } else {
            chunkSource.addRegionTicket(DRONE_TICKET, pos, safeRadius, entityId);
         }

         ACTIVE_TICKETS.put(key, new ChunkLoadManager.TicketData(level, pos, safeRadius));
      }
   }

   public static void releaseChunks(ServerLevel level, int entityId) {
      ChunkLoadManager.TicketData existing = ACTIVE_TICKETS.remove(new ChunkLoadManager.TicketKey(level, entityId));
      if (existing != null) {
         removeTicket(existing.level, existing.pos, existing.radius, entityId);
      }
   }

   public static void clearLevel(ServerLevel level) {
      ACTIVE_TICKETS.entrySet().removeIf(entry -> {
         ChunkLoadManager.TicketData data = entry.getValue();
         if (data.level != level) {
            return false;
         } else {
            removeTicket(data.level, data.pos, data.radius, entry.getKey().entityId());
            return true;
         }
      });
   }

   public static void cleanupStaleTickets() {
      long now = System.currentTimeMillis();
      ACTIVE_TICKETS.entrySet().removeIf(entry -> {
         ChunkLoadManager.TicketData data = entry.getValue();
         if (now - data.lastUpdate <= 5000L) {
            return false;
         } else {
            removeTicket(data.level, data.pos, data.radius, entry.getKey().entityId());
            return true;
         }
      });
   }

   private static void removeTicket(ServerLevel level, ChunkPos pos, int radius, int entityId) {
      if (level != null && pos != null) {
         try {
            level.getChunkSource().removeRegionTicket(DRONE_TICKET, pos, radius, entityId);
         } catch (Throwable var5) {
         }
      }
   }

   private static final class TicketData {
      private final ServerLevel level;
      private final ChunkPos pos;
      private final int radius;
      private volatile long lastUpdate;

      private TicketData(ServerLevel level, ChunkPos pos, int radius) {
         this.level = level;
         this.pos = pos;
         this.radius = radius;
         this.lastUpdate = System.currentTimeMillis();
      }
   }

   private record TicketKey(ServerLevel level, int entityId) {
   }
}
