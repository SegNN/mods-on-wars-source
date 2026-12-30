package ivf.humvee;

import ivf.physics.ballistics.ArmorBallistics;

public final class ModuleRules {
   public static final double LIGHT_SMOKE_INTEGRITY = 0.8;
   public static final double HEAVY_SMOKE_INTEGRITY = 0.45;
   public static final double ENGINE_FIRE_PETROL = 0.45;
   public static final double ENGINE_FIRE_DIESEL = 0.2;
   public static final int ENGINE_FIRE_TICKS = 60;
   public static final int FUEL_FIRE_TICKS = 100;
   public static final double FUEL_LEAK_SHARE = 0.08;
   public static final int COOK_OFF_TICKS = 80;
   public static final int COOK_OFF_BLASTS = 4;
   public static final double COOK_OFF_FIREBALL_TANK = 8.5;
   public static final double COOK_OFF_FIREBALL_IFV = 6.0;
   public static final double COOK_OFF_FIREBALL_CANNON = 4.5;
   public static final double COOK_OFF_FIREBALL_WHEELED = 3.5;
   public static final double COOK_OFF_VENTED = 0.55;
   public static final double COOK_OFF_FIREBALL_MLRS = 12.0;
   public static final double STOWAGE_HIT_SHARE = 0.5;
   public static final double TURRET_TOSS_BLAST = 0.3;
   public static final double SPALL_RADIUS = 0.9;
   public static final double SPALL_RANGE = 3.5;
   public static final double CONTACT_STANDOFF = 0.6;

   private ModuleRules() {
   }

   public static int engineSmoke(double integrity, boolean broken) {
      if (!broken && integrity >= 0.45) {
         return integrity < 0.8 ? 1 : 0;
      } else {
         return 2;
      }
   }

   public static double enginePower(double integrity, boolean broken) {
      if (broken || !Double.isFinite(integrity) || integrity <= 0.0) {
         return 0.0;
      } else {
         return integrity >= 0.8 ? 1.0 : 0.35 + 0.65 * integrity / 0.8;
      }
   }

   public static boolean petrol(HumveeVariant variant) {
      return switch (variant) {
         case BRDM2, PITBIKE, QUAD, SCOUT, MERC230, FORDMUSTANG69, TOYOTA, UAZ469, UAZ452, VAZ2107, PAZ3205, GAZELLE, SUBURBAN -> true;
         default -> false;
      };
   }

   public static double fuelFireChance(ArmorBallistics.Kind kind, boolean petrol) {
      if (kind != ArmorBallistics.Kind.HEAT && kind != ArmorBallistics.Kind.EXPLOSIVE) {
         return petrol ? 0.3 : 0.08;
      } else {
         return 0.6;
      }
   }

   public static double cookOffChance(ArmorBallistics.Kind kind, double remainingJoules, double remainingMm) {
      if (kind == ArmorBallistics.Kind.HEAT) {
         return remainingMm > 20.0 ? 0.85 : 0.5;
      } else if (kind == ArmorBallistics.Kind.EXPLOSIVE) {
         return 0.5;
      } else {
         double kj = Math.max(0.0, Double.isFinite(remainingJoules) ? remainingJoules : 0.0) / 1000.0;
         if (kj < 0.5) {
            return 0.0;
         } else if (kj >= 100.0) {
            return 0.7;
         } else {
            return kj >= 10.0 ? 0.3 + 0.4 * (kj - 10.0) / 90.0 : 0.05 + 0.25 * (kj - 0.5) / 9.5;
         }
      }
   }

   public static double cookOffFireball(boolean tracked, boolean tank, boolean cannon, boolean vented) {
      double radius = tracked ? (tank ? 8.5 : 6.0) : (cannon ? 4.5 : 3.5);
      return vented ? radius * 0.55 : radius;
   }

   public static float cookOffBurstDamage(boolean vented) {
      return vented ? 0.0F : 6.0F;
   }

   public static float destroyedCrewDamage(boolean cookOff, boolean vented) {
      return cookOff ? (vented ? 5 : 45) : 30.0F;
   }

   public static double turretShare(ArmorBallistics.Projectile p, boolean through) {
      boolean heavy = p.massKg() > 1.0 || p.kind() == ArmorBallistics.Kind.HEAT && p.penetrationMm() >= 300.0;
      if (!through) {
         return !heavy ? 0.0 : (p.kind() == ArmorBallistics.Kind.EXPLOSIVE ? 0.15 : (p.kind() == ArmorBallistics.Kind.HEAT ? 0.05 : 0.1));
      } else if (heavy) {
         return p.kind() == ArmorBallistics.Kind.EXPLOSIVE ? 0.8 : (p.kind() == ArmorBallistics.Kind.HEAT ? 0.3 : 0.4);
      } else {
         double d = p.diameterMm();
         return d >= 30.0 ? 0.15 : (d >= 20.0 ? 0.12 : (d >= 14.0 ? 0.04 : (d >= 10.0 ? 0.02 : (d >= 7.0 ? 0.01 : 0.0))));
      }
   }

   public static double gunShare(ArmorBallistics.Projectile p) {
      if (!(p.massKg() > 1.0) && p.kind() != ArmorBallistics.Kind.HEAT) {
         double d = p.diameterMm();
         return d >= 20.0 ? 0.25 : (d >= 10.0 ? 0.02 : 0.0);
      } else {
         return Double.NaN;
      }
   }

   public static boolean enclosedTurret(HumveeVariant variant) {
      return variant == HumveeVariant.BRDM2 || variant == HumveeVariant.BTR80UP || variant == HumveeVariant.BTR80A;
   }

   public static double turretTossChance(ArmorBallistics.Kind kind, double remainingJoules, double remainingMm) {
      if (kind == ArmorBallistics.Kind.HEAT) {
         return remainingMm > 200.0 ? 0.5 : (remainingMm > 20.0 ? 0.35 : 0.15);
      } else if (kind == ArmorBallistics.Kind.EXPLOSIVE) {
         return 0.3;
      } else {
         double kj = Double.isFinite(remainingJoules) ? remainingJoules / 1000.0 : 0.0;
         return kj >= 1000.0 ? 0.6 : (kj >= 100.0 ? 0.35 : (kj >= 10.0 ? 0.15 : 0.05));
      }
   }

   public static float spallDamage(ArmorBallistics.Kind kind, double remainingJoules, double remainingMm, double distance) {
      if (!(distance < 0.9)) {
         return 0.0F;
      } else {
         double base = kind == ArmorBallistics.Kind.HEAT
            ? Math.max(6.0, Math.min(20.0, remainingMm / 25.0))
            : Math.max(0.0, Math.min(14.0, Math.max(0.0, remainingJoules) / 1000.0 * 1.1));
         return base < 0.5 ? 0.0F : (float)(base * (1.0 - Math.max(0.0, distance) / 0.9));
      }
   }

   public static float directDamage(double damage, double keptEnergyShare) {
      return damage > 0.0 && keptEnergyShare > 0.0 ? (float)(damage * Math.min(1.5, keptEnergyShare)) : 0.0F;
   }

   public static double contactBreachMm(double power) {
      return power > 0.0 ? 3.2 * Math.pow(power, 1.5) : 0.0;
   }

   public static double blastCentreJoules(double power) {
      return power > 0.0 ? (14.0 * power + 1.0) * 1200.0 : 0.0;
   }

   public static double blastReach(double power) {
      return 2.0 * Math.max(0.0, power);
   }

   public static double blastHullPoints(double power, double standoff, double plateMm) {
      if (power > 0.0 && standoff <= 0.6) {
         double breach = contactBreachMm(power);
         double strength = Math.pow(power, 1.5);
         double plate = Math.max(0.0, Double.isFinite(plateMm) ? plateMm : 0.0);
         return plate < breach ? 60.0 * strength * (1.0 - 0.5 * plate / breach) : 6.0 * strength * breach / plate;
      } else {
         return 0.0;
      }
   }

   public static boolean breaches(double power, double plateMm) {
      return plateMm < contactBreachMm(power);
   }

   public static double insideHullPoints(double power) {
      return power > 0.0 ? 60.0 * Math.pow(power, 1.5) : 0.0;
   }

   public static float insideCrewDamage(double power, double distance) {
      if (!(power > 0.0)) {
         return 0.0F;
      } else {
         double reach = 2.0 * power;
         double share = 1.0 - Math.max(0.0, distance) / reach;
         return share <= 0.0 ? 0.0F : (float)((14.0 * power + 1.0) * share);
      }
   }
}
