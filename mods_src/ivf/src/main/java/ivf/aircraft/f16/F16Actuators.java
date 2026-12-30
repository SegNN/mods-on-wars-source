package ivf.aircraft.f16;

import java.util.List;

public final class F16Actuators {
   private static final double D = Math.PI / 180.0;
   public static final double STAB = 0.4363323129985824;
   public static final double STAB_RATE = Math.PI / 3;
   public static final double FLAPERON_DOWN = Math.PI / 9;
   public static final double FLAPERON_UP = 0.4014257279586958;
   public static final double FLAPERON_RATE = Math.PI * 4.0 / 9.0;
   public static final double RUDDER = Math.PI / 6;
   public static final double RUDDER_RATE = Math.PI * 2.0 / 3.0;
   public static final double LEF_UP = -0.03490658503988659;
   public static final double LEF_DOWN = 0.4363323129985824;
   public static final double LEF_RATE = 0.4363323129985824;
   public static final double SPEEDBRAKE = Math.PI / 3;
   public static final double SPEEDBRAKE_GEAR = 0.7504915783575618;
   public static final double SPEEDBRAKE_RATE = Math.PI / 6;
   public static final double LAG = 0.0495;
   public static final double LEF_LAG = 0.136;
   private final F16Aerodynamics aero;
   private final F16Geometry.Kind[] kind;
   private final double[] low;
   private final double[] high;
   private final double[] rate;
   private final double[] lag;
   public final double[] command = new double[F16Geometry.CONTROLS.size()];
   public double speedbrakeCommand;
   public double speedbrake;
   private final boolean[] jammed = new boolean[F16Geometry.CONTROLS.size()];

   public F16Actuators(F16Aerodynamics aero) {
      this.aero = aero;
      List<F16Geometry.Control> controls = F16Geometry.CONTROLS;
      int n = controls.size();
      this.kind = new F16Geometry.Kind[n];
      this.low = new double[n];
      this.high = new double[n];
      this.rate = new double[n];
      this.lag = new double[n];

      for (int k = 0; k < n; k++) {
         this.kind[k] = controls.get(k).kind();
         switch (this.kind[k]) {
            case STABILATOR:
               this.low[k] = -0.4363323129985824;
               this.high[k] = 0.4363323129985824;
               this.rate[k] = Math.PI / 3;
               this.lag[k] = 0.0495;
               break;
            case FLAPERON:
               this.low[k] = -0.4014257279586958;
               this.high[k] = Math.PI / 9;
               this.rate[k] = Math.PI * 4.0 / 9.0;
               this.lag[k] = 0.0495;
               break;
            case RUDDER:
               this.low[k] = -Math.PI / 6;
               this.high[k] = Math.PI / 6;
               this.rate[k] = Math.PI * 2.0 / 3.0;
               this.lag[k] = 0.0495;
               break;
            case LEF:
               this.low[k] = -0.03490658503988659;
               this.high[k] = 0.4363323129985824;
               this.rate[k] = 0.4363323129985824;
               this.lag[k] = 0.136;
         }
      }
   }

   public F16Geometry.Kind kind(int control) {
      return this.kind[control];
   }

   public void update(double dt) {
      double[] deflection = this.aero.deflection;

      for (int k = 0; k < deflection.length; k++) {
         if (!this.jammed[k]) {
            double goal = Math.max(this.low[k], Math.min(this.high[k], this.command[k]));
            double now = deflection[k];
            double speed = Math.max(-this.rate[k], Math.min(this.rate[k], (goal - now) / this.lag[k]));
            double next = now + speed * dt;
            deflection[k] = (goal - now) * (goal - next) <= 0.0 ? goal : next;
         }
      }

      double goal = Math.max(0.0, Math.min(Math.PI / 3, this.speedbrakeCommand));
      this.speedbrake = this.speedbrake + Math.max((-Math.PI / 6) * dt, Math.min((Math.PI / 6) * dt, goal - this.speedbrake));
      this.aero.speedbrake = this.speedbrake;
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
