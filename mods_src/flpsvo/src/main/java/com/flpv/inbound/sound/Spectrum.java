package com.flpv.inbound.sound;

import java.util.Arrays;

public record Spectrum(double[] bands) {
   public Spectrum(double[] bands) {
      if (bands.length != Propagation.BANDS) {
         throw new IllegalArgumentException("octaves " + bands.length);
      } else {
         double var2 = 0.0;

         for (double var7 : bands) {
            var2 += Math.pow(10.0, var7 / 10.0);
         }

         double var10 = 10.0 * Math.log10(var2);
         bands = Arrays.stream(bands).map(var2x -> var2x - var10).toArray();
         this.bands = bands;
      }
   }

   public static Spectrum of(double... var0) {
      return new Spectrum((double[])var0.clone());
   }

   public double z(int var1) {
      return this.bands[var1];
   }

   public double aWeighting() {
      double var1 = 0.0;

      for (int var3 = 0; var3 < this.bands.length; var3++) {
         var1 += Math.pow(10.0, (this.bands[var3] + Propagation.A_WEIGHT[var3]) / 10.0);
      }

      return 10.0 * Math.log10(var1);
   }
}
