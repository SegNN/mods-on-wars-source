package com.flpv.inbound.client.fx.smoke;

import com.flpv.inbound.client.fx.plume.Smoke;

public final class Matter {
   private Matter() {
   }

   public static void of(Smoke var0, double var1, double[] var3) {
      double var4 = var0.extinction * var1;
      double var6 = Math.max(0.0, Math.min(var4, var4 * (1.0 - var0.albedo) / 0.75));
      var3[0] = var6 / 10000.0;
      var3[1] = (var4 - var6) / 600.0;
   }
}
