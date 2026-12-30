package com.flpv.inbound.nuclear.world;

import com.flpv.inbound.InboundConfig;
import com.flpv.inbound.compat.SubLevels;
import com.flpv.inbound.compat.VehicleCombat;
import com.flpv.inbound.compat.sable.SubLevelAccess;
import com.flpv.inbound.nuclear.Detonation;
import com.flpv.inbound.registry.ModAttachments;
import com.flpv.inbound.registry.ModDamageTypes;
import com.flpv.inbound.warhead.Warheads;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class BlastFront {
   private static final double AIRCRAFT_PSI = 3.0;
   private static final float MAX_AIRCRAFT_POWER = 60.0F;
   private final ArrayDeque<BlastFront.VehicleHit> vehicles = new ArrayDeque<>();
   private final Map<Integer, double[]> reached = new HashMap<>();
   private final Map<Integer, UUID> owners = new HashMap<>();
   private final Map<Integer, Int2ObjectMap<BlastBody.Before>> before = new HashMap<>();
   private final Map<Integer, IntSet> windy = new HashMap<>();
   private final Map<Integer, IntSet> struck = new HashMap<>();
   private final Map<Integer, IntSet> struckVehicles = new HashMap<>();
   private final LongOpenHashSet queued = new LongOpenHashSet();
   private final ArrayDeque<BlastFront.Hit> hits = new ArrayDeque<>();
   private final ArrayDeque<BlastFront.AircraftHit> aircraft = new ArrayDeque<>();

   int pending() {
      return this.hits.size() + this.aircraft.size() + this.vehicles.size();
   }

   boolean busy() {
      return !this.reached.isEmpty() || !this.hits.isEmpty() || !this.aircraft.isEmpty() || !this.vehicles.isEmpty();
   }

   void onDetonation(Detonation var1, @Nullable UUID var2) {
      if (var2 != null) {
         this.owners.put(var1.id(), var2);
      }
   }

   void advance(ServerLevel var1, List<Detonation> var2, long var3) {
      HashSet var5 = new HashSet();

      for (Detonation var7 : var2) {
         long var8 = var3 - var7.gameTime();
         double var10 = var7.blastReach();
         if (var8 >= 0L && var8 <= var7.arrivalTicks(var10) + var7.positivePhaseTicks(var10) + 2.0) {
            this.advance(var1, var7, var8);
            var5.add(var7.id());
         }
      }

      this.reached.keySet().retainAll(var5);
      this.owners.keySet().retainAll(var5);
      this.before.keySet().retainAll(var5);
      this.windy.keySet().retainAll(var5);
      this.struck.keySet().retainAll(var5);
      this.struckVehicles.keySet().retainAll(var5);
   }

   private void advance(ServerLevel var1, Detonation var2, long var3) {
      double[] var5 = this.reached.computeIfAbsent(var2.id(), var3x -> new double[]{var2.frontRadius(var3 - 1L), var2.phaseEndRadius(var3 - 1L)});
      double var6 = var2.frontRadius(var3);
      double var8 = var2.phaseEndRadius(var3);
      if (!(var6 <= var5[0]) || !(var8 <= var5[1])) {
         double var10 = Math.max(var6, var8);
         double var12 = var2.blastReach();
         ArrayList<LivingEntity> var14 = new ArrayList<>();
         IntSet var15 = this.struck.computeIfAbsent(var2.id(), var0 -> new IntOpenHashSet());

         for (LivingEntity var17 : var1.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(var2.burst(), var10 * 2.0, var10 * 2.0, var10 * 2.0))) {
            if (var17.isAlive() && !var17.isSpectator()) {
               double var18 = var17.position().distanceTo(var2.burst());
               if (var18 < var6 && var18 <= var12) {
                  if (var15.add(var17.getId())) {
                     var14.add(var17);
                  }
               } else if (var18 >= var5[1] && var18 < var8) {
                  this.suck(var1, var2, var17);
               }
            }
         }

         var14.sort(Comparator.comparingDouble(var1x -> var1x.distanceToSqr(var2.burst())));
         Int2ObjectMap var24 = this.before.get(var2.id());

         for (LivingEntity var27 : var14) {
            BlastBody.Before var19 = var24 == null ? null : (BlastBody.Before)var24.remove(var27.getId());
            this.hits.add(new BlastFront.Hit(var2, var27, this.owners.get(var2.id()), false, var19 == null ? null : var19.drifted(var27.position())));
            this.queued.add(key(var2, var27));
         }

         this.sweepAircraft(var1, var2, var5[0], var6);
         IntSet var26 = this.struckVehicles.computeIfAbsent(var2.id(), var0 -> new IntOpenHashSet());
         double var28 = var2.frontRadius(var3 - 2L);

         for (Entity var21 : var1.getEntities((Entity)null, AABB.ofSize(var2.burst(), var6 * 2.0, var6 * 2.0, var6 * 2.0))) {
            if (var21.isAlive() && !var26.contains(var21.getId()) && VehicleCombat.isVehicle(var21)) {
               double var22 = var21.getBoundingBox().getCenter().distanceTo(var2.burst());
               if (var22 < var6
                  && var22 <= var12
                  && (var22 >= var5[0] || var22 >= var28 && VehicleCombat.presentAtBlast(var21, var2.gameTime()))
                  && var26.add(var21.getId())) {
                  this.vehicles.add(new BlastFront.VehicleHit(var2, var21, this.owners.get(var2.id())));
               }
            }
         }

         var5[0] = Math.max(var5[0], var6);
         var5[1] = Math.max(var5[1], var8);
      }
   }

   void work(ServerLevel var1, WorkClock var2) {
      while (!this.vehicles.isEmpty() && var2.canStart()) {
         long var3 = var2.begin();
         BlastFront.VehicleHit var5 = this.vehicles.removeFirst();
         Entity var6 = var5.owner() == null ? null : var1.getEntity(var5.owner());
         VehicleCombat.wave(var1, var5.entity(), BlastBody.of(var5.detonation()), ModDamageTypes.source(var1, ModDamageTypes.NUCLEAR_BLAST, (Entity)null, var6));
         var2.end(var3);
      }

      while (!this.aircraft.isEmpty() && var2.canStart()) {
         long var11 = var2.begin();
         blast(var1, this.aircraft.removeFirst());
         var2.end(var11);
      }

      while (!this.hits.isEmpty() && var2.canStart()) {
         BlastFront.Hit var12 = this.hits.removeFirst();
         if (!var12.buried()) {
            this.queued.remove(key(var12.d(), var12.entity()));
         }

         LivingEntity var4 = var12.entity();
         if (var4.isAlive() && !var4.isSpectator()) {
            long var13 = var2.begin();
            Player var7 = var12.owner() == null ? null : var1.getPlayerByUUID(var12.owner());
            if (var12.buried()) {
               BlastBody.bury(var1, var12.d(), var4, var7);
            } else if (!ModAttachments.get(var4, ModAttachments.NUKE_SEEN).blasted(var12.d().id())) {
               ModAttachments.set(var4, ModAttachments.NUKE_SEEN, ModAttachments.get(var4, ModAttachments.NUKE_SEEN).withBlast(var12.d().id()));
               Int2ObjectMap var8 = this.before.get(var12.d().id());
               BlastBody.Before var9 = var12.before() == null && var8 != null ? (BlastBody.Before)var8.remove(var4.getId()) : null;
               BlastBody.Before var10 = var12.before() != null ? var12.before() : (var9 == null ? null : var9.drifted(var4.position()));
               if (BlastBody.hit(var1, var12.d(), var4, var7, var10)) {
                  this.windy.computeIfAbsent(var12.d().id(), var0 -> new IntOpenHashSet()).add(var4.getId());
               }
            }

            var2.end(var13);
         }
      }
   }

   void remember(ServerLevel var1, Detonation var2, LevelChunk var3) {
      double[] var4 = this.reached.get(var2.id());
      if (var4 != null) {
         Int2ObjectMap var5 = this.before.computeIfAbsent(var2.id(), var0 -> new Int2ObjectOpenHashMap());
         int var6 = var3.getPos().getMinBlockX();
         int var7 = var3.getPos().getMinBlockZ();
         double var8 = 5.0;

         for (LivingEntity var11 : var1.getEntitiesOfClass(
            LivingEntity.class, new AABB(var6 - var8, var1.getMinBuildHeight(), var7 - var8, var6 + 16 + var8, var1.getMaxBuildHeight(), var7 + 16 + var8)
         )) {
            if (var11.isAlive()
               && !var11.isSpectator()
               && !var11.isPassenger()
               && !var5.containsKey(var11.getId())
               && (!(var11.position().distanceTo(var2.burst()) < var4[0]) || this.queued.contains(key(var2, var11)))
               && !(var2.overpressureKpa(var11.position()) < Detonation.HIT_KPA)) {
               var5.put(var11.getId(), BlastBody.before(var1, var2, var11));
            }
         }
      }
   }

   void bury(Detonation var1, LivingEntity var2) {
      this.hits.add(new BlastFront.Hit(var1, var2, this.owners.get(var1.id()), true, (BlastBody.Before)null));
   }

   void clear() {
      this.reached.clear();
      this.owners.clear();
      this.before.clear();
      this.windy.clear();
      this.struck.clear();
      this.struckVehicles.clear();
      this.dropHits();
   }

   void dropHits() {
      this.hits.clear();
      this.queued.clear();
      this.aircraft.clear();
      this.vehicles.clear();
   }

   private static long key(Detonation var0, LivingEntity var1) {
      return (long)var0.id() << 32 | var1.getId() & 4294967295L;
   }

   private void suck(ServerLevel var1, Detonation var2, LivingEntity var3) {
      double var4 = var2.psi(var3.position());
      if (!(var4 < 1.0)) {
         IntSet var6 = this.windy.get(var2.id());
         boolean var7 = var6 != null && var6.contains(var3.getId()) || this.queued.contains(key(var2, var3)) && BlastBody.windAt(var1, var3.getEyePosition());
         if (var7) {
            Vec3 var8 = new Vec3(var2.burst().x - var3.getX(), 0.0, var2.burst().z - var3.getZ());
            if (!(var8.lengthSqr() < 1.0E-4)) {
               var8 = var8.normalize().scale(Math.min(0.6, 0.08 * var4));
               var3.push(var8.x, 0.05, var8.z);
               var3.hurtMarked = true;
            }
         }
      }
   }

   private void sweepAircraft(ServerLevel var1, Detonation var2, double var3, double var5) {
      if (!(var5 <= var3)) {
         for (SubLevelAccess var8 : SubLevels.near(var1, var2.burst(), var5)) {
            AABB var9 = var8.boundingBox().toMojang();
            Vec3 var10 = new Vec3(
               Mth.clamp(var2.burst().x, var9.minX, var9.maxX),
               Mth.clamp(var2.burst().y, var9.minY, var9.maxY),
               Mth.clamp(var2.burst().z, var9.minZ, var9.maxZ)
            );
            double var11 = var10.distanceTo(var2.burst());
            if (!(var11 < var3) && !(var11 >= var5)) {
               double var13 = var2.psi(var10);
               if (!(var13 < 3.0)) {
                  this.aircraft.add(new BlastFront.AircraftHit(var2, var10, (float)Mth.clamp(6.0 + (var13 - 3.0) * 1.15, 6.0, 60.0)));
               }
            }
         }
      }
   }

   private static void blast(ServerLevel var0, BlastFront.AircraftHit var1) {
      boolean var2 = (Boolean)InboundConfig.SERVER.nukeBlockDamage.get();
      Warheads.whenReady(
         var0,
         var1.at(),
         Warheads.reach(var1.power()),
         var2x -> var2x.explode(
            (Entity)null,
            ModDamageTypes.source(var2x, ModDamageTypes.NUCLEAR_BLAST, (Entity)null, (Entity)null),
            new BlastFront.AircraftOnly(var2x),
            var1.at().x,
            var1.at().y,
            var1.at().z,
            var1.power(),
            false,
            var2 ? ExplosionInteraction.BLOCK : ExplosionInteraction.NONE
         )
      );
   }

   private record AircraftHit(Detonation d, Vec3 at, float power) {
   }

   private static final class AircraftOnly extends ExplosionDamageCalculator {
      private final Level level;

      AircraftOnly(Level var1) {
         this.level = var1;
      }

      public boolean shouldBlockExplode(Explosion var1, BlockGetter var2, BlockPos var3, BlockState var4, float var5) {
         return !var4.isAir() && SubLevels.isInPlot(this.level, var3.getCenter());
      }
   }

   private record Hit(Detonation d, LivingEntity entity, @Nullable UUID owner, boolean buried, @Nullable BlastBody.Before before) {
   }

   private record VehicleHit(Detonation detonation, Entity entity, @Nullable UUID owner) {
   }
}
