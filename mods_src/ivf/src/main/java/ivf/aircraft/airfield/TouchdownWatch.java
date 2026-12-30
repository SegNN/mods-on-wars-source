package ivf.aircraft.airfield;

public final class TouchdownWatch {
   public static final double AIRBORNE_SECONDS = 3.0;
   public static final double AIRBORNE_HEIGHT = 2.0;
   public static final double SETTLE_SECONDS = 2.0;
   public static final double BOUNCE_HEIGHT = 0.3;
   public static final int SAMPLES = 2;
   private TouchdownWatch.State state = TouchdownWatch.State.GROUND;
   private double since;
   private double highest;
   private double touchedAt;
   private double sink;
   private boolean bounced;
   private final double[] recent = new double[2];
   private int count;

   public TouchdownWatch.Event update(double t, boolean contact, double height, double verticalSpeed) {
      switch (this.state) {
         case GROUND:
            if (!contact) {
               this.state = TouchdownWatch.State.LIFTED;
               this.since = t;
               this.highest = height;
            }
            break;
         case LIFTED:
            this.highest = Math.max(this.highest, height);
            if (contact) {
               this.state = TouchdownWatch.State.GROUND;
            } else if (t - this.since >= 3.0 && this.highest >= 2.0) {
               this.state = TouchdownWatch.State.FLYING;
            }
            break;
         case FLYING:
            if (contact) {
               double sum = 0.0;
               int n = Math.min(this.count, 2);

               for (int i = 0; i < n; i++) {
                  sum += this.recent[i];
               }

               this.sink = n == 0 ? -verticalSpeed : -sum / n;
               this.touchedAt = t;
               this.bounced = false;
               this.state = TouchdownWatch.State.TOUCHED;
               this.count = 0;
               return TouchdownWatch.Event.TOUCHDOWN;
            }
            break;
         case TOUCHED:
            if (!contact && height > 0.3) {
               this.bounced = true;
            }

            if (t - this.touchedAt >= 2.0) {
               this.state = contact ? TouchdownWatch.State.GROUND : TouchdownWatch.State.LIFTED;
               this.since = t;
               this.highest = height;
               return TouchdownWatch.Event.LANDED;
            }
      }

      if (this.state != TouchdownWatch.State.TOUCHED) {
         System.arraycopy(this.recent, 0, this.recent, 1, 1);
         this.recent[0] = verticalSpeed;
         this.count = Math.min(2, this.count + 1);
      }

      return TouchdownWatch.Event.NONE;
   }

   public double sink() {
      return this.sink;
   }

   public boolean bounced() {
      return this.bounced;
   }

   public boolean flying() {
      return this.state == TouchdownWatch.State.FLYING;
   }

   public static enum Event {
      NONE,
      TOUCHDOWN,
      LANDED;
   }

   private static enum State {
      GROUND,
      LIFTED,
      FLYING,
      TOUCHED;
   }
}
