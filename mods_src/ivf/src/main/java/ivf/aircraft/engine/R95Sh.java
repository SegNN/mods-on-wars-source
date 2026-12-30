package ivf.aircraft.engine;

import ivf.aircraft.FuelFeed;

public final class R95Sh {
   public static final double MAX_THRUST = 40207.265;
   public static final double DRY_MASS = 990.0;
   public static final double TAKEOFF_SFC = 2.3888888888888888E-4;
   public static final double AIR_FLOW = 66.0;
   public static final double IDLE = 0.33;
   public static final double IDLE_THRUST = 0.05;
   public static final double ACCELERATION_TIME = 5.384615384615384;
   public static final double DECELERATION_TIME = 3.846153846153846;
   public static final double START_TIME = 9.0;
   public static final double ROTOR_MOMENTUM = 4607.669225265029;
   private static final double WINDMILL_SPEED = 40.0;
   private final int index;
   private double spool;
   private double thrust;
   private double fuelFlow;
   private boolean running;
   private boolean starting;
   private boolean flamedOut;
   private boolean destroyed;
   private volatile double startTime = 9.0;

   public R95Sh(int index) {
      this.index = index;
   }

   public void update(double dt, double throttle, boolean on, double density, double mach, double airspeed, FuelFeed feed) {
      if (this.destroyed) {
         this.running = false;
         this.starting = false;
         this.flamedOut = true;
      } else if (!on) {
         this.running = false;
         this.starting = false;
         this.flamedOut = false;
      } else if (!this.running && !this.starting && !this.flamedOut) {
         this.starting = true;
      }

      double windmill = Math.min(0.25, 0.25 * Math.max(0.0, airspeed - 40.0) / 150.0);
      double goal;
      if (this.running) {
         goal = 0.33 + 0.6699999999999999 * Math.max(0.0, Math.min(1.0, throttle));
      } else if (this.starting) {
         goal = 0.33;
      } else {
         goal = windmill;
      }

      double up = 0.12442857142857143;
      double down = 0.1742;
      if (this.starting) {
         up = 0.33 / this.startTime;
      }

      if (!this.running && !this.starting) {
         down = 0.04125;
      }

      double d = goal - this.spool;
      this.spool = this.spool + Math.max(-down * dt, Math.min(up * dt, d));
      if (this.starting && this.spool >= 0.32999900000000004) {
         this.starting = false;
         this.running = true;
      }

      double sigma = density / 1.225;
      if (this.running) {
         double s = (this.spool - 0.33) / 0.6699999999999999;
         double fraction = 0.05 + 0.95 * Math.pow(Math.max(0.0, s), 1.6);
         this.thrust = 40207.265 * fraction * Math.pow(sigma, 0.7) * (1.0 - 0.32 * mach + 0.4 * mach * mach);
         double sfc = 2.3888888888888888E-4 * (1.0 + 0.4 * (1.0 - s) * (1.0 - s)) * (1.0 + 0.3 * mach);
         double wanted = sfc * Math.max(this.thrust, 2010.36325 * sigma) / 9.80665 * dt;
         double got = feed.draw(this.index, wanted);
         this.fuelFlow = wanted / dt;
         if (got < wanted * 0.999) {
            this.running = false;
            this.flamedOut = true;
            this.thrust = 0.0;
            this.fuelFlow = 0.0;
         }
      } else {
         this.thrust = 0.0;
         this.fuelFlow = 0.0;
         if (this.starting) {
            double got = feed.draw(this.index, 0.02 * dt);
            if (got < 0.02 * dt * 0.999) {
               this.starting = false;
               this.flamedOut = true;
            }
         }
      }
   }

   public double airFlow(double pressure, double temperature, double mach) {
      double r = 1.0 + 0.2 * mach * mach;
      double delta = pressure / 101325.0 * Math.pow(r, 3.5);
      double theta = temperature / 288.15 * r;
      return 66.0 * this.spool * delta / Math.sqrt(theta);
   }

   public double thrust() {
      return this.thrust;
   }

   public double spool() {
      return this.spool;
   }

   public double fuelFlow() {
      return this.fuelFlow;
   }

   public boolean running() {
      return this.running;
   }

   public boolean starting() {
      return this.starting;
   }

   public boolean flamedOut() {
      return this.flamedOut;
   }

   public double rotorMomentum() {
      return 4607.669225265029 * this.spool;
   }

   public void destroy() {
      this.destroyed = true;
      this.running = false;
      this.starting = false;
      this.flamedOut = true;
      this.thrust = 0.0;
      this.fuelFlow = 0.0;
   }

   public boolean destroyed() {
      return this.destroyed;
   }

   public void startTime(double seconds) {
      this.startTime = seconds;
   }

   public void setRunning(double spoolFraction) {
      if (!this.destroyed) {
         this.running = true;
         this.starting = false;
         this.flamedOut = false;
         this.spool = Math.max(0.33, Math.min(1.0, spoolFraction));
      }
   }
}
