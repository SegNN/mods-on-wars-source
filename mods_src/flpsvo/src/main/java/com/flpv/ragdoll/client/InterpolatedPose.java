package com.flpv.ragdoll.client;

import net.minecraft.Util;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class InterpolatedPose {
   private static final int STRIDE = 7;
   private static final int STALE_AFTER_TICKS = 160;
   private static final long NOMINAL_INTERVAL_MS = 50L;
   private static final long MIN_INTERVAL_MS = 20L;
   private static final long MAX_INTERVAL_MS = 250L;
   private static final float MAX_EXTRAPOLATION_ALPHA = 1.35F;
   private final int boneCount;
   private final float[] previous;
   private final float[] current;
   private final double[] previousOrigin = new double[3];
   private final double[] currentOrigin = new double[3];
   private boolean primed;
   private int age;
   private long lastPushMillis;
   private long intervalMillis = 50L;

   public InterpolatedPose(int var1) {
      this.boneCount = var1;
      this.previous = new float[var1 * 7];
      this.current = new float[var1 * 7];
   }

   public void push(double[] var1, float[] var2) {
      if (this.primed) {
         System.arraycopy(this.current, 0, this.previous, 0, this.current.length);
         System.arraycopy(this.currentOrigin, 0, this.previousOrigin, 0, 3);
      } else {
         System.arraycopy(var2, 0, this.previous, 0, Math.min(var2.length, this.previous.length));
         System.arraycopy(var1, 0, this.previousOrigin, 0, 3);
         this.primed = true;
      }

      System.arraycopy(var2, 0, this.current, 0, Math.min(var2.length, this.current.length));
      System.arraycopy(var1, 0, this.currentOrigin, 0, 3);
      this.age = 0;
      long var3 = Util.getMillis();
      if (this.lastPushMillis != 0L) {
         this.intervalMillis = (long)Mth.clamp((float)(var3 - this.lastPushMillis), 20.0F, 250.0F);
      }

      this.lastPushMillis = var3;
   }

   public float alpha() {
      if (this.primed && this.lastPushMillis != 0L) {
         float var1 = (float)(Util.getMillis() - this.lastPushMillis) / (float)this.intervalMillis;
         return Mth.clamp(var1, 0.0F, 1.35F);
      } else {
         return 1.0F;
      }
   }

   public void tick() {
      this.age++;
   }

   public boolean isStale() {
      return this.age > 160;
   }

   public boolean isDead() {
      return this.age > 200;
   }

   public int boneCount() {
      return this.boneCount;
   }

   public Vec3 position(float var1, int var2) {
      int var3 = var2 * 7;
      double var4 = lerp(this.previousOrigin[0], this.currentOrigin[0], var1);
      double var6 = lerp(this.previousOrigin[1], this.currentOrigin[1], var1);
      double var8 = lerp(this.previousOrigin[2], this.currentOrigin[2], var1);
      return new Vec3(
         var4 + lerp(this.previous[var3], this.current[var3], var1),
         var6 + lerp(this.previous[var3 + 1], this.current[var3 + 1], var1),
         var8 + lerp(this.previous[var3 + 2], this.current[var3 + 2], var1)
      );
   }

   public Quaternionf rotation(float var1, int var2) {
      int var3 = var2 * 7;
      Quaternionf var4 = new Quaternionf(this.previous[var3 + 3], this.previous[var3 + 4], this.previous[var3 + 5], this.previous[var3 + 6]);
      Quaternionf var5 = new Quaternionf(this.current[var3 + 3], this.current[var3 + 4], this.current[var3 + 5], this.current[var3 + 6]);
      return var4.slerp(var5, var1, new Quaternionf()).normalize();
   }

   public static void toEulerZYX(Quaternionf var0, Vector3f var1) {
      Matrix3f var2 = new Matrix3f().set(var0);
      float var3 = var2.m02();
      float var4 = var2.m12();
      float var5 = var2.m22();
      float var6 = var2.m01();
      float var7 = var2.m00();
      var1.y = (float)Math.asin(-Math.max(-1.0F, Math.min(1.0F, var3)));
      var1.x = (float)Math.atan2(var4, var5);
      var1.z = (float)Math.atan2(var6, var7);
   }

   private static double lerp(double var0, double var2, float var4) {
      return var0 + (var2 - var0) * var4;
   }
}
