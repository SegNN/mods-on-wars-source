package ivf.aircraft.mi8;

import ivf.aircraft.heli.HelicopterFlightModel;
import ivf.aircraft.helictl.HelicopterAfcs;
import ivf.aircraft.helictl.HelicopterControlState;

public final class Mi8Assist {
   public static final double MAX_PITCH = Math.toRadians(17.0);
   public static final double MAX_PITCH_FAST = Math.toRadians(7.0);
   public static final double FAST = 50.0;
   public static final double MAX_BANK = Math.toRadians(30.0);
   public static final double PITCH_REF_RATE = Math.toRadians(10.0);
   public static final double CRUISE_COMMAND = 0.75;
   public static final double MAX_DIVE = Math.toRadians(25.0);
   public static final double DIVE_VNE_START = 55.55555555555556;
   public static final double DIVE_VNE_END = 69.44444444444444;
   public static final double HOVER_PITCH = Math.toRadians(-1.8);
   public static final double HOVER_BANK = Math.toRadians(2.2);
   public static final double HOVER_SPEED = 5.0;
   public static final double HOVER_GAIN = 0.015;
   public static final double HOVER_INTEGRAL = 0.004;
   public static final double HOVER_TRIM = Math.toRadians(4.0);
   public static final double CLIMB = 8.0;
   public static final double DESCENT = 5.0;
   public static final double SLOW_DESCENT = 3.0;
   public static final double SLOW = 11.0;
   public static final double YAW_RATE = Math.toRadians(25.0);
   public static final double COMMAND_LAG = 0.35;
   public static final double STICK_RATE = 1.2;
   public static final double COLLECTIVE_RATE = 0.35;
   public static final double DROOP = 0.965;
   static final double ROLL_P = 1.6;
   static final double ROLL_D = 0.9;
   static final double ROLL_I = 0.5;
   static final double PITCH_P = 2.0;
   static final double PITCH_D = 2.2;
   static final double PITCH_I = 0.4;
   static final double YAW_P = 1.4;
   static final double YAW_I = 1.2;
   static final double CLIMB_P = 0.045;
   static final double CLIMB_I = 0.03;
   static final double HEIGHT_P = 0.35;
   static final double[] TRIM_KMH = new double[]{0.0, 40.0, 80.0, 100.0, 120.0, 140.0, 160.0, 180.0, 200.0, 220.0, 240.0, 260.0};
   static final double[] TRIM_LON = new double[]{0.324, 0.237, 0.101, 0.06, -0.172, -0.217, -0.263, -0.309, -0.358, -0.409, -0.466, -0.5};
   static final double[] TRIM_LAT = new double[]{0.241, 0.447, 0.441, 0.42, 0.396, 0.385, 0.383, 0.389, 0.403, 0.422, 0.449, 0.506};
   static final double[] TRIM_PED = new double[]{0.32, 0.155, -0.101, -0.169, -0.218, -0.235, -0.239, -0.233, -0.217, -0.189, -0.148, -0.036};
   static final double[] TRIM_COLL = new double[]{0.557, 0.486, 0.4, 0.382, 0.361, 0.369, 0.388, 0.418, 0.459, 0.514, 0.583, 0.718};
   private double pitchRef = HOVER_PITCH;
   private double rollRef = HOVER_BANK;
   private double driftForward;
   private double driftRight;
   private double iPitch;
   private double iRoll;
   private double iYaw;
   private double iCollective;
   private double heightRef = Double.NaN;
   private double nrI;
   private boolean diving;
   private double collective;
   private double cyclicPitch;
   private double cyclicRoll;
   private double pedals;
   private boolean airborne;
   private boolean engaged;
   private boolean unpowered;

   static double schedule(double[] y, double kmh) {
      double[] x = TRIM_KMH;
      if (!(kmh > x[0])) {
         return y[0];
      } else {
         for (int i = 1; i < x.length; i++) {
            if (kmh <= x[i]) {
               return y[i - 1] + (y[i] - y[i - 1]) * (kmh - x[i - 1]) / (x[i] - x[i - 1]);
            }
         }

         return y[y.length - 1];
      }
   }

   public double collective() {
      return this.collective;
   }

   public double cyclicPitch() {
      return this.cyclicPitch;
   }

   public double cyclicRoll() {
      return this.cyclicRoll;
   }

   public double pedals() {
      return this.pedals;
   }

   public void reset() {
      this.engaged = this.airborne = this.unpowered = false;
      this.driftForward = this.driftRight = 0.0;
      this.collective = this.cyclicPitch = this.cyclicRoll = this.pedals = 0.0;
      this.heightRef = Double.NaN;
      this.pitchRef = HOVER_PITCH;
      this.rollRef = HOVER_BANK;
   }

   public void letDown(double dt) {
      this.collective = toward(this.collective, 0.0, 1.2 * dt);
      this.cyclicPitch = toward(this.cyclicPitch, 0.0, 1.2 * dt);
      this.cyclicRoll = toward(this.cyclicRoll, 0.0, 1.2 * dt);
      this.pedals = toward(this.pedals, 0.0, 1.2 * dt);
      this.airborne = false;
      this.engaged = true;
      this.iPitch = this.iRoll = this.iYaw = this.iCollective = 0.0;
      this.nrI = this.collective;
      this.heightRef = Double.NaN;
   }

   public void follow(double dt, HelicopterAfcs.Sensors s) {
      double kmh = Math.min(TRIM_KMH[TRIM_KMH.length - 2], Math.max(0.0, s.airspeed) * 3.6);
      double stick = 1.2 * dt;
      this.engaged = this.airborne = true;
      this.unpowered = this.diving = false;
      this.driftForward = this.driftRight = this.iPitch = this.iRoll = this.iYaw = 0.0;
      this.heightRef = Double.NaN;
      this.pitchRef = s.pitch;
      this.rollRef = s.roll;
      this.cyclicPitch = toward(this.cyclicPitch, schedule(TRIM_LON, kmh), stick);
      this.cyclicRoll = toward(this.cyclicRoll, schedule(TRIM_LAT, kmh), stick);
      this.pedals = toward(this.pedals, schedule(TRIM_PED, kmh), stick);
      double coll = schedule(TRIM_COLL, kmh);
      this.collective = toward(this.collective, clamp(coll + 0.01 * s.velUp, 0.3, 0.7), 0.35 * dt);
      this.iCollective = this.collective - coll;
      this.nrI = this.collective;
   }

   public void step(double dt, HelicopterAfcs.Sensors s, HelicopterControlState c, double height, boolean powered, HelicopterFlightModel m, double carried) {
      if (dt > 0.0) {
         if (!this.engaged) {
            this.engaged = true;
            boolean air = !s.onGround;
            double v = Math.max(0.0, s.airspeed) * 3.6;
            this.collective = air ? schedule(TRIM_COLL, v) : 0.0;
            this.cyclicPitch = air ? schedule(TRIM_LON, v) : 0.0;
            this.cyclicRoll = air ? schedule(TRIM_LAT, v) : 0.0;
            this.pedals = air ? schedule(TRIM_PED, v) : 0.0;
            this.iPitch = this.iRoll = this.iYaw = this.iCollective = 0.0;
            this.nrI = this.collective;
            this.airborne = air;
         }

         double vertical = (c.commandCollective() - 0.5) * 2.0;
         double pitchCmd = c.commandPitch();
         double rollCmd = c.commandRoll();
         double yawCmd = c.commandYaw();
         double lag = -Math.expm1(-dt / 0.35);
         double ground = Math.hypot(s.velForward, s.velRight);
         double hover = !s.onGround && Math.abs(pitchCmd) < 0.02 && Math.abs(rollCmd) < 0.02 ? clamp(1.0 - ground / 5.0, 0.0, 1.0) : 0.0;
         double limit = HOVER_TRIM / 0.004;
         if (hover > 0.0) {
            this.driftForward = clamp(this.driftForward + s.velForward * hover * dt, -limit, limit);
            this.driftRight = clamp(this.driftRight + s.velRight * hover * dt, -limit, limit);
         }

         double trimPitch = clamp(hover * 0.015 * s.velForward + 0.004 * this.driftForward, -HOVER_TRIM, HOVER_TRIM);
         double trimRoll = -clamp(hover * 0.015 * s.velRight + 0.004 * this.driftRight, -HOVER_TRIM, HOVER_TRIM);
         double down = MAX_PITCH + (MAX_PITCH_FAST - MAX_PITCH) * clamp(s.airspeed / 50.0, 0.0, 1.0);
         this.diving = false;
         double pitchWant;
         if (pitchCmd >= 0.0) {
            pitchWant = HOVER_PITCH + trimPitch + pitchCmd * MAX_PITCH;
         } else {
            double cruise = Math.min(1.0, -pitchCmd / 0.75) * down;
            double deeper = clamp((-pitchCmd - 0.75) / 0.25, 0.0, 1.0);
            double dive = Math.max(cruise, MAX_DIVE * (1.0 - clamp((s.airspeed - 55.55555555555556) / 13.888888888888886, 0.0, 1.0)));
            this.diving = deeper > 0.0 && !s.onGround;
            pitchWant = HOVER_PITCH + trimPitch - (cruise + deeper * (dive - cruise));
         }

         this.pitchRef = this.pitchRef + clamp((pitchWant - this.pitchRef) * lag, -PITCH_REF_RATE * dt, PITCH_REF_RATE * dt);
         this.rollRef = this.rollRef + (HOVER_BANK + trimRoll + rollCmd * MAX_BANK - this.rollRef) * lag;
         double share = clamp(carried, 0.0, 1.0);
         double kmh = Math.max(0.0, s.airspeed) * 3.6;
         double ffPitch = schedule(TRIM_LON, kmh);
         double ffRoll = schedule(TRIM_LAT, kmh);
         double ffPedals = schedule(TRIM_PED, kmh);
         double ffCollective = schedule(TRIM_COLL, kmh);
         double wantPitch;
         double wantRoll;
         double wantPedals;
         double wantCollective;
         if (s.onGround) {
            this.airborne = false;
            this.heightRef = Double.NaN;
            this.pitchRef = s.pitch;
            this.rollRef = s.roll;
            this.iPitch = this.iRoll = 0.0;
            wantPitch = ffPitch * share + 0.5 * pitchCmd;
            wantRoll = ffRoll * share + 0.5 * rollCmd;
            double ey = yawCmd * YAW_RATE - s.r;
            this.iYaw = clamp(this.iYaw + 1.2 * ey * dt, -0.5, 0.5);
            wantPedals = ffPedals * share + this.iYaw + 1.4 * ey;
            wantCollective = vertical > 0.01 && powered ? this.collective + 0.35 * dt : 0.0;
            this.iCollective = 0.0;
            this.nrI = this.collective;
         } else {
            if (!this.airborne) {
               this.airborne = true;
               this.iPitch = this.cyclicPitch - ffPitch;
               this.iRoll = this.cyclicRoll - ffRoll;
               this.iYaw = this.pedals - ffPedals;
               this.iCollective = this.collective - ffCollective;
            }

            double ep = this.pitchRef - s.pitch;
            double er = this.rollRef - s.roll;
            this.iPitch = clamp(this.iPitch + 0.4 * ep * dt, -0.6, 0.6);
            this.iRoll = clamp(this.iRoll + 0.5 * er * dt, -0.6, 0.6);
            double stiff = 1.0 + 2.0 * clamp(s.airspeed / 50.0, 0.0, 1.0);
            wantPitch = ffPitch + this.iPitch + 2.0 * stiff * ep - 2.2 * (0.5 + 0.5 * stiff) * s.q;
            wantRoll = ffRoll + this.iRoll + 1.6 * er - 0.9 * s.p;
            double forward = Math.max(0.0, s.velForward);
            double blend = clamp((forward - 12.0) / 15.0, 0.0, 1.0);
            double turn = 9.80665 * Math.tan(clamp(s.roll, -1.2, 1.2)) / Math.max(15.0, forward) * blend;
            double slip = blend * 0.04 * s.velRight;
            double wantRate = clamp(yawCmd * YAW_RATE + turn + slip, -1.5 * YAW_RATE, 1.5 * YAW_RATE);
            double ey = wantRate - s.r;
            this.iYaw = clamp(this.iYaw + 1.2 * ey * dt, -0.8, 0.8);
            wantPedals = ffPedals + this.iYaw + 1.4 * ey;
            double nr = m.rotorSpeed();
            if (!powered) {
               if (!this.unpowered) {
                  this.unpowered = true;
                  this.nrI = this.collective;
               }

               double e = nr - (vertical > 0.01 ? 0.86 : 1.0);
               this.nrI = clamp(this.nrI + 0.5 * e * dt, 0.0, 1.0);
               wantCollective = this.nrI + 3.0 * e;
               this.heightRef = Double.NaN;
               this.iCollective = this.collective - ffCollective;
            } else {
               if (this.unpowered) {
                  this.unpowered = false;
                  this.iCollective = this.collective - ffCollective;
               }

               double fast = 1.0 + Math.max(0.0, s.airspeed) / 15.0;
               double descent = 3.0 + 2.0 * clamp((s.airspeed - 11.0) / 11.0, 0.0, 1.0);
               double wantUp;
               if (Math.abs(vertical) > 0.01) {
                  wantUp = vertical * (vertical > 0.0 ? 8.0 : descent);
                  this.heightRef = Double.NaN;
               } else if (this.diving) {
                  wantUp = s.velUp;
                  this.heightRef = Double.NaN;
               } else {
                  if (Double.isNaN(this.heightRef)) {
                     this.heightRef = height;
                  }

                  wantUp = clamp(0.35 / fast * (this.heightRef - height), -1.5, 2.0);
               }

               double e = clamp(wantUp - s.velUp, -3.0, 3.0) / fast;
               if (nr < 0.965) {
                  e = Math.min(e, -(0.965 - nr) * 150.0);
               }

               this.iCollective = clamp(this.iCollective + 0.03 * e * dt, -0.4, 0.4);
               wantCollective = this.diving ? this.collective : ffCollective + this.iCollective + 0.045 * e;
               if (this.diving) {
                  this.iCollective = this.collective - ffCollective;
               }

               this.nrI = this.collective;
            }
         }

         double stick = 1.2 * dt;
         this.cyclicPitch = toward(this.cyclicPitch, clamp(wantPitch, -1.0, 1.0), stick);
         this.cyclicRoll = toward(this.cyclicRoll, clamp(wantRoll, -1.0, 1.0), stick);
         this.pedals = toward(this.pedals, clamp(wantPedals, -1.0, 1.0), stick);
         this.collective = toward(this.collective, clamp(wantCollective, 0.0, 1.0), 0.35 * dt);
         if (this.airborne && !this.unpowered) {
            this.iCollective = clamp(this.iCollective, this.collective - ffCollective - 0.15, this.collective - ffCollective + 0.15);
         }
      }
   }

   private static double toward(double v, double target, double step) {
      return v + clamp(target - v, -step, step);
   }

   private static double clamp(double v, double lo, double hi) {
      return Double.isFinite(v) ? Math.max(lo, Math.min(hi, v)) : (lo <= 0.0 && hi >= 0.0 ? 0.0 : lo);
   }
}
