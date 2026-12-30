package com.flpv.inbound.entity;

import net.minecraft.util.Mth;

public final class BoosterLifetime {
   public static final int MAX_AGE = 400;
   public static final int LIE_TICKS = 100;
   public static final int FADE_TICKS = 40;
   public static final int HIDDEN_TICKS = 20;

   private BoosterLifetime() {
   }

   public static float visibility(double var0) {
      double var2 = Mth.clamp((var0 - 20.0) / 40.0, 0.0, 1.0);
      return (float)(var2 * var2 * (3.0 - 2.0 * var2));
   }
}
