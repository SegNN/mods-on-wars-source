package com.flpv.couple;

import com.flpv.kpz.ExecutionScript;

public final class CarryPose {
   public static final float LIFT = 0.7F;
   public static final float DOWN = 0.5F;
   public static final float HUG = 2.5F;
   public static final float KISS = 1.5F;
   public static final double PIXEL = 0.05859375;
   private static final double HALF = Math.PI / 2;
   private static final double HIP_X = -3.6;
   private static final double ROOT_Z = -8.0;
   private static final double HIP_Y = 5.6;
   private static final double LEAN = -1.12;
   public static final double[] VIEW = new double[]{1.2, 1.8, -3.0};
   public static final double BEHIND = 5.12;
   public static final double TOUCH = 0.5;

   private CarryPose() {
   }

   public static double[] out(ExecutionScript.Body var0, double[] var1, double var2) {
      double[] var4 = ExecutionScript.turnY(new double[]{var1[0] * var2, 24.0 - (24.0 - var1[1]) * var2, var1[2] * var2}, var0.turn);
      var4[0] += var0.x;
      var4[2] += var0.z;
      return var4;
   }

   public static double[] in(ExecutionScript.Body var0, double[] var1, double var2) {
      double[] var4 = ExecutionScript.turnY(new double[]{var1[0] - var0.x, var1[1], var1[2] - var0.z}, -var0.turn);
      return new double[]{var4[0] / var2, 24.0 - (24.0 - var4[1]) / var2, var4[2] / var2};
   }

   private static double level(double var0, double var2, double var4) {
      return 24.0 - (24.0 - var0) * var2 / var4;
   }

   public static CarryPose.Arms arms(double var0, double[] var2, double var3, double var5, double var7, double var9, double var11, double var13) {
      CarryPose.Arms var15 = new CarryPose.Arms();
      ExecutionScript.Body var16 = var15.her;
      double var17 = ease(var0 / 0.5);
      double var19 = ease((var0 - 0.16) / 0.66);
      double var21 = ease((var0 - 0.42) / 0.58);
      double var23 = Math.sin(var5 * 1.9);
      double var25 = var9 * Math.cos(2.0 * var7) * 0.45 * var19;
      double var27 = var9 * Math.sin(var7) * 0.035 * var19;
      var16.x = lerp(var17, var2[0], -3.6 * var11);
      var16.z = lerp(var17, var2[2], -8.0 * var11);
      double var29 = var2[1] * (1.0 - var17) / var13;
      double var31 = level(5.6, var11, var13);
      var16.turn = var3 + wrap((Math.PI / 2) - var3) * var17;
      var16.hipY = lerp(var19, 12.0 + var29, var31) + var25;
      var16.pitch = lerp(var19, 0.0, -1.12) - 0.012 * var23 * var19;
      var16.roll = var27;
      var16.headPitch = lerp(var19, 0.0, -0.42) + 0.015 * var23 * var19;
      var16.headYaw = 0.62 * var21;
      var16.headRoll = -0.24 * var21;
      double var33 = 24.0 + var29;
      set(var16.rightFoot, -2.0, lerp(var19, var33, var31 + 4.6) + var25, lerp(var19, 0.0, -7.6));
      set(var16.leftFoot, 2.0, lerp(var19, var33, var31 + 3.6) + var25 * 0.8, lerp(var19, 0.0, -8.3));
      double[] var35 = new double[]{0.0, lerp(var19, 0.1, -1.0), lerp(var19, -1.0, -0.45)};
      set(var16.rightKnee, -0.1, var35[1], var35[2]);
      set(var16.leftKnee, 0.1, var35[1], var35[2]);
      double[] var36 = var16.back(-6.3, 10.8, -0.5);
      double[] var37 = in(var16, new double[]{5.8 * var11, level(1.7, var11, 1.0) + var25, 4.7 * var11}, var13);
      mix(var16.rightHand, var36, var37, var21);
      var16.rightHand[1] = var16.rightHand[1] - 7.5 * Math.sin(Math.PI * var21);
      set(var16.rightElbow, lerp(var21, -1.0, -0.1), lerp(var21, 0.35, -1.0), lerp(var21, 0.8, 0.0));
      mix(var16.leftHand, var16.back(6.3, 10.8, -0.5), var16.back(0.6, 7.6, -4.3 - 0.1 * var23), var21);
      set(var16.leftElbow, 1.0, lerp(var21, 0.35, 0.2), lerp(var21, 0.8, 0.5));
      copy(palm(var16, var16.back(0.5, 3.4, 4.3), var13, var11), var15.left);
      double[] var38 = var16.back(-2.1, 12.0, 0.0);
      double[] var39 = var16.back(2.1, 12.0, 0.0);
      double[] var40 = knee(var38, var16.rightFoot, var16.rightKnee);
      double[] var41 = knee(var39, var16.leftFoot, var16.leftKnee);
      double[] var42 = new double[3];
      double[] var43 = new double[3];

      for (int var44 = 0; var44 < 3; var44++) {
         var42[var44] = (var40[var44] + var41[var44]) / 2.0;
         var43[var44] = (var40[var44] - var38[var44] + var41[var44] - var39[var44]) / 12.0;
      }

      copy(
         palm(var16, new double[]{var42[0] - 1.0, var42[1] - var43[1] * 2.6 - var43[2] * 3.7, var42[2] - var43[2] * 2.6 + var43[1] * 3.7}, var13, var11),
         var15.right
      );
      var15.leftOn = ease(var0 / 0.32);
      var15.rightOn = ease((var0 - 0.06) / 0.32);
      return var15;
   }

   private static double[] palm(ExecutionScript.Body var0, double[] var1, double var2, double var4) {
      double[] var6 = out(var0, var1, var2);
      return new double[]{var6[0] / var4, 24.0 - (24.0 - var6[1]) / var4, var6[2] / var4};
   }

   public static ExecutionScript.Body own(CarryPose.Arms var0, double var1, double var3, double var5) {
      ExecutionScript.Body var7 = new ExecutionScript.Body();
      var7.z = 5.12;
      var7.pitch = 0.3 * var1;
      mix(
         var7.leftHand,
         new double[]{6.3, 10.8, -0.5},
         var7.in(new double[]{var0.left[0] + VIEW[0] * var1, var0.left[1] + VIEW[1] * var1, var0.left[2] + VIEW[2] * var1}),
         var0.leftOn
      );
      mix(
         var7.rightHand,
         new double[]{-6.3, 10.8, -0.5},
         var7.in(new double[]{var0.right[0] + VIEW[0] * var1, var0.right[1] + VIEW[1] * var1, var0.right[2] + VIEW[2] * var1}),
         var0.rightOn
      );
      set(var7.leftElbow, 0.55, 0.75, 0.6);
      set(var7.rightElbow, -0.55, 0.75, 0.6);
      walk(var7, var3, var5);
      return var7;
   }

   static void walk(ExecutionScript.Body var0, double var1, double var3) {
      double var5 = Math.cos(var1) * 0.9 * var3;
      set(var0.rightFoot, -2.0, 12.0 + 11.9 * Math.cos(var5), -11.9 * Math.sin(var5));
      set(var0.leftFoot, 2.0, 12.0 + 11.9 * Math.cos(var5), 11.9 * Math.sin(var5));
   }

   public static void shift(ExecutionScript.Body var0, double[] var1, double var2) {
      var0.x = var0.x + var1[0] * var2;
      var0.z = var0.z + var1[2] * var2;
      var0.hipY = var0.hipY + var1[1] * var2;

      for (double[] var7 : new double[][]{var0.rightHand, var0.leftHand, var0.rightFoot, var0.leftFoot}) {
         var7[1] += var1[1] * var2;
      }
   }

   static double[] knee(double[] var0, double[] var1, double[] var2) {
      double[] var3 = new double[]{var1[0] - var0[0], var1[1] - var0[1], var1[2] - var0[2]};
      double var4 = Math.sqrt(dot(var3, var3));
      double var6 = Math.min(var4, 11.999) / 2.0;
      double var8 = Math.sqrt(36.0 - var6 * var6);

      for (int var10 = 0; var10 < 3; var10++) {
         var3[var10] /= Math.max(1.0E-6, var4);
      }

      double var15 = dot(var2, var3);
      double[] var12 = new double[]{var2[0] - var3[0] * var15, var2[1] - var3[1] * var15, var2[2] - var3[2] * var15};
      double var13 = Math.max(1.0E-6, Math.sqrt(dot(var12, var12)));
      return new double[]{
         var0[0] + var3[0] * var6 + var12[0] / var13 * var8,
         var0[1] + var3[1] * var6 + var12[1] / var13 * var8,
         var0[2] + var3[2] * var6 + var12[2] / var13 * var8
      };
   }

   public static CarryPose.Pair pair(boolean var0, double var1, double var3, double var5, double var7, double var9, double var11, double var13, double var15) {
      CarryPose.Pair var17 = new CarryPose.Pair();
      var17.sa = var13;
      var17.sb = var15;
      double var18 = var0 ? 1.5 : 2.5;
      double var20 = 0.42;
      double var22 = var0 ? 0.5 : 0.52;
      double var24 = var17.near = ease(var1 / var20) * (1.0 - ease((var1 - var18 + var22) / var22));
      body(var17.a, var1, var18, var20, var22, var24, var3, var0 ? 5.6 : 2.9, var0 ? 0.4 : -2.7, 0.0, var5, var9, var13);
      body(var17.b, var1, var18, var20, var22, var24, var3, var0 ? 5.6 : 2.9, var0 ? 0.4 : -2.7, Math.PI, var7, var11, var15);
      if (var0) {
         kiss(var17, var1);
      } else {
         hug(var17, var1);
      }

      return var17;
   }

   public static void eyes(CarryPose.Pair var0, boolean var1, boolean var2, double var3) {
      ExecutionScript.Body var5 = var1 ? var0.a : var0.b;
      ExecutionScript.Body var6 = var1 ? var0.b : var0.a;
      double[] var7 = new double[]{-var5.x, 0.0, (var1 ? var3 : -var3) - var5.z};
      double[] var8 = ExecutionScript.turnY(
         new double[]{var2 && !var1 ? 4.6 * var0.near : 0.0, 0.0, var2 && !var1 ? 1.6 * var0.near : 0.0}, var1 ? 0.0 : Math.PI
      );
      var5.x = 0.0;
      var5.z = var1 ? var3 : -var3;
      var6.x = var6.x + (var7[0] + var8[0]);
      var6.z = var6.z + (var7[2] + var8[2]);
      double[] var9 = ExecutionScript.turnY(new double[]{0.0, 0.0, 5.12}, var5.turn);
      var5.x = var5.x + var9[0];
      var5.z = var5.z + var9[2];
      var5.pitch = var5.pitch + 0.22 * var0.near;
      var5.rightHand[2] = var5.rightHand[2] - 5.12 * var0.near;
      var5.leftHand[2] = var5.leftHand[2] - 5.12 * var0.near;
   }

   static void body(
      ExecutionScript.Body var0,
      double var1,
      double var3,
      double var5,
      double var7,
      double var9,
      double var11,
      double var13,
      double var15,
      double var17,
      double var19,
      double var21,
      double var23
   ) {
      double var25 = (var11 - var13) / var23;
      double var27 = var17 == 0.0 ? 1.0 : -1.0;
      var21 /= var23;
      var0.x = var27 * var15 * var9;
      var0.z = var27 * (var11 - (var11 - var13) * var9);
      var0.turn = var17 + var19 * (1.0 - ease(var1 / 0.3)) + var19 * ease((var1 - var3 + 0.32) / 0.3);
      var0.hipY = 12.0 + var21;

      for (int var29 = 0; var29 < 2; var29++) {
         double var30 = var29 == 0 ? (var1 - 0.02) / 0.24 : (var1 - 0.18) / 0.24;
         double var32 = var29 == 0 ? (var1 - var3 + var7 - 0.02) / 0.26 : (var1 - var3 + var7 - 0.2) / 0.26;
         double var34 = ease(var30) * (1.0 - ease(var32));
         double var36 = Math.sin(Math.PI * clamp(var30)) + Math.sin(Math.PI * clamp(var32));
         double[] var38 = var29 == 0 ? var0.rightFoot : var0.leftFoot;
         set(var38, var29 == 0 ? -2.1 : 2.1, 24.0 + var21 - Math.min(1.8, Math.abs(var25) * 0.12) * var36, var25 * (var9 - var34));
      }
   }

   private static void hug(CarryPose.Pair var0, double var1) {
      double var3 = ease((var1 - 0.16) / 0.5) * (1.0 - ease((var1 - 2.5 + 0.62) / 0.46));
      double var5 = Math.sin(var1 * 2.4) * 0.01 * var3;

      for (ExecutionScript.Body var10 : new ExecutionScript.Body[]{var0.a, var0.b}) {
         var10.pitch = 0.1 * var3 + var5;
         var10.roll = -0.09 * var3;
         var10.headPitch = 0.16 * var3;
         var10.headYaw = -0.1 * var3;
         var10.headRoll = -0.17 * var3;
      }

      for (ExecutionScript.Body var15 : new ExecutionScript.Body[]{var0.a, var0.b}) {
         ExecutionScript.Body var11 = var15 == var0.a ? var0.b : var0.a;
         hand(var15, true, var0.on(var15, var11.back(5.7, -1.4, 3.2)), var3, -0.3, -1.0, 0.1);
         hand(var15, false, var0.on(var15, var11.back(-6.5, 6.2, -0.3)), var3, 0.9, 0.5, 0.3);
      }
   }

   private static void kiss(CarryPose.Pair var0, double var1) {
      double var3 = ease((var1 - 0.1) / 0.34) * (1.0 - ease((var1 - 1.0) / 0.4));
      double var5 = ease((var1 - 0.24) / 0.24) * (1.0 - ease((var1 - 0.94) / 0.26));
      ExecutionScript.Body var7 = var0.a;
      ExecutionScript.Body var8 = var0.b;
      var7.pitch = 0.05 * var3 + 0.15 * var5;
      var7.headPitch = 0.04 * var3 + 0.03 * var5;
      var7.headYaw = -0.16 * var5;
      var7.headRoll = 0.07 * var5;
      var8.pitch = -0.02 * var3;
      var8.headYaw = 1.12 * ease((var1 - 0.12) / 0.3) * (1.0 - ease((var1 - 1.02) / 0.36));
      var8.headPitch = -0.05 * var3;
      var8.headRoll = -0.08 * var5;
      double var9 = 28.0 * (var0.sa - var0.sb);
      double var11 = Math.min(3.4, Math.abs(var9) * 0.7) * var3;
      if (var9 > 0.0) {
         var7.hipY = var7.hipY + var11 / var0.sa;
         var7.pitch = var7.pitch + Math.min(0.12, var9 * 0.03) * var5;
         var8.headPitch = var8.headPitch - Math.min(0.22, var9 * 0.05) * var5;
      } else {
         var8.hipY = var8.hipY + var11 / var0.sb;
         var7.headPitch = var7.headPitch - Math.min(0.2, -var9 * 0.045) * var5;
      }

      hand(var7, true, var0.on(var7, var8.back(8.4, 3.4, -0.6)), var3, -0.8, 0.7, 0.3);
      hand(var7, false, var0.on(var7, var8.back(-6.4, 7.8, -1.2)), var3, 0.8, 0.6, 0.3);
      hand(var8, true, var0.on(var8, var7.back(6.8, 6.4, -2.6)), var3 * 0.9, -0.8, 0.8, 0.4);
      hand(var8, false, var0.on(var8, var7.back(-6.4, 7.6, -1.6)), var3 * 0.9, 0.8, 0.8, 0.4);
   }

   static void hand(ExecutionScript.Body var0, boolean var1, double[] var2, double var3, double var5, double var7, double var9) {
      double var11 = var1 ? -1.0 : 1.0;
      mix(var1 ? var0.rightHand : var0.leftHand, var0.back(var11 * 6.3, 10.8, -0.5), var2, var3);
      set(var1 ? var0.rightElbow : var0.leftElbow, lerp(var3, var11, var5), lerp(var3, 0.35, var7), lerp(var3, 0.8, var9));
   }

   private static double clamp(double var0) {
      return Math.max(0.0, Math.min(1.0, var0));
   }

   public static double[] numbers(ExecutionScript.Body var0, double var1, double[] var3, double var4, double var6) {
      double[] var8 = ExecutionScript.turnY(new double[]{(var0.x - var3[0]) / var6, -var3[1] / var6, (var0.z - var3[2]) / var6}, -var0.turn);
      double[] var9 = var0.neck();
      double[] var10 = new double[47];
      var10[0] = var1 + Math.toDegrees(var0.turn);

      for (int var11 = 0; var11 < 3; var11++) {
         var10[1 + var11] = var9[var11] + var8[var11];
      }

      var10[4] = var0.pitch;
      var10[5] = var0.roll;
      var10[6] = 1.0;
      var10[7] = var0.headPitch;
      var10[8] = var0.headYaw;
      var10[9] = var0.headRoll;
      var10[10] = var0.headUp;
      limb(var10, 0, var0.back(-var4, 0.0, 0.0), var0.rightHand, var0.rightElbow, var8);
      limb(var10, 1, var0.back(var4, 0.0, 0.0), var0.leftHand, var0.leftElbow, var8);
      limb(var10, 2, var0.back(-2.1, 12.0, 0.0), var0.rightFoot, var0.rightKnee, var8);
      limb(var10, 3, var0.back(2.1, 12.0, 0.0), var0.leftFoot, var0.leftKnee, var8);
      return var10;
   }

   private static void limb(double[] var0, int var1, double[] var2, double[] var3, double[] var4, double[] var5) {
      for (int var6 = 0; var6 < 3; var6++) {
         var0[11 + 9 * var1 + var6] = var2[var6] + var5[var6];
         var0[14 + 9 * var1 + var6] = var3[var6] + var5[var6];
         var0[17 + 9 * var1 + var6] = var4[var6];
      }
   }

   public static double ease(double var0) {
      return ExecutionScript.ease(var0);
   }

   static double wrap(double var0) {
      return Math.atan2(Math.sin(var0), Math.cos(var0));
   }

   private static double lerp(double var0, double var2, double var4) {
      return var2 + (var4 - var2) * var0;
   }

   private static double dot(double[] var0, double[] var1) {
      return var0[0] * var1[0] + var0[1] * var1[1] + var0[2] * var1[2];
   }

   private static void mix(double[] var0, double[] var1, double[] var2, double var3) {
      for (int var5 = 0; var5 < 3; var5++) {
         var0[var5] = lerp(var3, var1[var5], var2[var5]);
      }
   }

   private static void copy(double[] var0, double[] var1) {
      System.arraycopy(var0, 0, var1, 0, 3);
   }

   private static void set(double[] var0, double var1, double var3, double var5) {
      var0[0] = var1;
      var0[1] = var3;
      var0[2] = var5;
   }

   public static final class Arms {
      public final ExecutionScript.Body her = new ExecutionScript.Body();
      public final double[] left = new double[3];
      public final double[] right = new double[3];
      public double leftOn;
      public double rightOn;
   }

   public static final class Pair {
      public final ExecutionScript.Body a = new ExecutionScript.Body();
      public final ExecutionScript.Body b = new ExecutionScript.Body();
      public double near;
      double sa = 1.0;
      double sb = 1.0;

      double[] on(ExecutionScript.Body var1, double[] var2) {
         return CarryPose.in(
            var1, CarryPose.out(var1 == this.a ? this.b : this.a, var2, var1 == this.a ? this.sb : this.sa), var1 == this.a ? this.sa : this.sb
         );
      }
   }
}
