package ivf.physics.vehicle;

public record Differential(double bias) {
   public static final Differential OPEN = new Differential(1.0);
   public static final Differential LOCKED = new Differential(1000000.0);
   private static final double LOCKED_RATIO = 1000.0;

   public Differential(double bias) {
      if (bias >= 1.0 && (Double.isFinite(bias) || bias == Double.POSITIVE_INFINITY)) {
         this.bias = bias;
      } else {
         throw new IllegalArgumentException("Differential bias");
      }
   }

   public double[] split(double axleTorque, double gripLeft, double gripRight) {
      if (!Double.isFinite(axleTorque) || !(gripLeft >= 0.0) || !(gripRight >= 0.0)) {
         throw new IllegalArgumentException("Differential input");
      } else if (axleTorque == 0.0) {
         return new double[]{0.0, 0.0};
      } else {
         double sign = Math.signum(axleTorque);
         double want = Math.abs(axleTorque);
         double lowGrip = Math.min(gripLeft, gripRight);
         double highGrip = Math.max(gripLeft, gripRight);
         double low = Math.min(want / 2.0, lowGrip);
         double high = this.bias >= 1000.0 ? Math.min(want - low, highGrip) : Math.min(Math.min(want - low, this.bias * low), highGrip);
         if (this.bias == 1.0) {
            high = low;
         }

         double left = gripLeft <= gripRight ? low : high;
         double right = gripLeft <= gripRight ? high : low;
         return new double[]{sign * left, sign * right};
      }
   }
}
