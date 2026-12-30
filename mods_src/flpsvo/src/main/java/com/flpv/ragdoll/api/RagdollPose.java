package com.flpv.ragdoll.api;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

public final class RagdollPose {
   private static final int STRIDE = 10;
   private static final double BONE_RADIUS = 0.25;
   private final int boneCount;
   private final float[] bones;
   private Vec3 origin = Vec3.ZERO;

   public RagdollPose(int var1) {
      this.boneCount = var1;
      this.bones = new float[var1 * 10];

      for (int var2 = 0; var2 < var1; var2++) {
         this.bones[var2 * 10 + 6] = 1.0F;
      }
   }

   public int boneCount() {
      return this.boneCount;
   }

   public Vec3 origin() {
      return this.origin;
   }

   public void setOrigin(Vec3 var1) {
      this.origin = var1;
   }

   public float[] raw() {
      return this.bones;
   }

   public void setBones(float[] var1) {
      System.arraycopy(var1, 0, this.bones, 0, Math.min(var1.length, this.bones.length));
   }

   public void setNetworkBones(float[] var1) {
      byte var2 = 7;
      int var3 = Math.min(this.boneCount, var1.length / var2);

      for (int var4 = 0; var4 < var3; var4++) {
         int var5 = var4 * var2;
         int var6 = var4 * 10;
         this.bones[var6] = var1[var5];
         this.bones[var6 + 1] = var1[var5 + 1];
         this.bones[var6 + 2] = var1[var5 + 2];
         this.bones[var6 + 3] = var1[var5 + 3];
         this.bones[var6 + 4] = var1[var5 + 4];
         this.bones[var6 + 5] = var1[var5 + 5];
         this.bones[var6 + 6] = var1[var5 + 6];
      }
   }

   public float[] networkBones() {
      float[] var1 = new float[this.boneCount * 7];

      for (int var2 = 0; var2 < this.boneCount; var2++) {
         int var3 = var2 * 10;
         int var4 = var2 * 7;
         var1[var4] = this.bones[var3];
         var1[var4 + 1] = this.bones[var3 + 1];
         var1[var4 + 2] = this.bones[var3 + 2];
         var1[var4 + 3] = this.bones[var3 + 3];
         var1[var4 + 4] = this.bones[var3 + 4];
         var1[var4 + 5] = this.bones[var3 + 5];
         var1[var4 + 6] = this.bones[var3 + 6];
      }

      return var1;
   }

   public Vec3 bonePos(BonePart var1) {
      return this.bonePos(var1.index());
   }

   public Vec3 bonePos(int var1) {
      int var2 = var1 * 10;
      return this.origin.add(this.bones[var2], this.bones[var2 + 1], this.bones[var2 + 2]);
   }

   public Quaternionf boneRot(BonePart var1) {
      return this.boneRot(var1.index());
   }

   public Quaternionf boneRot(int var1) {
      int var2 = var1 * 10;
      return new Quaternionf(this.bones[var2 + 3], this.bones[var2 + 4], this.bones[var2 + 5], this.bones[var2 + 6]).normalize();
   }

   public Vec3 boneVelocity(BonePart var1) {
      return this.boneVelocity(var1.index());
   }

   public Vec3 boneVelocity(int var1) {
      int var2 = var1 * 10;
      return new Vec3(this.bones[var2 + 7], this.bones[var2 + 8], this.bones[var2 + 9]);
   }

   public AABB bounds() {
      return this.unionBox(0.1F);
   }

   public AABB unionBox(float var1) {
      double var2 = Double.MAX_VALUE;
      double var4 = Double.MAX_VALUE;
      double var6 = Double.MAX_VALUE;
      double var8 = -Double.MAX_VALUE;
      double var10 = -Double.MAX_VALUE;
      double var12 = -Double.MAX_VALUE;

      for (int var14 = 0; var14 < this.boneCount; var14++) {
         int var15 = var14 * 10;
         double var16 = this.origin.x + this.bones[var15];
         double var18 = this.origin.y + this.bones[var15 + 1];
         double var20 = this.origin.z + this.bones[var15 + 2];
         var2 = Math.min(var2, var16);
         var8 = Math.max(var8, var16);
         var4 = Math.min(var4, var18);
         var10 = Math.max(var10, var18);
         var6 = Math.min(var6, var20);
         var12 = Math.max(var12, var20);
      }

      return new AABB(var2, var4, var6, var8, var10, var12).inflate(0.25 + var1);
   }
}
