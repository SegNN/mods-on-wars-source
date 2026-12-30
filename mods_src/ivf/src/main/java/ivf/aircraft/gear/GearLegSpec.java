package ivf.aircraft.gear;

import ivf.physics.math.Vec3;
import java.util.Objects;

public record GearLegSpec(
   String name,
   int side,
   Vec3 pivot,
   Vec3 retractAxis,
   double stowedAngle,
   Vec3 collar,
   Vec3 leverPivot,
   Vec3 wheel,
   double staticLever,
   double extendedLever,
   double compressedLever,
   OleoStrut oleo,
   double wheelRadius,
   double wheelHalfWidth,
   double tireStiffness,
   double tireDamping,
   double tireTravel,
   double strutMass,
   double forkMass,
   double leverMass,
   double wheelMass,
   double mudguardMass,
   double maxSteer,
   double brakeTorque,
   double dragArea,
   double actuatorStiffness,
   double actuatorDamping,
   double actuatorTorque
) {
   public GearLegSpec(
      String name,
      int side,
      Vec3 pivot,
      Vec3 retractAxis,
      double stowedAngle,
      Vec3 collar,
      Vec3 leverPivot,
      Vec3 wheel,
      double staticLever,
      double extendedLever,
      double compressedLever,
      OleoStrut oleo,
      double wheelRadius,
      double wheelHalfWidth,
      double tireStiffness,
      double tireDamping,
      double tireTravel,
      double strutMass,
      double forkMass,
      double leverMass,
      double wheelMass,
      double mudguardMass,
      double maxSteer,
      double brakeTorque,
      double dragArea,
      double actuatorStiffness,
      double actuatorDamping,
      double actuatorTorque
   ) {
      Objects.requireNonNull(name);
      Objects.requireNonNull(pivot);
      Objects.requireNonNull(retractAxis);
      Objects.requireNonNull(leverPivot);
      Objects.requireNonNull(wheel);
      Objects.requireNonNull(oleo);
      retractAxis = retractAxis.normalized();
      if (extendedLever > staticLever
         && staticLever > compressedLever
         && wheelRadius > 0.0
         && wheelHalfWidth > 0.0
         && tireStiffness > 0.0
         && tireTravel > 0.0
         && strutMass > 0.0
         && leverMass > 0.0
         && wheelMass > 0.0
         && stowedAngle > 0.0
         && stowedAngle < Math.PI
         && maxSteer >= 0.0
         && brakeTorque >= 0.0
         && dragArea >= 0.0
         && actuatorTorque > 0.0
         && maxSteer > 0.0 == (collar != null && forkMass > 0.0)) {
         this.name = name;
         this.side = side;
         this.pivot = pivot;
         this.retractAxis = retractAxis;
         this.stowedAngle = stowedAngle;
         this.collar = collar;
         this.leverPivot = leverPivot;
         this.wheel = wheel;
         this.staticLever = staticLever;
         this.extendedLever = extendedLever;
         this.compressedLever = compressedLever;
         this.oleo = oleo;
         this.wheelRadius = wheelRadius;
         this.wheelHalfWidth = wheelHalfWidth;
         this.tireStiffness = tireStiffness;
         this.tireDamping = tireDamping;
         this.tireTravel = tireTravel;
         this.strutMass = strutMass;
         this.forkMass = forkMass;
         this.leverMass = leverMass;
         this.wheelMass = wheelMass;
         this.mudguardMass = mudguardMass;
         this.maxSteer = maxSteer;
         this.brakeTorque = brakeTorque;
         this.dragArea = dragArea;
         this.actuatorStiffness = actuatorStiffness;
         this.actuatorDamping = actuatorDamping;
         this.actuatorTorque = actuatorTorque;
      } else {
         throw new IllegalArgumentException("Gear leg " + name);
      }
   }

   public boolean steerable() {
      return this.maxSteer > 0.0;
   }

   public double leverLength() {
      return Math.hypot(this.wheel.y() - this.leverPivot.y(), this.wheel.z() - this.leverPivot.z());
   }

   public double extendedAngle() {
      return this.staticLever - this.extendedLever;
   }

   public double compressedAngle() {
      return this.staticLever - this.compressedLever;
   }

   public double wheelTravel() {
      return this.leverLength() * (Math.sin(this.extendedLever) - Math.sin(this.compressedLever));
   }

   public double ratio() {
      return this.oleo.stroke() / this.wheelTravel();
   }

   public double stroke(double leverAngle) {
      return this.ratio() * this.leverLength() * (Math.sin(this.extendedLever) - Math.sin(this.staticLever - leverAngle));
   }

   public double strokePerAngle(double leverAngle) {
      return this.ratio() * this.leverLength() * Math.cos(this.staticLever - leverAngle);
   }

   public double strokeCurvature(double leverAngle) {
      return this.ratio() * this.leverLength() * Math.sin(this.staticLever - leverAngle);
   }

   public double wheelForce(double oleoForce) {
      return oleoForce * this.ratio();
   }

   public Vec3 hangPoint() {
      return this.pivot;
   }
}
