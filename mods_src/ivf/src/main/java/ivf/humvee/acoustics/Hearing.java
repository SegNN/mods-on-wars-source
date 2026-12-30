package ivf.humvee.acoustics;

public final class Hearing {
   public static final double ONSET = 0.12;
   private double shift;
   private double ring;
   private double peak;
   private double pending;
   private double wait;

   public void expose(double severity) {
      severity = Propagation.clamp(severity, 0.0, 1.0);
      if (!(severity < 0.02)) {
         this.pending = 1.0 - (1.0 - this.pending) * (1.0 - severity);
         this.wait = 0.12;
      }
   }

   public void advance(double dt) {
      if (dt > 0.0) {
         if (this.pending > 0.0) {
            this.wait -= dt;
            if (this.wait <= 0.0) {
               this.shift = 1.0 - (1.0 - this.shift) * (1.0 - this.pending);
               this.ring = Math.max(this.ring, Math.min(1.0, 0.35 + 0.75 * this.pending));
               this.peak = Math.max(this.peak, this.shift);
               this.pending = 0.0;
            }
         }

         double recovery = 1.5 + 5.5 * this.peak;
         this.shift = this.shift * Math.exp(-dt / recovery);
         this.ring = this.ring * Math.exp(-dt / (recovery * 1.4));
         this.peak = this.peak * Math.exp(-dt / (recovery * 2.0));
         if (this.shift < 1.0E-4) {
            this.shift = 0.0;
         }

         if (this.ring < 1.0E-4) {
            this.ring = 0.0;
         }
      }
   }

   public void clear() {
      this.shift = this.ring = this.peak = this.pending = this.wait = 0.0;
   }

   public double shift() {
      return this.shift;
   }

   public double gain() {
      return 1.0 - 0.75 * this.shift;
   }

   public double high() {
      return 1.0 - 0.93 * this.shift;
   }

   public double ringing() {
      return this.ring;
   }

   public boolean active() {
      return this.shift > 0.0 || this.ring > 0.0 || this.pending > 0.0;
   }

   public record Exposure(double full, double none) {
      public Exposure(double full, double none) {
         if (none > full && full > 0.0) {
            this.full = full;
            this.none = none;
         } else {
            throw new IllegalArgumentException("Blast exposure");
         }
      }

      public double at(double distance) {
         if (distance <= this.full) {
            return 1.0;
         } else if (distance >= this.none) {
            return 0.0;
         } else {
            double t = Math.log(distance / this.full) / Math.log(this.none / this.full);
            return 1.0 - t * t * (3.0 - 2.0 * t);
         }
      }
   }
}
