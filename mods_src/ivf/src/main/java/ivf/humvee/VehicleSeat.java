package ivf.humvee;

import ivf.physics.math.Vec3;

public record VehicleSeat(Vec3 anchor, boolean standing, double facingDegrees, Vec3 pickCenter, Vec3 pickHalf, boolean saddle) {
   public VehicleSeat(Vec3 anchor, boolean standing, double facingDegrees, Vec3 pickCenter, Vec3 pickHalf) {
      this(anchor, standing, facingDegrees, pickCenter, pickHalf, false);
   }

   public static VehicleSeat sitting(Vec3 anchor, double facingDegrees) {
      return new VehicleSeat(anchor, false, facingDegrees, new Vec3(0.0, 0.35, 0.0), new Vec3(0.28, 0.45, 0.34));
   }

   public static VehicleSeat sittingAtBackrest(Vec3 anchor, double facingDegrees) {
      double f = Double.isNaN(facingDegrees) ? 0.0 : Math.toRadians(facingDegrees);
      return new VehicleSeat(anchor, false, facingDegrees, new Vec3(-Math.sin(f) * 0.2, 0.35, Math.cos(f) * 0.2), new Vec3(0.28, 0.45, 0.34));
   }

   public static VehicleSeat saddle(Vec3 anchor, double facingDegrees) {
      return new VehicleSeat(anchor, false, facingDegrees, new Vec3(0.0, 0.3, 0.0), new Vec3(0.3, 0.5, 0.4), true);
   }

   public static VehicleSeat bench(Vec3 anchor, double facingDegrees, double pitch) {
      return new VehicleSeat(anchor, false, facingDegrees, new Vec3(0.0, 0.35, 0.0), new Vec3(0.28, 0.45, Math.min(0.3, pitch / 2.0)));
   }

   public static VehicleSeat standing(Vec3 anchor, double facingDegrees, double pitch) {
      return new VehicleSeat(anchor, true, facingDegrees, new Vec3(0.0, 0.9, 0.0), new Vec3(0.28, 0.9, Math.min(0.28, pitch / 2.0)));
   }

   public static double facingAcross(double x) {
      return x > 0.0 ? 90.0 : -90.0;
   }

   public boolean facing() {
      return !Double.isNaN(this.facingDegrees);
   }
}
