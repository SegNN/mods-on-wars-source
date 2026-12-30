package ivf.humvee;

import ivf.physics.math.Vec3;

public final class EngineIntake {
   public static final double INGEST_DEPTH = 0.02;
   public static final double BOW_SHARE = 0.25;
   public static final double BOW_MAX = 0.35;
   public static final double MOUTH = 0.2;

   private EngineIntake() {
   }

   public static double submerged(double depth, double speed) {
      return !Double.isFinite(depth) ? 0.0 : Math.max(0.0, Math.min(1.0, (depth + bowWave(speed)) / 0.2 + 0.5));
   }

   public static EngineIntake.Mouth mouth(HumveeVariant v) {
      String var1 = v.family();

      return switch (var1) {
         case "bm21", "ural4320", "ural4320_s60" -> new EngineIntake.Mouth(3.0, -1.41, 2.49);
         case "kamaz4350" -> new EngineIntake.Mouth(3.5, -1.0, 1.35);
         case "m939" -> new EngineIntake.Mouth(3.45, 1.3, 1.0);
         case "himars" -> new EngineIntake.Mouth(3.55, 0.96, 2.09);
         case "humvee" -> new EngineIntake.Mouth(1.5, -0.5, 1.4);
         case "tigr" -> new EngineIntake.Mouth(1.6, -1.0, 1.4);
         case "scorpion" -> new EngineIntake.Mouth(2.9, -1.18, 0.9);
         case "maxxpro" -> new EngineIntake.Mouth(2.2, -1.0, 2.3);
         case "varta" -> new EngineIntake.Mouth(2.0, -1.0, 2.3);
         case "btr80" -> new EngineIntake.Mouth(2.4, 0.0, -4.3);
         case "brdm2" -> new EngineIntake.Mouth(2.3, 0.0, -2.8);
         case "toyota" -> new EngineIntake.Mouth(1.15, -0.75, 2.6);
         case "scout" -> new EngineIntake.Mouth(1.2, 0.0, 3.1);
         case "merc230" -> new EngineIntake.Mouth(1.0, 0.0, 3.6);
         case "fordmustang69" -> new EngineIntake.Mouth(1.25, 0.0, 3.3);
         case "quad" -> new EngineIntake.Mouth(0.9, 0.0, 0.3);
         case "pitbike" -> new EngineIntake.Mouth(0.75, 0.0, -0.3);
         default -> {
            Vec3 e = v.enginePoint();
            yield new EngineIntake.Mouth(Math.max(0.8, e.y() + v.rootGround()), e.x(), e.z());
         }
      };
   }

   public static double height(HumveeVariant v) {
      return mouth(v).height();
   }

   public static Vec3 point(HumveeVariant v) {
      EngineIntake.Mouth m = mouth(v);
      return new Vec3(m.x(), m.height() - v.rootGround(), m.z());
   }

   public static double bowWave(double speed) {
      double v = Math.abs(speed);
      return Double.isFinite(v) ? Math.min(0.35, 0.25 * v * v / 19.62) : 0.0;
   }

   public static boolean ingests(boolean turning, double depth, double speed) {
      return turning && Double.isFinite(depth) && depth + bowWave(speed) > 0.02;
   }

   public record Mouth(double height, double x, double z) {
   }
}
