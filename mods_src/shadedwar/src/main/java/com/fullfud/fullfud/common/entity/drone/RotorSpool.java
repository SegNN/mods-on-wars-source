package com.fullfud.fullfud.common.entity.drone;

public final class RotorSpool {
   public static final int ROTORS = 4;
   public static final float IDLE_RPM = 3500.0F;
   public static final float MAX_RPM = 21000.0F;
   public static final float[] DIRECTION = new float[]{1.0F, -1.0F, -1.0F, 1.0F};
   private static final float SPOOL_UP_SECONDS = 0.08F;
   private static final float SPOOL_DOWN_SECONDS = 0.14F;
   private static final float COAST_SECONDS = 0.45F;
   private static final float TICK_SECONDS = 0.05F;
   private static final float MAX_VISUAL_DEGREES_PER_SECOND = 2600.0F;
   public static final float P1_SUN_IDLE_RPM = 7000.0F;
   public static final float P1_SUN_MAX_RPM = 40000.0F;
   private float idleRpm = 3500.0F;
   private float maxRpm = 21000.0F;
   private float rpm;
   private float previousRpm;
   private final float[] angle = new float[4];
   private final float[] previousAngle = new float[4];

   public static float targetRpm(boolean armed, float throttle) {
      return targetRpm(armed, throttle, 3500.0F, 21000.0F);
   }

   private static float targetRpm(boolean armed, float throttle, float idle, float max) {
      if (!armed) {
         return 0.0F;
      } else {
         float t = Math.max(0.0F, Math.min(1.0F, Float.isFinite(throttle) ? throttle : 0.0F));
         return idle + (max - idle) * (float)Math.pow(t, 0.75);
      }
   }

   public static float visualDegreesPerSecond(float rpm) {
      return visualDegreesPerSecond(rpm, 21000.0F);
   }

   private static float visualDegreesPerSecond(float rpm, float max) {
      return rpm <= 0.0F ? 0.0F : 2600.0F * (float)Math.sqrt(Math.min(1.0F, rpm / max));
   }

   public void setRange(float idleRpm, float maxRpm) {
      this.idleRpm = idleRpm;
      this.maxRpm = maxRpm;
   }

   public float maxRpm() {
      return this.maxRpm;
   }

   public void tick(boolean armed, float throttle) {
      this.previousRpm = this.rpm;
      float target = targetRpm(armed, throttle, this.idleRpm, this.maxRpm);
      float seconds = target > this.rpm ? 0.08F : (armed ? 0.14F : 0.45F);
      this.rpm = this.rpm + (target - this.rpm) * (1.0F - (float)Math.exp(-0.05F / seconds));
      if (!armed && this.rpm < 60.0F) {
         this.rpm = 0.0F;
      }

      float step = visualDegreesPerSecond(this.rpm, this.maxRpm) * 0.05F;

      for (int i = 0; i < 4; i++) {
         this.previousAngle[i] = this.angle[i];
         this.angle[i] = this.angle[i] + DIRECTION[i] * step;
         if (Math.abs(this.angle[i]) > 360000.0F) {
            float wrap = Math.copySign(360000.0F, this.angle[i]);
            this.angle[i] = this.angle[i] - wrap;
            this.previousAngle[i] = this.previousAngle[i] - wrap;
         }
      }
   }

   public float rpm() {
      return this.rpm;
   }

   public float rpm(float partialTick) {
      return this.previousRpm + (this.rpm - this.previousRpm) * partialTick;
   }

   public float angle(int rotor, float partialTick) {
      return this.previousAngle[rotor] + (this.angle[rotor] - this.previousAngle[rotor]) * partialTick;
   }
}
