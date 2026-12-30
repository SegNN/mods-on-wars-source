package com.flpv.inbound.client.nuclear;

import com.flpv.inbound.client.far.FarBlasts;
import com.flpv.inbound.client.fx.Effects;
import com.flpv.inbound.client.fx.particle.Fx;
import com.flpv.inbound.client.fx.smoke.Puffs;
import com.flpv.inbound.client.fx.smoke.SmokeGrid;
import com.flpv.inbound.grid.Districts;
import com.flpv.inbound.grid.GridLights;
import com.flpv.inbound.grid.Outage;
import com.flpv.inbound.nuclear.Detonation;
import com.flpv.inbound.nuclear.flash.FlashChar;
import com.flpv.inbound.nuclear.model.Fragility;
import com.flpv.inbound.nuclear.world.ThermalShadow;
import com.flpv.inbound.util.Palettes;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class FlashAftermath {
   static final int MAX_ARCS = 48;
   static final int SECTIONS_PER_TICK = 48;
   static final int ARC_WINDOW = 50;
   private static final int ARC = 14477567;
   private static final int ARC_EDGE = 5930239;
   private static final int BOLT_SEGMENTS = 5;
   private static final int BOLT_DOTS = 3;
   static final double SMOKE_RANGE = 128.0;
   static final double SMOKE_Q = 5.0;
   static final double SMOKE_BETA = 0.6;
   private static volatile int lastArcs = -1;
   private static volatile int puffs;
   static final int SMOKE_PROBES = 384;
   static final int SMOKE_PER_TICK = 24;
   static final double ABSORB = 0.7;
   static final double GASIFY = 1800000.0;
   static final double SMOKE_YIELD = 0.05;
   static final double SMOKE_K = 4400.0;
   static final double TO_AIR = 0.1;
   static final double SMOKE_K_GAS = 600.0;
   static final double CAL_CM2 = 41868.0;

   private FlashAftermath() {
   }

   public static String describe() {
      return "emp arcs " + lastArcs + ", scorch smoke " + puffs + " puffs";
   }

   static void detonation(Detonation var0, double var1) {
      ClientLevel var3 = Minecraft.getInstance().level;
      if (var3 != null) {
         lastArcs = 0;
         puffs = 0;
         if (var1 > 0.0) {
            Effects.add(new FlashAftermath.Emp(var0, var1, var3));
         }

         Effects.add(new FlashAftermath.Smoke(var0));
      }
   }

   private static boolean lit(BlockState var0) {
      return GridLights.isLit(var0) && var0.getRenderShape() == RenderShape.MODEL;
   }

   private static boolean lamp(BlockState var0) {
      return (GridLights.isLit(var0) || GridLights.isUnlit(var0)) && var0.getRenderShape() == RenderShape.MODEL;
   }

   private static final class Arc {
      final BlockPos pos;
      final int[] strikes;
      final float[] strength;

      Arc(BlockPos var1, int[] var2, float[] var3) {
         this.pos = var1;
         this.strikes = var2;
         this.strength = var3;
      }
   }

   private static final class Emp implements Effects.Effect {
      private final Detonation d;
      private final RandomSource rnd;
      private final List<long[]> sections = new ArrayList<>();
      private final List<FlashAftermath.Arc> arcs = new ArrayList<>();
      private int next;

      Emp(Detonation var1, double var2, ClientLevel var4) {
         this.d = var1;
         this.rnd = RandomSource.create(var1.seed() ^ 24301L);
         Vec3 var5 = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
         int var6 = Minecraft.getInstance().options.getEffectiveRenderDistance();
         int var7 = Mth.floor(var5.x) >> 4;
         int var8 = Mth.floor(var5.z) >> 4;

         for (int var9 = var8 - var6; var9 <= var8 + var6; var9++) {
            for (int var10 = var7 - var6; var10 <= var7 + var6; var10++) {
               if (Outage.covers(var1.burst().x, var1.burst().z, var2, Districts.of(var10, var9))) {
                  LevelChunk var11 = var4.getChunkSource().getChunkNow(var10, var9);
                  if (var11 != null) {
                     LevelChunkSection[] var12 = var11.getSections();

                     for (int var13 = 0; var13 < var12.length; var13++) {
                        if (!var12[var13].hasOnlyAir() && var12[var13].getStates().maybeHas(FlashAftermath::lit)) {
                           this.sections.add(new long[]{var10, var13, var9});
                        }
                     }
                  }
               }
            }
         }

         this.sections.sort(Comparator.comparingDouble(var1x -> Math.hypot((var1x[0] << 4) + 8L - var5.x, (var1x[2] << 4) + 8L - var5.z)));
      }

      @Override
      public boolean tick(ClientLevel var1, int var2) {
         boolean var3 = this.next < this.sections.size() && this.arcs.size() < 48 && var2 < 50;
         if (var3) {
            this.scan(var1, var2);
         }

         boolean var4 = var3;

         for (FlashAftermath.Arc var6 : this.arcs) {
            for (int var7 = 0; var7 < var6.strikes.length; var7++) {
               if (var6.strikes[var7] == var2 && FlashAftermath.lamp(var1.getBlockState(var6.pos))) {
                  this.arc(var1, var6, var6.strength[var7]);
               }

               if (var6.strikes[var7] > var2) {
                  var4 = true;
               }
            }
         }

         return var4;
      }

      private void scan(ClientLevel var1, int var2) {
         ArrayList<BlockPos> var3 = new ArrayList<>();

         for (int var4 = 0; var4 < 48 && this.next < this.sections.size(); var4++) {
            long[] var5 = this.sections.get(this.next++);
            LevelChunk var6 = var1.getChunkSource().getChunkNow((int)var5[0], (int)var5[2]);
            if (var6 != null) {
               LevelChunkSection var7 = var6.getSections()[(int)var5[1]];
               if (Palettes.contains(var7.getStates(), FlashAftermath::lit)) {
                  int var8 = var6.getMinBuildHeight() + ((int)var5[1] << 4);

                  for (int var9 = 0; var9 < 16; var9++) {
                     for (int var10 = 0; var10 < 16; var10++) {
                        for (int var11 = 0; var11 < 16; var11++) {
                           if (FlashAftermath.lit(var7.getBlockState(var11, var9, var10))) {
                              var3.add(new BlockPos(((int)var5[0] << 4) + var11, var8 + var9, ((int)var5[2] << 4) + var10));
                           }
                        }
                     }
                  }
               }
            }
         }

         Vec3 var12 = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
         var3.sort(Comparator.comparingDouble(var1x -> var1x.distToCenterSqr(var12)));

         for (BlockPos var14 : var3) {
            if (this.arcs.size() >= 48) {
               break;
            }

            FlashAftermath.Arc var15 = this.schedule(var14, var2);
            if (var15 != null) {
               this.arcs.add(var15);
            }
         }

         FlashAftermath.lastArcs = this.arcs.size();
      }

      @Nullable
      private FlashAftermath.Arc schedule(BlockPos var1, int var2) {
         int var3 = (int)this.d.arrivalTicks(Math.hypot(var1.getX() + 0.5 - this.d.burst().x, var1.getZ() + 0.5 - this.d.burst().z));
         int var4 = Math.min(var3, 50);
         if (var2 >= var4) {
            return null;
         } else {
            float var5 = this.rnd.nextFloat();
            int var6 = var2 + (int)(var5 * var5 * (var4 - var2));
            int var7 = this.rnd.nextFloat() < 0.4F ? var6 + 8 + this.rnd.nextInt(16) : -1;
            int var8 = 2 + this.rnd.nextInt(3);
            int var9 = var7 < 0 ? 0 : 1 + this.rnd.nextInt(2);
            IntArrayList var10 = new IntArrayList(var8 + var9);
            FloatArrayList var11 = new FloatArrayList(var8 + var9);
            int var12 = 0;

            for (int var13 = var6; var12 < var8 + var9; var12++) {
               boolean var14 = var12 >= var8;
               var13 = var12 == 0 ? var6 : (var12 == var8 ? var7 : var13 + 1 + this.rnd.nextInt(3));
               float var15 = (var14 ? 0.6F : 1.0F) * (var12 != 0 && var12 != var8 ? 0.55F + 0.35F * this.rnd.nextFloat() : 1.0F);
               if (var13 < var3) {
                  var10.add(var13);
                  var11.add(var15);
               }
            }

            return new FlashAftermath.Arc(var1, var10.toIntArray(), var11.toFloatArray());
         }
      }

      private void arc(ClientLevel var1, FlashAftermath.Arc var2, float var3) {
         Vec3 var4 = Vec3.atCenterOf(var2.pos).add(this.rnd.nextGaussian() * 0.15, 0.2 + this.rnd.nextGaussian() * 0.1, this.rnd.nextGaussian() * 0.15);
         Fx.flash().smooth().color(14477567, 5930239).size(1.4F * var3, 2.6F * var3).life(2 + this.rnd.nextInt(2)).spawn(var1, var4);
         Fx.flash().smooth().color(16777215, 14477567).size(0.5F, 0.9F).life(2).spawn(var1, var4);
         double var5 = this.rnd.nextDouble() * Math.PI * 2.0;
         double var7 = Math.cos(var5) * 0.24;
         double var9 = Math.sin(var5) * 0.24;
         Vec3 var11 = var4;

         for (int var12 = 0; var12 < 5; var12++) {
            Vec3 var13 = var11.add(var7 + this.rnd.nextGaussian() * 0.09, -0.14 + this.rnd.nextGaussian() * 0.09, var9 + this.rnd.nextGaussian() * 0.09);

            for (int var14 = 0; var14 < 3; var14++) {
               Fx.spark().color(16777215, 10466559).size(0.11F * var3, 0.07F).life(2).spawn(var1, var11.lerp(var13, var14 / 3.0));
            }

            var11 = var13;
         }

         int var15 = (int)(6.0F * var3);

         for (int var16 = 0; var16 < var15; var16++) {
            Fx.spark()
               .color(16777215, 8429823)
               .vel(this.rnd.nextGaussian() * 0.18, 0.05 + this.rnd.nextDouble() * 0.25, this.rnd.nextGaussian() * 0.18)
               .life(8 + this.rnd.nextInt(14))
               .gravity(0.05F)
               .spawn(var1, var4);
         }
      }
   }

   private static final class Smoke implements Effects.Effect {
      private final Detonation d;
      private final RandomSource rnd;
      private final double reach;
      private Puffs smoke;
      private int probed;

      Smoke(Detonation var1) {
         this.d = var1;
         this.rnd = RandomSource.create(var1.seed() ^ 340094L);
         double var2 = 0.0;
         double var4 = Math.max(1.0, var1.ruinRadius());

         for (int var6 = 0; var6 < 30; var6++) {
            double var7 = (var2 + var4) / 2.0;
            if (Fragility.possible(var1.fluence(var1.burst().add(var7, 0.0, 0.0)), 5.0, 0.6)) {
               var2 = var7;
            } else {
               var4 = var7;
            }
         }

         this.reach = var2;
      }

      @Override
      public boolean tick(ClientLevel var1, int var2) {
         if (!(this.reach <= 0.0) && this.probed < 384) {
            Camera var3 = Minecraft.getInstance().gameRenderer.getMainCamera();
            Vec3 var4 = var3.getPosition();
            if (this.smoke == null) {
               this.smoke = new Puffs(FarBlasts.air(var1, var4), 0.71F, 0.68F, 0.65F, this.d.seed());
               SmokeGrid.add(this.smoke);
            }

            double var5 = Math.toRadians(var3.getYRot());
            double var7 = Math.toRadians(120.0);
            double var9 = 4.0;
            double var11 = var9 + 128.0;
            double var13 = 0.5 * var7 * (var11 * var11 - var9 * var9) / 384.0;
            double var15 = SmokeGrid.seconds(0.0F);
            MutableBlockPos var17 = new MutableBlockPos();

            for (int var18 = 0; var18 < 24 && this.probed < 384; this.probed++) {
               double var19 = var5 + (this.rnd.nextDouble() - 0.5) * var7;
               double var21 = Math.sqrt(var9 * var9 + this.rnd.nextDouble() * (var11 * var11 - var9 * var9));
               int var23 = Mth.floor(var4.x - Math.sin(var19) * var21);
               int var24 = Mth.floor(var4.z + Math.cos(var19) * var21);
               double var25 = Math.hypot(var23 + 0.5 - this.d.burst().x, var24 + 0.5 - this.d.burst().z);
               double var27 = this.d.arrivalTicks(var25);
               if (!(var25 > this.reach) && !(var2 >= var27)) {
                  int var29 = var1.getHeight(Types.MOTION_BLOCKING, var23, var24) - 1;
                  if (var29 > var1.getMinBuildHeight()) {
                     Direction var30 = Direction.UP;
                     int var31 = var29;
                     if (this.rnd.nextBoolean()) {
                        var30 = Direction.getNearest(this.d.burst().x - var23 - 0.5, 0.0, this.d.burst().z - var24 - 0.5);
                        var31 = var29 - this.rnd.nextInt(8);
                     }

                     BlockState var32 = var1.getBlockState(var17.set(var23, var31, var24));
                     if (burns(var32, var30)) {
                        BlockState var33 = var1.getBlockState(var17.move(var30));
                        if (var33.isAir() || var33.canBeReplaced()) {
                           double var34 = FlashChar.incidence(this.d.burst(), var23, var31, var24, var30);
                           if (!(var34 <= 0.0)) {
                              Vec3 var36 = FlashChar.front(var23, var31, var24, var30);
                              double var37 = this.d.fluence(var36) * var34;
                              if (Fragility.possible(var37, 5.0, 0.6)
                                 && ThermalShadow.visible(var1, this.d.burst(), var36)
                                 && Fragility.hit(var37, 5.0, 0.6, this.rnd.nextGaussian())) {
                                 double var39 = 0.7 * var37 * 41868.0 * var13;
                                 double var41 = 0.7 * Math.max(0.0, var37 - 5.0) * 41868.0 * var13 / 1800000.0;
                                 this.smoke
                                    .add(
                                       var36.x,
                                       var36.y,
                                       var36.z,
                                       var15,
                                       0.1 * var39,
                                       600.0,
                                       0.5 * Math.sqrt(var13),
                                       0.0,
                                       0.05 * var41,
                                       4400.0,
                                       var15 + (var27 - var2) / 20.0
                                    );
                                 FlashAftermath.puffs++;
                              }
                           }
                        }
                     }
                  }
               }

               var18++;
            }

            return true;
         } else {
            if (this.smoke != null) {
               this.smoke.close();
            }

            return false;
         }
      }

      private static boolean burns(BlockState var0, Direction var1) {
         if (var0.isAir()) {
            return false;
         } else {
            return FlashChar.material(var0) != 1 && !var0.is(BlockTags.LEAVES)
               ? var1 == Direction.UP && (var0.is(Blocks.GRASS_BLOCK) || var0.is(BlockTags.REPLACEABLE_BY_TREES) || var0.is(Blocks.HAY_BLOCK))
               : true;
         }
      }
   }
}
