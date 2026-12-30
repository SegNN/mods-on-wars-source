package ivf.humvee;

import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;

public final class GunLaying {
   public static final double MIN_RANGE = 6.0;

   private GunLaying() {
   }

   public static GunLaying.Lay solve(Vec3 pivot, Vec3 muzzle, double tx, double ty, double tz, GunLaying.Lay out) {
      double r = Math.sqrt(tx * tx + ty * ty + tz * tz);
      if (!(r >= 6.0)) {
         if (!(r > 1.0E-9)) {
            tx = 0.0;
            ty = 0.0;
            tz = 6.0;
         } else {
            double s = 6.0 / r;
            tx *= s;
            ty *= s;
            tz *= s;
         }
      }

      double rho = Math.hypot(tx, tz);
      double side = muzzle.x();
      double yaw = Math.atan2(tx, tz) - (rho > Math.abs(side) ? Math.asin(side / rho) : 0.0);
      double forward = tx * Math.sin(yaw) + tz * Math.cos(yaw);
      double z = forward - pivot.z();
      double y = ty - pivot.y();
      double d = Math.hypot(z, y);
      double h0 = muzzle.y() - pivot.y();
      double elevation = Math.atan2(y, z) - (d > Math.abs(h0) ? Math.asin(h0 / d) : 0.0);
      return out.set(Math.toDegrees(yaw), Math.toDegrees(elevation));
   }

   public static GunLaying.Lay solveWorld(Vec3 pivot, Vec3 muzzle, Vec3 mountOrigin, Quat mountRotation, Vec3 point, GunLaying.Lay out) {
      double vx = point.x() - mountOrigin.x();
      double vy = point.y() - mountOrigin.y();
      double vz = point.z() - mountOrigin.z();
      double qx = -mountRotation.x();
      double qy = -mountRotation.y();
      double qz = -mountRotation.z();
      double qw = mountRotation.w();
      double tx = (qy * vz - qz * vy) * 2.0;
      double ty = (qz * vx - qx * vz) * 2.0;
      double tz = (qx * vy - qy * vx) * 2.0;
      return solve(pivot, muzzle, vx + tx * qw + (qy * tz - qz * ty), vy + ty * qw + (qz * tx - qx * tz), vz + tz * qw + (qx * ty - qy * tx), out);
   }

   public static GunLaying.Lay angles(double x, double y, double z, GunLaying.Lay out) {
      double length = Math.sqrt(x * x + y * y + z * z);
      return !(length > 1.0E-12)
         ? out.set(0.0, 0.0)
         : out.set(Math.toDegrees(Math.atan2(x, z)), Math.toDegrees(Math.asin(Math.max(-1.0, Math.min(1.0, y / length)))));
   }

   public static GunLaying.Lay localAngles(Quat mountRotation, double x, double y, double z, GunLaying.Lay out) {
      double qx = -mountRotation.x();
      double qy = -mountRotation.y();
      double qz = -mountRotation.z();
      double qw = mountRotation.w();
      double tx = (qy * z - qz * y) * 2.0;
      double ty = (qz * x - qx * z) * 2.0;
      double tz = (qx * y - qy * x) * 2.0;
      return angles(x + tx * qw + (qy * tz - qz * ty), y + ty * qw + (qz * tx - qx * tz), z + tz * qw + (qx * ty - qy * tx), out);
   }

   public static double[] worldDirection(Quat mountRotation, double yaw, double elevation, double[] out) {
      double a = Math.toRadians(yaw);
      double e = Math.toRadians(elevation);
      double ce = Math.cos(e);
      double x = Math.sin(a) * ce;
      double y = Math.sin(e);
      double z = Math.cos(a) * ce;
      double qx = mountRotation.x();
      double qy = mountRotation.y();
      double qz = mountRotation.z();
      double qw = mountRotation.w();
      double tx = (qy * z - qz * y) * 2.0;
      double ty = (qz * x - qx * z) * 2.0;
      double tz = (qx * y - qy * x) * 2.0;
      out[0] = x + tx * qw + (qy * tz - qz * ty);
      out[1] = y + ty * qw + (qz * tx - qx * tz);
      out[2] = z + tz * qw + (qx * ty - qy * tx);
      return out;
   }

   public static final class Lay {
      public double yaw;
      public double elevation;

      public GunLaying.Lay set(double yaw, double elevation) {
         this.yaw = yaw;
         this.elevation = elevation;
         return this;
      }
   }

   public static final class WorldLaying {
      private double yaw;
      private double pitch;
      private double yawSpeed;
      private double pitchSpeed;
      private boolean ready;
      private final double[] scratch = new double[3];
      private final GunLaying.Lay local = new GunLaying.Lay();

      public void reset() {
         this.ready = false;
         this.yawSpeed = this.pitchSpeed = 0.0;
      }

      public double yawSpeed() {
         return this.yawSpeed;
      }

      public double pitchSpeed() {
         return this.pitchSpeed;
      }

      public boolean ready() {
         return this.ready;
      }

      public double yaw() {
         return this.yaw;
      }

      public double pitch() {
         return this.pitch;
      }

      public GunLaying.Lay step(
         Quat hull,
         double wantYaw,
         double wantElevation,
         double gunYaw,
         double gunElevation,
         double yawRate,
         double pitchRate,
         double dt,
         double minElevation,
         double maxElevation,
         GunLaying.Lay out
      ) {
         return this.step(hull, wantYaw, wantElevation, gunYaw, gunElevation, yawRate, pitchRate, 0.0, 0.0, dt, minElevation, maxElevation, out);
      }

      public GunLaying.Lay step(
         Quat hull,
         double wantYaw,
         double wantElevation,
         double gunYaw,
         double gunElevation,
         double yawRate,
         double pitchRate,
         double yawAcceleration,
         double pitchAcceleration,
         double dt,
         double minElevation,
         double maxElevation,
         GunLaying.Lay out
      ) {
         if (!this.ready) {
            GunLaying.worldDirection(hull, gunYaw, gunElevation, this.scratch);
            this.yaw = Math.toDegrees(Math.atan2(this.scratch[0], this.scratch[2]));
            this.pitch = Math.toDegrees(Math.asin(Math.max(-1.0, Math.min(1.0, this.scratch[1]))));
            this.ready = true;
         }

         GunLaying.worldDirection(hull, wantYaw, wantElevation, this.scratch);
         double targetYaw = Math.toDegrees(Math.atan2(this.scratch[0], this.scratch[2]));
         double targetPitch = Math.toDegrees(Math.asin(Math.max(-1.0, Math.min(1.0, this.scratch[1]))));
         this.yawSpeed = profile(HumveeTurretAim.wrap(targetYaw - this.yaw), this.yawSpeed, yawRate, yawAcceleration, dt);
         this.yaw = HumveeTurretAim.wrap(this.yaw + this.yawSpeed * dt);
         this.pitchSpeed = profile(targetPitch - this.pitch, this.pitchSpeed, pitchRate, pitchAcceleration, dt);
         this.pitch = this.pitch + this.pitchSpeed * dt;
         double cp = Math.cos(Math.toRadians(this.pitch));
         GunLaying.localAngles(
            hull, Math.sin(Math.toRadians(this.yaw)) * cp, Math.sin(Math.toRadians(this.pitch)), Math.cos(Math.toRadians(this.yaw)) * cp, this.local
         );
         return out.set(this.local.yaw, Math.max(minElevation, Math.min(maxElevation, this.local.elevation)));
      }

      private static double profile(double remaining, double speed, double rate, double acceleration, double dt) {
         double wanted = Math.signum(remaining) * Math.min(rate, Math.abs(remaining) / dt);
         if (!(acceleration > 0.0)) {
            return wanted;
         } else {
            wanted = Math.signum(remaining) * Math.min(Math.abs(wanted), Math.sqrt(2.0 * acceleration * Math.abs(remaining)));
            double next = speed + Math.max(-acceleration * dt, Math.min(acceleration * dt, wanted - speed));
            return Math.abs(remaining) <= Math.abs(next) * dt && Math.signum(next) == Math.signum(remaining) ? remaining / dt : next;
         }
      }
   }
}
