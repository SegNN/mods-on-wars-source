package com.flpv.inbound.guidance;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class FlightController {
   private float yaw;
   private float pitch;
   private float yawRate;
   private float pitchRate;

   public FlightController(float var1, float var2) {
      this.yaw = var1;
      this.pitch = var2;
   }

   public FlightController copy() {
      FlightController var1 = new FlightController(this.yaw, this.pitch);
      var1.yawRate = this.yawRate;
      var1.pitchRate = this.pitchRate;
      return var1;
   }

   public float yaw() {
      return this.yaw;
   }

   public float pitch() {
      return this.pitch;
   }

   public void set(float var1, float var2) {
      this.yaw = Mth.wrapDegrees(var1);
      this.pitch = Mth.clamp(var2, -89.0F, 89.0F);
   }

   public Vec3 forward() {
      return Vec3.directionFromRotation(this.pitch, this.yaw);
   }

   public void steerPitch(double var1, double var3, double var5) {
      double var7 = Mth.clamp(var1, -var3, var3);
      double var9 = Mth.clamp(var7 - this.pitchRate, -var5, var5);
      this.pitchRate += (float)var9;
      this.pitch = Mth.clamp(this.pitch + this.pitchRate, -89.0F, 89.0F);
   }

   public void holdPitch(double var1, double var3, double var5, double var7) {
      this.steerPitch((var1 - this.pitch) * var3, var5, var7);
   }

   public void arcPitch(double var1, double var3, double var5, double var7, double var9) {
      double var11 = 3.2 * var3 * (var1 - this.pitch) / Math.max(var5, 1.0);
      this.steerPitch(var11, var7, var9);
   }

   public void steerYaw(double var1, double var3, double var5, double var7) {
      this.trackYaw(var1, 0.0, var3, var5, var7);
   }

   public void trackYaw(double var1, double var3, double var5, double var7, double var9) {
      double var11 = Mth.wrapDegrees(var1 - this.yaw);
      double var13 = Mth.clamp(var3 + var11 * var5, -var7, var7);
      double var15 = Mth.clamp(var13 - this.yawRate, -var9, var9);
      this.yawRate += (float)var15;
      this.yaw = Mth.wrapDegrees(this.yaw + this.yawRate);
   }

   public void settleYaw(double var1) {
      this.yawRate = this.yawRate - (float)Mth.clamp(this.yawRate, -var1, var1);
      this.yaw = Mth.wrapDegrees(this.yaw + this.yawRate);
   }

   public float bankAngle(double var1) {
      double var3 = Math.toRadians(this.yawRate);
      return (float)Mth.clamp(Math.toDegrees(Math.atan(var1 * var3 / 0.08)), -70.0, 70.0);
   }

   public void save(CompoundTag var1) {
      var1.putFloat("yaw", this.yaw);
      var1.putFloat("pitch", this.pitch);
      var1.putFloat("yaw_rate", this.yawRate);
      var1.putFloat("pitch_rate", this.pitchRate);
   }

   public void load(CompoundTag var1) {
      this.yaw = var1.getFloat("yaw");
      this.pitch = var1.getFloat("pitch");
      this.yawRate = var1.getFloat("yaw_rate");
      this.pitchRate = var1.getFloat("pitch_rate");
   }

   public static float[] anglesTo(Vec3 var0, Vec3 var1) {
      double var2 = var1.x - var0.x;
      double var4 = var1.y - var0.y;
      double var6 = var1.z - var0.z;
      double var8 = Math.sqrt(var2 * var2 + var6 * var6);
      float var10 = (float)(Mth.atan2(var6, var2) * 180.0F / (float)Math.PI) - 90.0F;
      float var11 = (float)(-(Mth.atan2(var4, var8) * 180.0F / (float)Math.PI));
      return new float[]{Mth.wrapDegrees(var10), var11};
   }
}
