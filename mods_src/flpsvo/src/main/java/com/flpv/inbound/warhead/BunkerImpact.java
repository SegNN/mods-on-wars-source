package com.flpv.inbound.warhead;

public final class BunkerImpact {
   static final double TNT_J = 4184000.0;
   static final double AIR_SHARE = 0.01;
   static final double ENTRY_CALIBRES = 2.0;

   private BunkerImpact() {
   }

   public static double equivalentTnt(double var0, double var2) {
      return 0.5 * var0 * var2 * var2 / 4184000.0;
   }

   public static double airTnt(double var0) {
      return var0 * 0.01;
   }

   public static double entryVolume(double var0) {
      double var2 = 2.0 * var0;
      return (Math.PI / 3) * var2 * var2 * var2;
   }
}
