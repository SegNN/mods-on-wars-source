package com.flpv.inbound.guidance;

import com.flpv.inbound.strike.WeaponSpec;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class BombDrop {
   public static final double DROP_BELOW = 4.0;
   public static final double REACH_PAD = 5.3;
   public static final double NOSE = 3.1;
   public static final double EDGE_REACH = 30.0;
   private static final double FIN_RATE = 7.0;
   private static final double FIN_ACCEL = 0.8;
   public static final double GROUND_ABOVE_AIM = 0.5;
   public static final float MIN_DIVE = 10.0F;
   public static final float FALL_PITCH = 60.0F;
   private static final int MAX_TICKS = 200;

   private BombDrop() {
   }

   public static boolean passed(Vec3 var0, Vec3 var1, float var2) {
      double var3 = var1.x - var0.x;
      double var5 = var1.z - var0.z;
      return var3 * var3 + var5 * var5 <= 64.0 ? false : Math.abs(Mth.wrapDegrees(FlightController.anglesTo(var0, var1)[0] - var2)) >= 90.0F;
   }

   public static double steer(FlightController var0, Vec3 var1, double var2, Vec3 var4) {
      return steer(var0, var1, var2, var4, fall());
   }

   public static double steer(FlightController var0, Vec3 var1, double var2, Vec3 var4, Ballistics.Drag var5) {
      float[] var6 = FlightController.anglesTo(var1, var4);
      double var7 = var4.x - var1.x;
      double var9 = var4.z - var1.z;
      double var11 = Math.sqrt(var7 * var7 + var9 * var9);
      boolean var13 = var6[1] >= 10.0F && !passed(var1, var4, var0.yaw());
      float var14 = Math.min(10.0F, var0.pitch());
      var0.arcPitch(var13 ? var6[1] : 60.0, var2, var1.distanceTo(var4), 7.0, 0.8);
      if (var0.pitch() < var14) {
         var0.set(var0.yaw(), var14);
      }

      if (var13 && var11 > 8.0) {
         var0.steerYaw(var6[0], 0.15, 3.0, 0.3);
      }

      double var15 = var5.at(var1.y, var2);
      return Math.max(0.0, var2 - 0.0245 * var0.forward().y - var15 * var2 * var2);
   }

   public static double pullOver(double var0) {
      return var0 / Math.toRadians(7.0);
   }

   public static Vec3 drift(Vec3 var0, Vec3 var1, double var2) {
      double var4 = Math.min(1.0, fall().coefficient() * var2);
      return var0.add(var1.subtract(var0).scale(var4));
   }

   private static Ballistics.Drag fall() {
      return WeaponSpec.BUNKER.payload().drag();
   }

   public static boolean releaseNow(Vec3 var0, Vec3 var1, Vec3 var2, double var3) {
      return releaseNow(var0, var1, var2, var3, fall());
   }

   public static boolean releaseNow(Vec3 var0, Vec3 var1, Vec3 var2, double var3, Ballistics.Drag var5) {
      double var6 = var2.x - var0.x;
      double var8 = var2.z - var0.z;
      double var10 = Math.sqrt(var6 * var6 + var8 * var8);
      double var12 = var0.y - var2.y;
      double var14 = var12 * var3;
      double var16 = Math.sqrt(var1.x * var1.x + var1.z * var1.z);
      double var18 = (var1.x * var6 + var1.z * var8) / var16;
      return (!(var10 > var14) || !(var18 > var12 + pullOver(var1.length()) + 30.0)) && !(miss(var0, var1, var2, var5) > 0.0)
         ? var10 <= var14 || miss(var0.add(var1), var1, var2, var5) > 0.0
         : false;
   }

   public static double miss(Vec3 var0, Vec3 var1, Vec3 var2) {
      return miss(var0, var1, var2, fall());
   }

   public static double miss(Vec3 var0, Vec3 var1, Vec3 var2, Ballistics.Drag var3) {
      double var4 = var2.y + 0.5;
      float[] var6 = FlightController.anglesTo(Vec3.ZERO, var1);
      FlightController var7 = new FlightController(var6[0], var6[1]);
      Vec3 var8 = var0.add(0.0, -4.0, 0.0);
      double var9 = var1.length();
      int var11 = Math.max(200, (int)Math.ceil(2.0 * var0.distanceTo(var2) / Math.max(1.0, var9)));

      for (int var12 = 0; var12 < var11; var12++) {
         var9 = steer(var7, var8, var9, var2, var3);
         if (var8.distanceTo(var2) <= var9 + 5.3) {
            return 0.0;
         }

         Vec3 var13 = var7.forward();
         Vec3 var14 = var8.add(var13.scale(1.55));
         Vec3 var15 = var8.add(var13.scale(var9 + 3.1));
         if (var15.y <= var4) {
            Vec3 var16 = var14.y <= var4 ? var14 : var14.lerp(var15, (var14.y - var4) / (var14.y - var15.y));
            return Math.sqrt(
               (var16.x - var2.x) * (var16.x - var2.x) + (var16.z - var2.z) * (var16.z - var2.z)
            );
         }

         var8 = var8.add(var13.scale(var9));
      }

      return Double.POSITIVE_INFINITY;
   }
}
