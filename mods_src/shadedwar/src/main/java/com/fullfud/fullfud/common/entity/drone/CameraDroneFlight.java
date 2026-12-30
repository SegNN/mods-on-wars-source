package com.fullfud.fullfud.common.entity.drone;

public final class CameraDroneFlight {
   public static final double GRAVITY = 0.024525;
   private static final double VERTICAL_ACCEL = 0.02;
   private static final double VELOCITY_TAU = 6.0;
   private static final float YAW_ACCEL = 1.5F;
   private double vx;
   private double vy;
   private double vz;
   private float yaw;
   private float yawRate;
   private float bodyPitch;
   private float bodyRoll;

   public CameraDroneFlight(float yaw) {
      this.yaw = yaw;
   }

   public double[] step(CameraDroneFlight.Input input, CameraDroneFlight.Mode mode) {
      float targetYawRate = clamp(input.yaw(), -1.0F, 1.0F) * mode.maxYawRate / 20.0F;
      this.yawRate = this.yawRate + clamp(targetYawRate - this.yawRate, -1.5F, 1.5F);
      this.yaw = wrapDegrees(this.yaw + this.yawRate);
      double rad = Math.toRadians(this.yaw);
      double fx = -Math.sin(rad);
      double fz = Math.cos(rad);
      double rx = -Math.cos(rad);
      double rz = -Math.sin(rad);
      double forward = clamp(input.forward(), -1.0F, 1.0F);
      double right = clamp(input.right(), -1.0F, 1.0F);
      double stick = Math.hypot(forward, right);
      if (stick > 1.0) {
         forward /= stick;
         right /= stick;
      }

      double tx = (fx * forward + rx * right) * mode.speedPerTick();
      double tz = (fz * forward + rz * right) * mode.speedPerTick();
      double targetSpeed = Math.hypot(tx, tz);
      if (targetSpeed > input.speedCap() && targetSpeed > 1.0E-9) {
         double scale = Math.max(0.0, input.speedCap()) / targetSpeed;
         tx *= scale;
         tz *= scale;
      }

      double drag = mode.drag();
      double speed = Math.hypot(this.vx, this.vz);
      double dragX = drag * this.vx * speed;
      double dragZ = drag * this.vz * speed;
      double thrustX = (tx - this.vx) / 6.0 + dragX;
      double thrustZ = (tz - this.vz) / 6.0 + dragZ;
      double thrust = Math.hypot(thrustX, thrustZ);
      double maxThrust = mode.maxThrust();
      if (thrust > maxThrust) {
         thrustX *= maxThrust / thrust;
         thrustZ *= maxThrust / thrust;
      }

      this.vx += thrustX - dragX;
      this.vz += thrustZ - dragZ;
      double throttle = clamp(input.throttle(), -1.0F, 1.0F);
      double targetVy = throttle >= 0.0 ? throttle * mode.maxClimb / 20.0 : throttle * mode.maxDescent / 20.0;
      this.vy = this.vy + clamp(targetVy - this.vy, -0.02, 0.02);
      double thrustForward = thrustX * fx + thrustZ * fz;
      double thrustRight = thrustX * rx + thrustZ * rz;
      this.bodyPitch = (float)Math.toDegrees(Math.atan2(thrustForward, 0.024525));
      this.bodyRoll = (float)Math.toDegrees(Math.atan2(thrustRight, 0.024525));
      return new double[]{this.vx, this.vy, this.vz};
   }

   public void collided(boolean x, boolean y, boolean z) {
      if (x) {
         this.vx = 0.0;
      }

      if (y) {
         this.vy = 0.0;
      }

      if (z) {
         this.vz = 0.0;
      }
   }

   public void setVelocity(double x, double y, double z) {
      this.vx = x;
      this.vy = y;
      this.vz = z;
   }

   public void setYaw(float yaw) {
      this.yaw = wrapDegrees(yaw);
   }

   public float yawRate() {
      return this.yawRate;
   }

   public void setYawRate(float yawRate) {
      this.yawRate = yawRate;
   }

   public double velocityX() {
      return this.vx;
   }

   public double velocityY() {
      return this.vy;
   }

   public double velocityZ() {
      return this.vz;
   }

   public float yaw() {
      return this.yaw;
   }

   public float bodyPitch() {
      return this.bodyPitch;
   }

   public float bodyRoll() {
      return this.bodyRoll;
   }

   public double horizontalSpeed() {
      return Math.hypot(this.vx, this.vz);
   }

   public double verticalSpeed() {
      return this.vy;
   }

   public static double stoppingSpeed(double distance, CameraDroneFlight.Mode mode) {
      return Math.sqrt(2.0 * mode.maxThrust() * Math.max(0.0, distance));
   }

   public static float headingTo(double dx, double dz) {
      return (float)Math.toDegrees(Math.atan2(-dx, dz));
   }

   public static float wrapDegrees(float degrees) {
      float wrapped = degrees % 360.0F;
      if (wrapped >= 180.0F) {
         wrapped -= 360.0F;
      }

      if (wrapped < -180.0F) {
         wrapped += 360.0F;
      }

      return wrapped;
   }

   private static float clamp(float value, float min, float max) {
      return Math.max(min, Math.min(max, value));
   }

   private static double clamp(double value, double min, double max) {
      return Math.max(min, Math.min(max, value));
   }

   public record Input(float forward, float right, float throttle, float yaw, double speedCap) {
      public static final CameraDroneFlight.Input NEUTRAL = new CameraDroneFlight.Input(0.0F, 0.0F, 0.0F, 0.0F, Double.MAX_VALUE);
   }

   public static enum Mode {
      N(15.0, 6.0, 6.0, 30.0, 90.0F),
      S(21.0, 8.0, 6.0, 35.0, 200.0F),
      T(5.0, 3.0, 3.0, 15.0, 30.0F);

      public final double maxSpeed;
      public final double maxClimb;
      public final double maxDescent;
      public final double maxTiltDegrees;
      public final float maxYawRate;

      private Mode(double maxSpeed, double maxClimb, double maxDescent, double maxTiltDegrees, float maxYawRate) {
         this.maxSpeed = maxSpeed;
         this.maxClimb = maxClimb;
         this.maxDescent = maxDescent;
         this.maxTiltDegrees = maxTiltDegrees;
         this.maxYawRate = maxYawRate;
      }

      public double speedPerTick() {
         return this.maxSpeed / 20.0;
      }

      public double maxThrust() {
         return 0.024525 * Math.tan(Math.toRadians(this.maxTiltDegrees));
      }

      public double drag() {
         double v = this.speedPerTick();
         return this.maxThrust() / (v * v);
      }

      public boolean obstacleBraking() {
         return this != S;
      }

      public CameraDroneFlight.Mode next() {
         return values()[(this.ordinal() + 1) % values().length];
      }
   }
}
