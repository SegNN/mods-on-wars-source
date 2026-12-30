package ivf.aircraft.heli;

import ivf.physics.math.Vec3;
import java.util.Objects;

public record TailRotorData(
   int blades,
   double radius,
   double chord,
   double twist,
   double tipLoss,
   double gearRatio,
   Vec3 hub,
   Vec3 thrustAxis,
   double pitchMin,
   double pitchMax,
   double liftSlope,
   double cd0,
   double cd2,
   double maxLoading,
   double inducedFactor,
   double polarInertia,
   double finBlockage
) {
   public TailRotorData(
      int blades,
      double radius,
      double chord,
      double twist,
      double tipLoss,
      double gearRatio,
      Vec3 hub,
      Vec3 thrustAxis,
      double pitchMin,
      double pitchMax,
      double liftSlope,
      double cd0,
      double cd2,
      double maxLoading,
      double inducedFactor,
      double polarInertia,
      double finBlockage
   ) {
      Objects.requireNonNull(hub);
      Objects.requireNonNull(thrustAxis);
      if (Math.abs(thrustAxis.length() - 1.0) > 1.0E-6) {
         throw new IllegalArgumentException("thrust axis must be a unit vector");
      } else if (blades >= 2 && !(radius <= 0.0) && !(chord <= 0.0) && !(gearRatio <= 0.0) && !(pitchMax <= pitchMin)) {
         this.blades = blades;
         this.radius = radius;
         this.chord = chord;
         this.twist = twist;
         this.tipLoss = tipLoss;
         this.gearRatio = gearRatio;
         this.hub = hub;
         this.thrustAxis = thrustAxis;
         this.pitchMin = pitchMin;
         this.pitchMax = pitchMax;
         this.liftSlope = liftSlope;
         this.cd0 = cd0;
         this.cd2 = cd2;
         this.maxLoading = maxLoading;
         this.inducedFactor = inducedFactor;
         this.polarInertia = polarInertia;
         this.finBlockage = finBlockage;
      } else {
         throw new IllegalArgumentException("tail rotor data");
      }
   }

   public double discArea() {
      return Math.PI * this.radius * this.radius;
   }

   public double solidity() {
      return this.blades * this.chord / (Math.PI * this.radius);
   }

   public TailRotorData shifted(Vec3 offset) {
      return new TailRotorData(
         this.blades,
         this.radius,
         this.chord,
         this.twist,
         this.tipLoss,
         this.gearRatio,
         this.hub.add(offset),
         this.thrustAxis,
         this.pitchMin,
         this.pitchMax,
         this.liftSlope,
         this.cd0,
         this.cd2,
         this.maxLoading,
         this.inducedFactor,
         this.polarInertia,
         this.finBlockage
      );
   }
}
