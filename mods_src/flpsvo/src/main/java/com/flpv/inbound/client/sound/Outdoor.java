package com.flpv.inbound.client.sound;

import com.flpv.inbound.sound.Propagation;

public final class Outdoor {
   public static final double NEAR = 640.0;
   public static final double LOW = 5.444444444444445;
   public static final double HIGH = 0.1715;
   static final double BARRIER_CAP = 20.0;
   static final double RAIN = 3.0;
   static final double THUNDER = 3.0;
   static final double FADE = 6.0;

   private Outdoor() {
   }

   static double barrier(double var0, double var2) {
      return var0 <= 0.0 ? 0.0 : Math.min(20.0, 10.0 * Math.log10(3.0 + 20.0 * var0 / var2));
   }

   static double q(double var0, double var2, double var4) {
      double var6 = 30.0 * (var2 + var4);
      return var0 <= var6 ? 0.0 : 1.0 - var6 / var0;
   }

   static double ground(boolean var0, Outdoor.Path var1) {
      double var2 = q(var1.d, var1.hs, var1.hr);
      if (!var0) {
         return -3.0 - 3.0 * var2;
      } else {
         double var4 = (var1.gs + var1.gr) / 2.0;
         return -1.5 * (1.0 - var1.gs) - 1.5 * (1.0 - var1.gr) - 3.0 * var2 * (1.0 - var4);
      }
   }

   static double obstacle(boolean var0, Outdoor.Path var1) {
      return var1.z > 0.0 ? Math.max(0.0, barrier(var1.z, var0 ? 0.1715 : 5.444444444444445) - ground(var0, var1)) : 0.0;
   }

   static double shadowFrom(double var0, double var2) {
      return Propagation.shadowFrom(var0, var2);
   }

   static double shadow(boolean var0, Outdoor.Path var1) {
      return Propagation.shadow(var0 ? 2000.0 : 63.0, var1.d, var1.hs, var1.hr, var1.shadow);
   }

   static double masking(Outdoor.Path var0) {
      return 3.0 * var0.rain + 3.0 * var0.thunder;
   }

   public static double losses(Outdoor.Path var0) {
      return pressureLoss(var0) + masking(var0);
   }

   public static double pressureLoss(Outdoor.Path var0) {
      return obstacle(false, var0) + shadow(false, var0);
   }

   public static double margin(double var0, Outdoor.Path var2) {
      return 20.0 * Math.log10(var0 / var2.d) - losses(var2);
   }

   public static float volume(double var0, double var2, Outdoor.Path var4) {
      double var5 = margin(var0, var4);
      double var7 = var2 * Math.pow(10.0, (var5 - 20.0 * Math.log10(var0 / 640.0)) / 40.0) * smoothstep(0.0, 6.0, var5);
      return (float)Math.min(1.0, var7);
   }

   public static float pressureVolume(double var0, double var2, Outdoor.Path var4) {
      return (float)Math.min(1.0, Math.sqrt(Math.max(0.0, var0) / var2) * Math.pow(10.0, -losses(var4) / 40.0));
   }

   public static float highs(Outdoor.Path var0) {
      double var1 = ground(true, var0) + obstacle(true, var0) + shadow(true, var0) - ground(false, var0) - obstacle(false, var0) - shadow(false, var0);
      return (float)Math.min(1.0, Math.pow(10.0, -var1 / 20.0));
   }

   public static float pressureHighs(Outdoor.Path var0) {
      double var1 = var0.z > 0.0 ? barrier(var0.z, 0.1715) - barrier(var0.z, 5.444444444444445) : 0.0;
      double var3 = var1 + shadow(true, var0) - shadow(false, var0);
      return (float)Math.min(1.0, Math.pow(10.0, -var3 / 20.0));
   }

   public static Outdoor.Heard hear(double var0, double var2, Outdoor.Path var4) {
      return new Outdoor.Heard(
         volume(var0, var2, var4),
         highs(var4),
         margin(var0, var4),
         obstacle(false, var4),
         shadow(false, var4),
         masking(var4),
         ground(true, var4) - ground(false, var4)
      );
   }

   private static double smoothstep(double var0, double var2, double var4) {
      double var6 = Math.max(0.0, Math.min(1.0, (var4 - var0) / (var2 - var0)));
      return var6 * var6 * (3.0 - 2.0 * var6);
   }

   public record Heard(float volume, float highs, double margin, double barrier, double shadow, double masking, double ground) {
   }

   public record Path(double d, double z, double hs, double hr, double gs, double gr, double shadow, double rain, double thunder) {
   }
}
