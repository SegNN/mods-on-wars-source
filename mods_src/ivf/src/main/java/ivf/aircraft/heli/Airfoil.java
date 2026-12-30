package ivf.aircraft.heli;

public record Airfoil(
   double liftSlope, double cd0, double cd2, double[] stallMach, double[] clMax, double mdd0, double mddPerCl, double reverseLift, double prandtlMach
) {
   private static final double BREAK = 0.07;
   private static final double FLAT = 0.5;

   public Airfoil(
      double liftSlope, double cd0, double cd2, double[] stallMach, double[] clMax, double mdd0, double mddPerCl, double reverseLift, double prandtlMach
   ) {
      if (stallMach.length == clMax.length && stallMach.length >= 1) {
         stallMach = (double[])stallMach.clone();
         clMax = (double[])clMax.clone();
         this.liftSlope = liftSlope;
         this.cd0 = cd0;
         this.cd2 = cd2;
         this.stallMach = stallMach;
         this.clMax = clMax;
         this.mdd0 = mdd0;
         this.mddPerCl = mddPerCl;
         this.reverseLift = reverseLift;
         this.prandtlMach = prandtlMach;
      } else {
         throw new IllegalArgumentException("stall table");
      }
   }

   public double maxLift(double mach) {
      double[] m = this.stallMach;
      double[] c = this.clMax;
      if (mach <= m[0]) {
         return c[0];
      } else {
         for (int i = 1; i < m.length; i++) {
            if (mach < m[i]) {
               return c[i - 1] + (c[i] - c[i - 1]) * (mach - m[i - 1]) / (m[i] - m[i - 1]);
            }
         }

         return c[c.length - 1];
      }
   }

   public double lift(double alpha, double mach) {
      double a = wrap(alpha);
      boolean reversed = false;
      if (a > Math.PI / 2) {
         a -= Math.PI;
         reversed = true;
      } else if (a < -Math.PI / 2) {
         a += Math.PI;
         reversed = true;
      }

      double m = Math.min(mach, this.prandtlMach);
      double slope = this.liftSlope / Math.sqrt(1.0 - m * m);
      double top = this.maxLift(mach);
      double stall = top / slope;
      double abs = Math.abs(a);
      double cl;
      if (abs <= stall) {
         cl = slope * a;
      } else {
         double s = Math.min(1.0, (abs - stall) / 0.07);
         double t = smooth((abs - stall) / 0.5);
         double stalled = top * (1.0 - s / 3.0);
         double plate = Math.sin(2.0 * abs);
         cl = Math.copySign(stalled * (1.0 - t) + plate * t, a);
      }

      return reversed ? cl * this.reverseLift : cl;
   }

   public double drag(double alpha, double mach, double cl) {
      double a = wrap(alpha);
      double extra = 0.0;
      if (a > Math.PI / 2) {
         a -= Math.PI;
         extra = 0.01;
      } else if (a < -Math.PI / 2) {
         a += Math.PI;
         extra = 0.01;
      }

      double m = Math.min(mach, this.prandtlMach);
      double slope = this.liftSlope / Math.sqrt(1.0 - m * m);
      double stall = this.maxLift(mach) / slope;
      double abs = Math.abs(a);
      double cd;
      if (abs <= stall) {
         cd = this.cd0 + this.cd2 * a * a;
      } else {
         double s = Math.sin(stall);
         double sa = Math.sin(abs);
         cd = this.cd0 + this.cd2 * stall * stall + 1.9 * (sa * sa - s * s);
      }

      double critical = this.mdd0 - this.mddPerCl * Math.abs(cl) - 0.108;
      if (mach > critical) {
         double d = mach - critical;
         cd += Math.min(0.15, 20.0 * d * d * d * d);
      }

      return cd + extra;
   }

   static double wrap(double a) {
      if (a > Math.PI || a < -Math.PI) {
         a -= (Math.PI * 2) * Math.floor((a + Math.PI) / (Math.PI * 2));
      }

      return a;
   }

   static double smooth(double x) {
      if (x <= 0.0) {
         return 0.0;
      } else {
         return x >= 1.0 ? 1.0 : x * x * (3.0 - 2.0 * x);
      }
   }
}
