package com.flpv.inbound.nuclear.model;

import java.util.LinkedHashMap;
import java.util.Map.Entry;

public final class ChemicalFront {
   private static final int NODES = 600;
   static final double FIRST_M = 0.05;
   public final double tntKg;
   public final boolean surface;
   private final double[] range;
   private final double[] time;
   private static final int CACHED = 16;
   private static final LinkedHashMap<Long, ChemicalFront> CACHE = new LinkedHashMap<Long, ChemicalFront>(16, 0.75F, true) {
      @Override
      public boolean removeEldestEntry(Entry<Long, ChemicalFront> var1) {
         return this.size() > 16;
      }
   };
   public static final double CACHED_RANGE_M = 2500.0;

   private ChemicalFront(double var1, boolean var3, double[] var4, double[] var5) {
      this.tntKg = var1;
      this.surface = var3;
      this.range = var4;
      this.time = var5;
   }

   public static ChemicalFront of(double var0, boolean var2, double var3) {
      double var5 = Math.max(var3, 0.1);
      double[] var7 = new double[601];
      double[] var8 = new double[601];
      double var9 = Math.log(var5 / 0.05) / 599.0;

      for (int var11 = 1; var11 <= 600; var11++) {
         var7[var11] = 0.05 * Math.exp(var9 * (var11 - 1));
         double var12 = 0.5 * (var7[var11 - 1] + var7[var11]);
         var8[var11] = var8[var11 - 1] + (var7[var11] - var7[var11 - 1]) / BlastModel.frontSpeed(BlastModel.overpressureKpa(var12, var0, var2));
      }

      return new ChemicalFront(var0, var2, var7, var8);
   }

   public static ChemicalFront cached(double var0, boolean var2) {
      long var3 = Double.doubleToLongBits(var0) * 31L + (var2 ? 1 : 0);
      synchronized (CACHE) {
         return CACHE.computeIfAbsent(var3, var3x -> of(var0, var2, 2500.0));
      }
   }

   public double arrivalSeconds(double var1) {
      if (var1 <= 0.0) {
         return 0.0;
      } else {
         return var1 >= this.range[600] ? this.time[600] + (var1 - this.range[600]) / 343.0 : interpolate(this.range, this.time, var1);
      }
   }

   public double radiusAt(double var1) {
      if (var1 <= 0.0) {
         return 0.0;
      } else {
         return var1 >= this.time[600] ? this.range[600] + (var1 - this.time[600]) * 343.0 : interpolate(this.time, this.range, var1);
      }
   }

   public double phaseLength(double var1) {
      return BlastModel.chemicalPhaseSeconds(var1, this.tntKg, this.surface) * BlastModel.frontSpeed(this.kpa(var1));
   }

   public double kpa(double var1) {
      return BlastModel.overpressureKpa(var1, this.tntKg, this.surface);
   }

   private static double interpolate(double[] var0, double[] var1, double var2) {
      int var4 = 0;
      int var5 = var0.length - 1;

      while (var5 - var4 > 1) {
         int var6 = var4 + var5 >>> 1;
         if (var0[var6] <= var2) {
            var4 = var6;
         } else {
            var5 = var6;
         }
      }

      double var8 = (var2 - var0[var4]) / Math.max(var0[var5] - var0[var4], 1.0E-300);
      return var1[var4] + var8 * (var1[var5] - var1[var4]);
   }
}
