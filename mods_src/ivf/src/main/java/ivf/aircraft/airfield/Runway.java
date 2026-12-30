package ivf.aircraft.airfield;

import java.util.List;

public final class Runway {
   public static final double COURSE_TOLERANCE = Math.toRadians(40.0);
   public static final double BEFORE = 400.0;
   public static final double PAST = 3000.0;
   public static final double BESIDE = 120.0;
   public static final double PAPI_BESIDE = 80.0;
   public static final double PAPI_PAST = 1500.0;

   private Runway() {
   }

   public static LandingGrade.Position measure(double px, double pz, double track, List<Runway.Threshold> thresholds, List<Runway.Light> papis) {
      Runway.Threshold best = null;
      double bestScore = Double.MAX_VALUE;

      for (Runway.Threshold t : thresholds) {
         if (!(angle(track, t.course()) > COURSE_TOLERANCE)) {
            double a = t.along(px, pz);
            double y = t.lateral(px, pz);
            if (!(a < -400.0) && !(a > 3000.0) && !(Math.abs(y) > 120.0)) {
               double score = Math.abs(y) + Math.max(0.0, -a) * 0.5;
               if (score < bestScore) {
                  bestScore = score;
                  best = t;
               }
            }
         }
      }

      if (best != null) {
         double sum = 0.0;
         int n = 0;

         for (Runway.Light l : papis) {
            if (!(angle(l.facing() + Math.PI, best.course()) > COURSE_TOLERANCE)) {
               double a = best.along(l.x(), l.z());
               double y = best.lateral(l.x(), l.z());
               if (!(a < 0.0) && !(a > 1500.0) && !(Math.abs(y) > 80.0)) {
                  sum += a;
                  n++;
               }
            }
         }

         return new LandingGrade.Position(best.along(px, pz), n > 0 ? sum / n : 75.0, best.lateral(px, pz));
      } else {
         double sx = 0.0;
         double sz = 0.0;
         int n = 0;
         Runway.Light first = null;
         double nearest = Double.MAX_VALUE;

         for (Runway.Light lx : papis) {
            if (!(angle(lx.facing() + Math.PI, track) > COURSE_TOLERANCE)) {
               double d = Math.hypot(lx.x() - px, lx.z() - pz);
               if (d < nearest && d < 2000.0) {
                  nearest = d;
                  first = lx;
               }
            }
         }

         if (first == null) {
            return null;
         } else {
            for (Runway.Light lxx : papis) {
               if (Math.hypot(lxx.x() - first.x(), lxx.z() - first.z()) < 60.0 && angle(lxx.facing(), first.facing()) < COURSE_TOLERANCE) {
                  sx += lxx.x();
                  sz += lxx.z();
                  n++;
               }
            }

            double course = first.facing() + Math.PI;
            double fx = Math.sin(course);
            double fz = Math.cos(course);
            double alongRow = (px - sx / n) * fx + (pz - sz / n) * fz;
            return !(alongRow < -400.0) && !(alongRow > 3000.0) ? new LandingGrade.Position(alongRow + 75.0, 75.0, Double.NaN) : null;
         }
      }
   }

   public static double angle(double a, double b) {
      return Math.abs(Math.IEEEremainder(a - b, Math.PI * 2));
   }

   public record Light(double x, double z, double facing) {
   }

   public record Threshold(double x, double z, double course) {
      public double fx() {
         return Math.sin(this.course);
      }

      public double fz() {
         return Math.cos(this.course);
      }

      public double along(double px, double pz) {
         return (px - this.x) * this.fx() + (pz - this.z) * this.fz();
      }

      public double lateral(double px, double pz) {
         return (px - this.x) * -this.fz() + (pz - this.z) * this.fx();
      }
   }
}
