package com.flpv.inbound.guidance;

import com.flpv.inbound.strike.WeaponSpec;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class Dive {
   private static final double YAW_GAIN = 0.4;
   private static final double MAX_LEAD_TICKS = 60.0;

   private Dive() {
   }

   public static void steer(FlightController var0, Vec3 var1, double var2, Vec3 var4, Vec3 var5, WeaponSpec.Agility var6) {
      Vec3 var7 = intercept(var1, var2, var4, var5);
      float[] var8 = FlightController.anglesTo(var1, var7);
      var0.arcPitch(var8[1], var2, var1.distanceTo(var7), var6.pitchRate(), var6.pitchAccel());
      double var9 = var7.x - var1.x;
      double var11 = var7.z - var1.z;
      double var13 = var9 * var9 + var11 * var11;
      boolean var15 = var13 > 0.25 && Math.abs(Mth.wrapDegrees(var8[0] - var0.yaw())) > 90.0F;
      if (!(var13 > 9.0) && !var15) {
         var0.settleYaw(var6.turnAccel());
      } else {
         var0.steerYaw(var8[0], 0.4, var6.turnRate(), var6.turnAccel());
      }
   }

   public static Vec3 intercept(Vec3 var0, double var1, Vec3 var3, Vec3 var4) {
      Vec3 var5 = var3.subtract(var0);
      double var6 = var4.lengthSqr() - var1 * var1;
      double var8 = 2.0 * var5.dot(var4);
      double var10 = var5.lengthSqr();
      double var12;
      if (Math.abs(var6) < 1.0E-9) {
         var12 = var8 < 0.0 ? -var10 / var8 : -1.0;
      } else {
         double var14 = var8 * var8 - 4.0 * var6 * var10;
         if (var14 < 0.0) {
            return var3;
         }

         double var16 = Math.sqrt(var14);
         double var18 = (-var8 - var16) / (2.0 * var6);
         double var20 = (-var8 + var16) / (2.0 * var6);
         double var22 = Math.min(var18, var20);
         double var24 = Math.max(var18, var20);
         var12 = var22 > 0.0 ? var22 : var24;
      }

      return !(var12 > 0.0) ? var3 : var3.add(var4.scale(Math.min(var12, 60.0)));
   }
}
