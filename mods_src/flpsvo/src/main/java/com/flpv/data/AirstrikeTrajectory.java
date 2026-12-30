package com.flpv.data;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class AirstrikeTrajectory {
   private final Vec3 start;
   private final Vec3 target;
   private final int totalTicks;
   private final double horizontalDist;
   private final boolean isFlamingo;
   private final double apexDeltaH;
   private final double cruiseAltitude;

   public AirstrikeTrajectory(Vec3 var1, Vec3 var2, int var3, boolean var4) {
      this.start = var1;
      this.target = var2;
      this.totalTicks = Math.max(20, var3);
      this.isFlamingo = var4;
      double var5 = var2.x - var1.x;
      double var7 = var2.z - var1.z;
      this.horizontalDist = Math.sqrt(var5 * var5 + var7 * var7);
      this.cruiseAltitude = Math.max(160.0, Math.max(var1.y + 70.0, var2.y + 80.0));
      this.apexDeltaH = 0.0;
   }

   public AirstrikeTrajectory(Vec3 var1, Vec3 var2, int var3) {
      this(var1, var2, var3, false);
   }

   public boolean isFlamingo() {
      return this.isFlamingo;
   }

   public Vec3 start() {
      return this.start;
   }

   public Vec3 target() {
      return this.target;
   }

   public int totalTicks() {
      return this.totalTicks;
   }

   public double horizontalDistance() {
      return this.horizontalDist;
   }

   public double progress(double var1) {
      return Mth.clamp(var1 / this.totalTicks, 0.0, 1.0);
   }

   public Vec3 positionAtTick(double var1) {
      return this.positionAt(this.progress(var1));
   }

   public Vec3 positionAt(double var1) {
      double var3 = Mth.clamp(var1, 0.0, 1.0);
      return this.cruisePositionAt(var3);
   }

   private Vec3 cruisePositionAt(double var1) {
      double var3 = this.start.x + (this.target.x - this.start.x) * var1;
      double var5 = this.start.z + (this.target.z - this.start.z) * var1;
      double var7;
      if (var1 <= 0.18) {
         double var9 = var1 / 0.18;
         double var11 = 3.0 * var9 * var9 - 2.0 * var9 * var9 * var9;
         var7 = this.start.y + (this.cruiseAltitude - this.start.y) * var11;
      } else if (var1 <= 0.65) {
         var7 = this.cruiseAltitude;
      } else {
         double var13 = (var1 - 0.65) / 0.35;
         double var14 = 3.0 * var13 * var13 - 2.0 * var13 * var13 * var13;
         var7 = this.cruiseAltitude + (this.target.y - this.cruiseAltitude) * var14;
      }

      return new Vec3(var3, var7, var5);
   }

   private Vec3 ballisticPositionAt(double var1) {
      double var3 = 0.5 * var1 + 0.5 * (1.5 * var1 * var1 - 0.5 * var1 * var1 * var1);
      double var5 = this.start.x + (this.target.x - this.start.x) * var3;
      double var7 = this.start.z + (this.target.z - this.start.z) * var3;
      double var9 = (1.0 - var1) * this.start.y + var1 * this.target.y;
      double var11 = 4.0 * this.apexDeltaH * var1 * (1.0 - var1) * (1.0 + 0.35 * (0.5 - var1));
      double var13 = var9 + var11;
      return new Vec3(var5, var13, var7);
   }

   public Vec3 velocityAt(double var1) {
      double var3 = Mth.clamp(var1, 0.0, 1.0);
      return this.cruiseVelocityAt(var3);
   }

   private Vec3 cruiseVelocityAt(double var1) {
      double var3 = this.target.x - this.start.x;
      double var5 = this.target.z - this.start.z;
      double var7;
      if (var1 <= 0.18) {
         double var9 = var1 / 0.18;
         double var11 = (6.0 * var9 - 6.0 * var9 * var9) / 0.18;
         var7 = (this.cruiseAltitude - this.start.y) * var11;
      } else if (var1 <= 0.65) {
         var7 = 0.0;
      } else {
         double var13 = (var1 - 0.65) / 0.35;
         double var14 = (6.0 * var13 - 6.0 * var13 * var13) / 0.35;
         var7 = (this.target.y - this.cruiseAltitude) * var14;
      }

      return new Vec3(var3, var7, var5);
   }

   private Vec3 ballisticVelocityAt(double var1) {
      double var3 = this.target.x - this.start.x;
      double var5 = this.target.z - this.start.z;
      double var7 = 0.5 + 0.5 * (3.0 * var1 - 1.5 * var1 * var1);
      double var9 = var3 * var7;
      double var11 = var5 * var7;
      double var13 = this.target.y - this.start.y;
      double var15 = 4.0 * this.apexDeltaH * (1.175 - 3.05 * var1 + 1.05 * var1 * var1);
      double var17 = var13 + var15;
      return new Vec3(var9, var17, var11);
   }

   public Vec3 directionAt(double var1) {
      Vec3 var3 = this.velocityAt(var1);
      return var3.lengthSqr() > 1.0E-6 ? var3.normalize() : new Vec3(0.0, -1.0, 0.0);
   }

   public float pitchAt(double var1) {
      Vec3 var3 = this.directionAt(var1);
      double var4 = Math.sqrt(var3.x * var3.x + var3.z * var3.z);
      return (float)(Mth.atan2(var3.y, var4) * (180.0 / Math.PI));
   }

   public float yawAt(double var1) {
      Vec3 var3 = this.directionAt(var1);
      return (float)(Mth.atan2(var3.x, var3.z) * (180.0 / Math.PI));
   }

   public float rollAt(double var1) {
      return 0.0F;
   }
}
