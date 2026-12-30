package com.flpv.ragdoll.api;

public final class HumanoidSkeleton {
   public static final int BONE_COUNT = 6;
   public static final int JOINT_COUNT = 5;
   public static final float TOTAL_MASS = 1.2F;
   public static final float PX = 0.05859375F;
   private static final float[] MASS_FRACTION = new float[]{0.08F, 0.5F, 0.05F, 0.05F, 0.16F, 0.16F};
   private static final float NECK_STIFFNESS = 80.0F;
   private static final float NECK_DAMPING = 6.0F;
   private static final float LIMB_STIFFNESS = 0.0F;
   private static final float LIMB_DAMPING = 4.5F;
   private static final float NECK_LIMIT_DEGREES = 60.0F;
   private static final float ARM_LIMIT_DEGREES = 140.0F;
   private static final float LEG_LIMIT_DEGREES = 110.0F;
   private static final float HEAD_Y = 28.0F;
   private static final float TORSO_Y = 18.0F;
   private static final float ARM_Y = 18.0F;
   private static final float ARM_X = 6.0F;
   private static final float LEG_Y = 6.0F;
   private static final float LEG_X = 2.0F;
   private static final float HEAD_H = 4.0F;
   private static final float TORSO_HX = 4.0F;
   private static final float TORSO_HY = 6.0F;
   private static final float TORSO_HZ = 2.0F;
   private static final float LIMB_HX = 2.0F;
   private static final float LIMB_HY = 6.0F;
   private static final float LIMB_HZ = 2.0F;
   private static final float C_HEAD_HX = 4.0F;
   private static final float C_HEAD_HY = 2.0F;
   private static final float C_HEAD_HZ = 4.0F;
   private static final float C_TORSO_HX = 3.0F;
   private static final float C_TORSO_HY = 4.5F;
   private static final float C_TORSO_HZ = 2.0F;
   private static final float C_LIMB_HX = 1.5F;
   private static final float C_LIMB_HY = 5.5F;
   private static final float C_LIMB_HZ = 2.0F;

   private HumanoidSkeleton() {
   }

   public static float massFraction(BonePart var0) {
      return MASS_FRACTION[var0.index()];
   }

   public static float massOf(BonePart var0) {
      return 1.2F * massFraction(var0);
   }

   public static float[] bones() {
      float[] var0 = new float[66];
      writeBone(var0, BonePart.HEAD, 0.0F, 28.0F, 4.0F, 4.0F, 4.0F);
      writeBone(var0, BonePart.TORSO, 0.0F, 18.0F, 4.0F, 6.0F, 2.0F);
      writeBone(var0, BonePart.ARM_LEFT, 6.0F, 18.0F, 2.0F, 6.0F, 2.0F);
      writeBone(var0, BonePart.ARM_RIGHT, -6.0F, 18.0F, 2.0F, 6.0F, 2.0F);
      writeBone(var0, BonePart.LEG_LEFT, 2.0F, 6.0F, 2.0F, 6.0F, 2.0F);
      writeBone(var0, BonePart.LEG_RIGHT, -2.0F, 6.0F, 2.0F, 6.0F, 2.0F);
      writeColliderHalf(var0, BonePart.HEAD, 4.0F, 2.0F, 4.0F);
      writeColliderHalf(var0, BonePart.TORSO, 3.0F, 4.5F, 2.0F);
      writeColliderHalf(var0, BonePart.ARM_LEFT, 1.5F, 5.5F, 2.0F);
      writeColliderHalf(var0, BonePart.ARM_RIGHT, 1.5F, 5.5F, 2.0F);
      writeColliderHalf(var0, BonePart.LEG_LEFT, 1.5F, 5.5F, 2.0F);
      writeColliderHalf(var0, BonePart.LEG_RIGHT, 1.5F, 5.5F, 2.0F);
      return var0;
   }

   private static void writeColliderHalf(float[] var0, BonePart var1, float var2, float var3, float var4) {
      int var5 = var1.index() * 11;
      var0[var5 + 3] = var2 * 0.05859375F;
      var0[var5 + 4] = var3 * 0.05859375F;
      var0[var5 + 5] = var4 * 0.05859375F;
   }

   public static float[] halfExtents() {
      float[] var0 = new float[18];
      writeHalf(var0, BonePart.HEAD, 4.0F, 4.0F, 4.0F);
      writeHalf(var0, BonePart.TORSO, 4.0F, 6.0F, 2.0F);
      writeHalf(var0, BonePart.ARM_LEFT, 2.0F, 6.0F, 2.0F);
      writeHalf(var0, BonePart.ARM_RIGHT, 2.0F, 6.0F, 2.0F);
      writeHalf(var0, BonePart.LEG_LEFT, 2.0F, 6.0F, 2.0F);
      writeHalf(var0, BonePart.LEG_RIGHT, 2.0F, 6.0F, 2.0F);
      return var0;
   }

   private static void writeHalf(float[] var0, BonePart var1, float var2, float var3, float var4) {
      int var5 = var1.index() * 3;
      var0[var5] = var2 * 0.05859375F;
      var0[var5 + 1] = var3 * 0.05859375F;
      var0[var5 + 2] = var4 * 0.05859375F;
   }

   private static void writeBone(float[] var0, BonePart var1, float var2, float var3, float var4, float var5, float var6) {
      int var7 = var1.index() * 11;
      var0[var7] = var2 * 0.05859375F;
      var0[var7 + 1] = var3 * 0.05859375F;
      var0[var7 + 2] = 0.0F;
      var0[var7 + 3] = var4 * 0.05859375F;
      var0[var7 + 4] = var5 * 0.05859375F;
      var0[var7 + 5] = var6 * 0.05859375F;
      var0[var7 + 6] = massOf(var1);
      var0[var7 + 10] = 1.0F;
   }

   public static float[] joints() {
      float[] var0 = new float[60];
      int var1 = 0;
      var1 = writeJoint(var0, var1, BonePart.TORSO, BonePart.HEAD, 0.0F, 6.0F, 0.0F, -4.0F, 80.0F, 6.0F, 60.0F);
      var1 = writeJoint(var0, var1, BonePart.TORSO, BonePart.ARM_LEFT, 5.0F, 4.0F, -1.0F, 4.0F, 0.0F, 4.5F, 140.0F);
      var1 = writeJoint(var0, var1, BonePart.TORSO, BonePart.ARM_RIGHT, -5.0F, 4.0F, 1.0F, 4.0F, 0.0F, 4.5F, 140.0F);
      var1 = writeJoint(var0, var1, BonePart.TORSO, BonePart.LEG_LEFT, 2.0F, -6.0F, 0.0F, 6.0F, 0.0F, 4.5F, 110.0F);
      writeJoint(var0, var1, BonePart.TORSO, BonePart.LEG_RIGHT, -2.0F, -6.0F, 0.0F, 6.0F, 0.0F, 4.5F, 110.0F);
      return var0;
   }

   private static int writeJoint(
      float[] var0, int var1, BonePart var2, BonePart var3, float var4, float var5, float var6, float var7, float var8, float var9, float var10
   ) {
      int var11 = var1 * 12;
      var0[var11] = var2.index();
      var0[var11 + 1] = var3.index();
      var0[var11 + 2] = var4 * 0.05859375F;
      var0[var11 + 3] = var5 * 0.05859375F;
      var0[var11 + 4] = 0.0F;
      var0[var11 + 5] = var6 * 0.05859375F;
      var0[var11 + 6] = var7 * 0.05859375F;
      var0[var11 + 7] = 0.0F;
      var0[var11 + 8] = var8;
      var0[var11 + 9] = var9;
      var0[var11 + 10] = -var10;
      var0[var11 + 11] = var10;
      return var1 + 1;
   }
}
