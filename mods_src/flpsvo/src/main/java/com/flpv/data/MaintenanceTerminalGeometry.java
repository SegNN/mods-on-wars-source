package com.flpv.data;

import net.minecraft.world.phys.Vec3;

public final class MaintenanceTerminalGeometry {
   public static final double USE_DISTANCE = 8.0;
   public static final double AIM_RADIUS = 0.95;
   public static final double SPAWN_RADIUS = 20.0;
   private static final double SOURCE_CENTER_X = 0.0;
   private static final double SOURCE_CENTER_Y = 0.9375;
   private static final double SOURCE_CENTER_Z = 1.875;

   private MaintenanceTerminalGeometry() {
   }

   public static Vec3 interactionCenter(double var0, double var2, double var4, int var6) {
      FLPVStructures var7 = FLPVStructures.MAINTENANCE;
      double var8 = var7.geoWorldXOffset() + 0.0;
      double var10 = var7.renderYOffset() + var7.geoWorldYOffset() + 0.9375;
      double var12 = var7.geoWorldZOffset() + 1.875;
      double var14 = Math.toRadians(Math.floorMod(var6, 4) * 90.0);
      double var16 = Math.cos(var14);
      double var18 = Math.sin(var14);
      return new Vec3(var0 + var8 * var16 + var12 * var18, var2 + var10, var4 - var8 * var18 + var12 * var16);
   }
}
