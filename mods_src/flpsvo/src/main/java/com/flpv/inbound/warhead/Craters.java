package com.flpv.inbound.warhead;

import com.flpv.inbound.InboundConfig;
import com.flpv.inbound.nuclear.model.CraterModel;
import com.flpv.inbound.nuclear.model.FuelFireball;
import com.flpv.inbound.nuclear.model.PulseIgnition;
import com.flpv.inbound.nuclear.world.CraterJob;
import com.flpv.inbound.registry.ModTags;
import com.flpv.inbound.strike.ImpactCost;
import com.flpv.inbound.strike.StrikeWorld;
import com.flpv.inbound.util.Air;
import com.flpv.inbound.util.Stability;
import com.flpv.inbound.util.Terrain;
import com.flpv.inbound.work.UnitQueue;
import it.unimi.dsi.fastutil.longs.Long2BooleanOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2DoubleOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.List;
import java.util.function.BooleanSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction.Plane;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;

final class Craters {
   static final int FIREBALL_CELLS = 40000;
   static final int PORTION = 256;
   static final int THIN_SPREAD = 60;

   private Craters() {
   }

   static int dig(ServerLevel var0, Vec3 var1, double var2, GroundMaterial var4, long var5) {
      CraterModel.Soil var7 = var4.soil();
      return dig(var0, var1, CraterModel.chargeRadius(var2, var7), CraterModel.chargeDepth(var2, var7), var4, RandomSource.create(var5));
   }

   static int dig(ServerLevel var0, Vec3 var1, double var2, double var4, GroundMaterial var6) {
      return dig(var0, var1, var2, var4, var6, var0.random);
   }

   private static int dig(ServerLevel var0, Vec3 var1, final double var2, final double var4, GroundMaterial var6, RandomSource var7) {
      if (var4 <= 0.0) {
         return 0;
      } else {
         int var8 = Mth.floor(var1.x);
         int var9 = Mth.floor(var1.z);
         if (!Terrain.neighbourhoodReady(var0, var8 >> 4, var9 >> 4)) {
            return 0;
         } else {
            int var10 = Terrain.height(var0, Types.MOTION_BLOCKING_NO_LEAVES, var8, var9);
            int var11 = CraterJob.naturalSurface(var0, var8, var9, var10);
            var11 = SurfaceBlocks.excavationTop(var0, var8, var9, var11, var10, var1.y);
            if (Math.abs(var1.y - var11) > var4 + 1.0) {
               return 0;
            } else {
               double var12 = 2.0 * var2 + 1.0;
               CraterJob.Profile var14 = new CraterJob.Profile() {
                  @Override
                  public double depth(double var1) {
                     return CraterModel.bowl(var1, var2, var4);
                  }

                  @Override
                  public double rim(double var1) {
                     return CraterModel.rim(var1, var2, var4);
                  }
               };
               double var15 = var7.nextDouble() * Math.PI * 2.0;
               int var17 = Mth.ceil(var12);
               int var18 = 0;

               for (int var19 = var8 - var17; var19 <= var8 + var17; var19++) {
                  for (int var20 = var9 - var17; var20 <= var9 + var17; var20++) {
                     if (Terrain.neighbourhoodReady(var0, var19 >> 4, var20 >> 4)) {
                        CraterJob.digColumn(var0, var19, var20, var1, var12, var15, var14, var6.debris(), (BlockState)null, CraterJob.Mode.DIG, var7);
                        var18++;
                     }
                  }
               }

               return var18;
            }
         }
      }
   }

   static void ignite(ServerLevel var0, BlastArea var1, List<StagedExplosion> var2, BooleanSupplier var3, Vec3 var4, double var5) {
      if ((Boolean)InboundConfig.SERVER.fire.get() && !(FuelFireball.ballKg(var5) <= 0.0)) {
         StrikeWorld.get(var0).impacts().add(var0, new Craters.Ignition(var1.retain(), var2, var3, var4, FuelFireball.ballKg(var5)));
      }
   }

   private static double exposure(FuelFireball.Sweep var0, Vec3 var1, BlockPos var2) {
      return var0.exposure(var2.getX() + 0.5 - var1.x, var2.getY() + 0.5 - var1.y, var2.getZ() + 0.5 - var1.z);
   }

   static PulseIgnition.Fuel fuel(ServerLevel var0, BlockPos var1, BlockState var2, Direction var3) {
      if (var2.is(ModTags.PULSE_LEAVES)) {
         return PulseIgnition.Fuel.LEAVES;
      } else if (var2.is(ModTags.PULSE_PAPER)) {
         return PulseIgnition.Fuel.PAPER;
      } else if (var2.is(ModTags.PULSE_GRASS)) {
         return PulseIgnition.Fuel.GRASS;
      } else if (var2.is(ModTags.PULSE_FABRIC)) {
         return PulseIgnition.Fuel.FABRIC;
      } else if (!var2.is(BlockTags.LOGS)
         && !var2.is(BlockTags.PLANKS)
         && !var2.is(BlockTags.WOODEN_SLABS)
         && !var2.is(BlockTags.WOODEN_STAIRS)
         && !var2.is(BlockTags.WOODEN_FENCES)
         && !var2.is(BlockTags.FENCE_GATES)
         && !var2.is(BlockTags.WOODEN_DOORS)
         && !var2.is(BlockTags.WOODEN_TRAPDOORS)) {
         return var2.getFireSpreadSpeed(var0, var1, var3) >= 60 ? PulseIgnition.Fuel.GRASS : PulseIgnition.Fuel.SOLID;
      } else {
         return PulseIgnition.Fuel.SOLID;
      }
   }

   private static boolean light(ServerLevel var0, BlockPos var1, BlockState var2, BlockPos var3, BlockState var4, Direction var5) {
      if (var4.getCollisionShape(var0, var3).isEmpty() && var4.getFluidState().isEmpty()) {
         return Warheads.igniteIn(var0, var3);
      } else if (!var2.isAir()) {
         return false;
      } else {
         BlockPos var6 = var1.below();
         return var5 != Direction.DOWN && var0.getBlockState(var6).isFaceSturdy(var0, var6, Direction.UP) ? false : Warheads.igniteAt(var0, var1.immutable());
      }
   }

   private static boolean passes(ServerLevel var0, BlockPos var1, BlockState var2) {
      return var2.isAir() || var2.getCollisionShape(var0, var1).isEmpty() && var2.getFluidState().isEmpty();
   }

   static final class Ignition implements UnitQueue.Job {
      private final BlastArea area;
      private final List<StagedExplosion> after;
      private final BooleanSupplier happened;
      private final Vec3 pos;
      private final double ballKg;
      private FuelFireball.Sweep ball;
      private final Long2DoubleOpenHashMap pulse = new Long2DoubleOpenHashMap();
      private final LongOpenHashSet seen = new LongOpenHashSet();
      private final Long2BooleanOpenHashMap burns = new Long2BooleanOpenHashMap();
      private final LongOpenHashSet lit = new LongOpenHashSet();
      private final LongArrayFIFOQueue queue = new LongArrayFIFOQueue();
      private int startY;
      private final Long2IntOpenHashMap tops = new Long2IntOpenHashMap();
      private int cells;

      Ignition(BlastArea var1, List<StagedExplosion> var2, BooleanSupplier var3, Vec3 var4, double var5) {
         this.area = var1;
         this.after = var2;
         this.happened = var3;
         this.pos = var4;
         this.ballKg = var5;
      }

      @Override
      public boolean ready(ServerLevel var1) {
         return this.area.ready(var1);
      }

      @Override
      public boolean blocked() {
         return Warheads.pending(this.after);
      }

      @Override
      public int unitKind() {
         return ImpactCost.Kind.GROUND.ordinal();
      }

      @Override
      public boolean step(ServerLevel var1) {
         long var2 = System.nanoTime();
         int var4 = this.ball == null ? this.start(var1) : this.portion(var1);
         this.area.record(var1, ImpactCost.Kind.GROUND, System.nanoTime() - var2, var4);
         return !this.queue.isEmpty() && this.cells < 40000;
      }

      private int start(ServerLevel var1) {
         Air var2 = Air.of(var1);
         double var3 = Stability.alpha(var2.stability());
         double var5 = var2.wind().at(10.0, var3);
         this.ball = FuelFireball.Sweep.of(this.ballKg, 0.0, var5 * var2.wind().x(), var5 * var2.wind().z(), var3);
         BlockPos var7 = BlockPos.containing(this.pos);
         if (this.happened.getAsBoolean() && Terrain.ready(var1, var7)) {
            if (!Craters.passes(var1, var7, var1.getBlockState(var7))) {
               var7 = var7.above();
            }

            this.startY = var7.getY();
            this.seen.add(var7.asLong());
            this.pulse.put(var7.asLong(), Craters.exposure(this.ball, this.pos, var7));
            this.queue.enqueue(var7.asLong());
            return this.portion(var1);
         } else {
            return 0;
         }
      }

      private int portion(ServerLevel var1) {
         MutableBlockPos var2 = new MutableBlockPos();
         MutableBlockPos var3 = new MutableBlockPos();
         int var4 = 0;

         while (!this.queue.isEmpty() && this.cells < 40000 && var4 < 256) {
            var2.set(this.queue.dequeueLong());
            if (var1.isInWorldBounds(var2) && Terrain.ready(var1, var2)) {
               BlockState var5 = var1.getBlockState(var2);
               if (Craters.passes(var1, var2, var5)) {
                  this.cells++;
                  var4++;
                  double var6 = this.pulse.get(var2.asLong());

                  for (Direction var11 : Direction.values()) {
                     var3.setWithOffset(var2, var11);
                     if (Terrain.ready(var1, var3)) {
                        BlockState var12 = var1.getBlockState(var3);
                        if (var12.isFlammable(var1, var3, var11.getOpposite())) {
                           long var13 = var3.asLong();
                           if (!this.burns.containsKey(var13)) {
                              double var15 = PulseIgnition.share(var6, Craters.fuel(var1, var3, var12, var11.getOpposite()));
                              this.burns.put(var13, var15 > 0.0 && var1.random.nextDouble() < var15);
                           }

                           if (this.burns.get(var13) && !this.lit.contains(var13) && Craters.light(var1, var2, var5, var3.immutable(), var12, var11)) {
                              this.lit.add(var13);
                           }
                        }

                        if (this.seen.add(var3.asLong())
                           && (var3.getY() <= this.startY || var3.getY() <= this.ceiling(var1, var3.getX(), var3.getZ()))) {
                           double var17 = Craters.exposure(this.ball, this.pos, var3);
                           if (!(var17 < PulseIgnition.FLOOR)) {
                              this.pulse.put(var3.asLong(), var17);
                              this.queue.enqueue(var3.asLong());
                           }
                        }
                     }
                  }
               }
            }
         }

         return var4;
      }

      private int ceiling(ServerLevel var1, int var2, int var3) {
         long var4 = (long)var2 << 32 | var3 & 4294967295L;
         int var6 = this.tops.getOrDefault(var4, Integer.MIN_VALUE);
         if (var6 != Integer.MIN_VALUE) {
            return var6;
         } else {
            int var7 = Terrain.height(var1, Types.MOTION_BLOCKING, var2, var3);

            for (Direction var9 : Plane.HORIZONTAL) {
               var7 = Math.max(var7, Terrain.height(var1, Types.MOTION_BLOCKING, var2 + var9.getStepX(), var3 + var9.getStepZ()));
            }

            this.tops.put(var4, var7);
            return var7;
         }
      }

      @Override
      public void end(ServerLevel var1) {
         this.area.release(var1);
      }

      @Override
      public String describe() {
         return "Fuel fireball at " + Mth.floor(this.pos.x) + " " + Mth.floor(this.pos.y) + " " + Mth.floor(this.pos.z);
      }
   }
}
