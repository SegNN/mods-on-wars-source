package ivf.aircraft.frame;

public record MouseStickTuning(double sensitivity, double smoothing) {
   public static final double MIN_SENSITIVITY = 0.25;
   public static final double MAX_SENSITIVITY = 3.0;
   public static final double DEFAULT_SENSITIVITY = 1.0;
   public static final double MIN_SMOOTHING = 0.0;
   public static final double MAX_SMOOTHING = 1.0;
   public static final double DEFAULT_SMOOTHING = 0.5;
   public static final double MAX_LAG = 0.35;
   public static final MouseStickTuning DEFAULT = new MouseStickTuning(1.0, 0.5);

   public MouseStickTuning(double sensitivity, double smoothing) {
      sensitivity = Double.isFinite(sensitivity) ? Math.max(0.25, Math.min(3.0, sensitivity)) : 1.0;
      smoothing = Double.isFinite(smoothing) ? Math.max(0.0, Math.min(1.0, smoothing)) : 0.5;
      this.sensitivity = sensitivity;
      this.smoothing = smoothing;
   }

   public double gain(double base) {
      return base * this.sensitivity;
   }

   public double lag(double base) {
      if (this.smoothing <= 0.5) {
         return base * (this.smoothing / 0.5);
      } else {
         double top = Math.max(base, 0.35);
         return base + (top - base) * ((this.smoothing - 0.5) / 0.5);
      }
   }

   public static double follow(double tau, double dt) {
      return tau > 0.0 ? -Math.expm1(-dt / tau) : 1.0;
   }
}
