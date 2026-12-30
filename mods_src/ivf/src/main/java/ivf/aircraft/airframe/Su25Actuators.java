package ivf.aircraft.airframe;

import ivf.aircraft.Su25Controls;
import ivf.aircraft.aero.Strip;
import ivf.aircraft.aero.Su25Aerodynamics;
import java.util.List;

public final class Su25Actuators {
   private static final double D = Math.PI / 180.0;
   public static final double AILERON = 0.4014257279586958;
   public static final double ELEVATOR_UP = 0.4014257279586958;
   public static final double ELEVATOR_DOWN = 0.24434609527920614;
   public static final double RUDDER = 0.4363323129985824;
   public static final double FLAP_MANOEUVRE = Math.PI / 18;
   public static final double FLAP_LANDING = Math.PI * 2.0 / 9.0;
   public static final double SLAT_MANOEUVRE = 0.10471975511965978;
   public static final double SLAT_LANDING = 0.20943951023931956;
   public static final double AIRBRAKE = 0.9599310885968813;
   public static final double TRIM = 0.061086523819801536;
   private static final double BOOSTED_RATE = Math.PI / 3;
   private static final double PEDAL_RATE = Math.PI * 2.0 / 3.0;
   private static final double FLAP_RATE = 0.11635528346628864;
   private static final double SLAT_RATE = 0.10471975511965978;
   private static final double AIRBRAKE_RATE = 0.6399540590645875;
   private static final double TRIM_RATE = 0.008726646259971648;
   private static final double MANUAL_FULL_SPEED = 125.0;
   public static final double FLAP_STABILIZER = 0.06981317007977318;
   private final Su25Aerodynamics aero;
   private final Su25Geometry.Kind[] kind;
   private final boolean[] left;
   private final double[] capacity;
   public double slat;
   public double airbrake;
   public double trim;
   private final boolean[] jammed = new boolean[Su25Geometry.CONTROLS.size()];
   private final double[] hingeScale = new double[Su25Geometry.CONTROLS.size()];
   public double flapStabilizer;

   public Su25Actuators(Su25Aerodynamics aero) {
      this.aero = aero;
      List<Su25Geometry.Control> controls = Su25Geometry.CONTROLS;
      int n = controls.size();
      this.kind = new Su25Geometry.Kind[n];
      this.left = new boolean[n];
      this.capacity = new double[n];
      double[] scale = new double[n];

      for (int i = 0; i < aero.stripCount(); i++) {
         Strip s = aero.strips.get(i);
         if (s.control() >= 0) {
            double c = s.controlChord() * s.chord();
            scale[s.control()] += c * c * s.width() * aero.areaFactor(i);
         }
      }

      for (int k = 0; k < n; k++) {
         Su25Geometry.Control c = controls.get(k);
         this.kind[k] = c.kind();
         this.left[k] = c.part().left() || c.part() == Su25Part.FIN;
         double qd = 52105.03472222223;

         this.capacity[k] = switch (c.kind()) {
            case AILERON -> 0.7150000000000001 * qd * scale[k] * 0.4014257279586958;
            case ELEVATOR -> 0.7150000000000001 * qd * scale[k] * 0.4014257279586958;
            case RUDDER -> 3349.6094F * scale[k] * 0.4363323129985824;
            case FLAP -> Double.NaN;
         };
         this.hingeScale[k] = scale[k];
      }
   }

   public void update(double dt, Su25Controls controls) {
      double[] deflection = this.aero.deflection;
      double[] hinge = this.aero.hingeMoment;
      double lever = controls.flaps();
      double flapGoal = lever <= 0.25 ? (Math.PI / 18) * lever / 0.25 : (Math.PI / 18) + (Math.PI / 6) * (lever - 0.25) / 0.75;
      double slatGoal = lever <= 0.25 ? 0.10471975511965978 * lever / 0.25 : 0.10471975511965978 + 0.10471975511965978 * (lever - 0.25) / 0.75;
      this.slat = toward(this.slat, slatGoal, 0.10471975511965978 * dt);
      this.airbrake = toward(this.airbrake, controls.airbrake() ? 0.9599310885968813 : 0.0, 0.6399540590645875 * dt);
      this.trim = toward(this.trim, -0.061086523819801536 * controls.pitchTrim(), 0.008726646259971648 * dt);

      for (int k = 0; k < deflection.length; k++) {
         if (!this.jammed[k]) {
            double goal;
            double rate;
            switch (this.kind[k]) {
               case AILERON:
                  goal = (this.left[k] ? 1 : -1) * controls.stickRoll() * 0.4014257279586958;
                  rate = Math.PI / 3;
                  break;
               case ELEVATOR:
                  double p = controls.stickPitch();
                  goal = p > 0.0 ? -p * 0.4014257279586958 : -p * 0.24434609527920614;
                  rate = Math.PI / 3;
                  break;
               case RUDDER:
                  goal = controls.pedals() * 0.4363323129985824;
                  rate = Math.PI * 2.0 / 3.0;
                  break;
               default:
                  goal = flapGoal;
                  rate = 0.11635528346628864;
            }

            double now = deflection[k];
            if (!Double.isNaN(this.capacity[k])) {
               double q = 0.0;
               int count = 0;

               for (int i = 0; i < this.aero.stripCount(); i++) {
                  if (this.aero.strips.get(i).control() == k) {
                     q += this.aero.localDynamicPressure[i];
                     count++;
                  }
               }

               q = count > 0 ? q / count : 0.0;
               double slope = q * this.hingeScale[k] * (this.kind[k] == Su25Geometry.Kind.RUDDER ? -0.35 : -0.55);
               if (slope < -1.0E-9) {
                  double low = now + (this.capacity[k] - hinge[k]) / slope;
                  double high = now + (-this.capacity[k] - hinge[k]) / slope;
                  goal = Math.max(Math.min(low, high), Math.min(Math.max(low, high), goal));
               }
            }

            deflection[k] = toward(now, goal, rate * dt);
         }
      }

      double flap = 0.0;

      for (int kx = 0; kx < deflection.length; kx++) {
         if (this.kind[kx] == Su25Geometry.Kind.FLAP) {
            flap = deflection[kx];
            break;
         }
      }

      this.flapStabilizer = -0.06981317007977318 * flap / (Math.PI * 2.0 / 9.0);
      this.aero.slat = this.slat;
      this.aero.airbrake = this.airbrake;
      this.aero.stabilizerTrim = this.trim + this.flapStabilizer;
   }

   private static double toward(double value, double goal, double step) {
      return value + Math.max(-step, Math.min(step, goal - value));
   }

   public double capacity(int control) {
      return this.capacity[control];
   }

   public void jam(int control) {
      this.jammed[control] = true;
   }

   public void jam(int control, double angle) {
      if (Double.isFinite(angle)) {
         this.aero.deflection[control] = angle;
      }

      this.jammed[control] = true;
   }

   public boolean jammed(int control) {
      return this.jammed[control];
   }
}
