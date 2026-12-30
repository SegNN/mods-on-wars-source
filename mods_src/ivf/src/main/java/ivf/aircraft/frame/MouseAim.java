package ivf.aircraft.frame;

import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;

public final class MouseAim {
   private static final double G = 9.80665;
   private static final double D = Math.PI / 180.0;
   public static final MouseAim.Tuning F16 = new MouseAim.Tuning(
      MouseAim.Plant.FLY_BY_WIRE, 7.0, -0.5, 0.0, 3.0, 2.5, 2.5, 77.16, 0.20943951023931956, 8.0, 14.0, 0.3, 250.0, 5.375614096142535, 0.20943951023931956, 0.4
   );
   public static final MouseAim.Tuning SU25 = new MouseAim.Tuning(
      MouseAim.Plant.MECHANICAL, 6.0, -0.5, 0.20943951023931956, 3.0, 3.0, 2.5, 61.11111111111111, Math.PI / 18, 12.0, 14.0, 0.3, 200.0, 0.0, 0.0, 0.15
   );
   private final MouseAim.Tuning tuning;
   private double pitchIntegral;
   private double rollIntegral;
   private double airAccel;
   private double lastAirspeed = Double.NaN;
   private static final double ROTATE_LEAD = 1.0;
   private static final double NEAR_BANK = 2.5;
   private double lastOff;
   private double lastDesiredRate;
   private double lastLoadCap;

   public MouseAim(MouseAim.Tuning tuning) {
      this.tuning = tuning;
   }

   public MouseAim.Tuning tuning() {
      return this.tuning;
   }

   public void reset() {
      this.pitchIntegral = this.rollIntegral = this.airAccel = 0.0;
      this.lastAirspeed = Double.NaN;
   }

   public double offAngle() {
      return this.lastOff;
   }

   private static double clamp(double v, double lo, double hi) {
      return v < lo ? lo : (v > hi ? hi : v);
   }

   private static double smooth(double x, double from, double to) {
      double t = clamp((x - from) / (to - from), 0.0, 1.0);
      return t * t * (3.0 - 2.0 * t);
   }

   private static double wrap(double a) {
      while (a > Math.PI) {
         a -= Math.PI * 2;
      }

      while (a < -Math.PI) {
         a += Math.PI * 2;
      }

      return a;
   }

   public MouseAim.Output step(MouseAim.State s, Vec3 aim, double dt) {
      double len = aim.length();
      if (len > 1.0E-9 && dt > 0.0) {
         Quat R = s.attitude();
         Quat inv = R.conjugate();
         Vec3 d = inv.rotate(aim.multiply(1.0 / len));
         double right = -d.x();
         double up = d.y();
         double fwd = d.z();
         double off = Math.acos(clamp(fwd, -1.0, 1.0));
         this.lastOff = off;
         Vec3 w = inv.rotate(s.angularVelocity());
         double p = w.z();
         double q = -w.x();
         double r = -w.y();
         Vec3 vb = inv.rotate(s.velocity());
         double v = s.velocity().length();
         double alpha = v > 1.0 ? Math.atan2(-vb.y(), vb.z()) : 0.0;
         double beta = v > 1.0 ? Math.asin(clamp(-vb.x() / v, -1.0, 1.0)) : 0.0;
         Vec3 nose = R.rotate(Vec3.Z);
         double theta = Math.asin(clamp(nose.y(), -1.0, 1.0));
         double bank = Math.asin(clamp(R.rotate(Vec3.X).y(), -1.0, 1.0));
         double n0 = R.rotate(Vec3.Y).y();
         double vw = Math.max(8.0, v);
         if (!Double.isNaN(this.lastAirspeed)) {
            this.airAccel = this.airAccel + ((s.airspeed() - this.lastAirspeed) / dt - this.airAccel) * Math.min(1.0, dt / 0.5);
         }

         this.lastAirspeed = s.airspeed();
         if (!s.onGround()) {
            double lateral = wrap(Math.atan2(right, fwd) - beta);
            double elevation = wrap(Math.atan2(up, fwd) + alpha);
            double w1 = smooth(off, 0.008726646259971648, 0.13962634015954636);
            double w2 = smooth(off, Math.PI / 9, 0.6108652381980153);
            double rollSmall = (1.0 - w1) * (clamp(2.5 * lateral, -0.5, 0.5) - bank) + w1 * clamp(3.0 * lateral, -1.5, 1.5);
            double rollBig = Math.atan2(right, up);
            double rollError = (1.0 - w2) * rollSmall + w2 * rollBig;
            double pDesired = clamp(this.tuning.rollGain() * (rollError - 0.5 * this.tuning.lead() * p), -this.tuning.maxRollRate(), this.tuning.maxRollRate());
            double pull = off
               * smooth(Math.cos(rollBig), Math.cos(0.8726646259971648), Math.cos(0.20943951023931956))
               * (1.0 - 0.6 * smooth(Math.abs(p), 0.6 * this.tuning.maxRollRate(), this.tuning.maxRollRate()));
            double e = (1.0 - w2) * elevation + w2 * pull;
            double cap = (this.tuning.maxLoad() - n0) * 9.80665 / vw;
            double floor = (this.tuning.minLoad() - n0) * 9.80665 / vw;
            double qDesired = clamp(this.tuning.pitchGain() * (e - this.tuning.lead() * q), floor, cap);
            if (this.tuning.alphaLimit() > 0.0) {
               double limit = this.tuning.alphaLimit() + 0.05235987755982989 * clamp(s.flaps(), 0.0, 1.0);
               qDesired = Math.min(qDesired, 3.0 * (limit - alpha));
            }

            if (s.gearDown()) {
               qDesired = Math.min(
                  qDesired, 2.0 * (Math.max(this.tuning.rotatePitch(), Math.asin(clamp(aim.y() / len, -1.0, 1.0))) + 0.06981317007977318 - theta)
               );
            }

            this.lastDesiredRate = qDesired;
            this.lastLoadCap = cap;
            double pedals = this.tuning.plant() == MouseAim.Plant.MECHANICAL
               ? clamp(2.0 * beta - 0.3 * r, -1.0, 1.0)
               : clamp(2.0 * lateral * (1.0 - w1), -0.3, 0.3);
            return new MouseAim.Output(this.pitch(s, qDesired, q, n0, vw, dt), this.roll(s, pDesired, p, dt), pedals);
         } else {
            double err = wrap(Math.atan2(nose.x(), nose.z()) - Math.atan2(aim.x(), aim.z()));
            double share = 1.0 - (1.0 - this.tuning.steerFastShare()) * smooth(v, 2.0, this.tuning.steerFast());
            double pedals = clamp(this.tuning.steerGain() * share * err - 0.6 * r, -1.0, 1.0);
            double pDesiredx = clamp(2.0 * (0.0 - bank), -0.5, 0.5);
            double qDesiredx = 0.0;
            boolean rotate = s.airspeed() + Math.max(0.0, this.airAccel) * 1.0 >= this.tuning.rotateSpeed() && aim.y() / len > Math.sin(0.03490658503988659);
            if (rotate) {
               double want = clamp(Math.asin(clamp(aim.y() / len, -1.0, 1.0)), 0.0, this.tuning.rotatePitch());
               qDesiredx = clamp(1.5 * (want - theta), -0.15, 0.2);
            } else {
               this.pitchIntegral = this.pitchIntegral * Math.exp(-dt / 0.5);
            }

            this.rollIntegral = 0.0;
            this.lastDesiredRate = qDesiredx;
            this.lastLoadCap = this.tuning.maxLoad();
            double pitch = rotate
               ? this.pitch(s, qDesiredx, q, n0, vw, dt)
               : (this.tuning.plant() == MouseAim.Plant.MECHANICAL ? clamp(this.pitchIntegral, -1.0, 1.0) : 0.0);
            return new MouseAim.Output(pitch, this.roll(s, pDesiredx, p, dt), pedals);
         }
      } else {
         return new MouseAim.Output(0.0, 0.0, 0.0);
      }
   }

   private double pitch(MouseAim.State s, double qDesired, double q, double n0, double vw, double dt) {
      if (this.tuning.plant() == MouseAim.Plant.FLY_BY_WIRE) {
         if (s.gearDown() && this.tuning.pitchRateGear() > 0.0) {
            return clamp(qDesired / this.tuning.pitchRateGear() + 0.3 * (qDesired - q) / this.tuning.pitchRateGear(), -1.0, 1.0);
         } else {
            double n = n0 + vw * qDesired / 9.80665;
            n = clamp(n, this.tuning.minLoad(), this.tuning.maxLoad());
            return clamp(n >= 1.0 ? (n - 1.0) / 8.0 : (n - 1.0) / 4.0, -1.0, 1.0);
         }
      } else {
         double scale = clamp(Math.pow(this.tuning.referenceSpeed() / Math.max(30.0, s.airspeed()), 2.0), 0.3, 4.0);
         double e = qDesired - q;
         this.pitchIntegral = clamp(this.pitchIntegral + 0.8 * e * dt * scale, -1.0, 1.0);
         return clamp(0.25 * e * scale + this.pitchIntegral, -1.0, 1.0);
      }
   }

   private double roll(MouseAim.State s, double pDesired, double p, double dt) {
      if (this.tuning.plant() == MouseAim.Plant.FLY_BY_WIRE) {
         return clamp(pDesired / this.tuning.fullRollRate(), -1.0, 1.0);
      } else {
         double scale = clamp(Math.pow(this.tuning.referenceSpeed() / Math.max(30.0, s.airspeed()), 2.0), 0.3, 4.0);
         double e = pDesired - p;
         this.rollIntegral = clamp(this.rollIntegral + 0.4 * e * dt * scale, -0.4, 0.4);
         return clamp(0.45 * e * scale + this.rollIntegral, -1.0, 1.0);
      }
   }

   public double desiredPitchRate() {
      return this.lastDesiredRate;
   }

   public double rateCap() {
      return this.lastLoadCap;
   }

   public record Output(double pitch, double roll, double pedals) {
   }

   public static enum Plant {
      FLY_BY_WIRE,
      MECHANICAL;
   }

   public record State(Quat attitude, Vec3 velocity, Vec3 angularVelocity, double airspeed, boolean onGround, boolean gearDown, double flaps) {
   }

   public record Tuning(
      MouseAim.Plant plant,
      double maxLoad,
      double minLoad,
      double alphaLimit,
      double pitchGain,
      double rollGain,
      double maxRollRate,
      double rotateSpeed,
      double rotatePitch,
      double steerGain,
      double steerFast,
      double steerFastShare,
      double referenceSpeed,
      double fullRollRate,
      double pitchRateGear,
      double lead
   ) {
   }
}
