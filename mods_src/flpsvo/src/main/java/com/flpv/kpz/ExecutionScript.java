package com.flpv.kpz;

public final class ExecutionScript {
   public static final int THROAT = 0;
   public static final int EYE = 1;
   public static final int KNEES = 2;
   public static final int COUNT = 3;
   private static final int[] TICKS = new int[]{74, 78, 134};
   private static final int[] LETHAL = new int[]{24, 28, 46};
   public static final double PIXEL = 0.05859375;
   private static final double HALF = Math.PI / 2;
   private static final double[][] ROOT_Z = new double[][]{{0.0, 8.5}, {0.45, 9.2}};
   private static final double[][] STEPS = new double[][]{
      {2.62, 2.88, 0.0}, {2.82, 3.12, 1.0}, {3.08, 3.36, 0.0}, {3.32, 3.62, 1.0}, {3.58, 3.84, 0.0}, {3.8, 4.06, 1.0}
   };
   private static final double[][] WALK_X = new double[][]{{0.0, 0.0}, {2.55, 0.0}, {3.15, -8.6}, {3.6, -11.0}, {4.0, -11.0}, {6.7, -11.0}};
   private static final double[][] WALK_Z = new double[][]{{0.45, 9.2}, {2.55, 9.2}, {3.15, 10.8}, {3.6, 15.0}, {4.0, 18.0}, {6.7, 18.0}};
   private static final double[][] WALK_TURN = new double[][]{{0.0, 0.0}, {2.55, 0.0}, {3.15, -0.55}, {3.7, -1.35}, {4.05, -Math.PI / 2}, {6.7, -Math.PI / 2}};

   private ExecutionScript() {
   }

   public static int ticks(int var0) {
      return TICKS[clamp(var0)];
   }

   public static int lethal(int var0) {
      return LETHAL[clamp(var0)];
   }

   public static int clamp(int var0) {
      return var0 >= 0 && var0 < 3 ? var0 : 0;
   }

   public static ExecutionScript.Frame frame(int var0, double var1, double var3, double var5, double var7) {
      ExecutionScript.Frame var9 = new ExecutionScript.Frame();
      var1 = Math.max(0.0, Math.min(var1, ticks(var0) / 20.0));
      switch (clamp(var0)) {
         case 1:
            eye(var9, var1, var3);
            break;
         case 2:
            knees(var9, var1, var3);
            break;
         default:
            throat(var9, var1, var3);
      }

      double var10 = 1.0 - ease(var1 / 0.4);
      var9.killer.x += (var5 - 0.0) * var10;
      var9.killer.z = var9.killer.z + (var7 - at(0.0, ROOT_Z)) * var10;
      return var9;
   }

   public static double[] place(int var0, double var1) {
      ExecutionScript.Frame var3 = frame(var0, Math.max(0.4, var1), 8.4, 0.0, at(0.0, ROOT_Z));
      return new double[]{var3.killer.x, var3.killer.z, var3.killer.turn};
   }

   private static void cuffed(ExecutionScript.Body var0, double var1, double var3) {
      double var5 = struggle(var1, 31.0) * 0.5;
      double[] var7 = var0.back(lerp(var3, -1.3, -5.6), lerp(var3, 9.6, 9.8), lerp(var3, 3.0, 0.6) + var5);
      double[] var8 = var0.back(lerp(var3, 1.3, 5.6), lerp(var3, 9.6, 9.8), lerp(var3, 3.0, 0.6) - var5);
      copy(var7, var0.rightHand);
      copy(var8, var0.leftHand);
      set(var0.rightElbow, -1.0, 0.1, 0.9);
      set(var0.leftElbow, 1.0, 0.1, 0.9);
   }

   private static double struggle(double var0, double var2) {
      return Math.sin(var0 * var2) * 0.7 + Math.sin(var0 * var2 * 1.7 + 1.0) * 0.3;
   }

   private static double[] onHead(ExecutionScript.Frame var0, double var1, double var3, double var5) {
      return var0.killer.in(var0.victim.out(var0.victim.head(var1, var3, var5)));
   }

   private static void feet(ExecutionScript.Body var0, double var1, double var3, double var5, double var7, double var9, double var11) {
      set(var0.rightFoot, var1, var3, var5);
      set(var0.leftFoot, var7, var9, var11);
   }

   private static void intoEye(ExecutionScript.Frame var0, double var1, double var3, double var5, double var7) {
      ExecutionScript.Body var9 = var0.victim;
      double[] var10 = var9.out(var9.head(-2.0, -4.4, -4.0));
      double[] var11 = norm(turnY(var9.headTurn(0.3 - 0.22 * var7, 0.3 - 0.22 * var7, 1.0), var9.turn));

      for (int var12 = 0; var12 < 3; var12++) {
         var0.blade[var12] = var11[var12];
         var0.grip[var12] = var10[var12] - var11[var12] * (var1 - var3 + var5);
      }
   }

   private static void throat(ExecutionScript.Frame var0, double var1, double var3) {
      ExecutionScript.Body var5 = var0.killer;
      ExecutionScript.Body var6 = var0.victim;
      double var7 = pulse(var1, 0.3, 1.5);
      double var9 = pulse(var1, 1.12, 1.5);
      var6.hipY = at(var1, 0.0, 12.0, 0.3, 12.0, 0.8, 17.4, 1.15, 17.2, 1.75, 17.5, 2.05, 17.5);
      var6.hipZ = at(var1, 0.0, 0.0, 0.3, 0.0, 0.8, -0.4, 1.75, -0.4) + 0.25 * var7 * struggle(var1, 24.0);
      var6.hipX = at(var1, 0.0, 0.0, 2.7, 0.0, 3.4, 0.6, 3.7, 0.8);
      var6.pitch = at(var1, 0.0, 0.0, 0.3, -0.06, 0.8, -0.3, 1.15, -0.31, 1.35, -0.38, 1.75, -0.26, 2.1, 0.02, 2.5, 0.3, 2.8, 0.34, 3.3, 0.16, 3.7, 0.1);
      var6.roll = at(var1, 0.0, 0.0, 2.55, 0.0, 2.9, 0.28, 3.3, 1.42, 3.45, 1.52, 3.7, 1.5);
      var6.headPitch = at(var1, 0.0, 0.0, 0.3, -0.3, 0.8, -0.76, 1.15, -0.8, 1.32, -1.0, 1.75, -0.78, 2.1, 0.1, 2.5, 0.62, 2.9, 0.6, 3.4, 0.32, 3.7, 0.3);
      var6.headYaw = at(var1, 0.0, 0.0, 2.0, 0.0, 2.6, 0.25, 3.7, 0.1) + 0.09 * var7 * struggle(var1, 23.0);
      var6.headRoll = at(var1, 0.0, 0.0, 0.8, 0.06, 1.8, 0.05, 2.5, 0.2, 2.9, 0.5, 3.3, 1.5, 3.45, 1.66, 3.7, 1.6);
      double var11 = ease((var1 - 1.95) / 0.55);
      feet(var6, -2.4, 24.0, at(var1, 0.0, 0.0, 0.8, -4.2), 2.4, 24.0, at(var1, 0.0, 0.0, 0.8, -3.0));
      onKnees(var6, var11, -2.6, at(var1, 1.9, -0.3, 2.5, -0.5, 2.8, -0.2, 3.3, 0.35, 3.7, 0.4), 2.6);
      double var13 = ease((var1 - 2.85) / 0.5);
      var6.hipY = var6.hipY + (21.6 - var6.hipY) * var13;
      var6.rightFoot[1] = var6.rightFoot[1] + 0.2 * var13;
      var6.leftFoot[1] = var6.leftFoot[1] - 3.2 * var13;
      cuffed(var6, var1 * var7, 0.0);
      kneeling(var6, var11);
      var5.z = at(var1, ROOT_Z);
      var5.x = at(var1, 0.0, 0.0, 0.5, -0.6, 1.9, -0.6, 2.4, 0.0);
      var5.hipY = at(var1, 0.0, 12.0, 0.5, 12.1, 1.9, 12.1, 2.4, 12.0);
      var5.pitch = at(var1, 0.0, 0.0, 0.35, 0.16, 0.8, 0.2, 1.2, 0.24, 1.75, 0.2, 2.2, 0.26, 2.8, 0.1, 3.7, 0.04) + 0.012 * Math.sin(var1 * 3.1);
      var5.roll = at(var1, 0.0, 0.0, 0.8, -0.05, 1.75, 0.06, 2.4, 0.0);
      var5.headPitch = at(var1, 0.0, 0.1, 0.5, 0.42, 1.75, 0.45, 2.3, 0.6, 3.0, 0.75, 3.7, 0.4);
      var5.headYaw = at(var1, 0.0, 0.0, 0.8, -0.1, 1.75, 0.14, 2.5, 0.0);
      var5.headRoll = at(var1, 0.0, 0.0, 0.8, 0.1, 1.75, -0.08, 2.4, 0.0);
      feet(var5, -2.4, 24.0, at(var1, 0.0, 0.0, 0.4, 1.4, 3.7, 1.2), 2.4, 24.0, at(var1, 0.0, 0.0, 0.4, -1.6, 3.7, -1.2));
      double var15 = ease((var1 - 0.05) / 0.35) * (1.0 - ease((var1 - 1.85) / 0.4));
      mix(var5.leftHand, new double[]{6.2, 10.7, -0.6}, onHead(var0, 0.8, -7.4, -4.4), var15);
      double var17 = pulse(var1, 1.82, 2.35);
      var5.leftHand[2] = var5.leftHand[2] - 3.2 * var17;
      var5.leftHand[1] = var5.leftHand[1] - 2.0 * var17;
      double var19 = ease((var1 - 0.35) / 0.55);
      double var21 = ease((var1 - 1.15) / 0.6);
      double var23 = ease((var1 - 1.8) / 0.7);
      double[] var25 = var6.out(var6.neck());
      double[] var26 = new double[]{var25[0] + lerp(var21, -1.6, -8.4), var25[1] + lerp(var21, -0.4, 0.9), var25[2] - lerp(var21, 4.4, 2.0)};
      double[] var27 = var5.out(new double[]{-6.4, 10.7, -2.0});
      double[] var28 = var5.out(new double[]{-7.4, 10.6, -3.4});

      for (int var29 = 0; var29 < 3; var29++) {
         var0.grip[var29] = lerp(var23, lerp(var19, var27[var29], var26[var29]), var28[var29]);
      }

      arc(var0.grip, var19 * (1.0 - var23), -2.4, 1.0);
      double[] var33 = turnY(new double[]{0.0, 0.75, -0.66}, var5.turn);
      double[] var30 = new double[]{lerp(var21, 1.0, 0.72), lerp(var21, 0.02, -0.1), lerp(var21, 0.28, -0.7)};
      double[] var31 = turnY(new double[]{0.25, 0.8, -0.55}, var5.turn);

      for (int var32 = 0; var32 < 3; var32++) {
         var0.blade[var32] = lerp(var23, lerp(var19, var33[var32], var30[var32]), var31[var32]);
      }

      inHand(var0);
   }

   private static void eye(ExecutionScript.Frame var0, double var1, double var3) {
      ExecutionScript.Body var5 = var0.killer;
      ExecutionScript.Body var6 = var0.victim;
      double var7 = pulse(var1, 0.3, 1.42);
      double var9 = pulse(var1, 1.4, 2.0);
      var6.hipY = at(var1, 0.0, 12.0, 0.3, 12.0, 0.85, 18.2, 1.3, 18.0, 1.5, 18.6, 2.2, 18.4);
      var6.hipZ = at(var1, 0.0, 0.0, 0.3, 0.0, 0.85, -0.4) + 0.25 * var7 * struggle(var1, 24.0);
      var6.pitch = at(
         var1, 0.0, 0.0, 0.3, -0.06, 0.85, -0.26, 1.3, -0.27, 1.5, -0.36, 2.22, -0.28, 2.7, 0.2, 2.9, 0.3, 3.2, 0.85, 3.48, 1.6, 3.6, 1.5, 3.9, 1.55
      );
      var6.roll = at(var1, 0.0, 0.0, 2.6, 0.0, 3.1, 0.1, 3.5, 0.0);
      var6.headPitch = at(var1, 0.0, 0.0, 0.3, -0.3, 0.85, -0.62, 1.3, -0.66, 1.5, -0.82, 2.22, -0.66, 2.7, 0.5, 2.9, 0.55, 3.3, 0.8, 3.5, 1.35, 3.9, 1.4);
      var6.headYaw = at(var1, 0.0, 0.0, 2.5, 0.0, 3.0, -0.2, 3.5, -0.45, 3.9, -0.5) + 0.08 * var7 * struggle(var1, 23.0) + 0.05 * var9 * struggle(var1, 60.0);
      var6.headRoll = at(var1, 0.0, 0.0, 0.85, 0.0, 2.2, 0.0, 2.8, -0.15, 3.9, -0.1);
      var6.headUp = at(var1, 0.0, 0.0, 3.1, 0.0, 3.5, 1.8, 3.9, 2.0);
      double var11 = ease((var1 - 2.2) / 0.5);
      feet(var6, -2.4, 24.0, at(var1, 0.0, 0.0, 0.85, -4.6), 2.4, 24.0, at(var1, 0.0, 0.0, 0.85, -3.2));
      onKnees(var6, var11, -2.6, at(var1, 2.1, -0.2, 2.7, -0.35, 2.9, -0.3, 3.25, 0.7, 3.5, Math.PI / 2, 3.9, Math.PI / 2), 2.6);
      kneeling(var6, var11);
      cuffed(var6, var1 * Math.max(var7, var9), 0.0);
      var5.z = at(var1, ROOT_Z);
      var5.x = at(var1, 0.0, 0.0, 0.5, 0.0, 3.9, 0.0);
      var5.hipY = at(var1, 0.0, 12.0, 0.5, 12.2, 1.4, 12.4, 1.52, 12.9, 2.1, 12.4, 2.6, 12.0);
      var5.pitch = at(var1, 0.0, 0.0, 0.35, 0.16, 0.85, 0.1, 1.3, 0.0, 1.42, 0.09, 1.55, 0.1, 2.1, 0.04, 2.4, 0.24, 2.8, 0.1, 3.9, 0.04)
         + 0.012 * Math.sin(var1 * 3.1);
      var5.roll = at(var1, 0.0, 0.0, 1.3, 0.08, 1.45, -0.05, 2.1, 0.0);
      var5.headPitch = at(var1, 0.0, 0.1, 0.5, 0.4, 1.4, 0.34, 2.1, 0.38, 2.9, 0.72, 3.9, 0.5);
      var5.headYaw = at(var1, 0.0, 0.0, 0.8, -0.12, 2.2, -0.12, 2.8, 0.0);
      var5.headRoll = at(var1, 0.0, 0.0, 0.8, -0.1, 2.2, -0.1, 2.8, 0.0);
      feet(var5, -2.6, 24.0, at(var1, 0.0, 0.0, 0.4, 1.6, 3.9, 1.4), 2.6, 24.0, at(var1, 0.0, 0.0, 0.4, -1.4, 3.9, -1.2));
      double var13 = ease((var1 - 0.05) / 0.35) * (1.0 - ease((var1 - 2.24) / 0.3));
      double var15 = pulse(var1, 2.2, 2.7);
      mix(var5.leftHand, new double[]{6.2, 10.7, -0.6}, onHead(var0, 2.2, -7.6, -3.4), var13);
      var5.leftHand[2] = var5.leftHand[2] - 3.4 * var15;
      var5.leftHand[1] = var5.leftHand[1] - 2.4 * var15;
      knife(var0, 1, var1, var3, 0.4, 1.05, 1.3, 1.42, 1.98, 2.2, 2.85, new double[]{-7.2, 10.8, -3.0});
      inHand(var0);
   }

   private static void knees(ExecutionScript.Frame var0, double var1, double var3) {
      ExecutionScript.Body var5 = var0.killer;
      ExecutionScript.Body var6 = var0.victim;
      double var7 = pulse(var1, 0.3, 2.3);
      double var9 = pulse(var1, 2.28, 3.1);
      var6.hipY = at(var1, 0.0, 12.0, 0.35, 12.0, 0.7, 14.2, 1.05, 18.4, 3.0, 18.8, 3.25, 20.6, 3.55, 22.0, 6.7, 22.0);
      var6.hipZ = at(var1, 0.0, 0.0, 0.35, 0.0, 0.7, 0.3, 1.05, 0.4, 2.9, 0.6, 3.55, 1.6, 6.7, 1.6) + 0.2 * var7 * struggle(var1, 22.0);
      var6.pitch = at(
         var1,
         0.0,
         0.0,
         0.35,
         -0.05,
         0.7,
         0.2,
         1.05,
         0.42,
         1.3,
         0.16,
         1.65,
         -0.16,
         2.3,
         -0.18,
         2.4,
         -0.1,
         2.8,
         -0.28,
         3.2,
         -1.02,
         3.52,
         -1.62,
         3.66,
         -1.52,
         6.7,
         -1.54
      );
      var6.headPitch = at(
         var1,
         0.0,
         0.0,
         0.35,
         -0.2,
         0.7,
         0.4,
         1.05,
         0.62,
         1.3,
         0.1,
         1.65,
         -0.62,
         2.3,
         -0.66,
         2.42,
         -0.84,
         2.8,
         -0.8,
         3.2,
         -1.15,
         3.52,
         -1.72,
         3.66,
         -1.5,
         4.9,
         -1.52,
         5.12,
         -1.4,
         5.3,
         -1.28,
         5.6,
         -1.52,
         6.7,
         -1.54
      );
      var6.headYaw = 0.09 * var7 * struggle(var1, 21.0) + 0.05 * var9 * struggle(var1, 60.0);
      var6.headRoll = at(var1, 0.0, 0.0, 2.6, 0.0, 3.6, 0.1, 5.2, 0.06, 5.6, 0.18, 6.7, 0.18);
      var6.headUp = at(var1, 0.0, 0.0, 3.2, 0.2, 3.55, 2.0, 6.7, 2.0);
      double var11 = ease((var1 - 3.0) / 0.6);
      double var13 = ease((var1 - 0.45) / 0.55);
      double var15 = ease((var1 - 3.0) / 0.5);
      double var17 = at(var1, 0.0, 24.0, 0.5, 24.0, 1.05, 22.3, 3.0, 22.3, 3.3, 21.4, 3.7, 22.6, 4.3, 22.2, 6.7, 22.2);
      feet(
         var6,
         at(var1, 0.0, -2.2, 1.05, -2.6, 3.0, -2.6, 3.3, -5.2, 3.7, -3.6, 4.4, -4.2),
         var17,
         at(var1, 0.0, 0.0, 0.5, 0.0, 1.05, 3.7, 3.0, 3.7, 3.3, -0.6, 3.7, -5.6, 4.4, -9.4, 6.7, -9.6),
         at(var1, 0.0, 2.2, 1.05, 2.6, 3.0, 2.6, 3.35, 5.4, 3.8, 3.4, 4.7, 4.6),
         var17,
         at(var1, 0.0, 0.0, 0.5, 0.0, 1.05, 3.5, 3.05, 3.5, 3.38, -0.4, 3.8, -4.6, 4.7, -8.8, 6.7, -9.0)
      );
      onKnees(var6, var13 * (1.0 - ease((var1 - 2.95) / 0.35)), -4.5, at(var1, 0.5, 0.1, 1.05, -0.95, 1.3, -0.8, 2.3, -0.85, 2.42, -1.0, 3.1, -1.1), 2.6);
      kneeling(var6, var13);
      if (var15 > 0.0) {
         mixInto(var6.rightKnee, new double[]{-0.35, -1.0, -0.35}, var15);
         mixInto(var6.leftKnee, new double[]{0.45, -1.0, -0.35}, var15);
      }

      cuffed(var6, var1 * Math.max(var7 * 0.8, var9), var11);
      var5.x = at(var1, WALK_X);
      var5.z = var1 < 0.45 ? at(var1, ROOT_Z) : at(var1, WALK_Z);
      var5.turn = at(var1, WALK_TURN);
      double var19 = ease((var1 - 4.0) / 0.55) * (1.0 - ease((var1 - 5.55) / 0.6));
      var5.hipY = at(var1, 0.0, 12.0, 0.5, 12.3, 0.9, 13.4, 1.4, 12.5, 2.2, 12.2, 2.36, 13.2, 2.7, 12.3, 3.2, 12.6, 4.0, 12.3) + 5.2 * var19;
      var5.hipZ = 1.0 * var19;
      var5.pitch = at(
            var1,
            0.0,
            0.0,
            0.35,
            0.18,
            0.9,
            0.52,
            1.4,
            0.24,
            2.1,
            0.02,
            2.32,
            0.1,
            2.6,
            0.12,
            2.85,
            0.24,
            3.3,
            0.5,
            3.8,
            0.36,
            4.3,
            0.3,
            4.8,
            0.5,
            5.05,
            0.46,
            5.35,
            0.22,
            5.7,
            0.32,
            6.2,
            0.1,
            6.7,
            0.02
         )
         + 0.012 * Math.sin(var1 * 3.1);
      var5.roll = at(var1, 0.0, 0.0, 2.1, 0.08, 2.32, -0.06, 2.7, 0.0, 3.2, -0.12, 3.8, 0.0, 4.8, -0.06, 5.35, 0.06, 6.0, 0.0);
      var5.headPitch = at(var1, 0.0, 0.1, 0.5, 0.5, 1.05, 0.8, 1.6, 0.4, 2.3, 0.36, 2.7, 0.42, 3.3, 0.85, 4.3, 0.8, 5.0, 0.85, 5.5, 0.55, 6.0, 0.5, 6.7, 0.15);
      var5.headYaw = at(var1, 0.0, 0.0, 2.7, 0.1, 3.3, 0.45, 4.0, 0.1, 4.8, 0.0, 5.4, -0.12, 6.7, 0.0);
      if (var1 < 2.62) {
         feet(var5, -2.6, 24.0, at(var1, 0.0, 0.0, 0.4, 1.8, 2.62, 1.6), 2.6, 24.0, at(var1, 0.0, 0.0, 0.4, -1.6, 2.62, -1.4));
      } else {
         copy(var5.in(step(var1, 0)), var5.rightFoot);
         copy(var5.in(step(var1, 1)), var5.leftFoot);
      }

      if (var19 > 0.0) {
         mixInto(var5.rightFoot, new double[]{-2.5, 22.4, 6.8}, var19);
         mixInto(var5.leftFoot, new double[]{2.9, 24.0, -4.2}, var19);
         mixInto(var5.rightKnee, new double[]{-0.2, 1.0, -1.0}, var19);
         mixInto(var5.leftKnee, new double[]{0.2, -1.0, -1.0}, var19);
      }

      double[] var21 = new double[]{6.2, 10.7, -0.6};
      double[] var22 = var5.in(var6.out(var6.back(5.0, -0.6, 0.5)));
      double[] var23 = onHead(var0, 2.2, -7.6, -3.4);
      double var24 = ease((var1 - 0.05) / 0.35);
      double var26 = ease((var1 - 1.15) / 0.4);
      double var28 = ease((var1 - 3.0) / 0.4);
      double var30 = ease((var1 - 4.35) / 0.45);
      double var32 = ease((var1 - 5.0) / 0.3);
      mix(var5.leftHand, var22, var23, var26);
      mix(var5.leftHand, var21, var5.leftHand, var24 * (1.0 - var28));
      mix(var5.leftHand, var5.leftHand, onHead(var0, 2.6, -6.6, -4.6), var30 * (1.0 - var32));
      if (var30 * (1.0 - var32) < 1.0) {
         var5.leftHand[2] = var5.leftHand[2] - 2.2 * var19 * (1.0 - var30 * (1.0 - var32));
      }

      double[] var34 = var5.out(new double[]{-6.6, 10.8, -2.6});
      if (var1 < 2.62) {
         knife(var0, 2, var1, var3, 1.35, 1.95, 2.2, 2.32, 99.0, 99.0, 99.0, null);
         double[] var35 = var0.grip;
         copy(var5.in(var35), var5.rightHand);
      } else {
         if (var1 < 5.02) {
            intoEye(var0, var3, 4.6, 0.0, ease((var1 - 2.9) / 0.6));
            var0.held = false;
            double var43 = ease((var1 - 2.62) / 0.4);
            double var44 = ease((var1 - 4.3) / 0.5);
            double[] var45 = new double[]{var34[0], var34[1], var34[2]};
            double[] var46 = new double[3];

            for (int var41 = 0; var41 < 3; var41++) {
               var46[var41] = lerp(var44, lerp(var43, var0.grip[var41], var45[var41]), var0.grip[var41]);
            }

            var46[1] -= 2.0 * Math.sin(Math.PI * var44);
            copy(var5.in(var46), var5.rightHand);
            set(var0.width, 1.0, 0.0, 0.0);
            return;
         }

         double var42 = pull((var1 - 5.02) / 0.34);
         double var37 = ease((var1 - 5.42) / 0.7);
         intoEye(var0, var3, 4.6, var42 * 8.5, 1.0);
         double[] var39 = turnY(new double[]{0.1, 0.85, -0.5}, var5.turn);

         for (int var40 = 0; var40 < 3; var40++) {
            var0.grip[var40] = lerp(var37, var0.grip[var40], var34[var40]);
            var0.blade[var40] = lerp(var37, var0.blade[var40], var39[var40]);
         }

         arc(var0.grip, var37, -2.2, 1.0);
         var0.blade = norm(var0.blade);
      }

      inHand(var0);
   }

   private static void knife(
      ExecutionScript.Frame var0,
      int var1,
      double var2,
      double var4,
      double var6,
      double var8,
      double var10,
      double var12,
      double var14,
      double var16,
      double var18,
      double[] var20
   ) {
      ExecutionScript.Body var21 = var0.killer;
      double var22 = ease((var2 - var6) / (var8 - var6));
      double var24 = pull((var2 - var10) / (var12 - var10));
      double var26 = pull((var2 - var14) / (var16 - var14));
      double var28 = pulse(var2, var8 - 0.2, var10 + 0.02);
      intoEye(var0, var4, 4.6, 0.0, 0.0);
      double[] var30 = (double[])var0.grip.clone();
      double[] var31 = (double[])var0.blade.clone();
      double[] var32 = new double[]{var30[0] - 4.0 - 0.3 * var28, var30[1] - 4.4 - 0.6 * var28, var30[2] + 2.4 + 0.8 * var28};
      double[] var33 = new double[3];

      for (int var34 = 0; var34 < 3; var34++) {
         var33[var34] = var30[var34] + var31[var34] * 4.5 - var32[var34];
      }

      var33 = norm(var33);
      double[] var43 = var21.out(new double[]{-6.4, 10.7, -2.0});
      double[] var35 = turnY(new double[]{0.0, 0.75, -0.66}, var21.turn);

      for (int var36 = 0; var36 < 3; var36++) {
         var0.grip[var36] = lerp(var24, lerp(var22, var43[var36], var32[var36]), var30[var36]);
         var0.blade[var36] = lerp(var24, lerp(var22, var35[var36], var33[var36]), var31[var36]);
      }

      if (var24 <= 0.0) {
         var0.grip[0] = var0.grip[0] - 3.4 * Math.sin(Math.PI * var22);
         var0.grip[2] = var0.grip[2] - 2.0 * Math.sin(Math.PI * var22);
      }

      if (var2 > var16) {
         ExecutionScript.Frame var44 = frame(var1, var16, var4, 0.0, at(0.0, ROOT_Z));
         double var37 = ease((var2 - var16) / (var18 - var16));
         double[] var39 = var21.out((double[])var20.clone());
         double[] var40 = turnY(new double[]{0.1, 0.85, -0.5}, var21.turn);

         for (int var41 = 0; var41 < 3; var41++) {
            var0.grip[var41] = lerp(var37, var44.grip[var41], var39[var41]);
            var0.blade[var41] = lerp(var37, var44.blade[var41], var40[var41]);
         }
      } else if (var2 > var14) {
         for (int var45 = 0; var45 < 3; var45++) {
            var0.grip[var45] = var30[var45] - var31[var45] * (var4 > 9.0 ? 3.4 : 4.6) * var26;
         }
      }

      var0.blade = norm(var0.blade);
   }

   private static void inHand(ExecutionScript.Frame var0) {
      var0.blade = norm(var0.blade);
      copy(var0.killer.in(var0.grip), var0.killer.rightHand);
      set(var0.killer.rightElbow, -1.0, 0.45, 0.45);
      set(var0.width, 1.0, 0.0, 0.0);
   }

   private static void onKnees(ExecutionScript.Body var0, double var1, double var3, double var5, double var7) {
      var0.hipY = lerp(var1, var0.hipY, 22.0 - 5.98 * Math.cos(var5));
      var0.hipZ = lerp(var1, var0.hipZ, var3 - 5.98 * Math.sin(var5));
      mixInto(var0.rightFoot, new double[]{-var7, 22.2, var3 + 5.9}, var1);
      mixInto(var0.leftFoot, new double[]{var7, 22.2, var3 + 5.9}, var1);
   }

   private static void kneeling(ExecutionScript.Body var0, double var1) {
      set(var0.rightKnee, -0.12, lerp(var1, 0.1, 0.6), -1.0);
      set(var0.leftKnee, 0.12, lerp(var1, 0.1, 0.6), -1.0);
   }

   private static double[] step(double var0, int var2) {
      double[] var3 = stand(2.5, var2);

      for (double[] var7 : STEPS) {
         if ((int)var7[2] == var2 && !(var0 < var7[0])) {
            double[] var8 = stand(Math.min(4.2, var7[1] + 0.16), var2);
            double var9 = Math.min(1.0, (var0 - var7[0]) / (var7[1] - var7[0]));
            double var11 = ease(var9);
            double[] var13 = new double[]{lerp(var11, var3[0], var8[0]), 24.0 - 2.4 * Math.sin(Math.PI * var9), lerp(var11, var3[2], var8[2])};
            if (var9 < 1.0) {
               return var13;
            }

            var3 = var8;
         }
      }

      return var3;
   }

   private static double[] stand(double var0, int var2) {
      ExecutionScript.Body var3 = new ExecutionScript.Body();
      var3.x = at(var0, WALK_X);
      var3.z = at(var0, WALK_Z);
      var3.turn = at(var0, WALK_TURN);
      return var3.out(new double[]{var2 == 0 ? -2.6 : 2.6, 24.0, var2 == 0 ? 1.4 : -1.2});
   }

   static double at(double var0, double... var2) {
      int var3 = var2.length / 2;
      if (var0 <= var2[0]) {
         return var2[1];
      } else if (var0 >= var2[2 * var3 - 2]) {
         return var2[2 * var3 - 1];
      } else {
         int var4 = 0;

         while (var0 > var2[2 * var4 + 2]) {
            var4++;
         }

         double var5 = var2[2 * var4 + 2] - var2[2 * var4];
         double var7 = (var0 - var2[2 * var4]) / var5;
         double var9 = slope(var2, var3, var4);
         double var11 = slope(var2, var3, var4 + 1);
         double var13 = var7 * var7;
         double var15 = var13 * var7;
         return (2.0 * var15 - 3.0 * var13 + 1.0) * var2[2 * var4 + 1]
            + (var15 - 2.0 * var13 + var7) * var5 * var9
            + (3.0 * var13 - 2.0 * var15) * var2[2 * var4 + 3]
            + (var15 - var13) * var5 * var11;
      }
   }

   private static double at(double var0, double[][] var2) {
      double[] var3 = new double[var2.length * 2];

      for (int var4 = 0; var4 < var2.length; var4++) {
         var3[2 * var4] = var2[var4][0];
         var3[2 * var4 + 1] = var2[var4][1];
      }

      return at(var0, var3);
   }

   private static double slope(double[] var0, int var1, int var2) {
      if (var2 != 0 && var2 != var1 - 1) {
         double var3 = var0[2 * var2] - var0[2 * var2 - 2];
         double var5 = var0[2 * var2 + 2] - var0[2 * var2];
         double var7 = (var0[2 * var2 + 1] - var0[2 * var2 - 1]) / var3;
         double var9 = (var0[2 * var2 + 3] - var0[2 * var2 + 1]) / var5;
         if (var7 * var9 <= 0.0) {
            return 0.0;
         } else {
            double var11 = 2.0 * var5 + var3;
            double var13 = var5 + 2.0 * var3;
            return (var11 + var13) / (var11 / var7 + var13 / var9);
         }
      } else {
         return 0.0;
      }
   }

   public static double ease(double var0) {
      var0 = Math.max(0.0, Math.min(1.0, var0));
      return var0 * var0 * var0 * (10.0 + var0 * (-15.0 + 6.0 * var0));
   }

   private static double pull(double var0) {
      var0 = Math.max(0.0, Math.min(1.0, var0));
      return var0 * var0 * (2.2 - 1.2 * var0);
   }

   private static double pulse(double var0, double var2, double var4) {
      double var6 = Math.min(0.25, (var4 - var2) / 2.0);
      return ease((var0 - var2) / var6) * (1.0 - ease((var0 - var4 + var6) / var6));
   }

   private static void arc(double[] var0, double var1, double var3, double var5) {
      double var7 = Math.sin(Math.PI * Math.max(0.0, Math.min(1.0, var1)));
      var0[1] += var3 * var7;
      var0[0] -= var5 * var7;
   }

   private static double lerp(double var0, double var2, double var4) {
      return var2 + (var4 - var2) * var0;
   }

   private static void mix(double[] var0, double[] var1, double[] var2, double var3) {
      for (int var5 = 0; var5 < 3; var5++) {
         var0[var5] = lerp(var3, var1[var5], var2[var5]);
      }
   }

   private static void mixInto(double[] var0, double[] var1, double var2) {
      for (int var4 = 0; var4 < 3; var4++) {
         var0[var4] = lerp(var2, var0[var4], var1[var4]);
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

   static double[] norm(double[] var0) {
      double var1 = Math.sqrt(var0[0] * var0[0] + var0[1] * var0[1] + var0[2] * var0[2]);
      return var1 < 1.0E-9 ? new double[]{0.0, 1.0, 0.0} : new double[]{var0[0] / var1, var0[1] / var1, var0[2] / var1};
   }

   public static double[] turnX(double[] var0, double var1) {
      double var3 = Math.cos(var1);
      double var5 = Math.sin(var1);
      double var7 = var0[1] * var3 - var0[2] * var5;
      var0[2] = var0[1] * var5 + var0[2] * var3;
      var0[1] = var7;
      return var0;
   }

   public static double[] turnY(double[] var0, double var1) {
      double var3 = Math.cos(var1);
      double var5 = Math.sin(var1);
      double var7 = var0[0] * var3 + var0[2] * var5;
      var0[2] = -var0[0] * var5 + var0[2] * var3;
      var0[0] = var7;
      return var0;
   }

   public static double[] turnZ(double[] var0, double var1) {
      double var3 = Math.cos(var1);
      double var5 = Math.sin(var1);
      double var7 = var0[0] * var3 - var0[1] * var5;
      var0[1] = var0[0] * var5 + var0[1] * var3;
      var0[0] = var7;
      return var0;
   }

   public static final class Body {
      public double x;
      public double z;
      public double turn;
      public double hipX;
      public double hipY = 12.0;
      public double hipZ;
      public double pitch;
      public double roll;
      public double headPitch;
      public double headYaw;
      public double headRoll;
      public double headUp;
      public final double[] rightHand = new double[3];
      public final double[] leftHand = new double[3];
      public final double[] rightFoot = new double[]{-2.0, 24.0, 0.0};
      public final double[] leftFoot = new double[]{2.0, 24.0, 0.0};
      public final double[] rightElbow = new double[]{-1.0, 0.35, 0.8};
      public final double[] leftElbow = new double[]{1.0, 0.35, 0.8};
      public final double[] rightKnee = new double[]{-0.12, 0.1, -1.0};
      public final double[] leftKnee = new double[]{0.12, 0.1, -1.0};

      public double[] neck() {
         return this.back(0.0, 0.0, 0.0);
      }

      public double[] back(double var1, double var3, double var5) {
         double[] var7 = ExecutionScript.turnZ(ExecutionScript.turnX(new double[]{var1, var3 - 12.0, var5}, this.pitch), this.roll);
         return new double[]{this.hipX + var7[0], this.hipY + var7[1], this.hipZ + var7[2]};
      }

      public double[] head(double var1, double var3, double var5) {
         double[] var7 = this.headTurn(var1, var3, var5);
         double[] var8 = this.neck();
         return new double[]{var8[0] + var7[0], var8[1] - this.headUp + var7[1], var8[2] + var7[2]};
      }

      public double[] headTurn(double var1, double var3, double var5) {
         return ExecutionScript.turnZ(ExecutionScript.turnY(ExecutionScript.turnX(new double[]{var1, var3, var5}, this.headPitch), this.headYaw), this.headRoll);
      }

      public double[] out(double[] var1) {
         double[] var2 = ExecutionScript.turnY((double[])var1.clone(), this.turn);
         var2[0] += this.x;
         var2[2] += this.z;
         return var2;
      }

      public double[] in(double[] var1) {
         return ExecutionScript.turnY(new double[]{var1[0] - this.x, var1[1], var1[2] - this.z}, -this.turn);
      }
   }

   public static final class Frame {
      public final ExecutionScript.Body killer = new ExecutionScript.Body();
      public final ExecutionScript.Body victim = new ExecutionScript.Body();
      public double[] grip = new double[3];
      public double[] blade = new double[]{0.0, 1.0, 0.0};
      public double[] width = new double[]{0.0, 0.0, 1.0};
      public boolean held = true;
   }
}
