package com.flpv.economy;

import java.util.Arrays;
import java.util.Locale;

public final class FLPVMiningWatch {
   public static final int AIM = 1;
   public static final int JITTER = 2;
   public static final int CLONE = 4;
   public static final int TELEPORT = 8;
   public static final int NO_TRACE = 16;
   public static final int PATH = 32;
   public static final int SPEED = 64;
   public static final int STREAK = 128;
   public static final int VOID = 256;
   private static final String[] NAMES = new String[]{"AIM", "JITTER", "CLONE", "TELEPORT", "NO_TRACE", "PATH", "SPEED", "STREAK", "VOID"};
   private static final int MAX_HITS = 64;
   private static final int MAX_SAMPLES = 1500;

   private FLPVMiningWatch() {
   }

   public static String names(int var0) {
      StringBuilder var1 = new StringBuilder();

      for (int var2 = 0; var2 < NAMES.length; var2++) {
         if ((var0 & 1 << var2) != 0) {
            if (var1.length() > 0) {
               var1.append('+');
            }

            var1.append(NAMES[var2]);
         }
      }

      return var1.length() == 0 ? "-" : var1.toString();
   }

   public static FLPVMiningWatch.Result analyze(FLPVMiningWatch.Trace var0, FLPVMiningConfig.AntiBot var1) {
      byte var2 = 0;
      byte var3 = 0;
      StringBuilder var4 = new StringBuilder();
      double var5 = Double.NaN;
      int var7 = var0.hits;
      if (var7 > 0) {
         var5 = mean(var0.offA, var7);
      }

      if (var0.game == 2 && var0.ng > 0) {
         double var8 = 0.0;

         for (int var10 = 0; var10 < var0.ng; var10++) {
            var8 += Math.abs(var0.lat[var10]);
         }

         var5 = var8 / var0.ng / var0.latScale;
      }

      if (var7 >= var1.minHits) {
         double var18 = 0.0;

         for (int var21 = 0; var21 < var7; var21++) {
            var18 = Math.max(var18, var0.offA[var21]);
         }

         if (var5 < var1.aimMean && var18 < var1.aimMax) {
            var2 |= 1;
            var4.append(String.format(Locale.ROOT, " AIM mean %.3f max %.3f;", var5, var18));
         }

         int var22 = 0;
         double[] var11 = new double[var7];

         for (int var12 = 0; var12 < var7; var12++) {
            if (!Double.isNaN(var0.err[var12])) {
               var11[var22++] = var0.err[var12];
            }
         }

         if (var22 >= var1.minHits) {
            double var24 = std(var11, var22);
            if (var24 < var1.jitterMs) {
               var2 |= 2;
               var4.append(String.format(Locale.ROOT, " JITTER std %.1f ms;", var24));
            }
         }

         double[] var25 = new double[var7 - 1];

         for (int var13 = 1; var13 < var7; var13++) {
            var25[var13 - 1] = var0.hitMs[var13] - var0.hitMs[var13 - 1];
         }

         double var27 = mean(var25, var7 - 1);
         if (var27 > 0.0 && std(var25, var7 - 1) / var27 < var1.intervalCv) {
            var2 |= 4;
            var4.append(String.format(Locale.ROOT, " CLONE gaps cv %.4f;", std(var25, var7 - 1) / var27));
         }
      }

      if (var0.game == 1 || var0.game == 2) {
         int var19 = teleports(var0, var1);
         if (var19 >= var1.teleportCount) {
            var2 |= 8;
            var4.append(" TELEPORT x").append(var19).append(';');
            if (var19 >= 2 * var1.teleportCount) {
               var3 = 1;
            }
         }

         boolean var9 = var0.game == 1 ? var7 >= 4 : var0.ng > 0 || var0.ns > 0;
         if (var0.game == 1 && var9 && var0.ns < var7) {
            var2 |= 16;
            var4.append(" NO_TRACE ").append(var0.ns).append(" samples for ").append(var7).append(" hits;");
         }
      }

      if (var0.game == 2 && var0.ng >= var1.minSamples) {
         double var20 = std(var0.lat, var0.ng);
         if (var20 < var1.pathStd) {
            var2 |= 32;
            var4.append(String.format(Locale.ROOT, " PATH std %.5f;", var20));
         }

         double var23 = mean(var0.speed, var0.ng);
         double var26 = mean(var0.speedAlong, var0.ng);
         double var14 = var23 > 0.0 ? std(var0.speed, var0.ng) / var23 : Double.MAX_VALUE;
         double var16 = var26 > 0.0 ? std(var0.speedAlong, var0.ng) / var26 : Double.MAX_VALUE;
         if (Math.min(var14, var16) < var1.speedCv) {
            var2 |= 64;
            var4.append(String.format(Locale.ROOT, " SPEED cv %.4f;", Math.min(var14, var16)));
         }
      }

      return new FLPVMiningWatch.Result(var2, Integer.bitCount(var2) + var3, var5, var4.toString().trim());
   }

   static int teleports(FLPVMiningWatch.Trace var0, FLPVMiningConfig.AntiBot var1) {
      int var2 = 0;

      for (int var3 = 1; var3 + 1 < var0.ns; var3++) {
         double var4 = dist(var0, var3 - 1, var3);
         if (!(var4 < var1.teleportJump)) {
            double var6 = var3 >= 2 ? dist(var0, var3 - 2, var3 - 1) : 0.0;
            double var8 = dist(var0, var3, var3 + 1);
            if (var6 <= var1.teleportDwell && var8 <= var1.teleportDwell) {
               var2++;
            }
         }
      }

      return var2;
   }

   private static double dist(FLPVMiningWatch.Trace var0, int var1, int var2) {
      double var3 = (var0.sx[var2] - var0.sx[var1]) / 1000.0;
      double var5 = (var0.sy[var2] - var0.sy[var1]) / 1000.0;
      return Math.sqrt(var3 * var3 + var5 * var5);
   }

   static double mean(double[] var0, int var1) {
      if (var1 <= 0) {
         return 0.0;
      } else {
         double var2 = 0.0;

         for (int var4 = 0; var4 < var1; var4++) {
            var2 += var0[var4];
         }

         return var2 / var1;
      }
   }

   static double std(double[] var0, int var1) {
      if (var1 < 2) {
         return 0.0;
      } else {
         double var2 = mean(var0, var1);
         double var4 = 0.0;

         for (int var6 = 0; var6 < var1; var6++) {
            var4 += (var0[var6] - var2) * (var0[var6] - var2);
         }

         return Math.sqrt(var4 / (var1 - 1));
      }
   }

   public record Result(int signals, int count, double meanMiss, String text) {
      public boolean has(int var1) {
         return (this.signals & var1) != 0;
      }
   }

   public static final class Trace {
      public final int game;
      private final int[] hitMs = new int[64];
      private final double[] offA = new double[64];
      private final double[] err = new double[64];
      private int hits;
      private int[] st = new int[0];
      private int[] sx = new int[0];
      private int[] sy = new int[0];
      private boolean[] sd = new boolean[0];
      private int ns;
      private double[] lat = new double[0];
      private double[] speed = new double[0];
      private double[] speedAlong = new double[0];
      private int ng;
      private double latScale = 0.05;
      public int misses;

      public Trace(int var1) {
         this.game = var1;
      }

      public void hit(int var1, double var2, double var4) {
         if (this.hits < 64) {
            this.hitMs[this.hits] = var1;
            this.offA[this.hits] = var2;
            this.err[this.hits] = var4;
            this.hits++;
         }
      }

      public void sample(int var1, int var2, int var3, boolean var4) {
         if (this.ns < 1500) {
            if (this.ns == this.st.length) {
               int var5 = Math.min(1500, Math.max(64, this.ns * 2));
               this.st = Arrays.copyOf(this.st, var5);
               this.sx = Arrays.copyOf(this.sx, var5);
               this.sy = Arrays.copyOf(this.sy, var5);
               this.sd = Arrays.copyOf(this.sd, var5);
            }

            this.st[this.ns] = var1;
            this.sx[this.ns] = var2;
            this.sy[this.ns] = var3;
            this.sd[this.ns] = var4;
            this.ns++;
         }
      }

      public void grip(double var1, double var3, double var5) {
         this.grip(var1, var3, var3, var5);
      }

      public void grip(double var1, double var3, double var5, double var7) {
         if (this.ng < 1500) {
            if (this.ng == this.lat.length) {
               int var9 = Math.min(1500, Math.max(64, this.ng * 2));
               this.lat = Arrays.copyOf(this.lat, var9);
               this.speed = Arrays.copyOf(this.speed, var9);
               this.speedAlong = Arrays.copyOf(this.speedAlong, var9);
            }

            this.lat[this.ng] = var1;
            this.speed[this.ng] = var3;
            this.speedAlong[this.ng] = var5;
            this.ng++;
            this.latScale = Math.max(1.0E-6, var7);
         }
      }

      public int hits() {
         return this.hits;
      }

      public int samples() {
         return this.ns;
      }

      public int grips() {
         return this.ng;
      }
   }
}
