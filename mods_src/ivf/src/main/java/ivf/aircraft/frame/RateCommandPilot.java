package ivf.aircraft.frame;

import ivf.physics.math.Vec3;

public final class RateCommandPilot {
   private static final double G = 9.80665;
   private final double timeScale;
   private double pitchIntegral;
   private double rollIntegral;
   private double pitchLead;
   private double yawLead;

   public RateCommandPilot(double timeScale) {
      this.timeScale = timeScale;
   }

   public void reset() {
      this.pitchIntegral = this.rollIntegral = 0.0;
   }

   public void resetAll() {
      this.reset();
      this.clearLead();
   }

   public RateCommandPilot.Output step(
      double dt,
      MouseAimInstructor.Sensors s,
      double pitchStick,
      double rollStick,
      double yawStick,
      boolean grounded,
      RateCommandPilot.Rates rates,
      MouseAimInstructor.Limits limits,
      double manoeuvreSpeed,
      double maxSpeed
   ) {
      Vec3 omega = s.rotation().conjugate().rotate(s.angularVelocity());
      double pitchRate = -omega.x();
      double rollRate = omega.z();
      double yawRate = -omega.y();
      double bank = Math.asin(clamp(s.rotation().rotate(Vec3.X).y(), -1.0, 1.0));
      double upY = s.rotation().rotate(Vec3.Y).y();
      double roll360 = Math.atan2(s.rotation().rotate(Vec3.X).y(), upY);
      if (grounded) {
         this.reset();
         double rolling = clamp(Math.hypot(s.velocity().x(), s.velocity().z()) / 5.0, 0.0, 1.0);
         return new RateCommandPilot.Output(clamp(pitchStick, -0.6, 1.0), clamp(0.5 * rollStick, -1.0, 1.0), clamp(yawStick, -1.0, 1.0) * rolling, false, false);
      } else {
         double fast = smoothstep(s.airspeed(), manoeuvreSpeed, maxSpeed);
         double pitchTarget = pitchStick * rates.pitch() * (1.0 - 0.4 * fast);
         double yawTarget = yawStick * rates.yaw() * (1.0 - 0.45 * fast);
         double rollTarget = rollStick * rates.roll();
         boolean rollKey = Math.abs(rollStick) > 0.02;
         boolean yawKey = Math.abs(yawStick) > 0.02;
         if (!rollKey && yawKey && Math.abs(bank) < Math.toRadians(70.0) && upY > 0.0) {
            rollTarget += clamp(3.0 * (yawStick * Math.toRadians(60.0) - bank), -rates.roll() * 0.6, rates.roll() * 0.6);
         } else if (!rollKey && !yawKey) {
            rollTarget += clamp(-0.8 * roll360, -0.8, 0.8);
         }

         double v = Math.max(30.0, s.airspeed());
         double pitch = Math.asin(clamp(s.rotation().rotate(Vec3.Z).y(), -1.0, 1.0));
         double gravity = Math.cos(pitch) * Math.cos(bank);
         if (Math.abs(pitchStick) < 0.05 && Math.abs(bank) < Math.toRadians(88.0) && upY > 0.0) {
            pitchTarget += this.timeScale * 9.80665 * (1.0 / Math.max(0.26, Math.cos(bank)) - Math.cos(bank)) / v;
         }

         double maxRate = this.timeScale * 9.80665 * (limits.maxG() - gravity) / v;
         double minRate = this.timeScale * 9.80665 * (limits.minG() - gravity) / v;
         boolean gLimited = pitchTarget > maxRate;
         pitchTarget = clamp(pitchTarget, minRate, maxRate);
         if (s.loadFactor() > limits.maxG()) {
            pitchTarget = Math.min(pitchTarget, pitchRate - 0.5 * (s.loadFactor() - limits.maxG()));
            gLimited = true;
         }

         boolean stallLimited = false;
         double aoaRoom = limits.maxAoa() - s.angleOfAttack();
         if (aoaRoom < Math.toRadians(3.0)) {
            pitchTarget = Math.min(pitchTarget, this.timeScale * 0.6 * aoaRoom);
            stallLimited = aoaRoom < 0.0;
         }

         double pe = pitchTarget - pitchRate;
         this.pitchIntegral = clamp(this.pitchIntegral + (pe * this.pitchIntegral < 0.0 ? 2.5 : 0.8) * pe * dt, -1.0, 1.0);
         double stick = clamp(0.25 * pe + this.pitchIntegral, -1.0, 1.0);
         double re = rollTarget - rollRate;
         this.rollIntegral = clamp(this.rollIntegral + (re * this.rollIntegral < 0.0 ? 1.0 : 0.2) * re * dt, -0.3, 0.3);
         double roll = clamp(0.35 * re + this.rollIntegral, -1.0, 1.0);
         double pedals = clamp(2.0 * s.sideslip() + 1.2 * (yawTarget - yawRate) - 0.2 * yawRate, -1.0, 1.0);
         return new RateCommandPilot.Output(stick, roll, pedals, gLimited, stallLimited);
      }
   }

   public double pitchLead() {
      return this.pitchLead;
   }

   public double yawLead() {
      return this.yawLead;
   }

   public void clearLead() {
      this.pitchLead = this.yawLead = 0.0;
   }

   public RateCommandPilot.Output follow(
      double dt,
      MouseAimInstructor.Sensors s,
      double mousePitch,
      double mouseYaw,
      double pitchKey,
      double rollKey,
      double yawKey,
      boolean grounded,
      RateCommandPilot.Rates rates,
      MouseAimInstructor.Limits limits,
      double manoeuvreSpeed,
      double maxSpeed
   ) {
      this.pitchLead = clamp(this.pitchLead + mousePitch, -0.6, 0.6);
      this.yawLead = clamp(this.yawLead + mouseYaw, -1.0, 1.0);
      double pitchStick = clamp(pitchKey + 2.5 * this.pitchLead / rates.pitch(), -1.0, 1.0);
      double yawStick = clamp(yawKey + 1.6 * this.yawLead / rates.yaw(), -1.0, 1.0);
      RateCommandPilot.Output out = this.step(dt, s, pitchStick, rollKey, yawStick, grounded, rates, limits, manoeuvreSpeed, maxSpeed);
      if (grounded) {
         double keep = Math.exp(-dt / 0.3);
         this.pitchLead *= keep;
         this.yawLead *= keep;
         return out;
      } else {
         Vec3 omega = s.rotation().conjugate().rotate(s.angularVelocity());
         this.pitchLead = use(this.pitchLead, -omega.x() * dt);
         this.yawLead = use(this.yawLead, -s.angularVelocity().y() * dt);
         return out;
      }
   }

   private static double use(double lead, double turned) {
      double left = lead - turned;
      return lead > 0.0 ? Math.max(0.0, left) : (lead < 0.0 ? Math.min(0.0, left) : 0.0);
   }

   private static double smoothstep(double x, double a, double b) {
      double t = clamp((x - a) / Math.max(1.0E-6, b - a), 0.0, 1.0);
      return t * t * (3.0 - 2.0 * t);
   }

   private static double clamp(double v, double lo, double hi) {
      return Math.max(lo, Math.min(hi, v));
   }

   public record Output(double stick, double roll, double pedals, boolean gLimited, boolean stallLimited) {
   }

   public record Rates(double pitch, double roll, double yaw) {
      public static final RateCommandPilot.Rates SU25 = new RateCommandPilot.Rates(Math.toRadians(95.0), Math.toRadians(150.0), Math.toRadians(40.0));
   }
}
