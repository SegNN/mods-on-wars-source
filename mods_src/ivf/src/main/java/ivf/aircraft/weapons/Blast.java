package ivf.aircraft.weapons;

import ivf.physics.ballistics.ArmorBallistics;

public record Blast(
   double entityPoints,
   double entityRadius,
   double hullPoints,
   double vehicleRadius,
   double partJoules,
   double aircraftPoints,
   double aircraftRadius,
   double visualScale,
   ArmorBallistics.Projectile jet
) {
   public Blast(
      double entityPoints,
      double entityRadius,
      double hullPoints,
      double vehicleRadius,
      double partJoules,
      double aircraftPoints,
      double aircraftRadius,
      double visualScale
   ) {
      this(entityPoints, entityRadius, hullPoints, vehicleRadius, partJoules, aircraftPoints, aircraftRadius, visualScale, null);
   }

   public Blast(
      double entityPoints,
      double entityRadius,
      double hullPoints,
      double vehicleRadius,
      double partJoules,
      double aircraftPoints,
      double aircraftRadius,
      double visualScale,
      ArmorBallistics.Projectile jet
   ) {
      if (entityPoints > 0.0
         && entityRadius > 0.0
         && hullPoints > 0.0
         && vehicleRadius > 0.0
         && partJoules > 0.0
         && aircraftPoints > 0.0
         && aircraftRadius > 0.0
         && visualScale > 0.0) {
         if (jet != null && jet.kind() != ArmorBallistics.Kind.HEAT) {
            throw new IllegalArgumentException("Shaped-charge jet");
         } else {
            this.entityPoints = entityPoints;
            this.entityRadius = entityRadius;
            this.hullPoints = hullPoints;
            this.vehicleRadius = vehicleRadius;
            this.partJoules = partJoules;
            this.aircraftPoints = aircraftPoints;
            this.aircraftRadius = aircraftRadius;
            this.visualScale = visualScale;
            this.jet = jet;
         }
      } else {
         throw new IllegalArgumentException("Blast");
      }
   }

   public static double falloff(double d, double r) {
      if (!(d < r)) {
         return 0.0;
      } else {
         double s = 1.0 - Math.max(0.0, d) / r;
         return s * s;
      }
   }

   public static double buried(double depth) {
      return Math.max(0.3333333333333333, 1.0 - Math.max(0.0, depth) / 3.0);
   }

   public double reach() {
      return Math.max(this.entityRadius, Math.max(this.vehicleRadius, this.aircraftRadius));
   }
}
