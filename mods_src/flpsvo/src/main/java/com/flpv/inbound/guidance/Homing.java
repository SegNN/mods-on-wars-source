package com.flpv.inbound.guidance;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class Homing {
   private Homing() {
   }

   public static Vec3 turn(Vec3 var0, Vec3 var1, double var2) {
      double var4 = Mth.clamp(var0.dot(var1), -1.0, 1.0);
      double var6 = Math.toRadians(var2);
      if (Math.acos(var4) <= var6) {
         return var1;
      } else {
         Vec3 var8 = var1.subtract(var0.scale(var4));
         if (var8.lengthSqr() < 1.0E-12) {
            Vec3 var9 = Math.abs(var0.y) < 0.9 ? new Vec3(0.0, 1.0, 0.0) : new Vec3(1.0, 0.0, 0.0);
            var8 = var9.subtract(var0.scale(var9.dot(var0)));
         }

         var8 = var8.normalize();
         return var0.scale(Math.cos(var6)).add(var8.scale(Math.sin(var6))).normalize();
      }
   }

   public static double closest(Vec3 var0, Vec3 var1, Vec3 var2, Vec3 var3) {
      Vec3 var4 = var0.subtract(var2);
      Vec3 var5 = var1.subtract(var0).subtract(var3.subtract(var2));
      double var6 = var5.lengthSqr();
      return var6 < 1.0E-12 ? 0.0 : Mth.clamp(-var4.dot(var5) / var6, 0.0, 1.0);
   }

   public static double distanceAt(Vec3 var0, Vec3 var1, Vec3 var2, Vec3 var3, double var4) {
      return var0.lerp(var1, var4).distanceTo(var2.lerp(var3, var4));
   }
}
