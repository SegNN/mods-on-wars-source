package ivf.render.projectile;

public final class ProjectileClock {
   public static final double TICK = 0.05;
   public static final double MIN_DELAY = 0.1;
   public static final double MAX_DELAY = 0.3;
   private double offset = Double.NaN;
   private double arrivalTick = Double.NaN;
   private double newest = Double.NaN;
   private double delay = 0.1;
   private double target = 0.1;
   private double windowMin = Double.POSITIVE_INFINITY;
   private double windowStart = Double.NaN;
   private double lastTick = Double.NaN;
   private double playTick = Double.NaN;
   private double playTime;
   private double playRate = 1.0;

   public boolean ready() {
      return !Double.isNaN(this.offset);
   }

   public double delay() {
      return this.delay;
   }

   public void reset() {
      this.offset = this.arrivalTick = this.newest = this.windowStart = this.lastTick = this.playTick = Double.NaN;
      this.delay = this.target = 0.1;
      this.windowMin = Double.POSITIVE_INFINITY;
      this.playRate = 1.0;
   }

   public void arrival(double time, double clientTick) {
      if (Double.isFinite(time) && Double.isFinite(clientTick)) {
         if (Double.isNaN(this.offset)) {
            this.offset = time - clientTick * 0.05;
         } else {
            double elapsed = Math.max(0.0, (clientTick - this.arrivalTick) * 0.05);
            if (elapsed > 2.0) {
               this.playTick = Double.NaN;
               this.windowMin = Double.POSITIVE_INFINITY;
               this.windowStart = Double.NaN;
               this.newest = Double.NaN;
            }

            this.offset = Math.max(time - clientTick * 0.05, this.offset - 0.5 * elapsed);
         }

         this.arrivalTick = Math.max(Double.isNaN(this.arrivalTick) ? clientTick : this.arrivalTick, clientTick);
         this.newest = Double.isNaN(this.newest) ? time : Math.max(this.newest, time);
      } else {
         throw new IllegalArgumentException("Projectile clock");
      }
   }

   public double time(double clientTick) {
      if (!this.ready()) {
         return Double.NaN;
      } else if (!Double.isFinite(clientTick)) {
         throw new IllegalArgumentException("Projectile clock");
      } else {
         this.adapt(clientTick);
         double time = clientTick * 0.05 + this.offset - this.delay;
         if (Double.isNaN(this.playTick)) {
            this.playTick = clientTick;
            this.playTime = time;
            this.playRate = 1.0;
         } else if (clientTick > this.playTick) {
            double elapsed = (clientTick - this.playTick) * 0.05;
            double rate = Math.max(0.1, Math.min(1.1, 1.0 + (time - this.playTime - elapsed) / 0.25));
            this.playRate = this.playRate + (rate - this.playRate) * -Math.expm1(-elapsed / 0.15);
            this.playTime = this.playTime + elapsed * this.playRate;
            this.playTick = clientTick;
         }

         return this.playTime + Math.min(0.0, clientTick - this.playTick) * 0.05;
      }
   }

   private void adapt(double clientTick) {
      if (Double.isNaN(this.lastTick) || !(clientTick <= this.lastTick)) {
         if (!Double.isNaN(this.lastTick)) {
            double ticks = clientTick - this.lastTick;
            if (ticks > 6.0) {
               this.windowMin = Double.POSITIVE_INFINITY;
               this.windowStart = Double.NaN;
            } else {
               this.delay = this.delay + Math.max(-0.015 * ticks * 0.05, Math.min(0.1 * ticks * 0.05, this.target - this.delay));
            }
         }

         this.lastTick = clientTick;
         if (!Double.isNaN(this.newest) && !((clientTick - this.arrivalTick) * 0.05 > 0.5)) {
            double lead = this.newest - (clientTick * 0.05 + this.offset - this.delay);
            if (Double.isNaN(this.windowStart)) {
               this.windowStart = clientTick;
            }

            this.windowMin = Math.min(this.windowMin, lead);
            if (clientTick - this.windowStart >= 40.0) {
               if (this.windowMin < 0.02) {
                  this.target = Math.min(0.3, this.target + 0.04);
               } else if (this.windowMin > 0.08) {
                  this.target = Math.max(0.1, this.target - 0.03);
               }

               this.windowMin = Double.POSITIVE_INFINITY;
               this.windowStart = clientTick;
            }
         }
      }
   }
}
