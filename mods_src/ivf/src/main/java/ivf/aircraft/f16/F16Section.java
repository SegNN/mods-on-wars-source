package ivf.aircraft.f16;

public final class F16Section {
   public final double liftSlope;
   public final double zeroLift;
   public final double cm0;
   public final double vortex;
   public final double suction;
   public final double suctionAngle;
   public final double burst;
   public final double burstWidth;
   public final double cd90;
   public final double vortexCentre;
   public final double separationLoss;
   public final double separationAngle;
   public final double separationWidth;

   public F16Section(
      double liftSlope,
      double zeroLift,
      double cm0,
      double vortex,
      double suction,
      double suctionAngle,
      double burst,
      double burstWidth,
      double cd90,
      double vortexCentre,
      double separationLoss,
      double separationAngle,
      double separationWidth
   ) {
      if (liftSlope > 0.0 && vortex >= 0.0 && suction >= 0.0 && suction <= 1.0 && suctionAngle > 0.0 && burst > 0.0 && burstWidth > 0.0 && cd90 > 0.0) {
         this.liftSlope = liftSlope;
         this.zeroLift = zeroLift;
         this.cm0 = cm0;
         this.vortex = vortex;
         this.suction = suction;
         this.suctionAngle = suctionAngle;
         this.burst = burst;
         this.burstWidth = burstWidth;
         this.cd90 = cd90;
         this.vortexCentre = vortexCentre;
         this.separationLoss = separationLoss;
         this.separationAngle = separationAngle;
         this.separationWidth = separationWidth;
      } else {
         throw new IllegalArgumentException("F16Section");
      }
   }

   public double slope(double m) {
      m = Math.abs(m);
      if (m <= 0.8) {
         return this.liftSlope / Math.sqrt(1.0 - m * m);
      } else {
         double sub = this.liftSlope / 0.6;
         double sup = 4.0 / Math.sqrt(0.43999999999999995);
         return m < 1.2 ? sub + (sup - sub) * (m - 0.8) / 0.4 : Math.max(0.5, 4.0 / Math.sqrt(m * m - 1.0));
      }
   }

   public void evaluate(
      double alpha,
      double geometric,
      double zeroLiftShift,
      double cmShift,
      double lef,
      double mach,
      double profileDrag,
      double extraDrag,
      F16Section.Result out
   ) {
      double m = Math.abs(mach);
      double a = this.slope(m);
      double zero = this.zeroLift + zeroLiftShift + 0.05 * lef;
      double ar = Math.IEEEremainder(alpha - zero, Math.PI * 2);
      double ag = Math.IEEEremainder(geometric - zero, Math.PI * 2);
      double abs = Math.abs(ar);
      double absG = Math.abs(ag);
      double b = this.burst + 0.25 * Math.max(0.0, lef);
      double attached = absG > Math.PI / 2 ? 0.0 : 1.0 / (1.0 + Math.exp((absG - b) / this.burstWidth));
      double sinR = Math.sin(ar);
      double cosR = Math.cos(ar);
      double sinG = Math.sin(ag);
      double cosG = Math.cos(ag);
      double edge = m < 0.95 ? 1.0 : (m > 1.15 ? 0.0 : (1.15 - m) / 0.2);
      double as = this.suctionAngle + 0.6 * Math.max(0.0, lef);
      double s = edge * this.suction / (1.0 + abs / as * (abs / as));
      double sep = this.separationLoss / (1.0 + Math.exp(-(abs - this.separationAngle - 0.3 * Math.max(0.0, lef)) / this.separationWidth));
      double cnP = a * sinR * cosR * (1.0 - sep);
      double cc = s * a * sinR * sinR * (1.0 - sep);
      double cnV = Math.copySign(this.vortex * (1.0 - s) * sinG * sinG * Math.abs(cosG), ag);
      if (absG > Math.PI / 2) {
         cnV = 0.0;
      }

      double clA = (cnP + cnV) * cosR + cc * sinR;
      double cdA = (cnP + cnV) * sinR - cc * cosR;
      double cp = m < 0.9 ? 0.25 : (m > 1.2 ? 0.5 : 0.25 + 0.25 * (m - 0.9) / 0.3);
      double beta = Math.sqrt(1.0 - Math.min(m * m, 0.85));
      double cmA = (this.cm0 + cmShift) / beta - cnP * (cp - 0.25) - cnV * (this.vortexCentre - 0.25);
      double alphaG = Math.IEEEremainder(geometric, Math.PI * 2);
      double sinP = Math.sin(alphaG);
      double cosP = Math.cos(alphaG);
      double cnPlate = this.cd90 * sinP;
      double clP = cnPlate * cosP;
      double cdP = cnPlate * sinP;
      double cmP = -cnPlate * (0.25 - 0.25 * cosP);
      out.cl = attached * clA + (1.0 - attached) * clP;
      out.cd = attached * (cdA + 0.006 * clA * clA) + (1.0 - attached) * cdP + profileDrag * Math.abs(cosP) + extraDrag;
      out.cm = attached * cmA + (1.0 - attached) * cmP;
      out.attached = attached;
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
      public double attached;
      public double slope;
   }
}
