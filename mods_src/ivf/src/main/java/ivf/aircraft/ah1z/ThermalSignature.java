package ivf.aircraft.ah1z;

public record ThermalSignature(double skin, double engine, boolean person, boolean burning) {
   public double sample(double x, double y, double z) {
      if (this.burning) {
         return 0.98;
      } else if (this.person) {
         double head = Math.exp(-sq((y - 1.55) / 0.32));
         return clamp(this.skin + 0.12 * head - 0.06 * Math.min(1.0, Math.abs(x) / 0.5) - 0.05 * Math.max(0.0, 1.0 - y));
      } else {
         double machinery = this.engine * Math.exp(-sq(x / 1.4) - sq((y - 1.3) / 1.2) - sq((z - 1.7) / 1.9));
         return clamp(this.skin + machinery);
      }
   }

   public static double hotspot(double x, double y, double z, double px, double py, double pz, double strength, double radius) {
      return strength * Math.exp(-(sq((x - px) / radius) + sq((y - py) / radius) + sq((z - pz) / radius)));
   }

   private static double sq(double x) {
      return x * x;
   }

   private static double clamp(double v) {
      return Math.max(0.08, Math.min(0.96, v));
   }
}
