package com.flpv.inbound.strike;

import com.flpv.inbound.InboundConfig;

public final class FlightScale {
   private FlightScale() {
   }

   public static double x() {
      return InboundConfig.SERVER_SPEC.isLoaded() ? InboundConfig.SERVER.flightSpeed() : 0.0;
   }

   public static double blend(double var0, double var2, double var4) {
      return var4 != 0.0 && !(var0 <= 0.0) && !(var2 <= 0.0) ? var0 * Math.pow(var2 / var0, var4) : var0;
   }
}
