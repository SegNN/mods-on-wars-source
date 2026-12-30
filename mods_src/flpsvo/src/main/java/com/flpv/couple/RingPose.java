package com.flpv.couple;

import com.flpv.kpz.ExecutionScript;

public final class RingPose {
   public static final float KNEEL = 0.8F;
   public static final float WED = 6.6F;
   public static final float FADE = 0.45F;
   public static final double TAKE = 0.55;
   public static final double PUT = 1.5;
   public static final double UP = 1.75;
   public static final double HIS = 3.45;
   public static final double TOGETHER = 4.1;
   private static final double APART = 16.0;
   private static final double LOW = 5.9;

   private RingPose() {
   }

   public static double knee(boolean var0, double var1, boolean var3) {
      double var4 = var0 && var3 ? 1.0 : CarryPose.ease(var1 / (var0 ? 0.5 : 0.8F));
      return var0 ? var4 * (1.0 - CarryPose.ease((var1 - 1.75) / 0.75)) : var4;
   }

   public static double lower(double var0) {
      return 5.9 * var0;
   }

   public static CarryPose.Pair pair(
      boolean var0, double var1, boolean var3, double var4, double var6, double var8, double var10, double var12, double var14, double var16, double var18
   ) {
      CarryPose.Pair var20 = new CarryPose.Pair();
      var20.sa = var16;
      var20.sb = var18;
      double var21 = knee(var0, var1, var3);
      CarryPose.body(var20.a, var1, 99.0, 0.4, 0.4, 0.0, var6, var6, 0.0, 0.0, var8, var12, var16);
      CarryPose.body(var20.b, var1, 99.0, 0.45, 0.4, var0 ? CarryPose.ease(var1 / 0.45) : 0.0, var6, 16.0 - var6, 0.0, Math.PI, var10, var14, var18);

      for (ExecutionScript.Body var26 : new ExecutionScript.Body[]{var20.a, var20.b}) {
         for (int var27 = 0; var27 < 2; var27++) {
            CarryPose.hand(var26, var27 == 0, new double[3], 0.0, 0.0, 0.0, 0.0);
         }
      }

      kneel(var20.a, var21, var12 / var16);
      if (var0) {
         rings(var20, var1, var3, (var12 + var14) / 2.0);
      } else {
         offer(var20.a, var1, var21);
      }

      if (var0 && var1 > 4.1) {
         CarryPose.Pair var29 = CarryPose.pair(false, var1 - 4.1, var6, var1 > 5.1 ? var8 : 0.0, var1 > 5.1 ? var10 : 0.0, var12, var14, var16, var18);
         double var31 = CarryPose.ease((var1 - 4.1) / 0.5);
         blend(var20.a, var29.a, var31);
         blend(var20.b, var29.b, var31);
         var20.near = var20.near + (var29.near - var20.near) * var31;
      }

      if (var4 < 1.0) {
         CarryPose.Pair var30 = new CarryPose.Pair();
         CarryPose.body(var30.a, 1.0, 99.0, 0.4, 0.4, 0.0, var6, var6, 0.0, 0.0, 0.0, var12, var16);
         CarryPose.body(var30.b, 1.0, 99.0, 0.4, 0.4, 0.0, var6, var6, 0.0, Math.PI, 0.0, var14, var18);

         for (ExecutionScript.Body var35 : new ExecutionScript.Body[]{var30.a, var30.b}) {
            for (int var28 = 0; var28 < 2; var28++) {
               CarryPose.hand(var35, var28 == 0, new double[3], 0.0, 0.0, 0.0, 0.0);
            }
         }

         blend(var20.a, var30.a, 1.0 - var4);
         blend(var20.b, var30.b, 1.0 - var4);
         var20.near *= var4;
      }

      return var20;
   }

   private static void kneel(ExecutionScript.Body var0, double var1, double var3) {
      if (!(var1 <= 0.0)) {
         double var5 = Math.sin(Math.PI * var1);
         var0.hipY += 5.9 * var1;
         var0.hipZ = 1.2 * var1;
         mix(var0.rightFoot, -2.3, 24.0 + var3 - 0.8 * var1, 9.6, var1);
         mix(var0.leftFoot, 2.5, 24.0 + var3 - 0.8 * var5, -5.6, var1);
         mix(var0.rightKnee, -0.14, 1.0, -0.45, var1);
         mix(var0.leftKnee, 0.16, -0.2, -1.0, var1);
         var0.pitch = 0.16 * var5;
      }
   }

   private static void offer(ExecutionScript.Body var0, double var1, double var3) {
      double var5 = CarryPose.ease((var1 - 0.55) / 0.5);
      double var7 = CarryPose.ease((var1 - 0.95) / 0.4);
      double var9 = Math.sin(var1 * 2.1);
      var0.pitch += 0.05 * var3 + 0.012 * var9 * var3;
      var0.headPitch = -0.3 * var3;
      var0.headYaw = 0.03 * Math.sin(var1 * 0.7) * var3;
      double var11 = var0.hipY - 12.0 + 5.7 - 1.1 * var7 + 0.12 * var9;
      double var13 = -6.4 - 2.4 * var7;
      CarryPose.hand(var0, false, new double[]{1.5, var11, var13}, var5, 0.9, 0.7, 0.2);
      CarryPose.hand(var0, true, new double[]{-1.3, var11 - 2.2 * CarryPose.ease((var1 - 0.7) / 0.25) * (1.0 - var7), var13 + 0.3}, var5, -0.9, 0.7, 0.2);
   }

   private static void rings(CarryPose.Pair var0, double var1, boolean var3, double var4) {
      ExecutionScript.Body var6 = var0.a;
      ExecutionScript.Body var7 = var0.b;
      double var8 = (var0.sa + var0.sb) / 2.0;
      double var10 = Math.sin(var1 * 2.3) * 0.01;
      double var12 = var6.z - 8.0;
      double var14 = CarryPose.ease((var1 - 1.75) / 0.75);
      double var16 = CarryPose.ease((var1 - 0.1) / 0.45) * (1.0 - CarryPose.ease((var1 - 1.75 - 0.05) / 0.45));
      double var18 = CarryPose.ease((var1 - 0.85) / 0.55);
      double[] var20 = new double[]{2.4, 24.0 - 15.8 * var8 + var4, var12 - 0.6};
      CarryPose.hand(var7, true, CarryPose.in(var7, var20, var0.sb), var16, -0.7, 0.8, 0.3);
      double[] var21 = new double[]{1.5, var6.hipY - 12.0 + 4.6, -8.8};
      double[] var22 = CarryPose.in(var6, new double[]{var20[0] + 1.0, var20[1] + 1.5, var20[2] + 0.8}, var0.sa);
      double[] var23 = CarryPose.in(var6, new double[]{var20[0] - 1.6, var20[1] - 0.5, var20[2] + 3.4 - 2.6 * var18}, var0.sa);
      double var24 = var3 ? 1.0 : CarryPose.ease(var1 / 0.3);
      double var26 = Math.min(var24, 1.0 - CarryPose.ease((var1 - 1.75 - 0.05) / 0.45));
      double var28 = CarryPose.ease((var1 - 0.55 + 0.1) / 0.4);
      CarryPose.hand(var6, false, between(var21, var22, var28), var26, 0.9, 0.7, 0.2);
      CarryPose.hand(var6, true, between(new double[]{-1.3, var21[1], var21[2] + 0.3}, var23, var28), var26, -0.9, 0.7, 0.2);
      double var30 = CarryPose.ease((var1 - 2.35) / 0.45) * (1.0 - CarryPose.ease((var1 - 3.45 - 0.1) / 0.4));
      double var32 = CarryPose.ease((var1 - 2.85) / 0.5);
      double[] var34 = new double[]{-0.9, 24.0 - 17.0 * var8 + var4, var12 - 0.2};
      if (var30 > 0.0) {
         CarryPose.hand(var6, true, CarryPose.in(var6, var34, var0.sa), var30, -0.8, 0.7, 0.3);
         CarryPose.hand(var7, false, CarryPose.in(var7, new double[]{var34[0] - 0.9, var34[1] + 1.4, var34[2] - 0.6}, var0.sb), var30, 0.8, 0.7, 0.3);
         CarryPose.hand(
            var7, true, CarryPose.in(var7, new double[]{var34[0] + 1.6, var34[1] - 0.5, var34[2] - 3.4 + 2.6 * var32}, var0.sb), var30, -0.8, 0.7, 0.3
         );
      }

      var6.pitch += 0.2 * var26 * var28 * (1.0 - var14) + 0.14 * var30 + var10;
      var7.pitch += 0.1 * var16 + 0.14 * var30 - var10;
      var6.headPitch = -0.3 * (1.0 - var14) * (1.0 - 0.8 * var28 * var26) + 0.26 * var30;
      var7.headPitch = 0.36 * var16 * (1.0 - var14) + 0.26 * var30;
      var0.near = Math.max(Math.max(var16, var30), var26);
   }

   private static double[] between(double[] var0, double[] var1, double var2) {
      return new double[]{var0[0] + (var1[0] - var0[0]) * var2, var0[1] + (var1[1] - var0[1]) * var2, var0[2] + (var1[2] - var0[2]) * var2};
   }

   private static void mix(double[] var0, double var1, double var3, double var5, double var7) {
      var0[0] += (var1 - var0[0]) * var7;
      var0[1] += (var3 - var0[1]) * var7;
      var0[2] += (var5 - var0[2]) * var7;
   }

   private static void mix(double[] var0, double[] var1, double var2) {
      mix(var0, var1[0], var1[1], var1[2], var2);
   }

   private static void blend(ExecutionScript.Body var0, ExecutionScript.Body var1, double var2) {
      var0.x = var0.x + (var1.x - var0.x) * var2;
      var0.z = var0.z + (var1.z - var0.z) * var2;
      var0.turn = var0.turn + CarryPose.wrap(var1.turn - var0.turn) * var2;
      var0.hipX = var0.hipX + (var1.hipX - var0.hipX) * var2;
      var0.hipY = var0.hipY + (var1.hipY - var0.hipY) * var2;
      var0.hipZ = var0.hipZ + (var1.hipZ - var0.hipZ) * var2;
      var0.pitch = var0.pitch + (var1.pitch - var0.pitch) * var2;
      var0.roll = var0.roll + (var1.roll - var0.roll) * var2;
      var0.headPitch = var0.headPitch + (var1.headPitch - var0.headPitch) * var2;
      var0.headYaw = var0.headYaw + (var1.headYaw - var0.headYaw) * var2;
      var0.headRoll = var0.headRoll + (var1.headRoll - var0.headRoll) * var2;
      var0.headUp = var0.headUp + (var1.headUp - var0.headUp) * var2;
      mix(var0.rightHand, var1.rightHand, var2);
      mix(var0.leftHand, var1.leftHand, var2);
      mix(var0.rightFoot, var1.rightFoot, var2);
      mix(var0.leftFoot, var1.leftFoot, var2);
      mix(var0.rightElbow, var1.rightElbow, var2);
      mix(var0.leftElbow, var1.leftElbow, var2);
      mix(var0.rightKnee, var1.rightKnee, var2);
      mix(var0.leftKnee, var1.leftKnee, var2);
   }
}
