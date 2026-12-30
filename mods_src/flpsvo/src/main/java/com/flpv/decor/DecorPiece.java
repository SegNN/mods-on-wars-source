package com.flpv.decor;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

public final class DecorPiece {
   public static final int MIN = -16;
   public static final int MAX = 32;
   public final int id;
   public final int x;
   public final int y;
   public final int z;
   public final int yaw;
   public final int roll;
   public final DecorBlock kind;
   private final double cy;
   private final double sy;
   private final double cr;
   private final double sr;

   public DecorPiece(int var1, DecorBlock var2, int var3, int var4, int var5, int var6, int var7) {
      this.id = var1;
      this.kind = var2;
      this.x = var3;
      this.y = var4;
      this.z = var5;
      this.yaw = Math.floorMod(var6, 360);
      this.roll = Math.floorMod(var7, 360);
      this.cy = cos(this.yaw);
      this.sy = cos(this.yaw - 90);
      this.cr = cos(this.roll);
      this.sr = cos(this.roll - 90);
   }

   private static double cos(int var0) {
      int var1 = Math.floorMod(var0, 360);
      return var1 % 90 == 0 ? (var1 == 0 ? 1.0 : (var1 == 180 ? -1.0 : 0.0)) : Math.cos(Math.toRadians(var1));
   }

   public DecorPiece withId(int var1) {
      return new DecorPiece(var1, this.kind, this.x, this.y, this.z, this.yaw, this.roll);
   }

   public BlockState look() {
      return this.kind.defaultBlockState();
   }

   public boolean same(DecorPiece var1) {
      return this.kind == var1.kind && this.x == var1.x && this.y == var1.y && this.z == var1.z && this.yaw == var1.yaw && this.roll == var1.roll;
   }

   public void turn(double var1, double var3, double var5, double[] var7) {
      double var8 = var1 * this.cr - var3 * this.sr;
      var7[1] = var1 * this.sr + var3 * this.cr;
      var7[0] = var8 * this.cy - var5 * this.sy;
      var7[2] = var8 * this.sy + var5 * this.cy;
   }

   private void back(double var1, double var3, double var5, double[] var7) {
      double var8 = var1 * this.cy + var5 * this.sy;
      var7[2] = var5 * this.cy - var1 * this.sy;
      var7[0] = var8 * this.cr + var3 * this.sr;
      var7[1] = var3 * this.cr - var8 * this.sr;
   }

   public void point(double var1, double var3, double var5, double[] var7) {
      this.turn(var1 - this.kind.pivot(0), var3 - this.kind.pivot(1), var5 - this.kind.pivot(2), var7);
      var7[0] += this.x;
      var7[1] += this.y;
      var7[2] += this.z;
   }

   public void corner(int var1, double[] var2) {
      this.point(this.kind.box((var1 & 1) == 0 ? 0 : 3), this.kind.box((var1 & 2) == 0 ? 1 : 4), this.kind.box((var1 & 4) == 0 ? 2 : 5), var2);
   }

   public AABB bounds() {
      double[] var1 = new double[3];
      double[] var2 = new double[]{1.0E9, 1.0E9, 1.0E9};
      double[] var3 = new double[]{-1.0E9, -1.0E9, -1.0E9};

      for (int var4 = 0; var4 < 8; var4++) {
         this.corner(var4, var1);

         for (int var5 = 0; var5 < 3; var5++) {
            var2[var5] = Math.min(var2[var5], var1[var5]);
            var3[var5] = Math.max(var3[var5], var1[var5]);
         }
      }

      return box(var2[0], var2[1], var2[2], var3[0], var3[1], var3[2]);
   }

   public Vec3 middle(BlockPos var1) {
      double[] var2 = new double[3];
      this.point((this.kind.box(0) + this.kind.box(3)) / 2.0, (this.kind.box(1) + this.kind.box(4)) / 2.0, (this.kind.box(2) + this.kind.box(5)) / 2.0, var2);
      return new Vec3(var1.getX() + var2[0] / 16.0, var1.getY() + var2[1] / 16.0, var1.getZ() + var2[2] / 16.0);
   }

   private static AABB box(double var0, double var2, double var4, double var6, double var8, double var10) {
      return new AABB(px(var0), px(var2), px(var4), px(var6), px(var8), px(var10));
   }

   private static double px(double var0) {
      return Math.round(var0 * 256.0) / 4096.0;
   }

   public void solid(List<AABB> var1) {
      if (this.kind.solid()) {
         AABB var2 = this.bounds();
         if (this.yaw % 90 == 0) {
            var1.add(var2);
         } else {
            double[][] var3 = new double[4][3];
            int[] var4 = new int[]{0, 1, 5, 4};

            for (int var5 = 0; var5 < 4; var5++) {
               this.corner(var4[var5], var3[var5]);
            }

            for (int var17 = Mth.floor(var2.minX * 8.0) * 2; var17 < var2.maxX * 16.0; var17 += 2) {
               double var6 = var17 + 1.0;
               double var8 = 1.0E9;
               double var10 = -1.0E9;

               for (int var12 = 0; var12 < 4; var12++) {
                  double[] var13 = var3[var12];
                  double[] var14 = var3[var12 + 1 & 3];
                  if (var13[0] < var6 != var14[0] < var6) {
                     double var15 = var13[2] + (var14[2] - var13[2]) * (var6 - var13[0]) / (var14[0] - var13[0]);
                     var8 = Math.min(var8, var15);
                     var10 = Math.max(var10, var15);
                  }
               }

               long var18 = Math.round(var8);
               long var19 = Math.round(var10);
               if (var10 > var8 && var19 > var18) {
                  var1.add(new AABB(var17 / 16.0, var2.minY, var18 / 16.0, (var17 + 2) / 16.0, var2.maxY, var19 / 16.0));
               }
            }
         }
      }
   }

   public DecorPiece.Hit clip(BlockPos var1, Vec3 var2, Vec3 var3) {
      double[] var4 = new double[3];
      double[] var5 = new double[3];
      this.back(
         (var2.x - var1.getX()) * 16.0 - this.x,
         (var2.y - var1.getY()) * 16.0 - this.y,
         (var2.z - var1.getZ()) * 16.0 - this.z,
         var4
      );
      this.back((var3.x - var2.x) * 16.0, (var3.y - var2.y) * 16.0, (var3.z - var2.z) * 16.0, var5);
      double var6 = 0.0;
      double var8 = 1.0;
      int var10 = -1;

      for (int var11 = 0; var11 < 3; var11++) {
         double var12 = this.kind.box(var11) - this.kind.pivot(var11) - var4[var11];
         double var14 = this.kind.box(var11 + 3) - this.kind.pivot(var11) - var4[var11];
         if (Math.abs(var5[var11]) < 1.0E-9) {
            if (var12 > 0.0 || var14 < 0.0) {
               return null;
            }
         } else {
            double var16 = var12 / var5[var11];
            double var18 = var14 / var5[var11];
            if (Math.min(var16, var18) > var6) {
               var6 = Math.min(var16, var18);
               var10 = var11;
            }

            var8 = Math.min(var8, Math.max(var16, var18));
            if (var6 > var8) {
               return null;
            }
         }
      }

      if (var10 < 0) {
         return null;
      } else {
         double var20 = var5[var10] > 0.0 ? -1.0 : 1.0;
         this.turn(var10 == 0 ? var20 : 0.0, var10 == 1 ? var20 : 0.0, var10 == 2 ? var20 : 0.0, var4);
         Vec3 var13 = var2.add(var3.subtract(var2).scale(var6));
         return new DecorPiece.Hit(this, var13, Direction.getNearest(var4[0], var4[1], var4[2]), var13.distanceToSqr(var2));
      }
   }

   public CompoundTag save() {
      CompoundTag var1 = new CompoundTag();
      var1.putString("Kind", String.valueOf(ForgeRegistries.BLOCKS.getKey(this.kind)));
      var1.putIntArray("At", new int[]{this.id, this.x, this.y, this.z, this.yaw, this.roll});
      return var1;
   }

   public static DecorPiece load(CompoundTag var0) {
      ResourceLocation var1 = ResourceLocation.tryParse(var0.getString("Kind"));
      int[] var2 = var0.getIntArray("At");
      if (var1 != null && var2.length >= 6 && ForgeRegistries.BLOCKS.getValue(var1) instanceof DecorBlock var3) {
         for (int var5 = 1; var5 <= 3; var5++) {
            if (var2[var5] < -16 || var2[var5] > 32) {
               return null;
            }
         }

         return new DecorPiece(var2[0], var3, var2[1], var2[2], var2[3], var2[4], var2[5]);
      } else {
         return null;
      }
   }

   public record Hit(DecorPiece piece, Vec3 at, Direction face, double distance) {
   }
}
