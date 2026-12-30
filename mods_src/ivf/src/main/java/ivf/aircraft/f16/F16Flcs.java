package ivf.aircraft.f16;

import java.util.List;

public final class F16Flcs {
   private static final double D = Math.PI / 180.0;
   private static final double G = 9.80665;
   private static final double KT = 0.514444;
   public static final double MAX_G = 9.0;
   public static final double MIN_G = -3.0;
   public static final double TRIM_UP = 3.4;
   public static final double TRIM_DOWN = 1.4;
   public static final double ROLL_RATE = 5.375614096142535;
   public static final double ROLL_RATE_GEAR = Math.PI * 5.0 / 6.0;
   public static final double ROLL_TRIM = Math.PI / 9;
   public static final double PITCH_OMEGA = 7.0;
   public static final double PITCH_DAMPING = 0.8;
   public static final double PITCH_INTEGRAL = 1.2;
   public static final double LANDING_RATE_DEG = 12.0;
   public static final double LANDING_ALPHA = 13.0;
   public static final double CL_ALPHA = 3.7;
   public static final double CM_STAB = 0.57;
   public static final double ROLL_POWER = 0.12152035096728157;
   public static final double YAW_POWER = 0.06684507609859605;
   public static final double ROLL_TAU = 0.15;
   public static final double YAW_DAMPING = 4.0;
   public static final double YAW_BETA = 4.0;
   public static final double WASHOUT = 1.0;
   public static final double FILTER = 0.03;
   public static final double ALPHA_MAX = 25.0;
   public static final double ALPHA_MIN = -5.0;
   public static final double ALPHA_LEAD = 0.6;
   public static final double FLAPS = Math.PI / 9;
   public static final double FLAPS_FULL = 123.46656;
   public static final double FLAPS_UP = 190.34428;
   public static final double PEDAL_FULL = 128.611;
   private final F16Aerodynamics aero;
   private final F16Actuators actuators;
   private final double baseMass;
   private final double pitchInertia;
   private final double rollInertia;
   private final double yawInertia;
   private final int[] stab = new int[2];
   private final int[] flaperon = new int[2];
   private final int[] lef = new int[2];
   private int rudder;
   private final boolean[] stabLeft = new boolean[2];
   private final boolean[] flaperonLeft = new boolean[2];
   public double dynamicPressure;
   public double airspeed;
   public double mach;
   public double staticPressure = 101325.0;
   public double alpha;
   public double beta;
   public double rollRate;
   public double pitchRate;
   public double yawRate;
   public double loadFactor = 1.0;
   public double mass;
   public boolean weightOnWheels;
   public double gLimit = 9.0;
   public boolean catIII;
   public boolean standbyGains;
   public static final double CAT3_ROLL = 0.6;
   public static final double STANDBY_CRUISE = 308.6664;
   public static final double STANDBY_LANDING = 118.32212;
   private double alphaIntegral;
   private double alphaRate;
   private double lastAlpha = Double.NaN;
   private double rateIntegral;
   private double washed;
   private double lastStabilityYaw;
   private double pitchAccel;
   private double rollAccel;
   private double yawAccel;
   private double lastPitch;
   private double lastRoll;
   private double lastYaw;
   private double stabFiltered;
   private double aileronFiltered;
   private double rudderFiltered;
   private double loadCommand = 1.0;
   private double rollCommand;
   private double pitchRateCommand;
   private double stabilator;
   private double aileron;
   private double rudderCommand;
   private boolean landing;

   public static double catIIIAlphaMax(double mass, double loadFactor) {
      double heavy = Math.max(0.0, Math.min(1.0, (mass - 10000.0) / 9187.0));
      double pulled = Math.max(0.0, Math.min(1.0, (loadFactor - 1.0) / 8.0));
      return 18.0 - 2.0 * Math.max(heavy, pulled);
   }

   public F16Flcs(F16Aerodynamics aero, F16Actuators actuators, double mass, double pitchInertia, double rollInertia, double yawInertia) {
      this.aero = aero;
      this.actuators = actuators;
      this.baseMass = mass;
      this.mass = mass;
      this.pitchInertia = pitchInertia;
      this.rollInertia = rollInertia;
      this.yawInertia = yawInertia;
      List<F16Geometry.Control> controls = F16Geometry.CONTROLS;
      int s = 0;
      int f = 0;
      int l = 0;

      for (int k = 0; k < controls.size(); k++) {
         F16Geometry.Control c = controls.get(k);
         switch (c.kind()) {
            case STABILATOR:
               this.stabLeft[s] = c.part().left();
               this.stab[s++] = k;
               break;
            case FLAPERON:
               this.flaperonLeft[f] = c.part().left();
               this.flaperon[f++] = k;
               break;
            case LEF:
               this.lef[l++] = k;
               break;
            case RUDDER:
               this.rudder = k;
         }
      }
   }

   public void update(double dt, F16Controls c) {
      double q = Math.max(this.dynamicPressure, 200.0);
      double scale = this.mass / this.baseMass;
      double s = this.aero.referenceArea;
      double chord = this.aero.meanChord;
      double span = this.aero.span;
      this.landing = c.gearDown() || c.altFlaps();
      double airMach = this.mach;
      if (this.standbyGains) {
         double v = this.landing ? 118.32212 : 308.6664;
         q = 0.6125 * v * v;
         this.mach = v / 340.3;
      }

      double alphaDeg = this.alpha / (Math.PI / 180.0);
      double f = Math.min(1.0, dt / 0.03);
      if (!Double.isNaN(this.lastAlpha)) {
         this.alphaRate = this.alphaRate + ((this.alpha - this.lastAlpha) / dt - this.alphaRate) * Math.min(1.0, dt / 0.02);
         this.pitchAccel = this.pitchAccel + ((this.pitchRate - this.lastPitch) / dt - this.pitchAccel) * f;
         this.rollAccel = this.rollAccel + ((this.rollRate - this.lastRoll) / dt - this.rollAccel) * f;
         this.yawAccel = this.yawAccel + ((this.yawRate - this.lastYaw) / dt - this.yawAccel) * f;
      }

      this.lastAlpha = this.alpha;
      this.lastPitch = this.pitchRate;
      this.lastRoll = this.rollRate;
      this.lastYaw = this.yawRate;
      double[] d = this.aero.deflection;
      double stabNow = (d[this.stab[0]] + d[this.stab[1]]) / 2.0;
      double aileronNow = (this.flaperonLeft[0] ? 1 : -1) * (d[this.flaperon[0]] - d[this.flaperon[1]]) / 2.0;
      double rudderNow = d[this.rudder];
      this.stabFiltered = this.stabFiltered + (stabNow - this.stabFiltered) * f;
      this.aileronFiltered = this.aileronFiltered + (aileronNow - this.aileronFiltered) * f;
      this.rudderFiltered = this.rudderFiltered + (rudderNow - this.rudderFiltered) * f;
      double controlPower = q * s * chord * 0.57 / (this.pitchInertia * scale);
      double accel;
      if (!this.landing) {
         double stick = c.stickPitch();
         double trim = c.pitchTrim();
         double command = 1.0 + (stick >= 0.0 ? (this.gLimit - 1.0) * stick : 4.0 * stick) + (trim >= 0.0 ? 3.4 * trim : 1.4 * trim);
         command = Math.max(-3.0, Math.min(this.gLimit, command));
         boolean limiter = this.gLimit <= 9.0;
         double led = alphaDeg + 0.6 * Math.max(0.0, this.alphaRate) / (Math.PI / 180.0);
         double alphaMax = 25.0;
         if (this.catIII) {
            alphaMax = catIIIAlphaMax(this.mass, this.loadFactor);
            led += 25.0 - alphaMax;
         }

         if (limiter && led > 15.0) {
            command -= 0.322 * (Math.min(led, 20.4) - 15.0) + 1.322 * Math.max(0.0, led - 20.4);
         }

         if (alphaDeg < -5.0) {
            command += 1.0 * (-5.0 - alphaDeg);
         }

         this.loadCommand = command;
         double slope = 3.7
            * (
               this.mach <= 1.2
                  ? 1.0 / Math.sqrt(1.0 - Math.min(this.mach, 0.8) * Math.min(this.mach, 0.8))
                  : Math.sqrt(0.43999999999999995) / (0.6 * Math.sqrt(this.mach * this.mach - 1.0))
            );
         double perAlpha = Math.max(0.5, q * s * slope / (this.mass * 9.80665));
         double error = (command - this.loadFactor) / perAlpha;
         if (limiter) {
            error = Math.max(-0.08726646259971647 - this.alpha, Math.min(0.4363323129985824 - led * (Math.PI / 180.0), error));
         }

         boolean saturated = Math.abs(this.stabilator) >= 0.4276056667386107 && Math.signum(error) == -Math.signum(this.stabilator);
         if (!saturated && !this.weightOnWheels) {
            this.alphaIntegral += error * dt;
         }

         this.alphaIntegral = Math.max(-0.3, Math.min(0.3, this.alphaIntegral));
         if (this.weightOnWheels) {
            this.alphaIntegral = this.alphaIntegral * Math.max(0.0, 1.0 - dt / 0.5);
         }

         accel = 49.0 * (error + 1.2 * this.alphaIntegral) - 11.200000000000001 * this.alphaRate;
         this.rateIntegral = 0.0;
         this.pitchRateCommand = 0.0;
      } else {
         double stickx = c.stickPitch() + 0.3 * c.pitchTrim();
         double commandx = 0.20943951023931956 * Math.max(-1.0, Math.min(1.0, stickx));
         if (alphaDeg > 13.0) {
            commandx -= 0.5 * (this.alpha - 0.22689280275926285) * 7.0;
         }

         this.pitchRateCommand = commandx;
         double errorx = commandx - this.pitchRate;
         if (!this.weightOnWheels) {
            this.rateIntegral += errorx * dt;
         } else {
            this.rateIntegral = this.rateIntegral * Math.max(0.0, 1.0 - dt / 0.5);
         }

         this.rateIntegral = Math.max(-0.3, Math.min(0.3, this.rateIntegral));
         accel = 14.0 * errorx + 24.5 * this.rateIntegral;
         this.alphaIntegral = 0.0;
         this.loadCommand = this.loadFactor;
      }

      this.stabilator = Math.max(-0.4363323129985824, Math.min(0.4363323129985824, this.stabFiltered - (accel - this.pitchAccel) / controlPower));
      double fade = alphaDeg <= 15.0 ? 1.0 : Math.max(0.3333333333333333, 1.0 - (alphaDeg - 15.0) / 14.0 * 0.6666666666666666);
      double rollMax = (this.landing ? Math.PI * 5.0 / 6.0 : 5.375614096142535) * fade;
      if (this.catIII && !this.landing) {
         rollMax *= 0.6;
      }

      this.rollCommand = rollMax * c.stickRoll() + (Math.PI / 9) * c.rollTrim();
      double power = q * s * span * 0.12152035096728157 / (this.rollInertia * scale);
      double rollWanted = this.weightOnWheels ? 0.0 : (this.rollCommand - this.rollRate) / 0.15;
      this.aileron = this.weightOnWheels
         ? (Math.PI / 9) * c.stickRoll()
         : Math.max(-Math.PI / 9, Math.min(Math.PI / 9, this.aileronFiltered + (rollWanted - this.rollAccel) / power));
      double stabilityYaw = alphaDeg < 35.0 ? this.yawRate * Math.cos(this.alpha) - this.rollRate * Math.sin(this.alpha) : this.yawRate;
      this.washed = this.washed + (stabilityYaw - this.lastStabilityYaw - this.washed * dt / 1.0);
      this.lastStabilityYaw = stabilityYaw;
      double yawPower = q * s * span * 0.06684507609859605 / (this.yawInertia * scale);
      double pedalScale = Math.min(1.0, 10131.233459112498 / q);
      double yawWanted = -8.0 * this.washed
         + 16.0 * this.beta * (1.0 - Math.min(1.0, Math.max(0.0, (alphaDeg - 30.0) / 10.0)))
         + c.pedals() * (Math.PI / 6) * pedalScale * yawPower;
      this.rudderCommand = Math.max(-Math.PI / 6, Math.min(Math.PI / 6, this.rudderFiltered + (yawWanted - this.yawAccel) / yawPower));
      if (this.weightOnWheels) {
         this.rudderCommand = c.pedals() * (Math.PI / 6);
      }

      double tef = 0.0;
      if (this.landing) {
         tef = this.airspeed <= 123.46656 ? Math.PI / 9 : (this.airspeed >= 190.34428 ? 0.0 : (Math.PI / 9) * (190.34428 - this.airspeed) / 66.87772);
      }

      double lefCommand = this.weightOnWheels
         ? -0.03490658503988659
         : Math.max(
            0.03490658503988659, Math.min(0.4363323129985824, (1.38 * alphaDeg - 9.05 * this.dynamicPressure / this.staticPressure + 1.45) * (Math.PI / 180.0))
         );
      if (this.standbyGains && !this.weightOnWheels) {
         lefCommand = this.landing ? Math.PI / 12 : 0.0;
      }

      this.mach = airMach;
      double[] cmd = this.actuators.command;

      for (int i = 0; i < 2; i++) {
         cmd[this.stab[i]] = Math.max(-0.4363323129985824, Math.min(0.4363323129985824, this.stabilator + (this.stabLeft[i] ? 1 : -1) * this.aileron / 4.0));
         cmd[this.flaperon[i]] = tef + (this.flaperonLeft[i] ? 1 : -1) * this.aileron;
         cmd[this.lef[i]] = lefCommand;
      }

      cmd[this.rudder] = this.rudderCommand;
      this.actuators.speedbrakeCommand = c.speedbrake() * (c.gearDown() ? 0.7504915783575618 : Math.PI / 3);
   }

   public double loadCommand() {
      return this.loadCommand;
   }

   public double rollCommand() {
      return this.rollCommand;
   }

   public double pitchRateCommand() {
      return this.pitchRateCommand;
   }

   public boolean landingGains() {
      return this.landing;
   }

   public double stabilatorCommand() {
      return this.stabilator;
   }

   public void standBy(F16Controls c) {
      this.reset();
      this.landing = c.gearDown() || c.altFlaps();
      this.stabilator = -c.stickPitch() * 0.4363323129985824 / 3.0;
      this.aileron = c.stickRoll() * (Math.PI / 9) / 3.0;
      this.rudderCommand = c.pedals() * (Math.PI / 6) / 3.0;
      this.stabFiltered = this.stabilator;
      this.aileronFiltered = this.aileron;
      this.rudderFiltered = this.rudderCommand;
      double alphaDeg = this.alpha / (Math.PI / 180.0);
      double tef = !this.landing
         ? 0.0
         : (this.airspeed <= 123.46656 ? Math.PI / 9 : (this.airspeed >= 190.34428 ? 0.0 : (Math.PI / 9) * (190.34428 - this.airspeed) / 66.87772));
      double lead = this.weightOnWheels
         ? -0.03490658503988659
         : Math.max(
            0.03490658503988659, Math.min(0.4363323129985824, (1.38 * alphaDeg - 9.05 * this.dynamicPressure / this.staticPressure + 1.45) * (Math.PI / 180.0))
         );
      double[] cmd = this.actuators.command;

      for (int i = 0; i < 2; i++) {
         cmd[this.stab[i]] = this.stabilator + (this.stabLeft[i] ? 1 : -1) * this.aileron / 4.0;
         cmd[this.flaperon[i]] = tef + (this.flaperonLeft[i] ? 1 : -1) * this.aileron;
         cmd[this.lef[i]] = lead;
      }

      cmd[this.rudder] = this.rudderCommand;
      this.actuators.speedbrakeCommand = c.speedbrake() * (c.gearDown() ? 0.7504915783575618 : Math.PI / 3);
   }

   public void reset() {
      this.alphaIntegral = 0.0;
      this.rateIntegral = 0.0;
      this.washed = 0.0;
      this.lastAlpha = Double.NaN;
      this.alphaRate = 0.0;
      this.pitchAccel = this.rollAccel = this.yawAccel = 0.0;
   }
}
