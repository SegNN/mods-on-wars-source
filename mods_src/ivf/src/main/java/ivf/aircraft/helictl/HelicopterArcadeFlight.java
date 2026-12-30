package ivf.aircraft.helictl;

import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;

public final class HelicopterArcadeFlight {
   private static final double G = 9.80665;
   private static final double D = Math.PI / 180.0;
   public static final double TOP = 70.0;
   public static final double BACK = 12.0;
   public static final double SIDE = 16.0;
   public static final double CLIMB = 11.0;
   public static final double DESCENT = 11.0;
   public static final double THRUST = 9.0;
   public static final double BRAKE = 13.0;
   public static final double COAST = 5.5;
   public static final double ACROSS = 16.0;
   public static final double LIFT = 11.0;
   public static final double YAW_RATE = Math.PI * 4.0 / 9.0;
   public static final double PITCH_RATE = Math.PI / 3;
   public static final double ROLL_RATE = Math.PI / 2;
   public static final double NOSE_UP = Math.PI / 6;
   public static final double NOSE_DOWN = Math.PI / 4;
   public static final double MAX_BANK = 0.6632251157578453;
   public static final double TOUCH_SINK = 1.1;
   public static final double SINK_PER_METRE = 0.8;
   public static final double KEEP = 2.0;
   public static final double KEEP_FAST = 6.0;
   public static final double ROTOR_FROM = 0.7;
   public static final double ROTOR_FULL = 0.85;
   public double ax;
   public double ay;
   public double az;
   public double pitchAcceleration;
   public double yawAcceleration;
   public double rollAcceleration;
   public double carried;
   private boolean flying;
   private double off;
   private double height = Double.NaN;
   private double forwardEase;
   private double sideEase;

   public boolean flying() {
      return this.flying;
   }

   public boolean settling(double clearance, HelicopterArcadeFlight.Input in) {
      return !this.flying && this.off > 0.0 && clearance < 3.0 && in.vertical() <= 0.01;
   }

   public void reset() {
      this.flying = false;
      this.off = 0.0;
      this.height = Double.NaN;
      this.forwardEase = this.sideEase = 0.0;
      this.clear();
   }

   private void clear() {
      this.ax = this.ay = this.az = this.pitchAcceleration = this.yawAcceleration = this.rollAcceleration = this.carried = 0.0;
   }

   public boolean step(
      double dt,
      Quat q,
      double vx,
      double vy,
      double vz,
      double wx,
      double wy,
      double wz,
      double y,
      double bottom,
      double ground,
      boolean wheels,
      double rotor,
      HelicopterArcadeFlight.Input in
   ) {
      this.clear();
      double clearance = Double.isFinite(ground) ? bottom - ground : Double.POSITIVE_INFINITY;
      double lift = clamp((rotor - 0.7) / 0.15000000000000002, 0.0, 1.0);
      this.off = wheels ? 0.0 : this.off + dt;
      if (this.flying) {
         if (wheels && in.vertical() <= 0.01) {
            this.reset();
         }
      } else if (in.vertical() > 0.01 && rotor >= 0.85 || !wheels && (clearance > 1.5 && this.off > 0.3 || this.off > 1.5)) {
         this.flying = true;
         this.height = Double.NaN;
      }

      if (this.flying && !(lift <= 0.0)) {
         double qx = q.x();
         double qy = q.y();
         double qz = q.z();
         double qw = q.w();
         double lx = 1.0 - 2.0 * (qy * qy + qz * qz);
         double ly = 2.0 * (qx * qy + qz * qw);
         double lz = 2.0 * (qx * qz - qy * qw);
         double ux = 2.0 * (qx * qy - qz * qw);
         double uy = 1.0 - 2.0 * (qx * qx + qz * qz);
         double uz = 2.0 * (qy * qz + qx * qw);
         double nx = 2.0 * (qx * qz + qy * qw);
         double ny = 2.0 * (qy * qz - qx * qw);
         double nz = 1.0 - 2.0 * (qx * qx + qy * qy);
         double h = Math.hypot(nx, nz);
         if (h < 0.17) {
            return false;
         } else {
            double fx = nx / h;
            double fz = nz / h;
            double forward = vx * fx + vz * fz;
            double right = -vx * fz + vz * fx;
            double pitch = Math.asin(clamp(ny, -1.0, 1.0));
            double roll = Math.atan2(ly, uy);
            double near = clamp(1.0 - (clearance - 1.0) / 6.0, 0.0, 1.0);
            Vec3 aim = in.aim();
            double up = 0.0;
            double round = 0.0;
            if (aim != null && Math.hypot(aim.x(), aim.z()) > 1.0E-6) {
               up = clamp(Math.asin(clamp(aim.y(), -1.0, 1.0)), -Math.PI / 4, Math.PI / 6);
               round = wrap(Math.atan2(nx, nz) - Math.atan2(aim.x(), aim.z()));
            }

            double along = Math.signum(up) * Math.max(0.0, Math.abs(up) - 0.03490658503988659);
            double wantForward = in.forward() > 0.0 ? in.forward() * 70.0 * Math.cos(along) : (forward > 1.5 ? 0.0 : in.forward() * 12.0);
            double push = in.forward() > 0.0 ? 9.0 : (in.forward() < 0.0 && forward > 1.5 ? 13.0 : 5.5);
            double a = clamp((wantForward - forward) * 1.4, -(in.forward() > 0.0 ? 5.5 : push), in.forward() < 0.0 ? 5.5 : push);
            double s = clamp((in.side() * 16.0 - right) * 1.6, -16.0, 16.0);
            double soft = -Math.expm1(-dt / 0.12);
            this.forwardEase = this.forwardEase + (a - this.forwardEase) * soft;
            this.sideEase = this.sideEase + (s - this.sideEase) * soft;
            this.ax = (fx * this.forwardEase - fz * this.sideEase) * lift;
            this.az = (fz * this.forwardEase + fx * this.sideEase) * lift;
            double wantUp = in.vertical() * (in.vertical() > 0.0 ? 11.0 : 11.0) + (in.forward() > 0.0 ? Math.max(0.0, forward) * Math.tan(along) : 0.0);
            if (Math.abs(wantUp) < 0.05) {
               if (Double.isNaN(this.height) && Math.abs(vy) < 0.8) {
                  this.height = y + 0.3 * vy;
               }

               wantUp = Double.isNaN(this.height) ? 0.0 : clamp(1.3 * (this.height - y), -5.0, 5.0);
            } else {
               this.height = Double.NaN;
            }

            double sink = -(1.1 + 0.8 * Math.max(0.0, clearance));
            if (wantUp < sink) {
               wantUp = sink;
            }

            boolean lands = in.vertical() < -0.01 && forward < 20.0;
            if (!lands) {
               double fast = clamp((Math.hypot(forward, right) - 6.0) / 14.0, 0.0, 1.0);
               double over = Math.min(clearance - 2.0 - 4.0 * fast, fast > 0.0 ? bottom - in.ahead() - 6.0 : Double.POSITIVE_INFINITY);
               if (over < 0.0) {
                  wantUp = Math.max(wantUp, Math.min(16.0, -over * 1.6));
                  this.height = Double.NaN;
               } else if (wantUp < -over * 1.2) {
                  wantUp = -over * 1.2;
               }
            }

            this.ay = clamp((wantUp - vy) * 3.0, -9.0, 11.0 + (wantUp > vy && vy < -3.0 ? 8 : 0)) * lift;
            this.carried = lift;
            double wantPitch = up - clamp(0.5 * Math.atan(this.forwardEase / 9.80665), -0.24434609527920614, 0.24434609527920614);
            double wantRoll = clamp(0.8 * Math.atan(this.sideEase / 9.80665) + 0.08726646259971647 * in.side(), -0.6632251157578453, 0.6632251157578453);
            double flat = 0.10471975511965978 + 0.6806784082777885 * (1.0 - near);
            wantPitch = clamp(wantPitch, -flat, flat);
            wantRoll = clamp(wantRoll, -flat, flat);
            double pitchRate = reach(wantPitch - pitch, Math.PI / 3, 4.5, 2.5);
            double rollRate = reach(wantRoll - roll, Math.PI / 2, 5.0, 5.0);
            double yawRate = reach(round, Math.PI * 4.0 / 9.0, 4.5, 2.5);
            double cr = Math.cos(roll);
            double sr = Math.sin(roll);
            double cp = Math.cos(pitch);
            double sp = Math.sin(pitch);
            double p = rollRate - yawRate * sp;
            double qq = pitchRate * cr + yawRate * cp * sr;
            double r = yawRate * cp * cr - pitchRate * sr;
            double bx = lx * wx + ly * wy + lz * wz;
            double by = ux * wx + uy * wy + uz * wz;
            double bz = nx * wx + ny * wy + nz * wz;
            this.pitchAcceleration = clamp((qq + bx) * 9.0, -2.5, 2.5) * lift;
            this.yawAcceleration = clamp((r + by) * 9.0, -2.5, 2.5) * lift;
            this.rollAcceleration = clamp((p - bz) * 9.0, -7.0, 7.0) * lift;
            return true;
         }
      } else {
         this.forwardEase = this.sideEase = 0.0;
         return false;
      }
   }

   private static double reach(double error, double most, double gain, double brake) {
      return Math.signum(error) * Math.min(most, Math.min(gain * Math.abs(error), Math.sqrt(1.3 * brake * Math.abs(error))));
   }

   private static double wrap(double v) {
      return v - Math.floor((v + Math.PI) / (Math.PI * 2)) * 2.0 * Math.PI;
   }

   private static double clamp(double v, double lo, double hi) {
      return Double.isNaN(v) ? 0.0 : Math.max(lo, Math.min(hi, v));
   }

   public record Input(Vec3 aim, double forward, double side, double vertical, double ahead) {
   }
}
