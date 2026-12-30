package com.flpv.inbound.nuclear.model;

import net.minecraft.util.Mth;

public final class GroundShock {
   private static final double METRES_PER_FOOT = 0.3048;
   private static final double KG_PER_POUND = 0.45359237;
   private static final double GRAVITY = 9.80665;
   private static final double ACCELERATION_VELOCITY_RATIO = 10.054390173884514;
   private static final double CONTACT = 0.14;
   private static final double CONTAINED_DEPTH = 1.4;
   public static final double PERCEPTION_START_KB = 0.1;
   public static final double PERCEPTION_FULL_KB = 0.3;
   private static final double KB_CORNER_HZ = 5.6;
   private static final double SHORT_EVENT_CF = 0.6;
   private static final double MM_PER_M = 1000.0;
   private static final double MIN_SCALED_RANGE = 1.0;

   private GroundShock() {
   }

   public static GroundShock.Sample sample(GroundShock.Source var0, double var1) {
      double var3 = Math.max(0.0, var1);
      double var5 = waveSpeed(var0.medium());
      if (!(var0.tntKg() > 0.0)) {
         return new GroundShock.Sample(var3 / var5, 0.0, 0.0, 0.0);
      } else {
         double var7 = scaledLengthM(var0);
         double var9 = Math.max(1.0, var3 / var7);
         double var11 = 48.768 * coupling(var0) * Math.pow(var9, -attenuation(var0.medium()));
         double var13 = 10.054390173884514 * var5 / ((Math.PI * 2) * var9 * var7);
         return new GroundShock.Sample(var3 / var5, var11, var13, perceptibility(kbFmax(var11, var13)));
      }
   }

   public static double coupling(GroundShock.Source var0) {
      if (!(var0.tntKg() > 0.0)) {
         return 0.0;
      } else {
         double var1 = Math.max(0.0, var0.depthM()) / scaledLengthM(var0);
         return 0.14 + 0.86 * smooth(var1 / 1.4);
      }
   }

   public static double waveSpeed(GroundShock.Medium var0) {
      return switch (var0) {
         case LOOSE -> 182.88;
         case SOIL -> 304.8;
         case SATURATED -> 1524.0;
         case ROCK -> 3000.0;
      };
   }

   public static double velocityMps(GroundShock.Sample var0, double var1) {
      double var3 = (var1 - var0.arrivalSeconds()) * var0.frequencyHz();
      if (var3 > 0.0 && var3 < 1.0) {
         double var5 = Math.sin((Math.PI * 2) * var3);
         return var0.peakVelocityMps() * (var3 < 0.25 ? var5 * var5 : (var3 > 0.75 ? -var5 * var5 : var5));
      } else {
         return 0.0;
      }
   }

   public static double feltRangeM(GroundShock.Source var0) {
      if (!(var0.tntKg() > 0.0)) {
         return 0.0;
      } else {
         double var1 = 0.0;
         double var3 = scaledLengthM(var0) * Math.pow(48.768 * coupling(var0) / (0.1 * Math.sqrt(2.0) / 600.0), 1.0 / attenuation(var0.medium()));

         for (int var5 = 0; var5 < 64; var5++) {
            double var6 = (var1 + var3) / 2.0;
            if (sample(var0, var6).perceptibility() > 0.0) {
               var1 = var6;
            } else {
               var3 = var6;
            }
         }

         return var3;
      }
   }

   static double kbFmax(double var0, double var2) {
      if (!(var2 > 0.0)) {
         return 0.0;
      } else {
         double var4 = var2 / Math.hypot(var2, 5.6);
         return 600.0 * var0 / Math.sqrt(2.0) * var4;
      }
   }

   private static double perceptibility(double var0) {
      return smooth((var0 - 0.1) / 0.19999999999999998);
   }

   private static double attenuation(GroundShock.Medium var0) {
      return switch (var0) {
         case LOOSE -> 3.125;
         case SOIL -> 2.75;
         case SATURATED -> 2.375;
         case ROCK -> 1.5;
      };
   }

   private static double scaledLengthM(GroundShock.Source var0) {
      return 0.3048 * Math.cbrt(var0.tntKg() / 0.45359237);
   }

   private static double smooth(double var0) {
      var0 = Mth.clamp(var0, 0.0, 1.0);
      return var0 * var0 * (3.0 - 2.0 * var0);
   }

   public static enum Medium {
      LOOSE,
      SOIL,
      SATURATED,
      ROCK;
   }

   public record Sample(double arrivalSeconds, double peakVelocityMps, double frequencyHz, double perceptibility) {
      public double durationSeconds() {
         return this.frequencyHz > 0.0 ? 1.0 / this.frequencyHz : 0.0;
      }

      public double peakAccelerationMps2() {
         return (Math.PI * 2) * this.frequencyHz * this.peakVelocityMps;
      }
   }

   public record Source(double tntKg, double depthM, GroundShock.Medium medium) {
   }
}
