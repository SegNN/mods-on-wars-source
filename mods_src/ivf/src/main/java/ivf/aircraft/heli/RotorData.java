package ivf.aircraft.heli;

import ivf.physics.math.Vec3;
import java.util.Objects;

public record RotorData(
   int blades,
   double radius,
   double chord,
   double rootCutout,
   double twist,
   double tipLoss,
   double flapInertia,
   double polarInertia,
   double flapFrequency,
   double omega,
   boolean clockwise,
   Vec3 hub,
   double shaftTilt,
   double collectiveMin,
   double collectiveMax,
   double cyclicPitchMax,
   double cyclicRollMax,
   double controlPhase,
   double inducedFactor,
   Airfoil airfoil
) {
   public RotorData(
      int blades,
      double radius,
      double chord,
      double rootCutout,
      double twist,
      double tipLoss,
      double flapInertia,
      double polarInertia,
      double flapFrequency,
      double omega,
      boolean clockwise,
      Vec3 hub,
      double shaftTilt,
      double collectiveMin,
      double collectiveMax,
      double cyclicPitchMax,
      double cyclicRollMax,
      double controlPhase,
      double inducedFactor,
      Airfoil airfoil
   ) {
      Objects.requireNonNull(hub);
      Objects.requireNonNull(airfoil);
      if (blades >= 2
         && !(radius <= 0.0)
         && !(chord <= 0.0)
         && !(rootCutout < 0.0)
         && !(rootCutout >= tipLoss * radius)
         && !(flapInertia <= 0.0)
         && !(polarInertia <= 0.0)
         && !(flapFrequency < 1.0)
         && !(omega <= 0.0)) {
         this.blades = blades;
         this.radius = radius;
         this.chord = chord;
         this.rootCutout = rootCutout;
         this.twist = twist;
         this.tipLoss = tipLoss;
         this.flapInertia = flapInertia;
         this.polarInertia = polarInertia;
         this.flapFrequency = flapFrequency;
         this.omega = omega;
         this.clockwise = clockwise;
         this.hub = hub;
         this.shaftTilt = shaftTilt;
         this.collectiveMin = collectiveMin;
         this.collectiveMax = collectiveMax;
         this.cyclicPitchMax = cyclicPitchMax;
         this.cyclicRollMax = cyclicRollMax;
         this.controlPhase = controlPhase;
         this.inducedFactor = inducedFactor;
         this.airfoil = airfoil;
      } else {
         throw new IllegalArgumentException("rotor data");
      }
   }

   public double discArea() {
      return Math.PI * this.radius * this.radius;
   }

   public double solidity() {
      return this.blades * this.chord / (Math.PI * this.radius);
   }

   public double tipSpeed() {
      return this.omega * this.radius;
   }

   public double lockNumber(double rho) {
      return rho * this.airfoil.liftSlope() * this.chord * Math.pow(this.radius, 4.0) / this.flapInertia;
   }

   public double flapSpring() {
      return (this.flapFrequency * this.flapFrequency - 1.0) * this.flapInertia * this.omega * this.omega;
   }

   public double naturalPhase(double rho) {
      double b = this.tipLoss * this.radius;
      double d = 0.5 * rho * this.airfoil.liftSlope() * this.chord * this.omega * this.omega * (Math.pow(b, 4.0) - Math.pow(this.rootCutout, 4.0)) / 4.0;
      return Math.atan2(this.flapSpring(), d);
   }

   public RotorData shifted(Vec3 offset) {
      return new RotorData(
         this.blades,
         this.radius,
         this.chord,
         this.rootCutout,
         this.twist,
         this.tipLoss,
         this.flapInertia,
         this.polarInertia,
         this.flapFrequency,
         this.omega,
         this.clockwise,
         this.hub.add(offset),
         this.shaftTilt,
         this.collectiveMin,
         this.collectiveMax,
         this.cyclicPitchMax,
         this.cyclicRollMax,
         this.controlPhase,
         this.inducedFactor,
         this.airfoil
      );
   }
}
