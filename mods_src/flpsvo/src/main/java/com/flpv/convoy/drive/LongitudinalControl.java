package com.flpv.convoy.drive;

public final class LongitudinalControl {
   public static final double ACCEL = 2.2;
   public static final double DECEL = 3.6;
   public static final double JERK_UP = 3.0;
   public static final double JERK_DOWN = 7.0;
   private static final double BRAKE_G = 7.0;
   private static final double KP = 0.3;
   private static final double KI = 0.1;
   private static final double FF = 0.45;
   private static final double THROTTLE_UP = 1.1;
   private static final double THROTTLE_DOWN = 4.0;
   private static final double BRAKE_UP = 3.5;
   private static final double BRAKE_DOWN = 6.0;
   private double vCmd;
   private double aCmd;
   private double integ;
   private double throttle;
   private double brake;

   public void reset(double var1) {
      this.vCmd = Math.max(0.0, var1);
      this.aCmd = 0.0;
      this.integ = 0.0;
      this.throttle = 0.0;
      this.brake = 0.0;
   }

   public double command() {
      return this.vCmd;
   }

   public double accelCommand() {
      return this.aCmd;
   }

   public double throttle() {
      return this.throttle;
   }

   public double brake() {
      return this.brake;
   }

   public void limitLead(double var1, double var3) {
      double var5 = Math.max(0.0, var1) + var3;
      if (this.vCmd > var5) {
         this.vCmd = var5;
      }
   }

   public void cap(double var1) {
      if (this.vCmd > var1) {
         this.vCmd = Math.max(0.0, var1);
      }

      if (this.aCmd > 0.0) {
         this.aCmd = 0.0;
      }
   }

   public void update(double var1, double var3, double var5, double var7) {
      double var9 = Math.max(-3.6, Math.min(2.2, 1.2 * (var1 - this.vCmd)));
      double var11 = var9 < this.aCmd ? 7.0 : 3.0;
      this.aCmd = this.aCmd + Math.max(-var11 * var5, Math.min(var11 * var5, var9 - this.aCmd));
      this.vCmd = this.vCmd + this.aCmd * var5;
      if (this.vCmd < 0.0) {
         this.vCmd = 0.0;
         this.aCmd = Math.max(0.0, this.aCmd);
      }

      if (var1 <= 0.0 && this.vCmd < 0.05) {
         this.vCmd = 0.0;
      }

      double var13 = this.vCmd - var3;
      this.integ = Math.max(-2.5, Math.min(2.5, this.integ + var13 * var5));
      if (var13 < -0.3 || this.vCmd < 0.1) {
         this.integ *= 0.9;
      }

      double var15 = var7 > 1.0 ? 0.45 * Math.min(1.0, this.vCmd / var7) : 0.0;
      double var17 = var15 + 0.3 * var13 + 0.1 * this.integ;
      double var19 = 0.0;
      double var21 = 0.0;
      if (var17 > 0.02 && this.aCmd > -0.25) {
         var19 = Math.min(1.0, var17);
      } else if (var13 < -0.35 || this.aCmd < -0.15) {
         var21 = Math.min(1.0, Math.max(0.0, -this.aCmd / 7.0) + Math.max(0.0, -var13 - 0.2) * 0.3 + (this.vCmd < 0.5 ? 0.25 : 0.0));
      }

      if (this.vCmd < 0.05 && var3 < 0.4) {
         var19 = 0.0;
         var21 = 0.0;
      }

      this.throttle = this.throttle + Math.max(-4.0 * var5, Math.min(1.1 * var5, var19 - this.throttle));
      this.brake = this.brake + Math.max(-6.0 * var5, Math.min(3.5 * var5, var21 - this.brake));
      if (this.throttle < 0.0) {
         this.throttle = 0.0;
      }

      if (this.brake < 0.0) {
         this.brake = 0.0;
      }
   }
}
