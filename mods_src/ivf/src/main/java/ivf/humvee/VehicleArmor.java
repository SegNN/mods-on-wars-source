package ivf.humvee;

public final class VehicleArmor {
   public static final double HUMVEE_MM = 8.0;
   public static final double HUMVEE_LOWER_MM = 6.0;
   public static final double UP_ARMOURED_MM = 14.0;
   public static final double UP_ARMOURED_LOWER_MM = 10.0;
   public static final double PLAIN_GLASS_MM = 12.0;
   public static final double BALLISTIC_GLASS_MM = 140.0;
   public static final double KINETIC_POINTS_PER_KJ = 10.0;
   public static final double KINETIC_FREE_KJ = 1.0;
   public static final double KINETIC_MAX_POINTS = 200.0;
   public static final double HEAT_POINTS_PER_MM = 1.0;
   public static final double BURST_INSIDE_POINTS = 30.0;

   private VehicleArmor() {
   }

   public static double humvee(boolean armoured, boolean lower) {
      return armoured ? (lower ? 10.0 : 14.0) : (lower ? 6.0 : 8.0);
   }

   public static double humveeGlass(boolean armoured) {
      return armoured ? 140.0 : 12.0;
   }

   public static double glassMm(HumveeVariant variant) {
      CubeVehicle c = variant.cube();
      return c != null ? c.glassMm() : humveeGlass(variant.armored());
   }

   public static double hullScale(HumveeVariant variant) {
      CubeVehicle c = variant.cube();
      return c != null ? c.hullScale() : 1.0;
   }

   public static double kineticPoints(double joules) {
      return Double.isFinite(joules) && !(joules <= 0.0) ? Math.min(200.0, 1.0 + Math.max(0.0, joules / 1000.0 - 1.0) * 10.0) : 0.0;
   }

   public static double heatPoints(double remainingMm) {
      return Double.isFinite(remainingMm) && !(remainingMm <= 0.0) ? remainingMm * 1.0 : 0.0;
   }
}
