package com.fullfud.fullfud.common.entity;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class RailLaunch {
   public static final double GRAVITY = 0.024525;
   public static final float CLIMB_PITCH = -12.5F;
   public static final int LEVEL_OFF_START_TICK = 14;
   private final float yaw;
   private final float railPitch;
   private final double railLength;
   private final double thrust;
   private final double topSpeed;
   private final int endTick;
   private Vec3 velocity;
   private float bodyPitch;

   private double railTravel;

   public RailLaunch(float yaw, float railPitch, double railLength, double thrust, double topSpeed, int endTick) {
      this.yaw = yaw;
      this.railPitch = railPitch;
      this.railLength = railLength;
      this.thrust = thrust;
      this.topSpeed = topSpeed;
      this.endTick = endTick;
      this.velocity = Vec3.ZERO;
      this.bodyPitch = railPitch;
   }

   public static RailLaunch resume(float yaw, float bodyPitch, Vec3 velocity, double thrust, double topSpeed, int endTick) {
      RailLaunch launch = new RailLaunch(yaw, bodyPitch, 0.0, thrust, topSpeed, endTick);
      launch.velocity = velocity;
      return launch;
   }

   public boolean onRail() {
      return this.railTravel < this.railLength;
   }

   public Vec3 velocity() {
      return this.velocity;
   }

   public float bodyPitch() {
      return this.bodyPitch;
   }

   public Vec3 step(int tick) {
      double speed = this.velocity.length();
      double drag = this.thrust * (speed / this.topSpeed) * (speed / this.topSpeed);
      if (this.onRail()) {
         Vec3 along = this.direction(this.railPitch);
         double nextSpeed = Math.max(0.0, speed + this.thrust - drag - 0.024525 * along.y);
         this.velocity = along.scale(nextSpeed);
         this.railTravel += nextSpeed;
         this.bodyPitch = this.railPitch;
         return this.velocity;
      } else {
         // Keep the model aligned with each frame of the launch animation.
         this.bodyPitch = approach(this.bodyPitch, this.commandedPitch(tick), 0.32F);
         this.velocity = this.direction(this.bodyPitch).scale(Math.max(0.0, speed + this.thrust - drag));
         return this.velocity;
      }
   }

   public float commandedPitch(int tick) {
      float t = Mth.clamp((tick - LEVEL_OFF_START_TICK) / (float)Math.max(1, this.endTick - LEVEL_OFF_START_TICK), 0.0F, 1.0F);
      return Mth.lerp(t * t * (3.0F - 2.0F * t), CLIMB_PITCH, -3.0F);
   }

   private Vec3 direction(float pitch) {
      return Vec3.directionFromRotation(pitch, this.yaw);
   }

   private static float approach(float value, float target, float step) {
      return value < target ? Math.min(target, value + step) : Math.max(target, value - step);
   }
}
