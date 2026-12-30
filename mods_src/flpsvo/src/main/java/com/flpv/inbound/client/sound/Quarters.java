package com.flpv.inbound.client.sound;

import java.util.Arrays;
import net.minecraft.util.RandomSource;

final class Quarters {
   static final int N = 4;
   private final double[] power = new double[4];
   private final double[] highs = new double[4];

   void clear() {
      Arrays.fill(this.power, 0.0);
      Arrays.fill(this.highs, 0.0);
   }

   void add(double var1, double var3, double var5, double var7) {
      double var9 = var3 * var3 * var5 * var5;
      if (var9 > 0.0) {
         double var11 = (var1 < 0.0 ? var1 + (Math.PI * 2) : var1) / (Math.PI / 2);
         int var13 = (int)Math.floor(var11) % 4;
         int var14 = (var13 + 1) % 4;
         double var15 = var11 - Math.floor(var11);
         double var17 = Math.cos(var15 * Math.PI / 2.0);
         double var19 = Math.sin(var15 * Math.PI / 2.0);
         this.put(var13, var9 * var17 * var17, var7);
         this.put(var14, var9 * var19 * var19, var7);
      }
   }

   private void put(int var1, double var2, double var4) {
      this.power[var1] = this.power[var1] + var2;
      this.highs[var1] = this.highs[var1] + var2 * var4;
   }

   float volume(int var1) {
      double var2 = 0.0;

      for (double var7 : this.power) {
         var2 += var7;
      }

      return (float)Math.sqrt(this.power[var1] / Math.max(1.0, var2));
   }

   float highs(int var1) {
      return this.power[var1] > 0.0 ? (float)(this.highs[var1] / this.power[var1]) : 1.0F;
   }

   boolean heard() {
      double var1 = 0.0;

      for (double var6 : this.power) {
         var1 += var6;
      }

      return var1 > 0.0;
   }

   boolean plays(int var1) {
      return this.power[var1] > 0.0 && this.heard();
   }

   static long seed(int var0, int var1) {
      int var2 = Math.max(1, var0);

      for (long var3 = 0L; var3 < 4096L; var3++) {
         long var5 = var3 * -7046029254386353131L;
         if (RandomSource.create(var5).nextInt(var2) == var1 % var2) {
            return var5;
         }
      }

      throw new IllegalStateException("no seed picks variant " + var1 % var2 + " of " + var2);
   }

   static double azimuth(int var0) {
      return (Math.PI * 2) * var0 / 4.0;
   }
}
