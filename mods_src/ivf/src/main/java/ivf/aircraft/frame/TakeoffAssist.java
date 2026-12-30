package ivf.aircraft.frame;

public final class TakeoffAssist {
   public static final double CLIMB = Math.toRadians(9.0);
   public static final double GO = 0.8;
   public static final double STOP = 0.5;
   private static final double AIM_FROM = 0.6;
   private static final double GEAR_HEIGHT = 5.0;
   private static final double DONE_HEIGHT = 30.0;
   private static final double FLAPS_UP = 1.7;
   private boolean active;
   private boolean ground = true;
   private boolean gearUp;
   private boolean gearDone;
   private boolean flapsOut;
   private boolean flapsIn;
   private boolean flapsMine;
   private double groundY;
   private double floor = Double.NaN;

   public void reset() {
      this.active = this.gearUp = this.gearDone = this.flapsOut = this.flapsIn = this.flapsMine = false;
      this.ground = true;
      this.floor = Double.NaN;
   }

   public void step(boolean onGround, double throttle, double airspeed, double rotateSpeed, double y, boolean flapsUp) {
      this.ground = onGround;
      this.floor = Double.NaN;
      if (onGround) {
         this.groundY = y;
         if (throttle >= 0.8) {
            if (!this.active) {
               this.active = true;
               this.gearDone = false;
               if (flapsUp) {
                  this.flapsOut = true;
                  this.flapsMine = true;
               }
            }
         } else if (throttle < 0.5) {
            this.active = false;
         }

         if (this.active && airspeed >= 0.6 * rotateSpeed) {
            this.floor = CLIMB;
         }
      } else {
         double height = y - this.groundY;
         if (this.active) {
            this.floor = CLIMB;
            if (!this.gearDone && height > 5.0) {
               this.gearDone = true;
               this.gearUp = true;
            }

            if (height > 30.0) {
               this.active = false;
            }
         }

         if (this.flapsMine && !this.active && airspeed > 1.7 * rotateSpeed) {
            this.flapsMine = false;
            this.flapsIn = true;
         }
      }
   }

   public double floor() {
      return this.floor;
   }

   public boolean active() {
      return this.active;
   }

   public boolean rolling() {
      return this.active && this.ground;
   }

   public boolean gearUp() {
      boolean v = this.gearUp;
      this.gearUp = false;
      return v;
   }

   public boolean flapsOut() {
      boolean v = this.flapsOut;
      this.flapsOut = false;
      return v;
   }

   public boolean flapsIn() {
      boolean v = this.flapsIn;
      this.flapsIn = false;
      return v;
   }

   public void flapsByHand() {
      this.flapsMine = false;
   }
}
