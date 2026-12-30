package ivf.aircraft.aero;

public final class Section {
   public final double liftSlope;
   public final double zeroLift;
   public final double cm0;
   public final double alpha1;
   public final double s1;
   public final double s2;
   public final double cd90;
   public final double thickness;
   public final double korn;
   private static final double ETA = 0.95;

   public Section(double liftSlope, double zeroLift, double cm0, double alpha1, double s1, double s2, double cd90, double thickness, double korn) {
      if (liftSlope > 0.0 && alpha1 > 0.0 && s1 > 0.0 && s2 > 0.0 && cd90 > 0.0 && thickness > 0.0 && thickness < 0.3 && korn > 0.0) {
         this.liftSlope = liftSlope;
         this.zeroLift = zeroLift;
         this.cm0 = cm0;
         this.alpha1 = alpha1;
         this.s1 = s1;
         this.s2 = s2;
         this.cd90 = cd90;
         this.thickness = thickness;
         this.korn = korn;
      } else {
         throw new IllegalArgumentException("Section");
      }
   }

   public void evaluate(
      double alpha,
      double zeroLiftShift,
      double cmShift,
      double breakUp,
      double breakDown,
      double mach,
      double cosSweep,
      double profileDrag,
      double extraDrag,
      Section.Result out
   ) {
      alpha = Math.IEEEremainder(alpha, Math.PI * 2);
      double m = Math.min(Math.abs(mach), 0.95);
      double beta = Math.sqrt(1.0 - Math.min(m * m, 0.85));
      double a = this.liftSlope / beta;
      double ar = alpha - (this.zeroLift + zeroLiftShift);
      ar = Math.IEEEremainder(ar, Math.PI * 2);
      double brk = Math.max(0.05, this.alpha1 * (1.0 - 0.75 * Math.max(0.0, m - 0.3)) + (ar >= 0.0 ? breakUp : breakDown));
      double abs = Math.abs(ar);
      double f = abs <= brk ? 1.0 - 0.3 * Math.exp((abs - brk) / this.s1) : 0.04 + 0.66 * Math.exp((brk - abs) / this.s2);
      double sf = Math.sqrt(Math.max(0.0, f));
      double sinR = Math.sin(ar);
      double cosR = Math.cos(ar);
      double cnAttached = a * sinR * (1.0 + sf) * (1.0 + sf) / 4.0;
      double ccAttached = 0.95 * a * sinR * sinR * sf;
      double clA = cnAttached * cosR + ccAttached * sinR;
      double cdA = cnAttached * sinR - ccAttached * cosR;
      double cmA = (this.cm0 + cmShift) / beta - cnAttached * 0.12 * (1.0 - f);
      double sinG = Math.sin(alpha);
      double cosG = Math.cos(alpha);
      double cnPlate = this.cd90 * sinG;
      double clP = cnPlate * cosG;
      double cdP = cnPlate * sinG;
      double cmP = -cnPlate * (0.25 - 0.25 * cosG);
      double blend = Math.max(Math.toRadians(25.0), brk + Math.toRadians(9.0));
      double w = abs < blend ? 1.0 : (abs > blend + Math.toRadians(15.0) ? 0.0 : 0.5 + 0.5 * Math.cos(Math.PI * (abs - blend) / Math.toRadians(15.0)));
      out.cl = w * clA + (1.0 - w) * clP;
      double wave = 0.0;
      if (m > 0.3) {
         double c = Math.max(0.2, cosSweep);
         double clAbs = Math.min(Math.abs(out.cl), 1.2);
         double mdd = this.korn / c - this.thickness / (c * c) - clAbs / (10.0 * c * c * c);
         double mcr = mdd - 0.1077;
         if (m * c > mcr * c) {
            double d = m - mcr;
            wave = Math.min(0.3, 20.0 * d * d * d * d) / (c * c);
         }
      }

      out.cd = w * (cdA + 0.0075 * clA * clA * f) + (1.0 - w) * cdP + profileDrag * Math.abs(cosG) + extraDrag + wave;
      out.cm = w * cmA + (1.0 - w) * cmP;
      out.f = w * f;
      out.slope = a;
   }

   public static double flapEffectiveness(double chordFraction) {
      double e = Math.max(0.01, Math.min(0.99, chordFraction));
      double theta = Math.acos(2.0 * e - 1.0);
      return 1.0 - (theta - Math.sin(theta)) / Math.PI;
   }

   public static double flapMoment(double chordFraction) {
      double e = Math.max(0.01, Math.min(0.99, chordFraction));
      double theta = Math.acos(2.0 * e - 1.0);
      return -0.5 * Math.sin(theta) * (1.0 - Math.cos(theta));
   }

   public static final class Result {
      public double cl;
      public double cd;
      public double cm;
      public double f;
      public double slope;
   }
}
