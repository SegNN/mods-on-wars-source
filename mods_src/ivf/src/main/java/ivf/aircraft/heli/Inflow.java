package ivf.aircraft.heli;

final class Inflow {
   private static final double[] VRS_X = new double[]{0.0, -0.25, -0.5, -0.75, -1.0, -1.25, -1.5, -1.75, -2.0, -2.2};
   private static final double[] VRS_V = new double[]{1.0, 1.22, 1.58, 1.88, 2.08, 2.07, 1.95, 1.78, 1.3, 0.642};
   final double area;
   final double apparentVolume;
   final double kappa;
   double v;
   double massFlow;
   double vrs;

   Inflow(double radius, double kappa) {
      this.area = Math.PI * radius * radius;
      this.apparentVolume = 2.6666666666666665 * radius * radius * radius;
      this.kappa = kappa;
   }

   void update(double dt, double rho, double thrust, double dThrust, double climb, double edgewise) {
      double through = climb + this.v;
      double vt = Math.sqrt(edgewise * edgewise + through * through);
      double flow = vt;
      double dFlow = vt > 1.0E-6 ? this.v * through / vt : 0.0;
      this.vrs = 0.0;
      double vh = Math.sqrt(this.kappa * Math.abs(thrust) / (2.0 * rho * this.area));
      if (thrust > 0.0 && vh > 0.3) {
         double x = climb / vh;
         if (x < 0.0 && x > VRS_X[VRS_X.length - 1]) {
            double y = edgewise / vh;
            double w = 1.0 - Airfoil.smooth((y - 0.35) / 0.65);
            if (w > 0.0) {
               double ratio = table(x);
               double vrsFlow = vh / ratio;
               flow = w * vrsFlow + (1.0 - w) * vt;
               dFlow *= 1.0 - w;
               this.vrs = w;
            }
         }
      }

      double force = this.kappa * thrust - 2.0 * rho * this.area * flow * this.v;
      double stiffness = this.kappa * Math.max(0.0, dThrust) + 2.0 * rho * this.area * (flow + Math.max(0.0, dFlow));
      this.v = this.v + dt * force / (rho * this.apparentVolume + dt * stiffness);
      if (!Double.isFinite(this.v)) {
         this.v = 0.0;
      }

      this.massFlow = flow;
   }

   static double table(double x) {
      for (int i = 1; i < VRS_X.length; i++) {
         if (x >= VRS_X[i]) {
            return VRS_V[i - 1] + (VRS_V[i] - VRS_V[i - 1]) * (x - VRS_X[i - 1]) / (VRS_X[i] - VRS_X[i - 1]);
         }
      }

      return VRS_V[VRS_V.length - 1];
   }

   static double groundFactor(double height, double radius, double edgewise, double induced) {
      if (!(height < 3.0 * radius)) {
         return 1.0;
      } else {
         double z = Math.max(0.5, height / radius);
         double hover = Math.min(1.0, 1.0 / (0.9926 + 0.0379 * (2.0 / z) * (2.0 / z)));
         double s = induced > 0.1 ? edgewise / induced : edgewise / 0.1;
         return 1.0 - (1.0 - hover) / (1.0 + s * s);
      }
   }
}
