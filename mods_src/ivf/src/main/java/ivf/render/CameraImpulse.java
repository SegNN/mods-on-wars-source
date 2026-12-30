package ivf.render;

public final class CameraImpulse {
   public static final double DURATION = 0.5;
   public static final double MAX_DEGREES = 1.6;
   private double amplitude;
   private double start;
   private double phase;

   public void push(double seconds, double degrees) {
      if (Double.isFinite(seconds) && Double.isFinite(degrees) && !(degrees <= 0.0)) {
         double remaining = this.amplitude(seconds);
         if (remaining == 0.0) {
            this.phase = seconds;
         }

         this.amplitude = Math.min(1.6, Math.max(remaining, degrees));
         this.start = seconds;
      }
   }

   public double amplitude(double seconds) {
      double age = seconds - this.start;
      if (!(age < 0.0) && !(age >= 0.5)) {
         double decay = 1.0 - age / 0.5;
         return this.amplitude * decay * decay;
      } else {
         return 0.0;
      }
   }

   public double pitch(double seconds) {
      return Math.sin(seconds * 45.0 + this.phase) * this.amplitude(seconds);
   }

   public double yaw(double seconds) {
      return Math.sin(seconds * 38.0 + this.phase * 1.3) * this.amplitude(seconds) * 0.75;
   }

   public double roll(double seconds) {
      return Math.sin(seconds * 51.0 + this.phase * 0.7) * this.amplitude(seconds) * 0.5;
   }

   public void clear() {
      this.amplitude = this.start = this.phase = 0.0;
   }

   public static double atDistance(double degrees, double distance, double range) {
      if (Double.isFinite(degrees)
         && Double.isFinite(distance)
         && Double.isFinite(range)
         && !(degrees <= 0.0)
         && !(distance < 0.0)
         && !(range <= 0.0)
         && !(distance >= range)) {
         double edge = 1.0 - distance / range;
         return degrees * edge * edge / Math.max(1.0, distance * 0.25);
      } else {
         return 0.0;
      }
   }
}
