package ivf.aircraft.heli;

import ivf.aircraft.FuelFeed;

public final class Drivetrain {
   private final RotorData rotor;
   private final TailRotorData tail;
   private final DrivetrainData data;
   private final TurboshaftData engineData;
   private final Turboshaft[] engines;
   private double omega;
   private double integral;
   private double load;
   private double held = Double.NaN;
   private double shaftTorque;
   private double omegaDot;
   private double enginePower;
   private double requiredPower;
   private double loadTorque;

   Drivetrain(HelicopterData helicopter) {
      this.rotor = helicopter.rotor();
      this.tail = helicopter.tail();
      this.data = helicopter.drivetrain();
      this.engineData = helicopter.engine();
      this.engines = new Turboshaft[helicopter.engines()];

      for (int i = 0; i < this.engines.length; i++) {
         this.engines[i] = new Turboshaft(this.engineData, i);
      }
   }

   void step(double dt, double mainTorque, double tailTorque, HelicopterControls c, double lapse, FuelFeed feed) {
      double om0 = this.rotor.omega();
      double n = this.omega / om0;
      double ratio = this.tail.gearRatio();
      this.loadTorque = (mainTorque + ratio * tailTorque) / this.data.efficiency() + this.data.accessoryPower() / om0 * Math.min(1.0, n);
      this.requiredPower = this.loadTorque * this.omega;
      this.load = this.load + (this.requiredPower - this.load) * (1.0 - Math.exp(-dt / this.data.loadLag()));
      int flying = 0;

      for (int i = 0; i < this.engines.length; i++) {
         if (this.engines[i].running() && c.lever(i) == EngineLever.FLY) {
            flying++;
         }
      }

      double total = this.engineData.intermediate() * this.engines.length;
      double each = Double.NaN;
      if (c.governor() && flying > 0) {
         double reference = om0 * (1.0 - this.data.droop() * Math.max(0.0, this.load) / total);
         double error = (reference - this.omega) / om0;
         boolean allIn = flying == this.engines.length;
         double limit = Math.min(
            (allIn ? this.engineData.intermediate() : this.engineData.contingency()) * lapse,
            (allIn ? this.data.transmissionLimit() : this.data.oneEngineLimit()) / flying
         );
         double demand = (this.load + (this.data.governorGain() * error + this.integral) * total) / flying;
         boolean high = demand >= limit;
         boolean low = demand <= 0.0;
         if ((!high || !(error > 0.0)) && (!low || !(error < 0.0))) {
            this.integral = Math.max(-0.5, Math.min(0.5, this.integral + this.data.governorIntegral() * error * dt));
         }

         each = Math.max(0.0, Math.min(limit, demand));
      } else {
         this.integral = 0.0;
      }

      double torque = 0.0;
      double power = 0.0;
      double shaft = Math.max(0.3, n * (2.0 - n));

      for (int ix = 0; ix < this.engines.length; ix++) {
         EngineLever lever = c.lever(ix);
         double stop = this.engineData.idleNg() + c.throttle(ix) * (this.engineData.maxNg() - this.engineData.idleNg());
         double demandNg;
         if (!Double.isNaN(each)) {
            demandNg = Math.min(stop, this.engineData.speedFor(each / shaft / Math.max(0.001, lapse)));
         } else {
            demandNg = stop;
         }

         this.engines[ix].update(dt, lever, demandNg, lapse, n, om0, feed);
         torque += this.engines[ix].torque();
         power += this.engines[ix].power(n);
      }

      this.enginePower = power;
      double inertia = this.rotor.polarInertia() + this.tail.polarInertia() * ratio * ratio;
      if (!Double.isNaN(this.held)) {
         this.omega = this.held * om0;
         this.omegaDot = 0.0;
      } else {
         double free = this.omega + (torque - this.loadTorque) / inertia * dt;
         double grip = c.rotorBrake() * this.data.brakeTorque() / inertia * dt;
         double next;
         if (free > grip) {
            next = free - grip;
         } else if (free < -grip) {
            next = Math.max(0.0, free + grip);
         } else {
            next = 0.0;
         }

         this.omegaDot = (next - this.omega) / dt;
         this.omega = next;
      }

      this.shaftTorque = mainTorque + this.rotor.polarInertia() * this.omegaDot;
   }

   void startFlying(double ng) {
      for (Turboshaft e : this.engines) {
         e.setRunning(ng);
      }

      this.omega = this.rotor.omega();
      this.integral = 0.0;
      this.load = 0.0;
   }

   void hold(double fraction) {
      this.held = fraction;
      if (!Double.isNaN(fraction)) {
         this.omega = fraction * this.rotor.omega();
      }
   }

   void setOmega(double omega) {
      this.omega = omega;
   }

   public double omega() {
      return this.omega;
   }

   public double omegaDot() {
      return this.omegaDot;
   }

   public double shaftTorque() {
      return this.shaftTorque;
   }

   public double enginePower() {
      return this.enginePower;
   }

   public double requiredPower() {
      return this.requiredPower;
   }

   public Turboshaft engine(int index) {
      return this.engines[index];
   }

   public int engines() {
      return this.engines.length;
   }

   public double torqueFraction() {
      double t = 0.0;

      for (Turboshaft e : this.engines) {
         t += e.torque();
      }

      return t * this.rotor.omega() / this.data.transmissionLimit();
   }
}
