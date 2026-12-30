package com.flpv.inbound.guidance;

import net.minecraft.world.phys.Vec3;

public record Bearing(double distance, double horizontal, float yaw, float pitch) {
   public static Bearing of(Vec3 var0, Vec3 var1) {
      double var2 = var1.x - var0.x;
      double var4 = var1.z - var0.z;
      float[] var6 = FlightController.anglesTo(var0, var1);
      return new Bearing(var0.distanceTo(var1), Math.sqrt(var2 * var2 + var4 * var4), var6[0], var6[1]);
   }
}
