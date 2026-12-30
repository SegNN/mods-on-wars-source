package ivf.humvee.acoustics;

import ivf.physics.math.Vec3;

public final class Directivity {
   private Directivity() {
   }

   public static double gain(Directivity.Pattern pattern, Vec3 heading, Vec3 toListener, double still, double depth) {
      if (pattern != Directivity.Pattern.OMNI && !(depth <= 0.0)) {
         double speed = heading.length();
         double d = toListener.length();
         if (!(speed < 1.0E-6) && !(d < 1.0E-6)) {
            double cos = Propagation.clamp(heading.dot(toListener) / (speed * d), -1.0, 1.0);
            double db = pattern.decibels(Math.toDegrees(Math.acos(cos)));
            if (pattern == Directivity.Pattern.SLAP) {
               double below = -toListener.y() / d;
               db += below > 0.0 ? 1.5 * below : 3.0 * below;
            }

            double weight = depth * Propagation.smooth(speed, still, still * 2.5);
            return Math.pow(10.0, db * weight / 20.0);
         } else {
            return 1.0;
         }
      } else {
         return 1.0;
      }
   }

   public static enum Pattern {
      OMNI(new double[]{0.0, 180.0}, new double[]{0.0, 0.0}),
      INTAKE(new double[]{0.0, 30.0, 60.0, 90.0, 120.0, 150.0, 180.0}, new double[]{3.0, 4.0, 3.0, 0.0, -4.0, -7.0, -8.0}),
      EXHAUST(new double[]{0.0, 40.0, 70.0, 90.0, 120.0, 140.0, 160.0, 180.0}, new double[]{-7.0, -6.0, -3.0, 0.0, 4.0, 6.0, 4.0, 1.0}),
      EXHAUST_LOW(new double[]{0.0, 60.0, 90.0, 130.0, 150.0, 180.0}, new double[]{-4.0, -3.0, 0.0, 3.0, 3.0, 1.0}),
      ROCKET(new double[]{0.0, 45.0, 75.0, 90.0, 120.0, 145.0, 165.0, 180.0}, new double[]{-10.0, -8.0, -4.0, 0.0, 4.0, 6.0, 4.0, 2.0}),
      SLAP(new double[]{0.0, 30.0, 60.0, 90.0, 120.0, 150.0, 180.0}, new double[]{4.0, 4.0, 2.0, 0.0, -2.0, -4.0, -5.0});

      private final double[] angles;
      private final double[] levels;

      private Pattern(double[] angles, double[] levels) {
         this.angles = angles;
         this.levels = levels;
      }

      public double decibels(double degrees) {
         degrees = Propagation.clamp(degrees, 0.0, 180.0);

         for (int i = 1; i < this.angles.length; i++) {
            if (degrees <= this.angles[i]) {
               double t = (degrees - this.angles[i - 1]) / (this.angles[i] - this.angles[i - 1]);
               return this.levels[i - 1] + (this.levels[i] - this.levels[i - 1]) * t;
            }
         }

         return this.levels[this.levels.length - 1];
      }
   }
}
