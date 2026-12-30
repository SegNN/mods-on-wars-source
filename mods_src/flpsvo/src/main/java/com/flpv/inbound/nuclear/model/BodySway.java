package com.flpv.inbound.nuclear.model;

import java.util.Arrays;

public final class BodySway {
   static final double MASS = 75.0;
   static final double HEIGHT = 0.83;
   static final double INERTIA = 66.0;
   static final double MUSCLE_K = 40.5;
   static final double MUSCLE_B = 68.8;
   static final double GAIN_P = 943.9;
   static final double GAIN_D = 313.5;
   static final double DELAY = 0.097;
   static final double ACTIVATION_W = 16.8;
   static final double ACTIVATION_DAMPING = 0.99;
   static final double AREA = 0.6;
   static final double DRAG_AREA = 0.66;
   static final double DEPTH = 0.25;
   static final double HALF_WIDTH = 0.2;
   static final double G = 9.81;
   public static final int RATE = 100;
   static final double STEP = 0.001;
   public static final double FORWARD = Math.toRadians(8.0);
   public static final double BACK = Math.toRadians(4.5);
   public static final double SIDE = Math.toRadians(8.0);
   static final double STILL = Math.toRadians(0.01);
   static final double LONGEST = 20.0;
   static final double HEAD_MASS = 4.5;
   static final double NECK_HEIGHT = 1.43;
   static final double HEAD_LEVER = 0.2;
   static final double HEAD_INERTIA = 0.022;
   static final double NECK_INERTIA = 0.202;
   static final double NECK_HZ = 2.0;
   static final double NECK_DAMPING = 0.3;
   static final double NECK_RANGE = Math.toRadians(50.0);
   static final double HEAD_AREA = 0.03;
   static final double HEAD_DEPTH = 0.2;
   static final double HEAD_HALF_WIDTH = 0.077;
   static final double HEAD_DRAG_AREA = 0.015;
   static final double NECK_LAG = 7.37128712871287;

   private BodySway() {
   }

   public static double[] tilt(double var0, double var2, double var4, double var6, double var8, double var10) {
      return tilt(var0, var2, var4, var6, var6, var8, var10);
   }

   public static double[] tilt(double var0, double var2, double var4, double var6, double var8, double var10, double var12) {
      double[] var14 = motion(var0, var2, var4, var6, var8, var10, var12).body;
      return peak(var14, 0) < STILL ? new double[0] : var14;
   }

   public static BodySway.Motion motion(double var0, double var2, double var4, double var6, double var8, double var10, double var12) {
      if (var2 > 0.0 && var4 > 0.0 && var6 > 0.0) {
         int var14 = (int)Math.ceil(20000.0);
         int var15 = (int)Math.round(97.0);
         int var16 = (int)Math.round(10.0);
         double[] var17 = new double[var15];
         double[] var18 = new double[var15];
         double[] var19 = new double[var14 / var16 + 2];
         double[] var20 = new double[var14 / var16 + 2];
         int var21 = 1;
         double var22 = 610.6725;
         double var24 = 0.0;
         double var26 = 0.0;
         double var28 = var4 * jolt(var0, var2, var8) * 0.83 / 66.0;
         double var30 = 0.0;
         double var32 = 0.0;
         double var34 = 282.24;
         double var36 = 33.264;
         double var38 = Math.PI * 4;
         double var40 = var38 * var38;
         double var42 = 0.6 * var38;
         double var44 = 0.0;
         double var46 = 0.0;
         double var48 = -7.37128712871287 * var28 + var4 * jolt(var0, var2, var8, 0.03, 0.2, 0.077) * 0.2 / 0.202;

         for (int var50 = 0; var50 < var14; var50++) {
            double var51 = var50 * 0.001;
            double var53 = windShare(var51 / var6, (var51 + 0.001) / var6);
            double var55 = var4 * var2 * var53 * 0.66 * 0.83;
            double var57 = var28;
            int var59 = var50 % var15;
            double var60 = 943.9 * var17[var59] + 313.5 * var18[var59];
            var17[var59] = var26;
            var18[var59] = var28;
            var32 += (var34 * (var60 - var30) - var36 * var32) * 0.001;
            var30 += var32 * 0.001;
            double var62 = (var22 * Math.sin(var26) - var30 - 40.5 * var26 - 68.8 * var28 + var55) / 66.0;
            var28 += var62 * 0.001;
            var26 += var28 * 0.001;
            double var64 = var28;
            if (var26 > var10 || var26 < -var12) {
               var26 = var26 > 0.0 ? var10 : -var12;
               var28 = 0.0;
               Arrays.fill(var17, var26);
               Arrays.fill(var18, 0.0);
               var30 = 943.9 * var26;
               var32 = 0.0;
            }

            double var66 = var4 * var2 * var53 * 0.015 * 0.2 / 0.202;
            var48 += (-var40 * var44 - var42 * var48 + var66) * 0.001 - 7.37128712871287 * (var64 - var57);
            var44 += var48 * 0.001;
            var24 = Math.max(var24, Math.abs(var26));
            var46 = Math.max(var46, Math.abs(var44));
            boolean var68 = (var50 + 1) % var16 == 0;
            if (var68) {
               var19[var21] = var26;
               var20[var21++] = NECK_RANGE * Math.tanh(var44 / NECK_RANGE);
            }

            if (var51 > 3.0 * var6 && Math.abs(var26) < STILL && Math.abs(var28) < STILL && Math.abs(var44) < STILL && Math.abs(var48) < var38 * STILL) {
               if (!var68) {
                  var19[var21] = var26;
                  var20[var21++] = NECK_RANGE * Math.tanh(var44 / NECK_RANGE);
               }
               break;
            }
         }

         return var24 < STILL && var46 < STILL ? BodySway.Motion.NONE : new BodySway.Motion(Arrays.copyOf(var19, var21), Arrays.copyOf(var20, var21));
      } else {
         return BodySway.Motion.NONE;
      }
   }

   static double windShare(double var0, double var2) {
      return (windImpulse(var2) - windImpulse(var0)) / (var2 - var0);
   }

   private static double windImpulse(double var0) {
      double var2 = antiderivative(1.0) - antiderivative(0.0);
      return var0 <= 1.0 ? antiderivative(var0) - antiderivative(0.0) : 2.0 * var2 - (antiderivative(var0) - antiderivative(0.0));
   }

   private static double antiderivative(double var0) {
      double var2 = 1.0 - var0;
      return -Math.exp(-2.0 * var0) * (var2 * var2 / 2.0 - var2 / 2.0 + 0.25);
   }

   public static double jolt(double var0, double var2) {
      return jolt(var0, var2, Double.POSITIVE_INFINITY);
   }

   public static double jolt(double var0, double var2, double var4) {
      return jolt(var0, var2, var4, 0.6, 0.25, 0.2);
   }

   static double jolt(double var0, double var2, double var4, double var6, double var8, double var10) {
      if (var0 > 0.0 && var2 > 0.0 && var4 > 0.0) {
         double var12 = var0 / 1000.0;
         double var14 = 1000.0 * BlastModel.dynamicPressureKpa(var12);
         double var16 = BlastModel.frontSpeed(var12);
         double var18 = Math.sqrt(Math.min(1.0, var2 / var14));
         double var20 = 1000.0 * BlastInjury.reflectedKpa(var12);
         double var22 = 3.0 * var10 / var16;
         double var24 = var8 / var16;
         double var26 = 4.0 * var10 / var16;
         double var28 = Math.max(0.0, var20 - var0 - var14) * weighted(var22, 0.0, var4, 1.0);
         double var30 = var0 * (weighted(var24, 0.0, var4, 0.0) + weighted(var26, var24, var4, 1.0));
         return var6 * var18 * (var28 + var30);
      } else {
         return 0.0;
      }
   }

   private static double weighted(double var0, double var2, double var4, double var6) {
      byte var8 = 64;
      double var9 = 0.0;

      for (int var11 = 0; var11 < var8; var11++) {
         double var12 = (var11 + 0.5) / var8 * var0;
         double var14 = (var2 + var12) / var4;
         var9 += (1.0 - var6 * var12 / var0) * (1.0 - var14) * Math.exp(-var14);
      }

      return var9 * var0 / var8;
   }

   public static double peak(double[] var0, int var1) {
      double var2 = 0.0;

      for (int var4 = Math.max(0, var1); var4 < var0.length; var4++) {
         var2 = Math.max(var2, Math.abs(var0[var4]));
      }

      return var2;
   }

   public record Motion(double[] body, double[] neck) {
      static final BodySway.Motion NONE = new BodySway.Motion(new double[0], new double[0]);

      public boolean still() {
         return this.body.length < 2;
      }
   }
}
