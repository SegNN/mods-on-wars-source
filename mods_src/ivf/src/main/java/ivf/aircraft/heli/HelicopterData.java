package ivf.aircraft.heli;

import ivf.physics.math.Vec3;
import java.util.List;
import java.util.Objects;

public record HelicopterData(
   String name,
   RotorData rotor,
   TailRotorData tail,
   TurboshaftData engine,
   int engines,
   DrivetrainData drivetrain,
   FuselageData fuselage,
   List<LiftingSurface> surfaces,
   double emptyMass,
   double maxTakeoffMass,
   Vec3 emptyInertia,
   Vec3 payloadRadius,
   double airspeedScale
) {
   public HelicopterData(
      String name,
      RotorData rotor,
      TailRotorData tail,
      TurboshaftData engine,
      int engines,
      DrivetrainData drivetrain,
      FuselageData fuselage,
      List<LiftingSurface> surfaces,
      double emptyMass,
      double maxTakeoffMass,
      Vec3 emptyInertia,
      Vec3 payloadRadius,
      double airspeedScale
   ) {
      Objects.requireNonNull(rotor);
      Objects.requireNonNull(tail);
      Objects.requireNonNull(engine);
      Objects.requireNonNull(drivetrain);
      Objects.requireNonNull(fuselage);
      surfaces = List.copyOf(surfaces);
      if (engines >= 1 && engines <= 2 && !(emptyMass <= 0.0) && !(maxTakeoffMass < emptyMass) && !(airspeedScale <= 0.0)) {
         this.name = name;
         this.rotor = rotor;
         this.tail = tail;
         this.engine = engine;
         this.engines = engines;
         this.drivetrain = drivetrain;
         this.fuselage = fuselage;
         this.surfaces = surfaces;
         this.emptyMass = emptyMass;
         this.maxTakeoffMass = maxTakeoffMass;
         this.emptyInertia = emptyInertia;
         this.payloadRadius = payloadRadius;
         this.airspeedScale = airspeedScale;
      } else {
         throw new IllegalArgumentException("helicopter data");
      }
   }

   public Vec3 inertia(double mass) {
      double m = Math.max(0.0, mass - this.emptyMass);
      return new Vec3(
         this.emptyInertia.x() + m * this.payloadRadius.x() * this.payloadRadius.x(),
         this.emptyInertia.y() + m * this.payloadRadius.y() * this.payloadRadius.y(),
         this.emptyInertia.z() + m * this.payloadRadius.z() * this.payloadRadius.z()
      );
   }

   public HelicopterData shifted(Vec3 offset) {
      return new HelicopterData(
         this.name,
         this.rotor.shifted(offset),
         this.tail.shifted(offset),
         this.engine,
         this.engines,
         this.drivetrain,
         this.fuselage.shifted(offset),
         this.surfaces.stream().map(s -> s.shifted(offset)).toList(),
         this.emptyMass,
         this.maxTakeoffMass,
         this.emptyInertia,
         this.payloadRadius,
         this.airspeedScale
      );
   }

   public HelicopterData withAirspeedScale(double k) {
      return new HelicopterData(
         this.name,
         this.rotor,
         this.tail,
         this.engine,
         this.engines,
         this.drivetrain,
         this.fuselage,
         this.surfaces,
         this.emptyMass,
         this.maxTakeoffMass,
         this.emptyInertia,
         this.payloadRadius,
         k
      );
   }
}
