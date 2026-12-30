package com.flpv.inbound.sound;

public final class Propagation {
   public static final double[] OCTAVES = new double[]{63.0, 125.0, 250.0, 500.0, 1000.0, 2000.0, 4000.0, 8000.0};
   public static final int BANDS = OCTAVES.length;
   static final double[] A_WEIGHT = new double[]{-26.2, -16.1, -8.6, -3.2, 0.0, 1.2, 1.0, -1.1};
   private static final int HUMIDITY_STEPS = 100;
   private static final double[][] ALPHA = new double[101][BANDS];
   static final double[] BACKGROUND = new double[BANDS];
   public static final double MEADOW = 1.0;
   public static final double EAR = 1.7;
   public static final double NIGHT = 34.0;
   public static final double DAY = 40.0;
   public static final double RAIN = 3.0;
   public static final double THUNDER = 3.0;
   public static final double FADE = 6.0;
   public static final double SHADOW_ROOT = 1000.0 / (Math.sqrt(2.0) + Math.sqrt(1.7));
   public static final double SHADOW_DEEP = 4.0;
   public static final double SHADOW_LOW = 10.0;
   public static final double SHADOW_HIGH = 20.0;
   static final double MAX_GAIN = 7.2;

   private Propagation() {
   }

   public static double alpha(int var0, double var1) {
      return ALPHA[(int)Math.round(Math.max(0.0, Math.min(1.0, var1)) * 100.0)][var0];
   }

   public static double refraction(double var0) {
      return Math.max(0.0, Math.min(1.0, 4.0 - var0));
   }

   public static double day(double var0) {
      return smoothstep(0.0, 0.5, var0);
   }

   public static double background(Propagation.Weather var0) {
      return 34.0 + 6.0 * var0.day + 3.0 * var0.rain + 3.0 * var0.thunder;
   }

   public static double background(int var0, Propagation.Weather var1) {
      return background(var1) + BACKGROUND[var0];
   }

   public static double shadowFrom(double var0, double var2) {
      return SHADOW_ROOT * (Math.sqrt(Math.max(0.0, var0)) + Math.sqrt(Math.max(0.0, var2)));
   }

   public static double shadow(double var0, double var2, double var4, double var6, double var8) {
      double var10 = shadowFrom(var4, var6);
      double var12 = Math.max(0.0, Math.min(1.0, Math.log(var0 / 63.0) / Math.log(31.746031746031747)));
      return var8 * smoothstep(var10, 4.0 * var10, var2) * (10.0 + 10.0 * var12);
   }

   static double ground(int var0, double var1, double var3, double var5, double var7) {
      double var9 = var1 <= 30.0 * (var3 + var5) ? 0.0 : 1.0 - 30.0 * (var3 + var5) / var1;
      return var0 == 0 ? -3.0 - 3.0 * var9 : region(var0, var3, var1, var7) + region(var0, var5, var1, var7) - 3.0 * var9 * (1.0 - var7);
   }

   private static double region(int var0, double var1, double var3, double var5) {
      double var7 = 1.0 - Math.exp(-var3 / 50.0);

      return var0 <= 4 ? -1.5 + var5 * switch (var0) {
         case 1 -> 1.5 + 3.0 * Math.exp(-0.12 * sq(var1 - 5.0)) * var7 + 5.7 * Math.exp(-0.09 * var1 * var1) * (1.0 - Math.exp(-2.8E-6 * var3 * var3));
         case 2 -> 1.5 + 8.6 * Math.exp(-0.09 * var1 * var1) * var7;
         case 3 -> 1.5 + 14.0 * Math.exp(-0.46 * var1 * var1) * var7;
         case 4 -> 1.5 + 5.0 * Math.exp(-0.9 * var1 * var1) * var7;
         default -> 0.0;
      } : -1.5 * (1.0 - var5);
   }

   public static double divergence(double var0) {
      return 20.0 * Math.log10(Math.max(1.0, var0)) + 11.0;
   }

   static double quietest(Propagation.Weather var0) {
      double var1 = Double.POSITIVE_INFINITY;

      for (double var6 : BACKGROUND) {
         var1 = Math.min(var1, var6);
      }

      return background(var0) + var1;
   }

   public static double attenuation(int var0, Propagation.Path var1) {
      double var2 = Math.max(1.0, var1.d);
      double var4 = Math.sqrt(Math.max(1.0, var2 * var2 - sq(var1.hs - var1.hr)));
      return divergence(var2)
         + alpha(var0, var1.weather.humidity) * var2
         + ground(var0, var4, var1.hs, var1.hr, var1.g)
         + shadow(OCTAVES[var0], var2, var1.hs, var1.hr, var1.weather.shadow);
   }

   public static double level(double var0, Spectrum var2, Propagation.Path var3, double[] var4) {
      double var5 = 0.0;

      for (int var7 = 0; var7 < BANDS; var7++) {
         double var8 = var0 + var2.z(var7) + A_WEIGHT[var7] - attenuation(var7, var3);
         if (var4 != null) {
            var4[var7] = var8;
         }

         var5 += Math.pow(10.0, var8 / 10.0);
      }

      return 10.0 * Math.log10(Math.max(var5, 1.0E-30));
   }

   public static double margin(double[] var0, Propagation.Weather var1) {
      double var2 = Double.NEGATIVE_INFINITY;

      for (int var4 = 0; var4 < BANDS; var4++) {
         var2 = Math.max(var2, var0[var4] - background(var4, var1));
      }

      return var2;
   }

   public static double range(double var0, Spectrum var2, double var3, Propagation.Weather var5, double var6) {
      double[] var8 = new double[BANDS];
      if (audible(var0, var2, Propagation.Path.over(var6, var3, var5), var8)) {
         return var6;
      } else {
         double var9 = 1.0;
         double var11 = var6;
         if (!audible(var0, var2, Propagation.Path.over(var9, var3, var5), var8)) {
            return 0.0;
         } else {
            for (int var13 = 0; var13 < 40; var13++) {
               double var14 = Math.sqrt(var9 * var11);
               if (audible(var0, var2, Propagation.Path.over(var14, var3, var5), var8)) {
                  var9 = var14;
               } else {
                  var11 = var14;
               }
            }

            return var9;
         }
      }
   }

   private static boolean audible(double var0, Spectrum var2, Propagation.Path var3, double[] var4) {
      level(var0, var2, var3, var4);
      return margin(var4, var3.weather) > 0.0;
   }

   public static double aWeight(int var0) {
      return A_WEIGHT[var0];
   }

   public static double smoothstep(double var0, double var2, double var4) {
      double var6 = Math.max(0.0, Math.min(1.0, (var4 - var0) / (var2 - var0)));
      return var6 * var6 * (3.0 - 2.0 * var6);
   }

   private static double sq(double var0) {
      return var0 * var0;
   }

   static {
      double var0 = 0.0;

      for (int var2 = 0; var2 <= 100; var2++) {
         for (int var3 = 0; var3 < BANDS; var3++) {
            ALPHA[var2][var3] = Air.alphaAt(OCTAVES[var3], Math.max(1, var2) / 100.0);
         }
      }

      for (int var4 = 0; var4 < BANDS; var4++) {
         BACKGROUND[var4] = var4 != 0 && var4 != BANDS - 1 ? 0.0 : -10.0;
         var0 += Math.pow(10.0, BACKGROUND[var4] / 10.0);
      }

      for (int var5 = 0; var5 < BANDS; var5++) {
         BACKGROUND[var5] = BACKGROUND[var5] - 10.0 * Math.log10(var0);
      }
   }

   public record Path(double d, double hs, double hr, double g, Propagation.Weather weather) {
      public static Propagation.Path over(double var0, double var2, Propagation.Weather var4) {
         return new Propagation.Path(var0, Math.max(0.0, var2), 1.7, 1.0, var4);
      }
   }

   public record Weather(double day, double rain, double thunder, double shadow, double humidity) {
      public static final Propagation.Weather NIGHT = new Propagation.Weather(0.0, 0.0, 0.0, 0.0);
      public static final Propagation.Weather NOON = new Propagation.Weather(1.0, 0.0, 0.0, 1.0);

      public Weather(double var1, double var3, double var5, double var7) {
         this(var1, var3, var5, var7, 0.7);
      }

      public Propagation.Weather recorded() {
         return new Propagation.Weather(this.day, this.rain, this.thunder, this.shadow, 0.7);
      }
   }
}
