package com.flpv.inbound.nuclear.world;

import com.flpv.inbound.Inbound;
import com.flpv.inbound.compat.DhUpdates;
import com.flpv.inbound.strike.AreaLoader;
import com.flpv.inbound.strike.StrikeWorld;
import com.flpv.inbound.util.Terrain;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;

final class FarZone {
   private static final TicketType<UUID> TYPE = TicketType.<UUID>create("inbound_far_zone", Comparator.naturalOrder());
   static final int TILE_RADIUS = 2;
   static final int TILE = 5;
   static final int LOADING = 2;
   static final int HELD = 4;
   private static final int RELEASE_PER_TICK = 2;
   static final int START_VISITS = 64;
   static final int LOAD_LIMIT = 2400;
   static final int HOLD_LIMIT = 6000;
   private final LongOpenHashSet known = new LongOpenHashSet();
   private final ArrayDeque<FarZone.Tile> waiting = new ArrayDeque<>();
   private final List<FarZone.Tile> held = new ArrayList<>(4);
   private int loadLimit = 2400;
   private long taken;
   private long released;
   private long expired;
   private long dropped;
   private long loadTicks;
   private long loaded;
   private long holdTicks;
   private int loadingPeak;

   static ChunkPos tileOf(int var0, int var1) {
      return new ChunkPos(Math.floorDiv(var0, 5) * 5 + 2, Math.floorDiv(var1, 5) * 5 + 2);
   }

   void offer(long var1) {
      int var3 = ChunkPos.getX(var1);
      int var4 = ChunkPos.getZ(var1);
      this.add(tileOf(var3, var4));

      for (int var8 : new int[]{-2, 2}) {
         for (int var12 : new int[]{-2, 2}) {
            this.add(tileOf(var3 + var8, var4 + var12));
         }
      }
   }

   private void add(ChunkPos var1) {
      if (this.known.add(var1.toLong())) {
         this.waiting.add(new FarZone.Tile(var1));
      }
   }

   boolean busy() {
      return !this.held.isEmpty() || !this.waiting.isEmpty();
   }

   void loadLimit(int var1) {
      this.loadLimit = var1;
   }

   void tick(ServerLevel var1) {
      if (!this.held.isEmpty() || !this.waiting.isEmpty()) {
         long var2 = var1.getGameTime();
         ScarQueue var4 = NuclearWorld.get(var1).scars();
         int var5 = 0;
         int var6 = 0;
         Iterator var7 = this.held.iterator();

         while (var7.hasNext()) {
            FarZone.Tile var8 = (FarZone.Tile)var7.next();
            long var9 = var2 - var8.heldAt;
            if ((var8.ready || var9 <= this.loadLimit) && var9 <= 6000L) {
               if (!var8.ready && ready(var1, var8)) {
                  var8.ready = true;
                  this.loadTicks += var9;
                  this.loaded++;
               }

               if (var8.ready && var6 < 2 && finished(var1, var4, var8)) {
                  var6++;
                  this.released++;
                  this.holdTicks += var9;
                  var7.remove();
                  this.release(var1, var8);
               } else if (!var8.ready) {
                  var5++;
               }
            } else {
               Inbound.LOG
                  .warn(
                     "Far LODs: tile {} held for {} ticks ({}), released before all its chunks got ruins",
                     new Object[]{var8.centre, var9, var8.ready ? "ruins not placed" : "generation not finished"}
                  );
               this.expired++;
               var7.remove();
               this.release(var1, var8);
            }
         }

         for (int var11 = 0; var11 < 64 && !this.waiting.isEmpty() && var5 < 2 && this.held.size() < 4; var11++) {
            FarZone.Tile var12 = this.waiting.poll();
            if (!FarLods.nearPlayer(var1, var12.centre.toLong())) {
               this.known.remove(var12.centre.toLong());
               this.dropped++;
            } else {
               StrikeWorld.get(var1).areas().hold(var1, var12.area());
               var12.heldAt = var2;
               this.held.add(var12);
               this.taken++;
               var5++;
            }
         }

         this.loadingPeak = Math.max(this.loadingPeak, var5);
      }
   }

   private static boolean ready(ServerLevel var0, FarZone.Tile var1) {
      for (int var2 = -2; var2 <= 2; var2++) {
         for (int var3 = -2; var3 <= 2; var3++) {
            if (!Terrain.ready(var0, var1.centre.x + var2, var1.centre.z + var3)) {
               return false;
            }
         }
      }

      return true;
   }

   private static boolean finished(ServerLevel var0, ScarQueue var1, FarZone.Tile var2) {
      int var3 = 0;

      for (int var4 = -2; var4 <= 2; var4++) {
         for (int var5 = -2; var5 <= 2; var5++) {
            long var6 = ChunkPos.asLong(var2.centre.x + var4, var2.centre.z + var5);
            if (var1.queued(var6)) {
               if (!var1.waitsNeighbours(var6)) {
                  return false;
               }

               var3++;
            } else if (DhUpdates.pending(var0, var6)) {
               return false;
            }
         }
      }

      if (var3 > var1.tileHoldsLeft()) {
         return false;
      } else {
         if (var3 > 0) {
            for (int var8 = -2; var8 <= 2; var8++) {
               for (int var9 = -2; var9 <= 2; var9++) {
                  var1.holdForTile(var0, ChunkPos.asLong(var2.centre.x + var8, var2.centre.z + var9));
               }
            }
         }

         return true;
      }
   }

   private void release(ServerLevel var1, FarZone.Tile var2) {
      StrikeWorld.get(var1).areas().release(var1, var2.area());
      this.known.remove(var2.centre.toLong());
   }

   void clear(ServerLevel var1) {
      for (FarZone.Tile var3 : this.held) {
         StrikeWorld.get(var1).areas().release(var1, var3.area());
      }

      this.held.clear();
      this.waiting.clear();
      this.known.clear();
   }

   String summary() {
      return "tiles waiting "
         + this.waiting.size()
         + ", held "
         + this.held.size()
         + ", taken "
         + this.taken
         + ", released "
         + this.released
         + " (timed out "
         + this.expired
         + "), dropped without players "
         + this.dropped
         + "; generation avg "
         + (this.loaded == 0L ? 0L : this.loadTicks / this.loaded)
         + " ticks, until release "
         + (this.released == 0L ? 0L : this.holdTicks / this.released);
   }

   long[] stats() {
      return new long[]{this.waiting.size(), this.held.size(), this.taken, this.released, this.expired, this.dropped, this.loadingPeak};
   }

   private static final class Tile {
      final ChunkPos centre;
      boolean ready;
      long heldAt;

      Tile(ChunkPos var1) {
         this.centre = var1;
      }

      AreaLoader.Area area() {
         return new AreaLoader.Area(FarZone.TYPE, this.centre, 2, new UUID(0L, this.centre.toLong()), false);
      }
   }
}
