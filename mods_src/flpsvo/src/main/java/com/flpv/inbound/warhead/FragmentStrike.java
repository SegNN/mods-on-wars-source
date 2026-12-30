package com.flpv.inbound.warhead;

import com.flpv.housing.FLPVHousing;
import com.flpv.inbound.compat.DhUpdates;
import com.flpv.inbound.compat.VehicleCombat;
import com.flpv.inbound.nuclear.model.BlastInjury;
import com.flpv.inbound.registry.ModDamageTypes;
import com.flpv.inbound.registry.ModTags;
import com.flpv.inbound.strike.ImpactCost;
import com.flpv.inbound.strike.StrikeWorld;
import com.flpv.inbound.util.Terrain;
import com.flpv.inbound.work.UnitQueue;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class FragmentStrike implements UnitQueue.Job {
   static final long TRACE_NANOS = 2000000L;
   static final int MIN_RAYS = 32;
   static final int BLOCK_PORTION = 64;
   static final int BODY_PORTION = 8;
   static final double BODY_FILL = 0.55;
   static final Map<Block, Block> CRACKED = Map.of(
      Blocks.STONE_BRICKS,
      Blocks.CRACKED_STONE_BRICKS,
      Blocks.DEEPSLATE_BRICKS,
      Blocks.CRACKED_DEEPSLATE_BRICKS,
      Blocks.DEEPSLATE_TILES,
      Blocks.CRACKED_DEEPSLATE_TILES,
      Blocks.POLISHED_BLACKSTONE_BRICKS,
      Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS,
      Blocks.NETHER_BRICKS,
      Blocks.CRACKED_NETHER_BRICKS
   );
   @Nullable
   private final BlastArea area;
   private final List<StagedExplosion> after;
   private final BooleanSupplier happened;
   private final FragmentModel model;
   private final Vec3 centre;
   private final Vec3 axis;
   private final long seed;
   @Nullable
   private final Entity direct;
   @Nullable
   private final Entity owner;
   private final boolean glassRule;
   private final boolean blockRule;
   private List<FragmentStrike.Body> bodies;
   private int next;
   private int bodyNext;
   private final LongOpenHashSet glass = new LongOpenHashSet();
   private final Long2ObjectOpenHashMap<BlockState> chips = new Long2ObjectOpenHashMap();
   private long[] blockList;
   private int blockNext;
   private final LongOpenHashSet touched = new LongOpenHashSet();
   private final Map<UUID, Double> hits = new HashMap<>();
   private int glassBroken;
   private int chipped;
   private boolean done;

   private FragmentStrike(
      @Nullable BlastArea var1,
      List<StagedExplosion> var2,
      BooleanSupplier var3,
      FragmentModel var4,
      Vec3 var5,
      Vec3 var6,
      long var7,
      @Nullable Entity var9,
      @Nullable Entity var10,
      boolean var11,
      boolean var12
   ) {
      this.area = var1;
      this.after = var2;
      this.happened = var3;
      this.model = var4;
      this.centre = var5;
      this.axis = var6;
      this.seed = var7;
      this.direct = var9;
      this.owner = var10;
      this.glassRule = var11;
      this.blockRule = var12;
   }

   static FragmentStrike queue(
      ServerLevel var0,
      @Nullable BlastArea var1,
      List<StagedExplosion> var2,
      BooleanSupplier var3,
      FragmentModel var4,
      Vec3 var5,
      Vec3 var6,
      long var7,
      @Nullable Entity var9,
      @Nullable Entity var10,
      boolean var11,
      boolean var12
   ) {
      FragmentStrike var13 = new FragmentStrike(var1 == null ? null : var1.retain(), var2, var3, var4, var5, var6, var7, var9, var10, var11, var12);
      StrikeWorld.get(var0).impacts().add(var0, var13);
      return var13;
   }

   @Override
   public boolean ready(ServerLevel var1) {
      return this.area == null || this.area.ready(var1);
   }

   @Override
   public boolean blocked() {
      return Warheads.pending(this.after);
   }

   @Override
   public int unitKind() {
      return ImpactCost.Kind.FRAGMENTS.ordinal();
   }

   @Override
   public boolean step(ServerLevel var1) {
      long var2 = System.nanoTime();
      int var4 = 0;
      if (this.bodies == null) {
         if (!this.happened.getAsBoolean()) {
            this.done = true;
            return false;
         }

         this.bodies = this.bodies(var1);
      } else if (this.next < this.model.traced()) {
         var4 = this.trace(var1, var2);
      } else if (this.blockList == null) {
         this.blockList = new long[this.glass.size() + this.chips.size()];
         int var5 = 0;
         LongIterator var8 = this.glass.iterator();

         while (var8.hasNext()) {
            long var6 = var8.next();
            this.blockList[var5++] = var6;
         }

         var8 = this.chips.keySet().iterator();

         while (var8.hasNext()) {
            long var9 = var8.next();
            this.blockList[var5++] = var9;
         }
      } else if (this.blockNext < this.blockList.length) {
         var4 = this.applyBlocks(var1);
      } else if (this.bodyNext < this.bodies.size()) {
         var4 = this.hurt(var1);
      }

      this.record(var1, System.nanoTime() - var2, var4);
      this.done = this.bodies != null
         && this.next >= this.model.traced()
         && this.blockList != null
         && this.blockNext >= this.blockList.length
         && this.bodyNext >= this.bodies.size();
      return !this.done;
   }

   private void record(ServerLevel var1, long var2, int var4) {
      if (this.area != null) {
         this.area.record(var1, ImpactCost.Kind.FRAGMENTS, var2, var4);
      } else {
         StrikeWorld.get(var1).impactCost().add(ImpactCost.Kind.FRAGMENTS, var2, var4);
      }
   }

   private List<FragmentStrike.Body> bodies(ServerLevel var1) {
      double var2 = this.model.reach();
      double var4 = var2 * var2;
      ArrayList var6 = new ArrayList();

      for (Entity var8 : var1.getAllEntities()) {
         if ((var8 instanceof LivingEntity || VehicleCombat.isVehicle(var8)) && var8.isAlive() && !var8.isSpectator()) {
            double var9 = var8.getBoundingBox().distanceToSqr(this.centre);
            if (!(var9 > var4)) {
               var6.add(new FragmentStrike.Body(var8, var8.getBoundingBox(), Math.sqrt(var9)));
            }
         }
      }

      return var6;
   }

   private int trace(ServerLevel var1, long var2) {
      int var4 = 0;
      int var5 = this.model.traced();
      double var6 = this.model.weight();

      while (this.next < var5 && (var4 < 32 || System.nanoTime() - var2 < 2000000L)) {
         int var8 = this.next++;
         var4++;
         final FragmentModel.Fragment var9 = this.model.fragment(this.seed, var8, this.axis);
         double var10 = var9.range();
         if (!(var10 <= 0.0)) {
            SplittableRandom var12 = new SplittableRandom(this.seed * 31L + var8);
            FragmentStrike.Body var13 = null;
            double var14 = var10;

            for (FragmentStrike.Body var17 : this.bodies) {
               if (!(var17.near > var14)) {
                  double var18 = enter(var17.box, this.centre, var9.dir(), var14);
                  if (var18 >= 0.0 && var18 < var14 && (!(var17.entity instanceof LivingEntity) || var12.nextDouble() < 0.55)) {
                     var14 = var18;
                     var13 = var17;
                  }
               }
            }

            double var20 = FragmentTrace.trace(var1, this.centre, var9.dir(), var14, new FragmentTrace.Visitor() {
               @Override
               public void glass(BlockPos var1, BlockState var2x, double var3) {
                  if (FragmentStrike.this.glassRule && var9.energyAt(var3) >= 3.0) {
                     FragmentStrike.this.glass.add(var1.asLong());
                  }
               }

               @Override
               public void stop(BlockPos var1, BlockState var2x, double var3, Vec3 var5x, Direction var6x) {
                  Block var7 = FragmentStrike.CRACKED.get(var2x.getBlock());
                  if (FragmentStrike.this.blockRule && var7 != null && FragmentModel.chips(var9.mass(), var9.speedAt(var3))) {
                     FragmentStrike.this.chips.put(var1.asLong(), var7.defaultBlockState());
                  }
               }
            });
            if (var13 != null && var20 >= var14) {
               var13.add(var9.energyAt(var14), var6);
            }
         }
      }

      return var4;
   }

   static double enter(AABB var0, Vec3 var1, Vec3 var2, double var3) {
      double var5 = 0.0;
      double var7 = var3;
      double[] var9 = new double[]{var0.minX, var0.minY, var0.minZ};
      double[] var10 = new double[]{var0.maxX, var0.maxY, var0.maxZ};
      double[] var11 = new double[]{var1.x, var1.y, var1.z};
      double[] var12 = new double[]{var2.x, var2.y, var2.z};

      for (int var13 = 0; var13 < 3; var13++) {
         if (Math.abs(var12[var13]) < 1.0E-12) {
            if (var11[var13] < var9[var13] || var11[var13] > var10[var13]) {
               return -1.0;
            }
         } else {
            double var14 = (var9[var13] - var11[var13]) / var12[var13];
            double var16 = (var10[var13] - var11[var13]) / var12[var13];
            if (var14 > var16) {
               double var18 = var14;
               var14 = var16;
               var16 = var18;
            }

            var5 = Math.max(var5, var14);
            var7 = Math.min(var7, var16);
            if (var5 > var7) {
               return -1.0;
            }
         }
      }

      return var5;
   }

   private int applyBlocks(ServerLevel var1) {
      int var2 = 0;

      for (MutableBlockPos var3 = new MutableBlockPos(); this.blockNext < this.blockList.length && var2 < 64; var2++) {
         long var4 = this.blockList[this.blockNext];
         var3.set(var4);
         int var6 = var3.getX() >> 4;
         int var7 = var3.getZ() >> 4;
         label45:
         if (Terrain.ready(var1, var6, var7)) {
            BlockState var8 = var1.getBlockState(var3);
            BlockState var9;
            if (this.glass.contains(var4)) {
               if (!var8.is(ModTags.SHATTERS)) {
                  break label45;
               }

               var9 = Blocks.AIR.defaultBlockState();
            } else {
               var9 = (BlockState)this.chips.get(var4);
               if (CRACKED.get(var8.getBlock()) != var9.getBlock()) {
                  break label45;
               }
            }

            boolean var10 = Terrain.neighbourhoodReady(var1, var6, var7);
            if (var10 || Terrain.readyAround(var1, Vec3.atCenterOf(var3), 2.0)) {
               if (!FLPVHousing.blastKeeps(var1, var3)) {
                  var1.setBlock(var3, var9, var10 ? 3 : 18);
               }

               this.touched.add(ChunkPos.asLong(var6, var7));
               if (var9.isAir()) {
                  this.glassBroken++;
               } else {
                  this.chipped++;
               }
            }
         }

         this.blockNext++;
      }

      return var2;
   }

   private int hurt(ServerLevel var1) {
      int var2 = 0;

      while (this.bodyNext < this.bodies.size() && var2 < 8) {
         FragmentStrike.Body var3 = this.bodies.get(this.bodyNext);
         if (!(var3.hits <= 0.0)) {
            var2++;
            this.hits.merge(var3.entity.getUUID(), var3.hits, Double::sum);
            if (!(var3.entity instanceof LivingEntity var4)) {
               VehicleCombat.fragments(var3.entity, var3.energy, ModDamageTypes.source(var1, ModDamageTypes.FRAGMENT, this.direct, this.owner));
            } else if (var4.isAlive() && !(var4 instanceof Player var5 && var5.getAbilities().invulnerable)) {
               double var10 = new SplittableRandom(this.seed ^ var4.getUUID().getLeastSignificantBits() ^ var4.getUUID().getMostSignificantBits())
                  .nextDouble();
               double var7 = BlastInjury.lostShare(1.0 - var3.noDeath, 1.0 - var3.noInjury, var10);
               float var9 = var7 >= 1.0 ? Float.MAX_VALUE : (float)(var7 * var4.getMaxHealth());
               if (!(var9 < 0.5F)) {
                  var4.invulnerableTime = 0;
                  var4.hurt(ModDamageTypes.source(var1, ModDamageTypes.FRAGMENT, this.direct, this.owner), var9);
               }
            }
         }

         this.bodyNext++;
      }

      return var2;
   }

   @Override
   public void end(ServerLevel var1) {
      long var2 = var1.getGameTime() + 10L;
      this.touched.forEach(var3 -> DhUpdates.mark(var1, new ChunkPos(var3), var2));
      if (this.area != null) {
         this.area.release(var1);
      }
   }

   @Override
   public String describe() {
      return "Fragments at " + Mth.floor(this.centre.x) + " " + Mth.floor(this.centre.y) + " " + Mth.floor(this.centre.z);
   }

   public boolean done() {
      return this.done;
   }

   public double hits(UUID var1) {
      return this.hits.getOrDefault(var1, 0.0);
   }

   public int glassBroken() {
      return this.glassBroken;
   }

   public int chipped() {
      return this.chipped;
   }

   private static final class Body {
      final Entity entity;
      final AABB box;
      final double near;
      double hits;
      double energy;
      double noDeath = 1.0;
      double noInjury = 1.0;

      Body(Entity var1, AABB var2, double var3) {
         this.entity = var1;
         this.box = var2;
         this.near = var3;
      }

      void add(double var1, double var3) {
         this.energy += var1 * var3;
         this.hits += var3;
         this.noDeath = this.noDeath * Math.pow(1.0 - FragmentModel.death(var1), var3);
         this.noInjury = this.noInjury * Math.pow(1.0 - FragmentModel.injury(var1), var3);
      }
   }
}
