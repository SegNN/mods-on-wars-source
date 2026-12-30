package ivf.humvee;

import ivf.physics.ballistics.ArmorBallistics;

public final class BulletRules {
   public static final int DOOR_BREAK_BULLETS = 6;
   public static final int TYRE_BURST_DAMAGE = 80;
   public static final int WHEEL_BREAK_DAMAGE = 200;
   public static final int PANEL_HIT_POINTS = 42;
   public static final int GUN_HIT_POINTS = 150;
   public static final int TURRET_HIT_POINTS = 250;
   public static final int ENGINE_HIT_POINTS = 220;
   public static final int TRANSMISSION_HIT_POINTS = 220;
   public static final int FUEL_HIT_POINTS = 110;
   public static final int AMMO_HIT_POINTS = 260;
   public static final double MEDIUM_DAMAGE = 15.0;
   public static final double HEAVY_DAMAGE = 30.0;
   public static final double ANTI_MATERIEL_DAMAGE = 50.0;
   public static final double HEAVY_HIT_DAMAGE = 30.0;
   public static final double FLAT_TYRE_ROLLING = 0.15;
   public static final double SEPARATION_JOULES = 600.0;
   public static final double SOFT_PANEL_MM = 3.0;
   public static final double SOFT_SKIN = 0.4;
   public static final double SOFT_MODULE = 1.5;
   public static final double SOFT_HULL = 0.35;
   public static final int SOFT_LAYERS = 3;
   public static final double BULLET_SPEED = 800.0;

   public static double flatDrag(double curbMass, int flat, int wheels) {
      return wheels > 0 && flat > 0 ? 0.15 * curbMass * 9.80665 * Math.min(flat, wheels) / wheels : 0.0;
   }

   public static double kitShare(ArmorBallistics.Material material, double steelMm) {
      return material == ArmorBallistics.Material.WOOD && steelMm < 8.0 ? 0.85 : (material == ArmorBallistics.Material.WOOD ? 0.65 : 0.75);
   }

   public static float softHullDamage(double damage) {
      return Double.isFinite(damage) && !(damage <= 0.0) ? Math.max(hullDamage(damage), (float)(damage * 0.35)) : 0.0F;
   }

   private BulletRules() {
   }

   public static int wheelDamage(double damage) {
      return Double.isFinite(damage) && !(damage <= 0.0) ? Math.max(1, (int)Math.round(damage)) : 0;
   }

   public static int limit(HumveeDamage.Part part) {
      if (part.wheel()) {
         return 200;
      } else if (part.panel()) {
         return 42;
      } else {
         return switch (part) {
            case GUN -> 150;
            case TURRET -> 250;
            case ENGINE -> 220;
            case TRANSMISSION -> 220;
            case FUEL -> 110;
            case AMMO -> 260;
            default -> 0;
         };
      }
   }

   public static int count(HumveeDamage.Part part, double damage) {
      return count(part, damage, false);
   }

   public static int count(HumveeDamage.Part part, double damage, boolean armoured) {
      int limit = limit(part);
      if (limit != 0 && Double.isFinite(damage) && !(damage <= 0.0)) {
         BulletRules.Tier tier = BulletRules.Tier.of(damage);
         if (tier == BulletRules.Tier.ANTI_MATERIEL) {
            return (!armoured || !part.panel()) && part != HumveeDamage.Part.AMMO ? limit : (limit + 1) / 2;
         } else {
            boolean internal = part.internal();
            boolean weapon = part == HumveeDamage.Part.GUN || part == HumveeDamage.Part.TURRET;

            double factor = switch (tier) {
               case MEDIUM -> 1.5;
               case HEAVY -> internal ? 2.5 : (weapon ? 2.0 : 3.0);
               default -> 1.0;
            };
            double points = damage * factor;
            if (armoured && part.panel()) {
               points /= 3.0;
            }

            return Math.max(1, (int)Math.round(points));
         }
      } else {
         return 0;
      }
   }

   public static float hullDamage(double damage) {
      return Double.isFinite(damage) && !(damage < 30.0) ? (float)(damage < 50.0 ? (damage - 30.0) * 0.5 : damage * 0.5) : 0.0F;
   }

   public static ArmorBallistics.Projectile projectile(double damage) {
      double d = Math.max(1.0, Math.min(400.0, Double.isFinite(damage) ? damage : 1.0));
      return new ArmorBallistics.Projectile(Math.max(0.002, 2.0 * d * 220.0 / 640000.0), 5.0 + d * 0.1, 800.0, 2.0 + d * 0.4, ArmorBallistics.Kind.KINETIC);
   }

   public static boolean gunBullet(String namespace, String path) {
      return "tacz".equals(namespace) && path != null && path.startsWith("bullet");
   }

   public static enum Effect {
      NONE,
      BURST,
      BROKEN;
   }

   public static enum Tier {
      LIGHT,
      MEDIUM,
      HEAVY,
      ANTI_MATERIEL;

      public static BulletRules.Tier of(double damage) {
         return Double.isFinite(damage) && !(damage < 15.0) ? (damage < 30.0 ? MEDIUM : (damage < 50.0 ? HEAVY : ANTI_MATERIEL)) : LIGHT;
      }

      public int layers() {
         return switch (this) {
            case LIGHT, MEDIUM -> 1;
            case HEAVY -> 2;
            case ANTI_MATERIEL -> 4;
         };
      }
   }
}
