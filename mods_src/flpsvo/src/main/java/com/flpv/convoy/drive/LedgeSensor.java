package com.flpv.convoy.drive;

import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class LedgeSensor {
   public static final double RAY_HEIGHT = 1.25;
   public static final double STEP_MAX = 1.1;
   public static final double GRADE_MAX = 0.6;
   public static final int MAX_FACES = 6;
   public static final double NONE = 1.0E9;
   private static final double ONTO = 0.35;
   private static final double BEFORE = 0.15;
   private static final double INSIDE = 0.05;
   private static final double EPS = 1.0E-4;

   private LedgeSensor() {
   }

   public static double scan(LedgeSensor.Ground var0, double var1, double var3, LedgeSensor.Reading var5) {
      double var6 = var1;
      double var8 = 0.0;
      double var10 = Double.NaN;
      double var12 = Double.NaN;

      for (int var14 = 0; var14 < 6; var14++) {
         double var15 = var6 + 1.25;
         double var17 = var0.clip(var8, var15);
         if (Double.isNaN(var17)) {
            return 1.0E9;
         }

         double var19 = var0.floorUnder(Math.max(var8, var17 - 0.15), var15);
         double var21 = var0.topOver(var17 + 0.05, var15);
         if (Double.isNaN(var19) || Double.isNaN(var21) || var21 <= var15 + 1.0E-4) {
            return var17;
         }

         double var23 = var21 - var19;
         if (var23 > 1.1) {
            return var17;
         }

         if (Double.isNaN(var10)) {
            var10 = var17;
            var12 = var19;
         } else if (var21 - var12 > 1.1 + 0.6 * (var17 - var10)) {
            return var17;
         }

         if (var17 < var5.ledge) {
            var5.ledge = var17;
            var5.rise = var23;
         }

         var6 = var21;
         var8 = var17 + 0.35;
         if (var8 >= var3) {
            return 1.0E9;
         }
      }

      return 1.0E9;
   }

   public interface Ground {
      double clip(double var1, double var3);

      double floorUnder(double var1, double var3);

      double topOver(double var1, double var3);
   }

   public static final class LevelGround implements LedgeSensor.Ground {
      private ServerLevel level;
      private double ox;
      private double oz;
      private double fx;
      private double fz;
      private double len;
      private final MutableBlockPos pos = new MutableBlockPos();

      public LedgeSensor.LevelGround at(ServerLevel var1, double var2, double var4, double var6, double var8, double var10) {
         this.level = var1;
         this.ox = var2;
         this.oz = var4;
         this.fx = var6;
         this.fz = var8;
         this.len = var10;
         return this;
      }

      @Override
      public double clip(double var1, double var3) {
         Vec3 var5 = new Vec3(this.ox + this.fx * var1, var3, this.oz + this.fz * var1);
         Vec3 var6 = new Vec3(this.ox + this.fx * this.len, var3, this.oz + this.fz * this.len);
         BlockHitResult var7 = this.level.clip(new ClipContext(var5, var6, Block.COLLIDER, Fluid.NONE, null));
         return var7.getType() == Type.MISS
            ? Double.NaN
            : var1 + Math.hypot(var7.getLocation().x - var5.x, var7.getLocation().z - var5.z);
      }

      @Override
      public double floorUnder(double var1, double var3) {
         double var5 = this.ox + this.fx * var1;
         double var7 = this.oz + this.fz * var1;
         if (!this.loaded(var5, var7)) {
            return Double.NaN;
         } else {
            double var9 = var5 - Mth.floor(var5);
            double var11 = var7 - Mth.floor(var7);
            int var13 = Mth.floor(var3);
            double var14 = Double.NaN;

            for (int var16 = var13; var16 >= var13 - 3; var16--) {
               this.pos.set(Mth.floor(var5), var16, Mth.floor(var7));
               BlockState var17 = this.level.getBlockState(this.pos);
               VoxelShape var18 = var17.getCollisionShape(this.level, this.pos);
               if (!var18.isEmpty()) {
                  for (AABB var20 : var18.toAabbs()) {
                     if (!(var9 < var20.minX - 1.0E-4)
                        && !(var9 > var20.maxX + 1.0E-4)
                        && !(var11 < var20.minZ - 1.0E-4)
                        && !(var11 > var20.maxZ + 1.0E-4)) {
                        double var21 = var16 + var20.maxY;
                        if (var21 <= var3 + 1.0E-4 && (Double.isNaN(var14) || var21 > var14)) {
                           var14 = var21;
                        }
                     }
                  }

                  if (!Double.isNaN(var14)) {
                     return var14;
                  }
               }
            }

            return var14;
         }
      }

      @Override
      public double topOver(double var1, double var3) {
         double var5 = this.ox + this.fx * var1;
         double var7 = this.oz + this.fz * var1;
         if (!this.loaded(var5, var7)) {
            return Double.NaN;
         } else {
            double var9 = var5 - Mth.floor(var5);
            double var11 = var7 - Mth.floor(var7);
            int var13 = Mth.floor(var3) - 1;
            double var14 = var3;

            for (int var16 = 0; var16 < 4; var16++) {
               boolean var17 = false;

               for (int var18 = var13; var18 <= var13 + 4; var18++) {
                  this.pos.set(Mth.floor(var5), var18, Mth.floor(var7));
                  BlockState var19 = this.level.getBlockState(this.pos);
                  VoxelShape var20 = var19.getCollisionShape(this.level, this.pos);
                  if (!var20.isEmpty()) {
                     for (AABB var22 : var20.toAabbs()) {
                        if (!(var9 < var22.minX - 1.0E-4)
                           && !(var9 > var22.maxX + 1.0E-4)
                           && !(var11 < var22.minZ - 1.0E-4)
                           && !(var11 > var22.maxZ + 1.0E-4)
                           && var18 + var22.minY <= var14 + 0.02
                           && var18 + var22.maxY > var14 + 1.0E-4) {
                           var14 = var18 + var22.maxY;
                           var17 = true;
                        }
                     }
                  }
               }

               if (!var17) {
                  break;
               }
            }

            return var14;
         }
      }

      private boolean loaded(double var1, double var3) {
         return this.level.getChunkSource().getChunkNow(Mth.floor(var1) >> 4, Mth.floor(var3) >> 4) != null;
      }
   }

   public static final class Reading {
      public double ledge = 1.0E9;
      public double rise;

      public void reset() {
         this.ledge = 1.0E9;
         this.rise = 0.0;
      }
   }
}
