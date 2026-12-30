package com.flpv.inbound.nuclear.model;

import net.minecraft.util.Mth;

public final class ConcussionDose {
   public static final double PRESSURE_ONSET_PA = 10000.0;
   public static final double IMPULSE_ONSET_PA_SECONDS = 20.0;
   private static final double HEARING_SCALE_DB = 40.0;
   private static final double HEAD_SCALE_RADIANS = Math.toRadians(5.0);
   private static final double MIN_SECONDS = 1.0;
   private static final double EXTRA_SECONDS = 2.0;
   private static final double ATTACK_SECONDS = 0.02;

   private ConcussionDose() {
   }

   public static double dose(ShockAtBody var0, double var1, double var3) {
      double var5 = Math.log(Math.max(1.0, Math.max(var0.pressurePa(), var0.reflectedPressurePa()) / 10000.0));
      double var7 = Math.log(Math.max(1.0, var0.impulsePaSeconds() / 20.0));
      if (var5 > 0.0 && var7 > 0.0) {
         double var9 = 1.0 + Math.max(0.0, var1) / 40.0 + Math.abs(var3) / HEAD_SCALE_RADIANS;
         return -Math.expm1(-var5 * var7 * var9);
      } else {
         return 0.0;
      }
   }

   public static double durationSeconds(double var0) {
      return var0 > 0.0 ? 1.0 + 2.0 * Math.min(1.0, var0) : 0.0;
   }

   public static double strength(double var0, double var2) {
      double var4 = durationSeconds(var0);
      if (var0 > 0.0 && var2 > 0.0 && var2 < var4) {
         double var6 = smooth(var2 / 0.02);
         double var8 = 1.0 - smooth((var2 - 0.02) / (var4 - 0.02));
         return Math.min(1.0, var0) * var6 * var8;
      } else {
         return 0.0;
      }
   }

   private static double smooth(double var0) {
      var0 = Mth.clamp(var0, 0.0, 1.0);
      return var0 * var0 * (3.0 - 2.0 * var0);
   }
}
