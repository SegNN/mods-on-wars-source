package com.fullfud.fullfud.common.entity.drone;

public final class CameraGimbal {
   public static final float MIN_TILT = -90.0F;
   public static final float MAX_TILT = 35.0F;
   public static final float MAX_TILT_RATE = 5.0F;
   private static final float TILT_ACCEL = 0.8F;
   public static final float PAN_TRAVEL = 27.0F;
   public static final float ROLL_TRAVEL = 45.0F;
   private static final float PAN_FOLLOW = 0.18F;
   private float tilt;
   private float tiltRate;
   private float panOffset;
   private Float target;

   public void step(float rateInput, CameraGimbal.Command command, float yawDelta) {
      if (command == CameraGimbal.Command.RECENTER) {
         this.target = 0.0F;
      } else if (command == CameraGimbal.Command.DOWN) {
         this.target = -90.0F;
      }

      float input = Math.max(-1.0F, Math.min(1.0F, rateInput));
      if (Math.abs(input) > 0.01F) {
         this.target = null;
      }

      float wantedRate = input * 5.0F;
      if (this.target != null) {
         float remaining = this.target - this.tilt;
         float stoppable = (float)Math.sqrt(1.6F * Math.abs(remaining));
         wantedRate = Math.copySign(Math.min(5.0F, stoppable), remaining);
         if (Math.abs(remaining) < 0.05F) {
            this.tilt = this.target;
            this.tiltRate = 0.0F;
            this.target = null;
            wantedRate = 0.0F;
         }
      }

      this.tiltRate = this.tiltRate + Math.max(-0.8F, Math.min(0.8F, wantedRate - this.tiltRate));
      this.tilt = this.tilt + this.tiltRate;
      if (this.tilt <= -90.0F || this.tilt >= 35.0F) {
         this.tilt = Math.max(-90.0F, Math.min(35.0F, this.tilt));
         this.tiltRate = 0.0F;
      }

      this.panOffset = followPan(this.panOffset, yawDelta);
   }

   public static float followPan(float panOffset, float yawDelta) {
      float held = panOffset - yawDelta;
      return Math.max(-27.0F, Math.min(27.0F, held - held * 0.18F));
   }

   public static float residualRoll(float bodyRoll) {
      return Math.abs(bodyRoll) <= 45.0F ? 0.0F : bodyRoll - Math.copySign(45.0F, bodyRoll);
   }

   public float tilt() {
      return this.tilt;
   }

   public float panOffset() {
      return this.panOffset;
   }

   public boolean moving() {
      return Math.abs(this.tiltRate) > 0.01F || this.target != null;
   }

   public void set(float tilt, float panOffset) {
      this.tilt = Math.max(-90.0F, Math.min(35.0F, tilt));
      this.panOffset = Math.max(-27.0F, Math.min(27.0F, panOffset));
      this.tiltRate = 0.0F;
      this.target = null;
   }

   public static enum Command {
      NONE,
      RECENTER,
      DOWN;
   }
}
