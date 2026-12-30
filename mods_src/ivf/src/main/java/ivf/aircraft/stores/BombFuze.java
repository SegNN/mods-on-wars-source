package ivf.aircraft.stores;

public final class BombFuze {
   public static final double ARMING_TIME = 2.0;
   public static final double DIG_IN = 1.5;
   private final double armingTime;
   private final double delay;
   private double age;
   private double sinceImpact;
   private BombFuze.State state = BombFuze.State.SAFE;

   public BombFuze(BombFuze.Setting setting) {
      this(2.0, setting.delay);
   }

   public BombFuze(double armingTime, double delay) {
      if (armingTime >= 0.0 && delay >= 0.0) {
         this.armingTime = armingTime;
         this.delay = delay;
      } else {
         throw new IllegalArgumentException("Fuze times");
      }
   }

   public static BombFuze safe() {
      return new BombFuze(Double.POSITIVE_INFINITY, 0.0);
   }

   public static double armingDrop() {
      return 19.6133;
   }

   public double armingTime() {
      return this.armingTime;
   }

   public double delay() {
      return this.delay;
   }

   public BombFuze.State state() {
      return this.state;
   }

   public boolean armed() {
      return this.state == BombFuze.State.ARMED;
   }

   public double age() {
      return this.age;
   }

   public void fly(double dt) {
      if (!(dt >= 0.0)) {
         throw new IllegalArgumentException("dt");
      } else {
         this.age += dt;
         if (this.state == BombFuze.State.SAFE && this.age >= this.armingTime) {
            this.state = BombFuze.State.ARMED;
         } else if (this.state == BombFuze.State.TRIGGERED) {
            this.sinceImpact += dt;
         }
      }
   }

   public BombFuze.State impact() {
      if (this.state == BombFuze.State.SAFE) {
         this.state = BombFuze.State.DUD;
      } else if (this.state == BombFuze.State.ARMED) {
         this.state = BombFuze.State.TRIGGERED;
         this.sinceImpact = 0.0;
      }

      return this.state;
   }

   public boolean due() {
      if (this.state == BombFuze.State.TRIGGERED && !(this.sinceImpact + 1.0E-9 < this.delay)) {
         this.state = BombFuze.State.FIRED;
         return true;
      } else {
         return false;
      }
   }

   public static enum Setting {
      INSTANT(0.0),
      DELAY(0.1);

      public final double delay;

      private Setting(double delay) {
         this.delay = delay;
      }

      public BombFuze.Setting next() {
         return values()[(this.ordinal() + 1) % values().length];
      }

      public static BombFuze.Setting byId(int id) {
         return id >= 0 && id < values().length ? values()[id] : INSTANT;
      }
   }

   public static enum State {
      SAFE,
      ARMED,
      TRIGGERED,
      FIRED,
      DUD;
   }
}
