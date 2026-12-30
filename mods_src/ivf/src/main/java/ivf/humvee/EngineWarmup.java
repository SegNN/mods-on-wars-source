package ivf.humvee;

import ivf.physics.vehicle.Fuel;

public final class EngineWarmup {
   public static final double SMALL = 1.2;
   public static final double PETROL = 2.6;
   public static final double DIESEL = 3.6;
   public static final double TANK = 4.8;
   public static final double COOLING = 90.0;
   public static final double WARM = 0.4;
   static final double DEAF = 0.7;
   private long started = Long.MIN_VALUE;
   private long stopped = Long.MIN_VALUE;
   private double ticks;
   private Boolean ran;

   public static double seconds(HumveeVariant v) {
      return !v.bike() && !(v.fuel().capacity() < 20.0) ? (v.fuel().fuel() == Fuel.PETROL ? 2.6 : 3.6) : 1.2;
   }

   public void heard(boolean running, long now, double cold) {
      if (this.ran == null || this.ran != running) {
         if (!running) {
            if (this.ran != null) {
               this.stopped = now;
            }

            this.started = Long.MIN_VALUE;
         } else if (this.ran != null) {
            this.ticks = 20.0 * cold * (this.stopped != Long.MIN_VALUE && now >= this.stopped && now - this.stopped < 1800.0 ? 0.4 : 1.0);
            this.started = now;
         }

         this.ran = running;
      }
   }

   public double progress(long now) {
      if (this.started != Long.MIN_VALUE && !(this.ticks <= 0.0)) {
         return now < this.started ? 1.0 : Math.min(1.0, (now - this.started) / this.ticks);
      } else {
         return 1.0;
      }
   }

   public boolean warming(long now) {
      return this.progress(now) < 1.0;
   }

   public double pedal(long now) {
      double p = this.progress(now);
      if (p <= 0.7) {
         return 0.0;
      } else {
         double k = (p - 0.7) / 0.30000000000000004;
         return k * k * (3.0 - 2.0 * k);
      }
   }
}
