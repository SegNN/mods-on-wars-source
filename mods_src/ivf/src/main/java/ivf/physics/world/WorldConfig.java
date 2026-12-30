package ivf.physics.world;

import ivf.physics.math.Vec3;

public record WorldConfig(
   double fixedStep,
   Vec3 gravity,
   boolean sleeping,
   int velocityIterations,
   int positionIterations,
   double maxSweptDistance,
   int maxMicrosteps,
   double maxAngularAdvance,
   double contactMatchDistance
) {
   public WorldConfig(
      double fixedStep,
      Vec3 gravity,
      boolean sleeping,
      int velocityIterations,
      int positionIterations,
      double maxSweptDistance,
      int maxMicrosteps,
      double maxAngularAdvance
   ) {
      this(fixedStep, gravity, sleeping, velocityIterations, positionIterations, maxSweptDistance, maxMicrosteps, maxAngularAdvance, 0.01);
   }

   public WorldConfig(
      double fixedStep, Vec3 gravity, boolean sleeping, int velocityIterations, int positionIterations, double maxSweptDistance, int maxMicrosteps
   ) {
      this(fixedStep, gravity, sleeping, velocityIterations, positionIterations, maxSweptDistance, maxMicrosteps, 0.03);
   }

   public WorldConfig(
      double fixedStep,
      Vec3 gravity,
      boolean sleeping,
      int velocityIterations,
      int positionIterations,
      double maxSweptDistance,
      int maxMicrosteps,
      double maxAngularAdvance,
      double contactMatchDistance
   ) {
      if (Double.isFinite(fixedStep)
         && !(fixedStep <= 0.0)
         && !(fixedStep > 0.05)
         && gravity != null
         && velocityIterations >= 1
         && positionIterations >= 1
         && Double.isFinite(maxSweptDistance)
         && !(maxSweptDistance <= 0.0)
         && maxMicrosteps >= 1
         && Double.isFinite(maxAngularAdvance)
         && !(maxAngularAdvance <= 0.0)
         && !(maxAngularAdvance > 0.5)
         && Double.isFinite(contactMatchDistance)
         && !(contactMatchDistance <= 0.0)
         && !(contactMatchDistance > 0.1)) {
         this.fixedStep = fixedStep;
         this.gravity = gravity;
         this.sleeping = sleeping;
         this.velocityIterations = velocityIterations;
         this.positionIterations = positionIterations;
         this.maxSweptDistance = maxSweptDistance;
         this.maxMicrosteps = maxMicrosteps;
         this.maxAngularAdvance = maxAngularAdvance;
         this.contactMatchDistance = contactMatchDistance;
      } else {
         throw new IllegalArgumentException("World config");
      }
   }

   public static WorldConfig defaults() {
      return new WorldConfig(0.008333333333333333, new Vec3(0.0, -9.80665, 0.0), false, 48, 16, 0.005, 4096);
   }

   public WorldConfig withMaxAngularAdvance(double value) {
      return new WorldConfig(
         this.fixedStep,
         this.gravity,
         this.sleeping,
         this.velocityIterations,
         this.positionIterations,
         this.maxSweptDistance,
         this.maxMicrosteps,
         value,
         this.contactMatchDistance
      );
   }

   public WorldConfig withContactMatchDistance(double value) {
      return new WorldConfig(
         this.fixedStep,
         this.gravity,
         this.sleeping,
         this.velocityIterations,
         this.positionIterations,
         this.maxSweptDistance,
         this.maxMicrosteps,
         this.maxAngularAdvance,
         value
      );
   }

   public static WorldConfig vehicle() {
      return defaults()
         .withMaxSweptDistance(0.3)
         .withMaxAngularAdvance(0.4)
         .withSolverIterations(24, 12)
         .withContactMatchDistance(0.09)
         .withSleeping(true)
         .withMaxMicrosteps(512);
   }

   public WorldConfig withMaxMicrosteps(int value) {
      return new WorldConfig(
         this.fixedStep,
         this.gravity,
         this.sleeping,
         this.velocityIterations,
         this.positionIterations,
         this.maxSweptDistance,
         value,
         this.maxAngularAdvance,
         this.contactMatchDistance
      );
   }

   public WorldConfig withSleeping(boolean value) {
      return new WorldConfig(
         this.fixedStep,
         this.gravity,
         value,
         this.velocityIterations,
         this.positionIterations,
         this.maxSweptDistance,
         this.maxMicrosteps,
         this.maxAngularAdvance,
         this.contactMatchDistance
      );
   }

   public WorldConfig withSolverIterations(int velocity, int position) {
      return new WorldConfig(
         this.fixedStep,
         this.gravity,
         this.sleeping,
         velocity,
         position,
         this.maxSweptDistance,
         this.maxMicrosteps,
         this.maxAngularAdvance,
         this.contactMatchDistance
      );
   }

   public WorldConfig withGravity(Vec3 value) {
      return new WorldConfig(
         this.fixedStep,
         value,
         this.sleeping,
         this.velocityIterations,
         this.positionIterations,
         this.maxSweptDistance,
         this.maxMicrosteps,
         this.maxAngularAdvance,
         this.contactMatchDistance
      );
   }

   public WorldConfig withMaxSweptDistance(double value) {
      return new WorldConfig(
         this.fixedStep,
         this.gravity,
         this.sleeping,
         this.velocityIterations,
         this.positionIterations,
         value,
         this.maxMicrosteps,
         this.maxAngularAdvance,
         this.contactMatchDistance
      );
   }
}
