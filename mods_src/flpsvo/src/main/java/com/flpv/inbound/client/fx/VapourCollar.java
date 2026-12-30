package com.flpv.inbound.client.fx;

import com.flpv.inbound.util.StandardAtmosphere;

public final class VapourCollar {
   static final double MACH_MIN = 0.9;
   static final double MACH_MAX = 1.1;
   static final double HUMIDITY = 0.7;

   private VapourCollar() {
   }

   public static double mach(double var0, double var2) {
      return var0 / Math.sqrt(401.8742 * StandardAtmosphere.temperature(var2));
   }

   public static boolean forms(double var0, double var2) {
      return var0 >= 0.9 && var0 <= 1.1 && var2 >= 0.7;
   }
}
