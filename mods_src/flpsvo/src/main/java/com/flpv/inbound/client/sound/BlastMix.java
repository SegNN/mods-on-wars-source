package com.flpv.inbound.client.sound;

import com.flpv.inbound.client.fx.BlastSource;
import com.flpv.inbound.nuclear.model.BlastModel;
import com.flpv.inbound.sound.Air;

public final class BlastMix {
   static final double NEAR_LUFS = -13.5;
   static final double MID_LUFS = -13.5;
   static final double FAR_LUFS = -15.0;
   public static final double REFERENCE_KG = 50.0;
   public static final double FULL_PA = 1000.0 * BlastModel.kpa(1.0);
   static final double PITCH_MIN = 0.5;
   static final double PITCH_MAX = 2.0;
   static final double AIR_4K = Air.alpha(4000.0);
   static final double CRACK_HZ = 2000.0;

   private BlastMix() {
   }

   public static double pressure(BlastSource var0, double var1) {
      return 1000.0 * BlastModel.overpressureKpa(var1, var0.chargeKg(), var0.surface());
   }

   public static double phase(BlastSource var0, double var1) {
      return BlastModel.chemicalPhaseSeconds(var1, var0.chargeKg(), var0.surface());
   }

   public static float pitch(double var0) {
      return !(var0 > 0.0) ? 1.0F : (float)Math.max(0.5, Math.min(2.0, Math.cbrt(50.0 / var0)));
   }

   public static double loudness(double var0) {
      return -13.5 + 10.0 * Math.log10(Math.max(1.0E-12, Math.min(1.0, var0 / FULL_PA)));
   }

   public static double crack(double var0) {
      double var2 = BlastPulse.riseSeconds(var0) / 2.1972;
      double var4 = 39478.41760435743 * var2 / 2.0;
      return var4 < 1.0E-6 ? 1.0 : var4 / Math.sinh(Math.min(var4, 700.0));
   }

   public static double far(double var0) {
      double var2 = 1.0 - Math.pow(10.0, -AIR_4K * Math.max(0.0, var0) / 20.0);
      double var4 = 1.0 - Math.pow(10.0, -AIR_4K * 640.0 / 20.0);
      return Math.min(1.0, var2 / var4);
   }

   public static float v640(BlastSource var0) {
      return gain(loudness(pressure(var0, 640.0)) - -15.0);
   }

   public static BlastMix.Layers at(BlastSource var0, double var1) {
      double var3 = pressure(var0, var1);
      double var5 = loudness(var3);
      double var7 = far(var1);
      double var9 = crack(var3);
      double var11 = (1.0 - var7) * var9;
      double var13 = (1.0 - var7) * (1.0 - var9);
      float var15 = (float)var11 * gain(var5 - -13.5);
      return new BlastMix.Layers(
         var15, (float)var13 * gain(var5 - -13.5), (float)var7 * gain(var5 - -15.0), var15, (float)((1.0 - var11) * Math.sqrt(Math.min(1.0, var3 / FULL_PA)))
      );
   }

   static float gain(double var0) {
      return (float)Math.min(1.0, Math.pow(10.0, var0 / 20.0));
   }

   static float uncapped(double var0) {
      return (float)Math.pow(10.0, var0 / 20.0);
   }

   public record Layers(float near, float mid, float far, float sub, float pulse) {
   }
}
