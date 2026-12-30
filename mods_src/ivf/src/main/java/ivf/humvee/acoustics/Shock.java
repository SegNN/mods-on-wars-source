package ivf.humvee.acoustics;

import ivf.physics.math.Vec3;

public final class Shock {
   public static final double SUPERSONIC = 1.08;

   private Shock() {
   }

   public static Shock.Pass passed(Vec3 from, Vec3 to, double seconds, Vec3 listener, double travelled) {
      Vec3 span = to.subtract(from);
      double length = span.length();
      if (!(length < 1.0E-6) && !(seconds <= 0.0)) {
         Vec3 direction = span.multiply(1.0 / length);
         double along = listener.subtract(from).dot(direction);
         if (!(along < 0.0) && !(along >= length)) {
            if (travelled + along < 3.0) {
               return null;
            } else {
               Vec3 closest = from.add(direction.multiply(along));
               double speed = length / seconds;
               return new Shock.Pass((length - along) / speed, listener.subtract(closest).length(), closest, direction, speed);
            }
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   public static Shock.Pass ahead(Vec3 at, Vec3 velocity, Vec3 listener, double within) {
      double v2 = velocity.lengthSquared();
      if (v2 < 1.0E-6) {
         return null;
      } else {
         Vec3 rel = listener.subtract(at);
         double t = rel.dot(velocity) / v2;
         if (t <= 0.0) {
            return null;
         } else {
            Vec3 closest = at.add(velocity.multiply(t));
            double miss = listener.subtract(closest).length();
            if (miss > within) {
               return null;
            } else {
               double speed = Math.sqrt(v2);
               return new Shock.Pass(-t, miss, closest, velocity.multiply(1.0 / speed), speed);
            }
         }
      }
   }

   public static double whooshGain(double miss, double range) {
      return Math.min(1.0, Math.pow(2.0 / Math.max(0.5, miss), 0.9)) * (1.0 - Propagation.smooth(miss, range * 0.6, range));
   }

   public static enum Calibre {
      SMALL(3.0, 45.0),
      MEDIUM(5.0, 80.0),
      LARGE(8.0, 130.0);

      public final double reference;
      public final double range;

      private Calibre(double reference, double range) {
         this.reference = reference;
         this.range = range;
      }

      public double gain(double miss) {
         double g = Math.min(1.0, Math.pow(this.reference / Math.max(0.5, miss), 0.75));
         return g * (1.0 - Propagation.smooth(miss, this.range * 0.7, this.range));
      }

      public float pitch(double miss, double mach) {
         double p = Math.pow(this.reference / Math.max(0.5, miss), 0.25) * (1.0 + 0.06 * Propagation.clamp(mach - 2.0, -1.0, 1.0));
         return (float)Propagation.clamp(p, 0.6, 1.35);
      }
   }

   public record Pass(double before, double miss, Vec3 closest, Vec3 direction, double speed) {
      public double mach() {
         return this.speed / 343.0;
      }

      public boolean supersonic() {
         return this.mach() >= 1.08;
      }

      public double crackDelay() {
         double m = this.mach();
         return m <= 1.0 ? 0.0 : this.miss * Math.sqrt(m * m - 1.0) / (m * 343.0);
      }

      public Vec3 crackOrigin() {
         double m = this.mach();
         return m <= 1.0 ? this.closest : this.closest.subtract(this.direction.multiply(this.miss / Math.sqrt(m * m - 1.0)));
      }

      public double crackDue() {
         return Math.max(0.0, this.crackDelay() - this.before);
      }

      public double whooshPeak() {
         return -this.before + this.miss / 343.0;
      }
   }
}
