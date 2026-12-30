package com.flpv.inbound.guidance;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public record Orbit(double radius, int side) {
   private static final double CONVERGENCE = Math.toRadians(2.0);
   private static final double GAIN = 0.1;
   private static final double MAX_RATE = 4.0;
   private static final double MAX_ACCEL = 0.4;
   private static final double CAPTURE_DISTANCE = 4.0;
   private static final double CAPTURE_YAW = 15.0;
   public static final double TOLERANCE = 8.0;

   public double heading(Vec3 var1, Vec3 var2) {
      double var3 = horizontal(var1, var2);
      double var5 = FlightController.anglesTo(var1, var2)[0];
      return var5 - this.side * (90.0 - Math.toDegrees(Math.atan(CONVERGENCE * (var3 - this.radius))));
   }

   public void steer(FlightController var1, Vec3 var2, Vec3 var3, Vec3 var4, double var5) {
      double var7 = Math.max(1.0, horizontal(var2, var3));
      double var9 = this.heading(var2, var3);
      double var11 = relativeSpeed(var9, var4, var5);
      var1.trackYaw(groundCourse(var9, var4, var11), this.side * Math.toDegrees(var11 / var7), 0.1, 4.0, 0.4);
   }

   public boolean captured(Vec3 var1, Vec3 var2, Vec3 var3, double var4, float var6) {
      double var7 = FlightController.anglesTo(var1, var2)[0] - this.side * 90.0;
      double var9 = groundCourse(var7, var3, relativeSpeed(var7, var3, var4));
      return Math.abs(horizontal(var1, var2) - this.radius) < 4.0 && Math.abs(Mth.wrapDegrees(var9 - var6)) < 15.0;
   }

   private static double relativeSpeed(double var0, Vec3 var2, double var3) {
      Vec3 var5 = Vec3.directionFromRotation(0.0F, (float)var0);
      double var6 = var2.x;
      double var8 = var2.z;
      double var10 = var6 * var5.x + var8 * var5.z;
      double var12 = var10 * var10 - (var6 * var6 + var8 * var8) + var3 * var3;
      return var12 < 0.0 ? 0.0 : Math.max(0.0, -var10 + Math.sqrt(var12));
   }

   private static double groundCourse(double var0, Vec3 var2, double var3) {
      if (var3 <= 0.0) {
         return var0;
      } else {
         Vec3 var5 = Vec3.directionFromRotation(0.0F, (float)var0);
         return FlightController.anglesTo(Vec3.ZERO, new Vec3(var2.x + var5.x * var3, 0.0, var2.z + var5.z * var3))[0];
      }
   }

   public double offset(Vec3 var1, Vec3 var2) {
      return horizontal(var1, var2) - this.radius;
   }

   private static double horizontal(Vec3 var0, Vec3 var1) {
      double var2 = var1.x - var0.x;
      double var4 = var1.z - var0.z;
      return Math.sqrt(var2 * var2 + var4 * var4);
   }
}
