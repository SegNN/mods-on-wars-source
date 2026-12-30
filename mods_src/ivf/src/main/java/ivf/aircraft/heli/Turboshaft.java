package ivf.aircraft.heli;

import ivf.aircraft.FuelFeed;

public final class Turboshaft {
   private final TurboshaftData data;
   private final int index;
   private double ng;
   private double gasPower;
   private double fuelFlow;
   private double torque;
   private Turboshaft.Phase phase = Turboshaft.Phase.OFF;

   Turboshaft(TurboshaftData data, int index) {
      this.data = data;
      this.index = index;
   }

   void update(double dt, EngineLever lever, double demand, double lapse, double speed, double omega0, FuelFeed feed) {
      lapse = this.data.lapse(lapse);
      switch (this.phase) {
         case FAILED:
         default:
            break;
         case FLAMED_OUT:
            if (lever == EngineLever.OFF) {
               this.phase = Turboshaft.Phase.OFF;
            }
            break;
         case OFF:
            if (lever != EngineLever.OFF) {
               this.phase = Turboshaft.Phase.STARTING;
            }
            break;
         case STARTING:
            if (lever == EngineLever.OFF) {
               this.phase = Turboshaft.Phase.OFF;
            } else {
               this.ng = Math.min(this.data.idleNg(), this.ng + this.data.startRate() * dt);
               if (this.ng >= this.data.idleNg() - 1.0E-9) {
                  this.phase = Turboshaft.Phase.RUNNING;
               }
            }
            break;
         case RUNNING:
            if (lever == EngineLever.OFF) {
               this.phase = Turboshaft.Phase.OFF;
            } else {
               double target = lever == EngineLever.IDLE ? this.data.idleNg() : Math.max(this.data.idleNg(), Math.min(this.data.maxNg(), demand));
               double rate = (target - this.ng) / this.data.lag();
               this.ng = this.ng + Math.max(-this.data.deceleration(), Math.min(this.data.acceleration(), rate)) * dt;
            }
      }

      boolean lit = this.phase == Turboshaft.Phase.RUNNING || this.phase == Turboshaft.Phase.STARTING && this.ng > this.data.lightOff();
      if (!lit) {
         this.ng = this.ng - this.ng / this.data.rundown() * dt;
         this.gasPower = 0.0;
         this.fuelFlow = 0.0;
         this.torque = 0.0;
      } else {
         this.gasPower = this.data.gasPower(this.ng) * lapse;
         this.fuelFlow = this.data.fuelBase() * lapse + this.data.fuelPerPower() * this.gasPower / this.data.intermediate();
         double wanted = this.fuelFlow * dt;
         if (feed.draw(this.index, wanted) < wanted * 0.999) {
            this.phase = Turboshaft.Phase.FLAMED_OUT;
            this.gasPower = 0.0;
            this.fuelFlow = 0.0;
            this.torque = 0.0;
         } else {
            this.torque = this.gasPower * Math.max(0.0, 2.0 - speed) / omega0;
         }
      }
   }

   public void fail() {
      this.phase = Turboshaft.Phase.FAILED;
      this.gasPower = 0.0;
      this.fuelFlow = 0.0;
      this.torque = 0.0;
   }

   void restore(Turboshaft.Phase phase, double ngFraction) {
      if (this.phase != Turboshaft.Phase.FAILED) {
         this.phase = phase;
         this.ng = Math.max(0.0, Math.min(this.data.maxNg(), Double.isFinite(ngFraction) ? ngFraction : 0.0));
         if (phase == Turboshaft.Phase.RUNNING) {
            this.ng = Math.max(this.data.idleNg(), this.ng);
         }

         if (phase == Turboshaft.Phase.FAILED) {
            this.fail();
         }
      }
   }

   void setRunning(double ngFraction) {
      if (this.phase != Turboshaft.Phase.FAILED) {
         this.phase = Turboshaft.Phase.RUNNING;
         this.ng = Math.max(this.data.idleNg(), Math.min(this.data.maxNg(), ngFraction));
      }
   }

   public Turboshaft.Phase phase() {
      return this.phase;
   }

   public boolean running() {
      return this.phase == Turboshaft.Phase.RUNNING;
   }

   public double ng() {
      return this.ng;
   }

   public double power(double speed) {
      return this.gasPower * Math.max(0.0, speed * (2.0 - speed));
   }

   public double torque() {
      return this.torque;
   }

   public double fuelFlow() {
      return this.fuelFlow;
   }

   public double torqueFraction(double omega0) {
      return this.torque * omega0 / this.data.intermediate();
   }

   public TurboshaftData data() {
      return this.data;
   }

   public static enum Phase {
      OFF,
      STARTING,
      RUNNING,
      FLAMED_OUT,
      FAILED;
   }
}
