package com.fullfud.fullfud.common.entity;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class RailLaunch {
   public static final double GRAVITY = 0.024525;
   public static final float CLIMB_PITCH = -46.0F;
   public static final int LEVEL_OFF_START_TICK = 50;
   public static final float MAX_ANGLE_OF_ATTACK = 16.0F;
   public static final float MAX_PITCH_RATE = 3.0F;
   public static final float PITCH_ACCELERATION = 0.9F;
   public static final double LIFT_COEFFICIENT = 0.05;
   public static final double MAX_LIFT = 0.14715;
   private final float yaw;
   private final float railPitch;
   private final double railLength;
   private final double thrust;
   private final double topSpeed;
   private final int endTick;
   private Vec3 velocity;
   private float bodyPitch;
   private float pitchRate;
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
         float pathPitch = pitchOf(this.velocity, this.bodyPitch);
         float wanted = Mth.clamp(this.commandedPitch(tick), pathPitch - 16.0F, pathPitch + 16.0F);
         float desiredRate = Mth.clamp((wanted - this.bodyPitch) * 0.35F, -3.0F, 3.0F);
         this.pitchRate = approach(this.pitchRate, desiredRate, 0.9F);
         this.bodyPitch = this.bodyPitch + this.pitchRate;
         Vec3 nose = this.direction(this.bodyPitch);
         Vec3 acceleration = nose.scale(this.thrust).add(0.0, -0.024525, 0.0);
         if (speed > 1.0E-6) {
            Vec3 path = this.velocity.scale(1.0 / speed);
            acceleration = acceleration.subtract(path.scale(drag));
            Vec3 across = nose.subtract(path.scale(nose.dot(path)));
            double sinAttack = across.length();
            if (sinAttack > 1.0E-6) {
               double lift = Math.min(0.14715, 0.05 * speed * speed * sinAttack);
               acceleration = acceleration.add(across.scale(lift / sinAttack));
            }
         }

         this.velocity = this.velocity.add(acceleration);
         return this.velocity;
      }
   }

   public float commandedPitch(int tick) {
      if (tick <= 50) {
         return -46.0F;
      } else {
         float p = Mth.clamp((float)(tick - 50) / (this.endTick - 50), 0.0F, 1.0F);
         return Mth.lerp(p * p * (3.0F - 2.0F * p), -46.0F, 0.0F);
      }
   }

   private Vec3 direction(float pitch) {
      return Vec3.directionFromRotation(pitch, this.yaw);
   }

   private static float pitchOf(Vec3 velocity, float fallback) {
      double speed = velocity.length();
      return speed < 1.0E-6 ? fallback : (float)(-Math.toDegrees(Math.asin(Mth.clamp(velocity.y / speed, -1.0, 1.0))));
   }

   private static float approach(float value, float target, float step) {
      return value < target ? Math.min(target, value + step) : Math.max(target, value - step);
   }
}
