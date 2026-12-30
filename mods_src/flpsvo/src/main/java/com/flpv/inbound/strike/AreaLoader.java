package com.flpv.inbound.strike;

import com.flpv.inbound.util.Terrain;
import it.unimi.dsi.fastutil.longs.LongIterator;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.server.level.ChunkHolder;
import net.minecraft.server.level.ChunkLevel;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.DistanceManager;
import net.minecraft.server.level.FullChunkStatus;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;

public final class AreaLoader {
   private static final TicketType<AreaLoader.Area> LOAD = TicketType.create(
      "inbound_area_load",
      Comparator.<AreaLoader.Area, String>comparing(var0 -> var0.type().toString())
         .thenComparingInt(var0 -> System.identityHashCode(var0.type()))
         .thenComparing(AreaLoader.Area::key)
         .thenComparingInt(AreaLoader.Area::distance)
         .thenComparing(AreaLoader.Area::ticks)
         .thenComparingLong(var0 -> var0.centre().toLong())
   );
   private static final TicketType<Long> RELEASE = TicketType.create("inbound_area_release", Long::compare);
   private static final int UNLOAD_CALM = 2000;
   private static final int UNLOAD_PER_TICK = 200;
   private final Map<AreaLoader.Area, Integer> requests = new LinkedHashMap<>();
   private final Map<AreaLoader.Area, Long> releasing = new LinkedHashMap<>();
   private long released;
   private final Set<ChunkHolder> releasedLoads = new HashSet<>();
   private int credit;
   private final Map<AreaLoader.Area, Long> expiring = new LinkedHashMap<>();

   public void hold(ServerLevel var1, AreaLoader.Area var2) {
      this.hold(var1, var2, Long.MAX_VALUE);
   }

   public void hold(ServerLevel var1, AreaLoader.Area var2, long var3) {
      if (!this.requests.containsKey(var2)) {
         if (var3 != Long.MAX_VALUE) {
            this.expiring.put(var2, var3);
         }

         if (var2.ticks() && ready(var1, var2.centre(), var2.distance())) {
            var1.getChunkSource().addRegionTicket(var2.type(), var2.centre(), var2.distance(), var2.key());
            this.requests.put(var2, var2.distance());
         } else {
            distances(var1).addTicket(LOAD, var2.centre(), var2.level(), var2);
            this.requests.put(var2, -1);
            this.grow(var1, var2);
         }

         Long var5 = this.releasing.remove(var2);
         if (var5 != null) {
            distances(var1).removeTicket(RELEASE, var2.centre(), var2.level(), var5);
         }

         apply(var1);
      }
   }

   public void renew(AreaLoader.Area var1, long var2) {
      if (this.requests.containsKey(var1)) {
         this.expiring.put(var1, var2);
      }
   }

   public void release(ServerLevel var1, AreaLoader.Area var2) {
      this.expiring.remove(var2);
      Integer var3 = this.requests.remove(var2);
      if (var3 != null) {
         boolean var4;
         if (var1.getServer().isRunning() && (var2.ticks() ? var3 == var2.distance() : ready(var1, var2.centre(), var2.distance()))) {
            var4 = true;
         } else {
            var4 = false;
         }

         if (var4) {
            long var6 = this.released++;
            distances(var1).addTicket(RELEASE, var2.centre(), var2.level(), var6);
            this.releasing.put(var2, var6);
         }

         if (!var4) {
            this.retainGenerating(var1, var2);
         }

         this.removeTickets(var1, var2, var3);
         if (!this.hasOtherThan(ArrivalTickets.TYPE)) {
            this.releaseAll(var1, ArrivalTickets.TYPE);
         }

         apply(var1);
      }
   }

   boolean hasOtherThan(TicketType<?> var1) {
      for (AreaLoader.Area var3 : this.requests.keySet()) {
         if (var3.type() != var1) {
            return true;
         }
      }

      return false;
   }

   private void releaseAll(ServerLevel var1, TicketType<?> var2) {
      Iterator var3 = this.requests.entrySet().iterator();

      while (var3.hasNext()) {
         Entry var4 = (Entry)var3.next();
         AreaLoader.Area var5 = (AreaLoader.Area)var4.getKey();
         if (var5.type() == var2) {
            this.retainGenerating(var1, var5);
            this.removeTickets(var1, var5, (Integer)var4.getValue());
            this.expiring.remove(var5);
            var3.remove();
         }
      }

      Iterator var7 = this.releasing.entrySet().iterator();

      while (var7.hasNext()) {
         Entry var8 = (Entry)var7.next();
         AreaLoader.Area var6 = (AreaLoader.Area)var8.getKey();
         if (var6.type() == var2) {
            distances(var1).removeTicket(RELEASE, var6.centre(), var6.level(), (Long)var8.getValue());
            var7.remove();
         }
      }
   }

   private static void apply(ServerLevel var0) {
      if (distances(var0).runAllUpdates(var0.getChunkSource().chunkMap)) {
         var0.getChunkSource().clearCache();
      }
   }

   public void releaseAll(ServerLevel var1) {
      this.requests.forEach((var2, var3) -> {
         this.retainGenerating(var1, var2);
         this.removeTickets(var1, var2, var3);
      });
      this.requests.clear();
      this.expiring.clear();
      this.releasing.forEach((var1x, var2) -> distances(var1).removeTicket(RELEASE, var1x.centre(), var1x.level(), var2));
      this.releasing.clear();
   }

   private void removeTickets(ServerLevel var1, AreaLoader.Area var2, int var3) {
      if (var3 >= 0) {
         var1.getChunkSource().removeRegionTicket(var2.type(), var2.centre(), var3, var2.key());
      }

      if (var3 < var2.distance()) {
         distances(var1).removeTicket(LOAD, var2.centre(), var2.level(), var2);
      }
   }

   public int releasing() {
      return this.releasing.size();
   }

   public String describe() {
      StringBuilder var1 = new StringBuilder("held ").append(this.requests.size()).append(':');
      this.requests.forEach((var2, var3) -> {
         var1.append(' ').append(var2.type()).append(' ').append(var2.centre()).append(" d").append(var2.distance()).append('/').append(var3);
         if (!var2.ticks()) {
            var1.append(" no tick");
         }

         Long var4 = this.expiring.get(var2);
         if (var4 != null) {
            var1.append(" until ").append(var4);
         }

         var1.append(';');
      });
      var1.append(" releasing ").append(this.releasing.size()).append(':');
      this.releasing.keySet().forEach(var1x -> var1.append(' ').append(var1x.type()).append(' ').append(var1x.centre()).append(';'));
      return var1.toString();
   }

   public int size() {
      return this.requests.size();
   }

   public boolean holds(AreaLoader.Area var1) {
      return this.requests.containsKey(var1);
   }

   public int count(TicketType<?> var1, UUID var2) {
      return (int)this.requests.keySet().stream().filter(var2x -> var2x.type() == var1 && var2x.key().equals(var2)).count();
   }

   public int count(TicketType<?> var1, UUID var2, boolean var3) {
      return (int)this.requests.keySet().stream().filter(var3x -> var3x.type() == var1 && var3x.key().equals(var2) && var3x.ticks() == var3).count();
   }

   public int inFlight(ServerLevel var1) {
      for (AreaLoader.Area var3 : this.requests.keySet()) {
         this.retainGenerating(var1, var3);
      }

      this.releasedLoads.removeIf(var0 -> true);
      return this.releasedLoads.size();
   }

   private void retainGenerating(ServerLevel var1, AreaLoader.Area var2) {
      ChunkMap var3 = var1.getChunkSource().chunkMap;
      int var4 = var2.distance() + 0;

      for (int var5 = var2.centre().x - var4; var5 <= var2.centre().x + var4; var5++) {
         for (int var6 = var2.centre().z - var4; var6 <= var2.centre().z + var4; var6++) {
            ChunkHolder var7 = var3.getUpdatingChunkIfPresent(ChunkPos.asLong(var5, var6));
            if (var7 != null) {
            }
         }
      }
   }

   void tick(ServerLevel var1) {
      this.releasedLoads.removeIf(var0 -> true);
      long var2 = var1.getGameTime();
      if (!this.expiring.isEmpty()) {
         for (AreaLoader.Area var5 : this.expiring.entrySet().stream().filter(var2x -> var2x.getValue() <= var2).map(Entry::getKey).toList()) {
            this.release(var1, var5);
         }
      }

      for (AreaLoader.Area var7 : this.requests.keySet()) {
         this.grow(var1, var7);
      }

      this.drainReleases(var1);
      apply(var1);
   }

   private void drainReleases(ServerLevel var1) {
      this.credit = Math.min(this.credit + 200, 200);
      if (!this.releasing.isEmpty()) {
         ServerChunkCache var2 = var1.getChunkSource();
         ChunkMap var3 = var2.chunkMap;
         int var4 = generating(var3);

         for (int var5 = this.releasing.size(); var5 > 0 && !this.releasing.isEmpty(); var5--) {
            Entry var6 = this.releasing.entrySet().iterator().next();
            AreaLoader.Area var7 = (AreaLoader.Area)var6.getKey();
            int var8 = var3.toDrop.size() + var3.pendingUnloads.size() - var4;
            boolean var9 = var8 + holders(var7) <= 2000;
            if (!var9 && (this.credit <= 0 || var8 >= 2200 || var3.toDrop.size() >= 2000)) {
               return;
            }

            int var10 = var3.toDrop.size();
            this.releasing.remove(var7);
            distances(var1).removeTicket(RELEASE, var7.centre(), var7.level(), (Long)var6.getValue());
            var2.runDistanceManagerUpdates();
            if (!var9) {
               this.credit = this.credit - Math.max(0, var3.toDrop.size() - var10);
            }
         }

         return;
      }
   }

   public static int unloading(ChunkMap var0) {
      return var0.toDrop.size() + var0.pendingUnloads.size() - generating(var0);
   }

   private static int generating(ChunkMap var0) {
      byte var1 = 0;
      LongIterator var2 = var0.toDrop.iterator();

      while (var2.hasNext()) {
         ChunkHolder var3 = var0.getVisibleChunkIfPresent(var2.nextLong());
         if (var3 != null) {
         }
      }

      return var1;
   }

   static int holders(AreaLoader.Area var0) {
      int var1 = 2 * (var0.distance() + 0) + 1;
      return var1 * var1;
   }

   private static DistanceManager distances(ServerLevel var0) {
      return var0.getChunkSource().chunkMap.getDistanceManager();
   }

   private void grow(ServerLevel var1, AreaLoader.Area var2) {
      int var3 = this.requests.get(var2);
      if (var3 != var2.distance() && var2.ticks()) {
         int var4 = var3;

         while (var4 < var2.distance() && ringReady(var1, var2.centre(), var4 + 1)) {
            var4++;
         }

         if (var4 != var3 && (var4 >= 1 || var4 >= var2.distance())) {
            var1.getChunkSource().addRegionTicket(var2.type(), var2.centre(), var4, var2.key());
            if (var3 >= 0) {
               var1.getChunkSource().removeRegionTicket(var2.type(), var2.centre(), var3, var2.key());
            }

            if (var4 == var2.distance()) {
               distances(var1).removeTicket(LOAD, var2.centre(), var2.level(), var2);
            }

            this.requests.put(var2, var4);
         }
      }
   }

   private static boolean ringReady(ServerLevel var0, ChunkPos var1, int var2) {
      int var3 = -var2;

      while (var3 <= var2) {
         if (Terrain.ready(var0, var1.x + var3, var1.z - var2) && Terrain.ready(var0, var1.x + var3, var1.z + var2)) {
            if (Terrain.ready(var0, var1.x - var2, var1.z + var3) && Terrain.ready(var0, var1.x + var2, var1.z + var3)) {
               var3++;
               continue;
            }

            return false;
         }

         return false;
      }

      return true;
   }

   private static boolean ready(ServerLevel var0, ChunkPos var1, int var2) {
      for (int var3 = -var2; var3 <= var2; var3++) {
         for (int var4 = -var2; var4 <= var2; var4++) {
            if (!Terrain.ready(var0, var1.x + var3, var1.z + var4)) {
               return false;
            }
         }
      }

      return true;
   }

   public record Area(TicketType<UUID> type, ChunkPos centre, int distance, UUID key, boolean ticks) {
      public Area(TicketType<UUID> var1, ChunkPos var2, int var3, UUID var4) {
         this(var1, var2, var3, var4, true);
      }

      int level() {
         return ChunkLevel.byStatus(FullChunkStatus.FULL) - this.distance;
      }
   }
}
