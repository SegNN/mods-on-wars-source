package ivf.aircraft.preflight;

import ivf.physics.math.Vec3;
import java.util.Objects;

public record CoverSpot(String id, CoverSpot.Kind kind, int index, Vec3 point, Vec3 half) {
   public CoverSpot(String id, CoverSpot.Kind kind, int index, Vec3 point, Vec3 half) {
      Objects.requireNonNull(id);
      Objects.requireNonNull(kind);
      Objects.requireNonNull(point);
      Objects.requireNonNull(half);
      this.id = id;
      this.kind = kind;
      this.index = index;
      this.point = point;
      this.half = half;
   }

   public boolean contains(Vec3 local) {
      Vec3 d = local.subtract(this.point);
      return Math.abs(d.x()) <= this.half.x() && Math.abs(d.y()) <= this.half.y() && Math.abs(d.z()) <= this.half.z();
   }

   public double cast(Vec3 from, Vec3 direction) {
      double near = 0.0;
      double far = Double.POSITIVE_INFINITY;
      double[] o = new double[]{from.x() - this.point.x(), from.y() - this.point.y(), from.z() - this.point.z()};
      double[] d = new double[]{direction.x(), direction.y(), direction.z()};
      double[] h = new double[]{this.half.x(), this.half.y(), this.half.z()};

      for (int i = 0; i < 3; i++) {
         if (Math.abs(d[i]) < 1.0E-12) {
            if (Math.abs(o[i]) > h[i]) {
               return Double.NaN;
            }
         } else {
            double a = (-h[i] - o[i]) / d[i];
            double b = (h[i] - o[i]) / d[i];
            near = Math.max(near, Math.min(a, b));
            far = Math.min(far, Math.max(a, b));
            if (near > far) {
               return Double.NaN;
            }
         }
      }

      return near;
   }

   public static enum Kind {
      INTAKE,
      PITOT,
      SEAT_PIN,
      PYLON_PIN;
   }
}
