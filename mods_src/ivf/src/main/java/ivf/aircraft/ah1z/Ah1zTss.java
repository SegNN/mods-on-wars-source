package ivf.aircraft.ah1z;

import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;

public final class Ah1zTss {
   public static final Vec3 SENSOR = new Vec3(0.0125, 1.8603, 5.60685);
   public static final double MAX_AZIMUTH = 120.0;
   public static final double MIN_ELEVATION = -85.0;
   public static final double MAX_ELEVATION = 45.0;
   public static final double RANGE = 8000.0;
   private static final double[] FOV = new double[]{40.0, 12.0, 4.0, 1.5};

   private Ah1zTss() {
   }

   public static double fov(int zoom) {
      return FOV[Math.max(0, Math.min(FOV.length - 1, zoom))];
   }

   public static int zoom(int zoom) {
      return Math.max(0, Math.min(FOV.length - 1, zoom));
   }

   public static Vec3 axis(double azimuth, double elevation) {
      return rotation(azimuth, elevation).rotate(Vec3.Z);
   }

   public static Quat rotation(double azimuth, double elevation) {
      return Quat.axisAngle(Vec3.Y, Math.toRadians(azimuth)).multiply(Quat.axisAngle(Vec3.X, -Math.toRadians(elevation)));
   }

   public static Ah1zTss.Aim aim(Quat carrier, Vec3 worldDirection) {
      Vec3 d = carrier.conjugate().rotate(worldDirection.normalized());
      double az = Math.toDegrees(Math.atan2(d.x(), d.z()));
      double el = Math.toDegrees(Math.atan2(d.y(), Math.hypot(d.x(), d.z())));
      double a = Math.max(-120.0, Math.min(120.0, az));
      double e = Math.max(-85.0, Math.min(45.0, el));
      return new Ah1zTss.Aim(a, e, Math.abs(a - az) > 0.01 || Math.abs(e - el) > 0.01);
   }

   public static Vec3 worldLook(double yaw, double pitch) {
      return Quat.axisAngle(Vec3.Y, -Math.toRadians(yaw)).multiply(Quat.axisAngle(Vec3.X, Math.toRadians(pitch))).rotate(Vec3.Z);
   }

   public static double[] worldAngles(Vec3 d) {
      return new double[]{Math.toDegrees(Math.atan2(-d.x(), d.z())), Math.toDegrees(Math.atan2(-d.y(), Math.hypot(d.x(), d.z())))};
   }

   public record Aim(double azimuth, double elevation, boolean limited) {
      public Vec3 axis() {
         return Ah1zTss.axis(this.azimuth, this.elevation);
      }
   }

   public static enum Image {
      TV,
      WHITE_HOT,
      BLACK_HOT;
   }

   public static enum Weapon {
      M197,
      HELLFIRE,
      SIDEWINDER;
   }
}
