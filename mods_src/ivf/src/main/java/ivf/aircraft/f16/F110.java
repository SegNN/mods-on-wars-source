package ivf.aircraft.f16;

import ivf.aircraft.FuelFeed;
import ivf.aircraft.aero.Atmosphere;

public final class F110 {
   public static final double LBF = 4.44822;
   public static final double RATED_MIL = 76309.2141;
   public static final double RATED_MAX = 131222.49;
   public static final double MIL_FACTOR = 1.169393319700068;
   public static final double MAX_FACTOR = 1.2379353755770037;
   public static final double DRY_MASS = 1780.0;
   public static final double AIR_FLOW = 122.4;
   public static final double SFC_MIL = 2.111111111111111E-4;
   public static final double SFC_MAX = 5.388888888888889E-4;
   public static final double IDLE_FLOW = 0.14;
   public static final double PT2_LIMIT = 180000.0;
   public static final double ACCELERATION_TIME = 3.5;
   public static final double DECELERATION_TIME = 3.0;
   public static final double LIGHT_DELAY = 0.4;
   public static final double AFTERBURNER_TIME = 1.2;
   public static final double START_TIME = 45.0;
   public static final double SUPERSONIC_EXPONENT = 0.4;
   public static final double IDLE_SPOOL = 0.68;
   public static final double ROTOR_MOMENTUM = 216.9312;
   private static final double[] MACH = new double[]{0.0, 0.2, 0.4, 0.6, 0.8, 1.0};
   private static final double[] ALTITUDE = new double[]{0.0, 3048.0, 6096.0, 9144.0, 12192.0, 15240.0};
   private static final double[][] IDLE = new double[][]{
      {1060.0, 670.0, 880.0, 1140.0, 1500.0, 1860.0},
      {635.0, 425.0, 690.0, 1010.0, 1330.0, 1700.0},
      {60.0, 25.0, 345.0, 755.0, 1130.0, 1525.0},
      {-1020.0, -170.0, -300.0, 350.0, 910.0, 1360.0},
      {-2700.0, -1900.0, -1300.0, -247.0, 600.0, 1100.0},
      {-3600.0, -1400.0, -595.0, -342.0, -200.0, 700.0}
   };
   private static final double[][] MIL = new double[][]{
      {12680.0, 9150.0, 6200.0, 3950.0, 2450.0, 1400.0},
      {12680.0, 9150.0, 6313.0, 4040.0, 2470.0, 1400.0},
      {12610.0, 9312.0, 6610.0, 4290.0, 2600.0, 1560.0},
      {12640.0, 9839.0, 7090.0, 4660.0, 2840.0, 1660.0},
      {12390.0, 10176.0, 7750.0, 5320.0, 3250.0, 1930.0},
      {11680.0, 9848.0, 8050.0, 6100.0, 3800.0, 2310.0}
   };
   private static final double[][] MAX = new double[][]{
      {20000.0, 15000.0, 10800.0, 7000.0, 4000.0, 2500.0},
      {21420.0, 15700.0, 11225.0, 7323.0, 4435.0, 2600.0},
      {22700.0, 16860.0, 12250.0, 8154.0, 5000.0, 2835.0},
      {24240.0, 18910.0, 13760.0, 9285.0, 5700.0, 3215.0},
      {26070.0, 21075.0, 15975.0, 11115.0, 6860.0, 3950.0},
      {28886.0, 23319.0, 18300.0, 13484.0, 8642.0, 5057.0}
   };
   private double power;
   private double afterburner;
   private double spool;
   private double thrust;
   private double fuelFlow;
   private double lightTimer;
   private double startTimer;
   private boolean running;
   private boolean starting;
   private boolean flamedOut;
   private boolean destroyed;
   private volatile double startTime = 45.0;

   public static double installed(double p, double ab, double altitude, double mach) {
      double m = Math.max(0.0, mach);
      double mt = Math.min(1.0, m);
      double idle = table(IDLE, mt, altitude) * 1.169393319700068 * 4.44822;
      double mil = table(MIL, mt, altitude) * 1.169393319700068 * 4.44822;
      double max = table(MAX, mt, altitude) * 1.2379353755770037 * 4.44822;
      double t = ab > 0.0 ? mil + (max - mil) * ab : idle + (mil - idle) * p;
      if (m > 1.0) {
         double ratio = Math.pow((1.0 + 0.2 * m * m) / 1.2, 3.5) * shockRecovery(m);
         double grow = Math.pow(ratio, 0.4);
         t = !(ab > 0.0) && !(p > 0.0) ? t : t * grow;
      }

      double pt2 = Atmosphere.pressure(altitude) * Math.pow(1.0 + 0.2 * m * m, 3.5) * shockRecovery(m);
      if (pt2 > 180000.0 && t > 0.0) {
         t *= 180000.0 / pt2;
      }

      return t;
   }

   static double shockRecovery(double m) {
      if (m <= 1.0) {
         return 1.0;
      } else {
         double m2 = m * m;
         return Math.pow(2.4 * m2 / (0.4 * m2 + 2.0), 3.5) * Math.pow(2.4 / (2.8 * m2 - 0.4), 2.5);
      }
   }

   private static double table(double[][] t, double mach, double altitude) {
      double h = Math.max(0.0, Math.min(15240.0, altitude));
      int i = Math.min(4, (int)(mach / 0.2));
      int j = Math.min(4, (int)(h / 3048.0));
      double u = (mach - MACH[i]) / 0.2;
      double v = (h - ALTITUDE[j]) / 3048.0;
      return (1.0 - u) * ((1.0 - v) * t[i][j] + v * t[i][j + 1]) + u * ((1.0 - v) * t[i + 1][j] + v * t[i + 1][j + 1]);
   }

   public void update(double dt, double throttle, double ab, boolean on, double altitude, double mach, double airspeed, FuelFeed feed) {
      if (this.destroyed) {
         this.running = false;
         this.starting = false;
         this.flamedOut = true;
      } else if (!on) {
         this.running = false;
         this.starting = false;
         this.flamedOut = false;
         this.startTimer = 0.0;
      } else if (!this.running && !this.starting && !this.flamedOut) {
         this.starting = true;
         this.startTimer = 0.0;
      }

      double delta = Atmosphere.pressure(altitude) / 101325.0;
      double rate = Math.sqrt(Math.max(0.1, delta));
      double windmill = Math.min(0.3, 0.3 * Math.max(0.0, airspeed - 40.0) / 200.0);
      if (this.running) {
         double floor = Math.max(0.0, Math.min(1.0, (mach - 0.84) / 0.5599999999999999));
         double goal = Math.max(floor, Math.max(0.0, Math.min(1.0, throttle)));
         double up = rate / 3.5;
         double down = rate / 3.0;
         this.power = this.power + Math.max(-down * dt, Math.min(up * dt, goal - this.power));
         this.spool = 0.68 + 0.31999999999999995 * this.power;
         double want = Math.max(0.0, Math.min(1.0, ab));
         if (want > 0.0 && this.power > 0.98) {
            this.lightTimer += dt;
         } else if (want <= 0.0) {
            this.lightTimer = 0.0;
         }

         double abGoal = this.lightTimer >= 0.4 ? want : 0.0;
         this.afterburner = this.afterburner + Math.max(-dt / 0.6, Math.min(dt * rate / 1.2, abGoal - this.afterburner));
         if (this.afterburner < 1.0E-6 && abGoal == 0.0) {
            this.afterburner = 0.0;
         }

         this.thrust = installed(this.power, this.afterburner, altitude, mach);
         double rated = this.thrust / (this.afterburner > 0.0 ? 0.84 : 0.864);
         double sfc = this.afterburner > 0.0
            ? 2.111111111111111E-4 + 3.2777777777777775E-4 * Math.min(1.0, this.afterburner * 1.15)
            : 2.111111111111111E-4 * (1.0 + 0.5 * (1.0 - this.power) * (1.0 - this.power));
         double wanted = Math.max(0.14 * Math.max(0.3, delta), sfc * (1.0 + 0.3 * Math.min(2.0, mach)) * Math.max(0.0, rated) / 9.80665) * dt;
         double got = feed.draw(0, wanted);
         this.fuelFlow = wanted / dt;
         if (got < wanted * 0.999) {
            this.running = false;
            this.flamedOut = true;
            this.thrust = 0.0;
            this.fuelFlow = 0.0;
            this.afterburner = 0.0;
         }
      } else {
         this.afterburner = 0.0;
         this.lightTimer = 0.0;
         if (this.starting) {
            this.startTimer += dt;
            this.spool = Math.min(0.68, Math.max(this.spool, 0.68 * this.startTimer / this.startTime));
            double got = feed.draw(0, 0.03 * dt);
            if (got < 0.03 * dt * 0.999) {
               this.starting = false;
               this.flamedOut = true;
            } else if (this.startTimer >= this.startTime) {
               this.starting = false;
               this.running = true;
               this.power = 0.0;
               this.spool = 0.68;
            }
         } else {
            this.spool = this.spool + Math.max(-0.068 * dt, Math.min(0.05 * dt, windmill - this.spool));
         }

         this.thrust = 0.0;
         this.fuelFlow = 0.0;
         this.power = 0.0;
      }
   }

   public double airFlow(double pressure, double temperature, double mach) {
      double r = 1.0 + 0.2 * mach * mach;
      double delta = pressure / 101325.0 * Math.pow(r, 3.5) * shockRecovery(mach);
      double theta = temperature / 288.15 * r;
      return 122.4 * this.spool * delta / Math.sqrt(theta);
   }

   public double thrust() {
      return this.thrust;
   }

   public double spool() {
      return this.spool;
   }

   public double power() {
      return this.power;
   }

   public double afterburner() {
      return this.afterburner;
   }

   public int zone() {
      return this.afterburner <= 0.0 ? 0 : Math.min(5, 1 + (int)(this.afterburner * 5.0 - 1.0E-9));
   }

   public double nozzle() {
      return nozzle(this.running, this.power, this.afterburner);
   }

   public static double nozzle(boolean running, double power, double afterburner) {
      if (!running) {
         return 0.6;
      } else {
         return afterburner > 0.0 ? 0.3 + 0.7 * Math.min(1.0, afterburner) : 0.3 + 0.5 * (1.0 - Math.max(0.0, Math.min(1.0, power)));
      }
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
      return 216.9312 * this.spool;
   }

   public void destroy() {
      this.destroyed = true;
      this.running = false;
      this.starting = false;
      this.flamedOut = true;
      this.thrust = 0.0;
      this.fuelFlow = 0.0;
      this.afterburner = 0.0;
   }

   public boolean destroyed() {
      return this.destroyed;
   }

   public void startTime(double seconds) {
      this.startTime = seconds;
   }

   public void setRunning(double fraction) {
      if (!this.destroyed) {
         this.running = true;
         this.starting = false;
         this.flamedOut = false;
         this.power = Math.max(0.0, Math.min(1.0, fraction));
         this.spool = 0.68 + 0.31999999999999995 * this.power;
      }
   }
}
