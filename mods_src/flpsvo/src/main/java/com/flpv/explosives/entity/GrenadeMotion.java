package com.flpv.explosives.entity;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class GrenadeMotion {
   public static final double RADIUS = 0.06;
   public static final double GRAVITY = 0.03;
   public static final double DRAG = 0.99;
   public static final double SOFTLY = 0.07;

   private GrenadeMotion() {
   }

   public static Vec3 meet(Vec3 var0, Vec3 var1, GrenadeMotion.Ground var2) {
      double var3 = -var0.dot(var1);
      if (var3 <= 0.0) {
         return var0;
      } else {
         Vec3 var5 = var0.add(var1.scale(var3));
         double var6 = var3 < 0.07 ? 0.0 : var2.bounce;
         double var8 = var5.length();
         if (var8 > 1.0E-6 && var6 > 0.0) {
            var5 = var5.scale(1.0 - Math.min(0.4, var2.grip * (1.0 + var6) * var3 / var8));
         }

         return var5.add(var1.scale(var3 * var6));
      }
   }

   public static Vec3 roll(Vec3 var0, GrenadeMotion.Ground var1) {
      double var2 = var0.length();
      double var4 = var2 - var1.roll * 0.03;
      return var4 <= 0.001 ? Vec3.ZERO : var0.scale(var4 / var2);
   }

   public static double[] sweep(Vec3 var0, Vec3 var1, AABB var2) {
      double var3 = -1.0;
      double var5 = 1.0;
      int var7 = -1;

      for (int var8 = 0; var8 < 3; var8++) {
         double var9 = var8 == 0 ? var0.x : (var8 == 1 ? var0.y : var0.z);
         double var11 = var8 == 0 ? var1.x : (var8 == 1 ? var1.y : var1.z);
         double var13 = (var8 == 0 ? var2.minX : (var8 == 1 ? var2.minY : var2.minZ)) - 0.06;
         double var15 = (var8 == 0 ? var2.maxX : (var8 == 1 ? var2.maxY : var2.maxZ)) + 0.06;
         if (Math.abs(var11) < 1.0E-9) {
            if (var9 <= var13 || var9 >= var15) {
               return null;
            }
         } else {
            double var17 = ((var11 > 0.0 ? var13 : var15) - var9) / var11;
            double var19 = ((var11 > 0.0 ? var15 : var13) - var9) / var11;
            if (var17 > var3) {
               var3 = var17;
               var7 = var8;
            }

            var5 = Math.min(var5, var19);
            if (var3 >= var5) {
               return null;
            }
         }
      }

      if (var7 >= 0 && !(var3 < 0.0) && !(var3 > 1.0)) {
         double var21 = -Math.signum(var7 == 0 ? var1.x : (var7 == 1 ? var1.y : var1.z));
         return new double[]{var3, var7 == 0 ? var21 : 0.0, var7 == 1 ? var21 : 0.0, var7 == 2 ? var21 : 0.0};
      } else {
         return null;
      }
   }

   public static Vec3 out(Vec3 var0, AABB var1) {
      double[] var2 = new double[]{
         var0.x - var1.minX + 0.06,
         var1.maxX + 0.06 - var0.x,
         var0.y - var1.minY + 0.06,
         var1.maxY + 0.06 - var0.y,
         var0.z - var1.minZ + 0.06,
         var1.maxZ + 0.06 - var0.z
      };
      int var3 = 0;

      for (int var4 = 0; var4 < 6; var4++) {
         if (var2[var4] <= 1.0E-6) {
            return Vec3.ZERO;
         }

         if (var2[var4] < var2[var3]) {
            var3 = var4;
         }
      }

      double var6 = var2[var3] + 0.001;

      return switch (var3) {
         case 0 -> new Vec3(-var6, 0.0, 0.0);
         case 1 -> new Vec3(var6, 0.0, 0.0);
         case 2 -> new Vec3(0.0, -var6, 0.0);
         case 3 -> new Vec3(0.0, var6, 0.0);
         case 4 -> new Vec3(0.0, 0.0, -var6);
         default -> new Vec3(0.0, 0.0, var6);
      };
   }

   public static enum Ground {
      SNOW(0.06, 0.9, 2.2),
      EARTH(0.24, 0.6, 0.9),
      WOOD(0.36, 0.48, 0.6),
      HARD(0.4, 0.45, 0.5),
      ICE(0.35, 0.05, 0.05),
      METAL(0.36, 0.45, 0.5),
      CABIN(0.12, 0.75, 1.3),
      GLASS(0.38, 0.4, 0.5),
      BODY(0.15, 0.9, 1.5);

      public final double bounce;
      public final double grip;
      public final double roll;

      private Ground(double var3, double var5, double var7) {
         this.bounce = var3;
         this.grip = var5;
         this.roll = var7;
      }
   }
}
