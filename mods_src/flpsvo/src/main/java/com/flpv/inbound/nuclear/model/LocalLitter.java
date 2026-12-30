package com.flpv.inbound.nuclear.model;

import net.minecraft.util.Mth;

public final class LocalLitter {
   private static final double UPWARD_SHARE = 0.1;

   private LocalLitter() {
   }

   public static LocalLitter.Lift lift(ShockAtBody var0, DustModel.Surface var1, double var2, double var4) {
      double var6 = Mth.clamp(var2, 0.0, 1.0);
      double var8 = var0.positiveSeconds();
      double var10 = var0.windMetresPerSecond() * Math.sqrt(var6);
      double var12 = BlastLitter.friction(var0.pressurePa() / 1000.0, var6);
      double var14 = Math.max(0.0, var10 * var8 / Math.E);
      if (var8 > 0.0 && var4 > 0.0 && var12 > var1.threshold()) {
         double var16 = 1.0 - Math.pow(var1.threshold() / var12, 2.0);
         double var18 = Math.min(Math.max(0.0, var1.supply()), DustModel.soil(var0.pressurePa() / 1000.0, var6, var8, var1.threshold(), 0.25));
         double var20 = BlastLitter.kick(var10, var8, var4) * var16;
         return new LocalLitter.Lift(var18, var16, var20, 0.1 * var20, var14, var4);
      } else {
         return new LocalLitter.Lift(0.0, 0.0, 0.0, 0.0, var14, Math.max(0.0, var4));
      }
   }

   public static LocalLitter.Lift at(ShockAtBody var0, DustModel.Surface var1, double var2, double var4, double var6) {
      double var8 = var6 - var0.arrivalSeconds();
      if (var8 > 0.0 && var0.positiveSeconds() > 0.0) {
         LocalLitter.Lift var10 = lift(var0, var1, var2, var4);
         double var11 = Math.min(1.0, var8 / var0.positiveSeconds());
         double var13 = DustModel.lifted(var11);
         double var15 = var10.airDisplacementM() * Math.E * var11 * Math.exp(-var11);
         return new LocalLitter.Lift(
            var10.massKgPerM2() * var13, var10.releaseShare() * var13, var10.horizontalMps() * var13, var10.verticalMps() * var13, var15, var10.settlingMps()
         );
      } else {
         return empty(var4);
      }
   }

   private static LocalLitter.Lift empty(double var0) {
      return new LocalLitter.Lift(0.0, 0.0, 0.0, 0.0, 0.0, Math.max(0.0, var0));
   }

   public record Lift(double massKgPerM2, double releaseShare, double horizontalMps, double verticalMps, double airDisplacementM, double settlingMps) {
   }
}
