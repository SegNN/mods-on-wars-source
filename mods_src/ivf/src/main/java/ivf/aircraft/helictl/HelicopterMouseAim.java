package ivf.aircraft.helictl;

import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;

public final class HelicopterMouseAim {
   private static final double PEDAL_FULL = 0.45;
   private static final double ROLL_FULL = 0.6;
   private static final double BANK_SPEED = 20.0;

   private HelicopterMouseAim() {
   }

   public static HelicopterMouseAim.Command command(Quat rotation, Vec3 velocity, Vec3 aim, double maxPitch) {
      Vec3 a = aim.length() < 1.0E-9 ? rotation.rotate(Vec3.Z) : aim.normalized();
      Vec3 nose = rotation.rotate(Vec3.Z);
      double heading = Math.atan2(nose.x(), nose.z());
      double want = Math.atan2(a.x(), a.z());
      double error = heading - want;
      error -= Math.floor((error + Math.PI) / (Math.PI * 2)) * 2.0 * Math.PI;
      double aimPitch = Math.asin(Math.max(-1.0, Math.min(1.0, a.y())));
      double pitch = clamp(aimPitch / Math.max(0.001, maxPitch), -1.0, 1.0);
      double pedals = clamp(error / 0.45, -1.0, 1.0);
      double forward = velocity.x() * nose.x() + velocity.z() * nose.z();
      double roll = clamp(error / 0.6, -1.0, 1.0) * clamp(forward / 20.0, 0.0, 1.0) * 0.8;
      return new HelicopterMouseAim.Command(pitch, roll, pedals);
   }

   private static double clamp(double v, double lo, double hi) {
      return Math.max(lo, Math.min(hi, v));
   }

   public record Command(double pitch, double roll, double pedals) {
   }
}
