package com.flpv.inbound.warhead;

import com.flpv.inbound.Inbound;
import com.flpv.inbound.compat.DhUpdates;
import com.flpv.inbound.strike.AreaLoader;
import com.flpv.inbound.strike.ImpactCost;
import com.flpv.inbound.strike.StrikeWorld;
import com.flpv.inbound.util.Terrain;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

final class BlastArea {
   static final int SLOW_BLOCKS_LOGGED = 5;
   private static final TicketType<UUID> TYPE = TicketType.<UUID>create("inbound_blast", Comparator.naturalOrder());
   private final Vec3 centre;
   private final double reach;
   private final ChunkPos chunk;
   private final int distance;
   private final UUID key = UUID.randomUUID();
   private int holders = 1;
   private long heldAt;
   private long lastUnitAt;
   private int units;
   private long nanos;
   private long maxUnit;
   private ImpactCost.Kind maxKind = ImpactCost.Kind.RAYS;
   private final int[] done = new int[ImpactCost.Kind.values().length];
   private final long[] rayStages = new long[ExplosionStage.values().length];
   private final StagedExplosion.RayCounts rayCounts = new StagedExplosion.RayCounts();
   private final List<BlastArea.Queued> explosions = new ArrayList<>();
   private int slowBlocks;

   private BlastArea(Vec3 var1, double var2) {
      this.centre = var1;
      this.reach = var2;
      this.chunk = new ChunkPos(Mth.floor(var1.x) >> 4, Mth.floor(var1.z) >> 4);
      int var4 = this.chunk.x - (Mth.floor(var1.x - var2) >> 4);
      int var5 = (Mth.floor(var1.x + var2) >> 4) - this.chunk.x;
      int var6 = this.chunk.z - (Mth.floor(var1.z - var2) >> 4);
      int var7 = (Mth.floor(var1.z + var2) >> 4) - this.chunk.z;
      this.distance = Math.max(Math.max(var4, var5), Math.max(var6, var7));
   }

   static BlastArea hold(ServerLevel var0, Vec3 var1, double var2) {
      BlastArea var4 = new BlastArea(var1, var2);
      var4.heldAt = var0.getGameTime();
      StrikeWorld.get(var0).areas().hold(var0, var4.area());
      CraterFalls.get(var0).open(var0, var4.key, var1, var2);
      return var4;
   }

   void queued(StagedExplosion var1, long var2) {
      this.explosions.removeIf(var0 -> var0.explosion().done());
      this.explosions.add(new BlastArea.Queued(var1, var2));
   }

   boolean peersPicking(StagedExplosion var1) {
      this.explosions.removeIf(var0 -> var0.explosion().done());
      long var2 = Long.MIN_VALUE;

      for (BlastArea.Queued var5 : this.explosions) {
         if (var5.explosion() == var1) {
            var2 = var5.tick();
         }
      }

      for (BlastArea.Queued var8 : this.explosions) {
         StagedExplosion var6 = var8.explosion();
         if (var6 != var1 && var8.tick() == var2 && var6.picking() && !var6.waiting()) {
            return true;
         }
      }

      return false;
   }

   BlastArea retain() {
      if (this.holders <= 0) {
         throw new IllegalStateException("blast area already released");
      } else {
         this.holders++;
         return this;
      }
   }

   void record(ServerLevel var1, ImpactCost.Kind var2, long var3, int var5) {
      this.record(var1, StrikeWorld.get(var1).impactCost(), var2, var3, var5);
   }

   void record(ServerLevel var1, ImpactCost var2, ImpactCost.Kind var3, long var4, int var6) {
      var2.add(var3, var4, var6);
      this.units++;
      this.nanos += var4;
      int[] var7 = this.done;
      int var8 = var3.ordinal();
      var7[var8] += var6;
      if (var4 > this.maxUnit) {
         this.maxUnit = var4;
         this.maxKind = var3;
      }

      this.lastUnitAt = var1.getGameTime();
   }

   void recordStages(ServerLevel var1, long[] var2) {
      StrikeWorld.get(var1).impactCost().addRayStages(var2);

      for (int var3 = 0; var3 < var2.length; var3++) {
         this.rayStages[var3] = this.rayStages[var3] + var2[var3];
      }
   }

   void slowBlock(ServerLevel var1, BlockState var2, BlockPos var3, long var4) {
      if (this.slowBlocks++ < 5) {
         Inbound.LOG
            .warn(
               String.format(
                  Locale.ROOT,
                  "Blast: removing block %s took %.1f ms at %d %d %d (%s, block entity: %s)",
                  BuiltInRegistries.BLOCK.getKey(var2.getBlock()),
                  var4 / 1000000.0,
                  var3.getX(),
                  var3.getY(),
                  var3.getZ(),
                  var1.dimension().location(),
                  var2.hasBlockEntity() ? "yes" : "no"
               )
            );
      }
   }

   void recordCounts(StagedExplosion.RayCounts var1) {
      this.rayCounts.add(var1);
   }

   int slowBlocks() {
      return this.slowBlocks;
   }

   boolean ready(ServerLevel var1) {
      return Terrain.readyAround(var1, this.centre, this.reach);
   }

   void release(ServerLevel var1) {
      if (this.holders > 0 && --this.holders <= 0) {
         StrikeWorld.get(var1).areas().release(var1, this.area());
         CraterFalls.get(var1).close(var1, this.key);
         long var2 = var1.getGameTime();
         DhUpdates.markArea(var1, this.centre, this.reach, var2 + 10L);
         DhUpdates.markArea(var1, this.centre, this.reach, var2 + 200L);
         if (this.units > 0) {
            if (Inbound.LOG.isDebugEnabled()) {
               Inbound.LOG.debug(this.summary(var1.dimension().location().toString()));
            }

            StrikeWorld.get(var1).impactCost().strikeDone();
         }
      }
   }

   String summary(String var1) {
      StringBuilder var2 = new StringBuilder();

      for (ExplosionStage var6 : ExplosionStage.values()) {
         if (var2.length() > 0) {
            var2.append(", ");
         }

         var2.append(var6.label).append(' ').append(ms(this.rayStages[var6.ordinal()]));
      }

      return String.format(
         Locale.ROOT,
         "Strike summary (%s) at %d %d %d: units %d, explosions %d, blocks removed %d, glass %d, debris %d, over %d ticks, total %s ms, longest unit %s ms (%s); explosion steps: %s ms; rays: steps %d, in air %d, cached %d, aircraft queries %d, vanilla explosions %d; blocks over 10 ms %d",
         var1,
         Mth.floor(this.centre.x),
         Mth.floor(this.centre.y),
         Mth.floor(this.centre.z),
         this.units,
         this.done[ImpactCost.Kind.RAYS.ordinal()],
         this.done[ImpactCost.Kind.BLOCKS.ordinal()],
         this.done[ImpactCost.Kind.GLASS.ordinal()],
         this.done[ImpactCost.Kind.DEBRIS.ordinal()],
         this.lastUnitAt - this.heldAt + 1L,
         ms(this.nanos),
         ms(this.maxUnit),
         this.maxKind.label(),
         var2,
         this.rayCounts.steps,
         this.rayCounts.airSteps,
         this.rayCounts.cached,
         this.rayCounts.craftQueries,
         this.rayCounts.vanilla,
         this.slowBlocks
      );
   }

   private static String ms(long var0) {
      return String.format(Locale.ROOT, "%.1f", var0 / 1000000.0);
   }

   private AreaLoader.Area area() {
      return new AreaLoader.Area(TYPE, this.chunk, this.distance, this.key);
   }

   Vec3 centre() {
      return this.centre;
   }

   private record Queued(StagedExplosion explosion, long tick) {
   }
}
