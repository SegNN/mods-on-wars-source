package ivf.humvee;

import ivf.physics.math.Vec3;

public final class GlassPanes {
   public static final int LEFT = 0;
   public static final int RIGHT = 1;
   public static final int FRONT = 2;
   public static final int REAR = 3;
   public static final int COUNT = 4;
   public static final int SHIFT = 27;
   public static final int MASK = 2013265920;
   public static final int PLAIN_HIT_POINTS = 24;
   public static final int ARMOURED_HIT_POINTS = 300;

   private GlassPanes() {
   }

   public static int bit(int pane) {
      return 1 << 27 + pane;
   }

   public static String name(int pane) {
      return switch (pane) {
         case 0 -> "left";
         case 1 -> "right";
         case 2 -> "front";
         default -> "rear";
      };
   }

   public static int paneOf(Vec3 local, Vec3 normal) {
      double nx = Math.abs(normal.x());
      double nz = Math.abs(normal.z());
      if (nx >= nz) {
         return local.x() > 0.0 ? 0 : 1;
      } else {
         return normal.z() > 0.0 ? 2 : 3;
      }
   }

   public static int points(double damage, boolean armoured) {
      if (Double.isFinite(damage) && !(damage <= 0.0)) {
         BulletRules.Tier tier = BulletRules.Tier.of(damage);
         if (tier == BulletRules.Tier.ANTI_MATERIEL) {
            return armoured ? 150 : 24;
         } else {
            double factor = tier == BulletRules.Tier.HEAVY ? 3.0 : (tier == BulletRules.Tier.MEDIUM ? 1.5 : 1.0);
            return Math.max(1, (int)Math.round(damage * factor));
         }
      } else {
         return 0;
      }
   }
}
