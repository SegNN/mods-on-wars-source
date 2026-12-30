package com.flpv.face;

import net.minecraft.util.Mth;

public final class LighterTimeline {
   public static final int TICKS = 56;
   public static final int LIGHT_AT = 27;
   public static final float SECONDS = 2.8F;
   public static final float OPEN = 0.26F;
   public static final float STRIKE = 0.62F;
   public static final float FLAME = 0.71F;
   public static final float TO = 0.86F;
   public static final float AWAY = 1.98F;
   public static final float SHUT = 2.28F;

   private LighterTimeline() {
   }

   private static float smooth(float var0, float var1, float var2) {
      float var3 = Mth.clamp((var2 - var0) / (var1 - var0), 0.0F, 1.0F);
      return var3 * var3 * (3.0F - 2.0F * var3);
   }

   public static float seconds(float var0) {
      return Mth.clamp(var0, 0.0F, 1.0F) * 2.8F;
   }

   public static float lift(float var0) {
      float var1 = seconds(var0);
      return smooth(0.55F, 1.15F, var1) * (1.0F - smooth(1.98F, 2.55F, var1));
   }
}
