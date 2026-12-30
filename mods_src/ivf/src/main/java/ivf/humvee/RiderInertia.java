package ivf.humvee;

public final class RiderInertia {
   static final double WINDOW = 0.1;
   static final double SWING = 7.5;
   static final double DAMPING = 0.55;
   static final double STILL = 0.35;
   static final double HARD = 6.0;
   static final double CRASH = 14.0;
   static final double STEP = 0.008333333333333333;
   private double held;
   private double lean;
   private double rate;
   private boolean ready;

   public void reset() {
      this.ready = false;
      this.held = this.lean = this.rate = 0.0;
   }

   public double update(double speed, double dt) {
      if (Double.isFinite(speed) && Double.isFinite(dt) && !(dt < 0.0)) {
         if (!this.ready || dt > 0.3 || Math.abs(speed - this.held) > 25.0) {
            this.ready = true;
            this.held = speed;
            if (dt > 0.3) {
               this.lean = this.rate = 0.0;
            }

            return this.lean();
         } else if (dt < 1.0E-6) {
            return this.lean();
         } else {
            int steps = Math.max(1, (int)Math.ceil(dt / 0.008333333333333333));
            double step = dt / steps;
            double follow = -Math.expm1(-step / 0.1);

            for (int i = 0; i < steps; i++) {
               double felt = Math.max(-14.0, Math.min(14.0, (speed - this.held) / 0.1));
               this.held = this.held + (speed - this.held) * follow;
               felt = Math.signum(felt) * Math.max(0.0, Math.abs(felt) - 0.35);
               this.rate = this.rate + (56.25 * (-felt - this.lean) - 8.25 * this.rate) * step;
               this.lean = this.lean + this.rate * step;
            }

            return this.lean();
         }
      } else {
         return this.lean();
      }
   }

   public double lean() {
      return Math.tanh(this.lean / 6.0);
   }
}
