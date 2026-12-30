package ivf.aircraft.crew;

public final class PilotPhysiology {
   public static final double GREY_ONSET = 4.3;
   public static final double BLACKOUT = 5.3;
   public static final double LOC_THRESHOLD = 5.8;
   public static final double LOC_FULL = 1.0;
   public static final double BUFFER = 5.0;
   public static final double DEFICIT_CEILING = 2.0;
   public static final double RETINA_ONSET = 1.5;
   public static final double VISION_ONSET = 1.5;
   public static final double RETINA_RECOVERY = 1.0;
   public static final double VISION_RECOVERY = 0.75;
   public static final double UNCONSCIOUS = 12.0;
   public static final double BARO_MAX = 0.6;
   public static final double BARO_TAU = 8.0;
   public static final double PUSH_PULL_MAX = 1.5;
   public static final double PUSH_PULL_BUILD = 2.0;
   public static final double PUSH_PULL_DECAY = 10.0;
   public static final double RED_ONSET = -2.0;
   public static final double RED_FULL = -3.0;
   public static final double RED_TAU_ON = 1.5;
   public static final double RED_TAU_OFF = 4.0;
   public static final double CIRCULATION = 0.5;
   private final double timeScale;
   private final double protection;
   private double load = 1.0;
   private double retina;
   private double vision;
   private double red;
   private double baro;
   private double pushPull;
   private double deficit;
   private double unconscious;
   private double effective = 1.0;

   public PilotPhysiology() {
      this(1.0);
   }

   public PilotPhysiology(double timeScale) {
      this(timeScale, 0.0);
   }

   public PilotPhysiology(double timeScale, double protection) {
      if (!(timeScale > 0.0)) {
         throw new IllegalArgumentException("time scale " + timeScale);
      } else if (Double.isFinite(protection) && !(Math.abs(protection) > 3.0)) {
         this.timeScale = timeScale;
         this.protection = protection;
      } else {
         throw new IllegalArgumentException("g protection " + protection);
      }
   }

   public void update(double seconds, double raw) {
      if (seconds > 0.0 && Double.isFinite(raw)) {
         double dt = seconds * this.timeScale;
         this.load = this.load + (raw - this.load) * (1.0 - Math.exp(-dt / 0.5));
         double gz = this.load;
         this.baro = lag(this.baro, 0.6 * clamp((gz - 1.0) / 2.0, 0.0, 1.0), dt, 8.0, 8.0);
         double ppTarget = clamp(-gz / 2.0, 0.0, 1.0);
         this.pushPull = lag(this.pushPull, ppTarget, dt, 2.0, 10.0);
         this.effective = gz - this.baro + 1.5 * this.pushPull;
         double felt = this.effective - this.protection;
         double target = clamp((felt - 4.3) / 1.0, 0.0, 2.0);
         this.retina = lag(this.retina, target, dt, 1.5, 1.0);
         this.vision = lag(this.vision, this.retina, dt, 1.5, 0.75);
         if (felt > 5.8) {
            this.deficit = this.deficit + dt * clamp((felt - 5.8) / 1.0, 0.0, 1.0);
         } else {
            this.deficit = Math.max(0.0, this.deficit - dt);
         }

         if (this.unconscious <= 0.0 && this.deficit >= 5.0) {
            this.unconscious = 12.0;
         }

         if (this.unconscious > 0.0) {
            this.retina = this.vision = 1.0;
            if (felt < 4.3) {
               this.unconscious -= seconds;
               if (this.unconscious <= 0.0) {
                  this.unconscious = 0.0;
                  this.deficit = 0.0;
               }
            }
         }

         this.red = lag(this.red, clamp((gz - -2.0) / -1.0, 0.0, 1.0), dt, 1.5, 4.0);
      }
   }

   private static double lag(double value, double target, double dt, double rising, double falling) {
      return value + (target - value) * (1.0 - Math.exp(-dt / (target > value ? rising : falling)));
   }

   public void reset() {
      this.retina = this.vision = this.red = this.baro = this.pushPull = this.deficit = this.unconscious = 0.0;
      this.effective = this.load = 1.0;
   }

   public double vision() {
      return clamp(this.vision, 0.0, 1.0);
   }

   public double redout() {
      return this.red;
   }

   public boolean unconscious() {
      return this.unconscious > 0.0;
   }

   public double unconsciousSeconds() {
      return this.unconscious;
   }

   public double deficit() {
      return this.deficit;
   }

   public double effectiveG() {
      return this.effective;
   }

   public double protection() {
      return this.protection;
   }

   public double timeScale() {
      return this.timeScale;
   }

   private static double clamp(double v, double lo, double hi) {
      return Math.max(lo, Math.min(hi, v));
   }
}
