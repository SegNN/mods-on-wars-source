package ivf.humvee.light;

import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;

public final class BeamMath {
   public static final double EDGE_START = 0.55;
   public static final double CORE_DIP = 0.45;
   public static final double NEAR = 0.35;

   private BeamMath() {
   }

   public static double smoothstep(double edge0, double edge1, double x) {
      double t = Math.max(0.0, Math.min(1.0, (x - edge0) / (edge1 - edge0)));
      return t * t * (3.0 - 2.0 * t);
   }

   public static double cone(double along, double right, double up, double tanH, double tanV) {
      if (!(along > 1.0E-6)) {
         return 0.0;
      } else {
         double h = right / (along * tanH);
         double v = up / (along * tanV);
         double e = Math.sqrt(h * h + v * v);
         return e >= 1.0 ? 0.0 : (1.0 - smoothstep(0.55, 1.0, e)) * (1.0 - 0.45 * e * e);
      }
   }

   public static double attenuation(double d, double falloff, double range) {
      double x = d / range;
      if (x >= 1.0) {
         return 0.0;
      } else {
         double window = 1.0 - x * x * x * x;
         window *= window;
         return window / (1.0 + d * d / (falloff * falloff));
      }
   }

   public static double illumination(Vec3 rel, Vec3 axis, Vec3 up, BeamSpec beam) {
      Vec3 right = up.cross(axis);
      double along = rel.dot(axis);
      double d = rel.length();
      return cone(along, rel.dot(right), rel.dot(up), beam.tanH(), beam.tanV()) * attenuation(d, beam.falloff(), beam.range()) * smoothstep(0.0, 0.35, along);
   }

   public static Vec3 localAxis(BeamSpec beam) {
      return new Vec3(0.0, -Math.sin(beam.pitchDown()), Math.cos(beam.pitchDown()));
   }

   public static Vec3 localUp(BeamSpec beam) {
      return new Vec3(0.0, Math.cos(beam.pitchDown()), Math.sin(beam.pitchDown()));
   }

   public static Vec3 worldAxis(Quat rotation, BeamSpec beam) {
      return rotation.rotate(localAxis(beam));
   }

   public static Vec3 worldUp(Quat rotation, BeamSpec beam) {
      return rotation.rotate(localUp(beam));
   }

   public static double[] rayInterval(Vec3 origin, Vec3 dir, Vec3 apex, Vec3 axis, double cosHalf, double range) {
      Vec3 co = origin.subtract(apex);
      double dd = dir.dot(axis);
      double coa = co.dot(axis);
      double cc = cosHalf * cosHalf;
      double a = dd * dd - cc;
      double b = 2.0 * (dd * coa - cc * dir.dot(co));
      double c = coa * coa - cc * co.dot(co);
      double lo;
      double hi;
      if (Math.abs(a) < 1.0E-12) {
         if (Math.abs(b) < 1.0E-12) {
            return null;
         }

         double t = -c / b;
         if (inside(origin, dir, apex, axis, cosHalf, t + 1.0)) {
            lo = t;
            hi = Double.POSITIVE_INFINITY;
         } else {
            if (!inside(origin, dir, apex, axis, cosHalf, t - 1.0)) {
               return null;
            }

            lo = Double.NEGATIVE_INFINITY;
            hi = t;
         }
      } else {
         double disc = b * b - 4.0 * a * c;
         if (disc < 0.0) {
            if (!(disc > -1.0E-9 * (b * b + Math.abs(4.0 * a * c)))) {
               return null;
            }

            disc = 0.0;
         }

         double s = Math.sqrt(disc);
         double t1 = (-b - s) / (2.0 * a);
         double t2 = (-b + s) / (2.0 * a);
         if (t1 > t2) {
            double t = t1;
            t1 = t2;
            t2 = t;
         }

         boolean middle = t2 - t1 > 1.0E-9 && inside(origin, dir, apex, axis, cosHalf, (t1 + t2) / 2.0);
         if (inside(origin, dir, apex, axis, cosHalf, t2 + 1.0 + Math.abs(t2))) {
            lo = middle ? t1 : t2;
            hi = Double.POSITIVE_INFINITY;
         } else if (inside(origin, dir, apex, axis, cosHalf, t1 - 1.0 - Math.abs(t1))) {
            lo = Double.NEGATIVE_INFINITY;
            hi = middle ? t2 : t1;
         } else {
            if (!middle) {
               return null;
            }

            lo = t1;
            hi = t2;
         }
      }

      if (Math.abs(dd) < 1.0E-12) {
         if (coa < 0.0 || coa > range) {
            return null;
         }
      } else {
         double ta = -coa / dd;
         double tb = (range - coa) / dd;
         lo = Math.max(lo, Math.min(ta, tb));
         hi = Math.min(hi, Math.max(ta, tb));
      }

      return hi > lo ? new double[]{lo, hi} : null;
   }

   public static boolean inside(Vec3 origin, Vec3 dir, Vec3 apex, Vec3 axis, double cosHalf, double t) {
      double px = origin.x() + dir.x() * t - apex.x();
      double py = origin.y() + dir.y() * t - apex.y();
      double pz = origin.z() + dir.z() * t - apex.z();
      double along = px * axis.x() + py * axis.y() + pz * axis.z();
      double len = Math.sqrt(px * px + py * py + pz * pz);
      return along >= len * cosHalf - 1.0E-9 && along >= 0.0;
   }

   public static double cosBound(BeamSpec beam) {
      return Math.cos(Math.min(1.5, Math.atan(beam.tanMax()) * 1.05));
   }

   public static double boundsRadius(BeamSpec beam) {
      double half = beam.range() / 2.0;
      double r = beam.range() * beam.tanMax();
      return Math.sqrt(half * half + r * r);
   }

   public static Vec3 boundsCentre(Vec3 apex, Vec3 axis, BeamSpec beam) {
      return apex.add(axis.multiply(beam.range() / 2.0));
   }

   public static double phase(double cos, double g) {
      double k = 1.0 + g * g - 2.0 * g * cos;
      return (1.0 - g * g) / (k * Math.sqrt(k));
   }
}
