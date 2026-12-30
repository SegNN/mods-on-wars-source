package com.flpv.siren;

public final class SirenAcoustics {
   private static final float XF_LO = 0.26F;
   private static final float XF_HI = 0.32F;
   private static final float LO_DETUNE = 1.005F;

   private SirenAcoustics() {
   }

   public static float loudness(float var0) {
      if (var0 <= 0.04F) {
         return 0.0F;
      } else {
         float var1 = (var0 - 0.04F) / 0.96F;
         float var2 = smooth((var0 - 0.05F) / 0.1F);
         return var1 * var2;
      }
   }

   public static float hiPitch(float var0) {
      return clamp(2.0F * var0, 0.5F, 2.0F);
   }

   public static float loPitch(float var0) {
      return clamp(4.02F * var0, 0.5F, 2.0F);
   }

   public static float hiGain(float var0) {
      float var1 = clamp((var0 - 0.26F) / 0.060000002F, 0.0F, 1.0F);
      return loudness(var0) * (float)Math.sin(var1 * Math.PI / 2.0);
   }

   public static float loGain(float var0) {
      float var1 = clamp((var0 - 0.26F) / 0.060000002F, 0.0F, 1.0F);
      return loudness(var0) * (float)Math.cos(var1 * Math.PI / 2.0);
   }

   private static float smooth(float var0) {
      var0 = clamp(var0, 0.0F, 1.0F);
      return var0 * var0 * (3.0F - 2.0F * var0);
   }

   private static float clamp(float var0, float var1, float var2) {
      return var0 < var1 ? var1 : (var0 > var2 ? var2 : var0);
   }
}
