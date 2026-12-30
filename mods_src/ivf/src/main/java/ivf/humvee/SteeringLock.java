package ivf.humvee;

public record SteeringLock(
   String id,
   double realWheelbase,
   double realRadius,
   boolean curbToCurb,
   double wheelbase,
   double track,
   double tyreWidth,
   double outerRadius,
   double innerKnuckle,
   double outerKnuckle
) {
   public static final double MODEL_SCALE_WEIGHT = 1.0;
   public static final double MIN_KNUCKLE = 0.3;
   public static final double MAX_KNUCKLE = 0.8;

   public SteeringLock(
      String id,
      double realWheelbase,
      double realRadius,
      boolean curbToCurb,
      double wheelbase,
      double track,
      double tyreWidth,
      double outerRadius,
      double innerKnuckle,
      double outerKnuckle
   ) {
      if (realWheelbase > 0.0 && realRadius > 0.0 && wheelbase > 0.0 && track > 0.0 && tyreWidth >= 0.0) {
         this.id = id;
         this.realWheelbase = realWheelbase;
         this.realRadius = realRadius;
         this.curbToCurb = curbToCurb;
         this.wheelbase = wheelbase;
         this.track = track;
         this.tyreWidth = tyreWidth;
         this.outerRadius = outerRadius;
         this.innerKnuckle = innerKnuckle;
         this.outerKnuckle = outerKnuckle;
      } else {
         throw new IllegalArgumentException("Steering lock of " + id);
      }
   }

   public static SteeringLock of(String id, double realWheelbase, double realRadius, boolean curbToCurb, double wheelbase, double track, double tyreWidth) {
      double scaled = realRadius * Math.pow(wheelbase / realWheelbase, 1.0);
      double outer = curbToCurb ? scaled - tyreWidth / 2.0 : scaled;
      double inner = clamp(innerKnuckle(wheelbase, track, outer));
      double radius = outerRadius(wheelbase, track, inner);
      return new SteeringLock(id, realWheelbase, realRadius, curbToCurb, wheelbase, track, tyreWidth, radius, inner, outerKnuckle(wheelbase, track, inner));
   }

   private static double clamp(double angle) {
      return Math.max(0.3, Math.min(0.8, angle));
   }

   public static double innerKnuckle(double wheelbase, double track, double radius) {
      if (!(radius > wheelbase)) {
         return Math.PI / 2;
      } else {
         double across = Math.sqrt(radius * radius - wheelbase * wheelbase) - track;
         return across <= 1.0E-6 ? Math.PI / 2 : Math.atan(wheelbase / across);
      }
   }

   public static double outerRadius(double wheelbase, double track, double inner) {
      double across = wheelbase / Math.tan(inner) + track;
      return Math.sqrt(across * across + wheelbase * wheelbase);
   }

   public static double outerKnuckle(double wheelbase, double track, double inner) {
      return Math.atan(wheelbase / (wheelbase / Math.tan(inner) + track));
   }

   public double circleDiameter() {
      return 2.0 * this.outerRadius;
   }

   public double curbDiameter() {
      return 2.0 * this.outerRadius + this.tyreWidth;
   }

   public double centreAngle() {
      return Math.atan(this.wheelbase * Math.tan(this.innerKnuckle) / (this.wheelbase + this.track / 2.0 * Math.tan(this.innerKnuckle)));
   }
}
