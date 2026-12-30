package ivf.aircraft.frame;

import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;

public final class MouseAimInstructor {
   private static final double G = 9.80665;
   private static final double BANK_START = Math.toRadians(2.0);
   private static final double BANK_FULL = Math.toRadians(12.0);
   private final double timeScale;
   private double pitchIntegral;
   private double rollIntegral;

   public MouseAimInstructor(double timeScale) {
      this.timeScale = timeScale;
   }

   public void reset() {
      this.pitchIntegral = this.rollIntegral = 0.0;
   }

   public MouseAimInstructor.Output step(double dt, MouseAimInstructor.Sensors s, Vec3 aim, MouseAimInstructor.Limits limits) {
      Vec3 want = aim.length() < 1.0E-9 ? s.rotation().rotate(Vec3.Z) : aim.normalized();
      boolean pullUp = false;
      double sink = Math.min(0.0, s.velocity().y());
      double ahead = s.heightAboveGround() + sink * limits.lookAhead();
      if (Double.isFinite(s.heightAboveGround()) && ahead < limits.floor() && want.y() < 0.35) {
         Vec3 flat = new Vec3(s.velocity().x(), 0.0, s.velocity().z());
         if (flat.length() < 1.0E-6) {
            flat = new Vec3(want.x(), 0.0, want.z());
         }

         if (flat.length() < 1.0E-6) {
            flat = Vec3.Z;
         }

         want = flat.normalized().multiply(Math.cos(Math.toRadians(20.0))).add(new Vec3(0.0, Math.sin(Math.toRadians(20.0)), 0.0));
         pullUp = true;
      }

      Vec3 body = s.rotation().conjugate().rotate(want);
      double fwd = body.z();
      double up = body.y();
      double right = -body.x();
      double off = Math.acos(clamp(fwd, -1.0, 1.0));
      Vec3 omega = s.rotation().conjugate().rotate(s.angularVelocity());
      double pitchRate = -omega.x();
      double rollRate = omega.z();
      double yawRate = -omega.y();
      double bank = Math.atan2(s.rotation().rotate(Vec3.X).y(), s.rotation().rotate(Vec3.Y).y());
      double w = clamp((off - BANK_START) / (BANK_FULL - BANK_START), 0.0, 1.0);
      double toAim = fwd < 0.0 && Math.abs(right) < 0.05 ? Math.PI / 2 : Math.atan2(right, Math.abs(up) + 1.0E-6);
      double rollError = w * toAim + (1.0 - w) * -bank;
      double rollTarget = clamp(3.0 * rollError, -2.5, 2.5);
      double re = rollTarget - rollRate;
      this.rollIntegral = clamp(this.rollIntegral + 0.2 * re * dt, -0.3, 0.3);
      double roll = clamp(0.35 * re + this.rollIntegral, -1.0, 1.0);
      double elevation = fwd < 0.0 ? Math.PI / 2 : Math.atan2(up, fwd);
      double pullWhileRolling = w * Math.max(0.0, Math.cos(toAim)) + (1.0 - w);
      double v = Math.max(30.0, s.airspeed());
      double pitch = Math.asin(clamp(s.rotation().rotate(Vec3.Z).y(), -1.0, 1.0));
      double gravity = Math.cos(pitch) * Math.cos(bank);
      double maxRate = this.timeScale * 9.80665 * (limits.maxG() - gravity) / v;
      double minRate = this.timeScale * 9.80665 * (limits.minG() - gravity) / v;
      double target = clamp(2.5 * elevation, minRate, maxRate);
      if (target > 0.0) {
         target *= pullWhileRolling;
      }

      boolean gLimited = target >= maxRate - 1.0E-9 && elevation > 0.0;
      if (s.loadFactor() > limits.maxG()) {
         target = Math.min(target, pitchRate - 0.5 * (s.loadFactor() - limits.maxG()));
         gLimited = true;
      }

      boolean stallLimited = false;
      double aoaRoom = limits.maxAoa() - s.angleOfAttack();
      if (aoaRoom < Math.toRadians(3.0)) {
         target = Math.min(target, this.timeScale * 0.6 * aoaRoom);
         stallLimited = aoaRoom < 0.0;
      }

      double pe = target - pitchRate;
      this.pitchIntegral = clamp(this.pitchIntegral + 0.8 * pe * dt, -1.0, 1.0);
      double stick = clamp(0.25 * pe + this.pitchIntegral, -1.0, 1.0);
      double fine = off < BANK_FULL ? clamp(4.0 * Math.atan2(right, fwd), -0.4, 0.4) : 0.0;
      double pedals = clamp(2.0 * s.sideslip() - 0.3 * yawRate + fine, -1.0, 1.0);
      return new MouseAimInstructor.Output(stick, roll, pedals, pullUp, gLimited, stallLimited);
   }

   private static double clamp(double v, double lo, double hi) {
      return Math.max(lo, Math.min(hi, v));
   }

   public record Limits(double maxG, double minG, double maxAoa, double floor, double lookAhead) {
      public static final MouseAimInstructor.Limits SU25 = new MouseAimInstructor.Limits(6.0, -2.0, Math.toRadians(13.0), 45.0, 4.0);

      public MouseAimInstructor.Limits withMaxG(double g) {
         return new MouseAimInstructor.Limits(Math.max(2.0, Math.min(9.0, g)), this.minG, this.maxAoa, this.floor, this.lookAhead);
      }
   }

   public record Output(double stick, double roll, double pedals, boolean pullUp, boolean gLimited, boolean stallLimited) {
   }

   public record Sensors(
      Quat rotation, Vec3 angularVelocity, Vec3 velocity, double airspeed, double loadFactor, double angleOfAttack, double sideslip, double heightAboveGround
   ) {
   }
}
