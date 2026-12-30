package ivf.aircraft.stores;

import ivf.aircraft.weapons.Blast;
import ivf.aircraft.weapons.IrSeeker;
import ivf.aircraft.weapons.ReleaseMode;
import ivf.aircraft.weapons.Rocket;
import ivf.physics.ballistics.ArmorBallistics;
import ivf.physics.math.Vec3;
import java.util.ArrayList;
import java.util.List;

public final class Su25Armament {
   public static final Blast FAB_250 = new Blast(60.0, 28.0, 700.0, 9.0, 600000.0, 500.0, 30.0, 1.0);
   public static final Blast FAB_500 = new Blast(80.0, 38.0, 1000.0, 13.0, 1200000.0, 700.0, 42.0, 1.5);
   public static final Blast S8 = new Blast(
      40.0, 7.0, 320.0, 2.5, 60000.0, 180.0, 7.0, 0.3, new ArmorBallistics.Projectile(0.12, 80.0, 5000.0, 300.0, ArmorBallistics.Kind.HEAT)
   );
   public static final Blast S13 = new Blast(65.0, 13.0, 480.0, 4.5, 200000.0, 320.0, 13.0, 0.55);
   public static final Blast S24 = new Blast(80.0, 22.0, 650.0, 7.5, 450000.0, 450.0, 24.0, 0.9);
   public static final Blast S25 = new Blast(100.0, 26.0, 800.0, 9.0, 600000.0, 500.0, 28.0, 1.1);
   public static final Blast KH25 = new Blast(55.0, 18.0, 850.0, 6.0, 450000.0, 450.0, 18.0, 0.8);
   public static final Blast KH29 = new Blast(75.0, 30.0, 1150.0, 11.0, 1000000.0, 600.0, 32.0, 1.3);
   public static final Blast R60 = new Blast(24.0, 6.0, 90.0, 2.0, 30000.0, 55.0, 5.0, 0.3);
   public static final Blast R73 = new Blast(30.0, 8.0, 140.0, 3.0, 40000.0, 80.0, 6.0, 0.4);
   public static final Rocket S8_FLIGHT = new Rocket(40.0, 860.0, 0.69, 2.7E-4, 0.0, 12.0, 0.0, 0.15, 0.006);
   public static final Rocket S13_FLIGHT = new Rocket(40.0, 455.0, 1.1, 1.1E-4, 0.0, 12.0, 0.0, 0.15, 0.005);
   public static final Rocket S24_FLIGHT = new Rocket(35.0, 350.0, 1.1, 8.0E-5, 0.0, 12.0, 0.0, 0.2, 0.004);
   public static final Rocket S25_FLIGHT = new Rocket(35.0, 266.0, 2.0, 8.0E-5, 0.0, 12.0, 0.0, 0.2, 0.004);
   public static final Rocket KH25_FLIGHT = new Rocket(30.0, 110.0, 3.5, 6.0E-5, 0.6, 22.0, 0.0, 0.4, 0.0, 16.0);
   public static final Rocket KH29_FLIGHT = new Rocket(30.0, 90.0, 4.0, 5.5E-5, 0.45, 26.0, 0.0, 0.4, 0.0, 12.0);
   public static final Rocket R60_FLIGHT = new Rocket(40.0, 260.0, 2.0, 1.3E-4, 1.6, 12.0, 4.0, 0.35, 0.0, 35.0);
   public static final Rocket R73_FLIGHT = new Rocket(40.0, 240.0, 3.0, 1.1E-4, 2.2, 15.0, 5.0, 0.35, 0.0, 45.0);
   public static final IrSeeker R60_SEEKER = new IrSeeker(1.1111111111111111E-7, Math.toRadians(2.5), Math.toRadians(30.0), 35.0, 1.0);
   public static final IrSeeker R73_SEEKER = new IrSeeker(8.16326530612245E-8, Math.toRadians(1.5), Math.toRadians(60.0), 45.0, 0.15);
   public static final double GROUND_LOCK_RANGE = 4000.0;
   public static final double AIR_LOCK_RANGE = 3000.0;
   public static final double AIR_LOCK_CONE = Math.toRadians(12.0);
   public static final double AIR_TRACK_CONE = Math.toRadians(45.0);
   public static final double AIR_TRACK_RANGE = 1.3;
   public static final int GUN_ROUNDS = 250;
   public static final double GUN_RATE = 1.25;
   public static final double GUN_SPEED = 870.0;
   public static final double GUN_RECOIL = 550.0;
   public static final Vec3 GUN_AXIS = Vec3.Z;
   public static final double POD_RATE = 1.0;
   public static final double POD_SPEED = 715.0;
   public static final double POD_RECOIL = 250.0;
   public static final int RIPPLE_TICKS = 2;

   private Su25Armament() {
   }

   public static Su25Armament.Use use(StoreType type) {
      return switch (type.kind()) {
         case BOMB -> type.id().startsWith("kab") ? Su25Armament.Use.GUIDED_BOMB : Su25Armament.Use.BOMB;
         case ROCKET_POD, ROCKET -> Su25Armament.Use.ROCKET;
         case MISSILE -> Su25Armament.Use.GUIDED_GROUND;
         case AIR_TO_AIR -> Su25Armament.Use.GUIDED_AIR;
         case GUN_POD -> Su25Armament.Use.GUN_POD;
         case DROP_TANK -> Su25Armament.Use.DROP_TANK;
      };
   }

   public static boolean guided(StoreType type) {
      Su25Armament.Use u = use(type);
      return u == Su25Armament.Use.GUIDED_BOMB || u == Su25Armament.Use.GUIDED_GROUND || u == Su25Armament.Use.GUIDED_AIR;
   }

   public static String label(StoreType type) {
      String var1 = type.id();

      return switch (var1) {
         case "fab250" -> "FAB-250";
         case "fab500" -> "FAB-500";
         case "kab500kr" -> "KAB-500Kr";
         case "kab500l" -> "KAB-500L";
         case "kab500s" -> "KAB-500S";
         case "b8m1" -> "B-8M1";
         case "b13l" -> "B-13L";
         case "s24b" -> "S-24B";
         case "s25of" -> "S-25OF";
         case "kh25ml" -> "Kh-25ML";
         case "kh29l" -> "Kh-29L";
         case "kh29t" -> "Kh-29T";
         case "kh38mt" -> "Kh-38MT";
         case "r60m" -> "R-60M";
         case "r73" -> "R-73";
         case "r27r" -> "R-27R";
         case "r27t" -> "R-27T";
         case "sppu22" -> "SPPU-22";
         case "ptb800" -> "PTB-800";
         default -> type.id();
      };
   }

   public static Blast blast(StoreType type) {
      String var1 = type.id();

      return switch (var1) {
         case "fab250" -> FAB_250;
         case "fab500", "kab500kr", "kab500l", "kab500s" -> FAB_500;
         case "b8m1" -> S8;
         case "b13l" -> S13;
         case "s24b" -> S24;
         case "s25of" -> S25;
         case "kh25ml" -> KH25;
         case "kh29l", "kh29t", "kh38mt" -> KH29;
         case "r60m" -> R60;
         case "r73", "r27r", "r27t" -> R73;
         default -> null;
      };
   }

   public static Rocket rocket(StoreType type) {
      String var1 = type.id();

      return switch (var1) {
         case "b8m1" -> S8_FLIGHT;
         case "b13l" -> S13_FLIGHT;
         case "s24b" -> S24_FLIGHT;
         case "s25of" -> S25_FLIGHT;
         case "kh25ml" -> KH25_FLIGHT;
         case "kh29l", "kh29t", "kh38mt" -> KH29_FLIGHT;
         case "r60m" -> R60_FLIGHT;
         case "r73", "r27r", "r27t" -> R73_FLIGHT;
         default -> null;
      };
   }

   public static IrSeeker seeker(StoreType type) {
      String var1 = type.id();

      return switch (var1) {
         case "r60m" -> R60_SEEKER;
         case "r73", "r27t" -> R73_SEEKER;
         default -> null;
      };
   }

   public static List<Integer> stations(Loadout loadout, StoreType type, ReleaseMode mode) {
      ArrayList<Integer> out = new ArrayList<>();
      if (mode == ReleaseMode.SALVO) {
         for (int i = 0; i < 10; i++) {
            if (ready(loadout.slot(i), type)) {
               out.add(i);
            }
         }

         return out;
      } else {
         int best = -1;
         int most = 0;

         for (int k = 0; k < 5; k++) {
            for (int ix : new int[]{k, 9 - k}) {
               Loadout.Slot s = loadout.slot(ix);
               if (ready(s, type) && s.rounds() > most) {
                  best = ix;
                  most = s.rounds();
               }
            }
         }

         if (best < 0) {
            for (int k = 0; k < 5 && best < 0; k++) {
               for (int ixx : new int[]{k, 9 - k}) {
                  if (ready(loadout.slot(ixx), type)) {
                     best = ixx;
                     break;
                  }
               }
            }

            if (best < 0) {
               return out;
            }
         }

         out.add(best);
         if (mode == ReleaseMode.PAIR) {
            int other = 9 - best;
            if (ready(loadout.slot(other), type)) {
               out.add(other);
            }
         }

         return out;
      }
   }

   public static boolean ready(Loadout.Slot slot, StoreType type) {
      return !slot.empty() && slot.type() == type && (slot.rounds() > 0 || type.kind() == StoreType.Kind.DROP_TANK);
   }

   public static List<StoreType> selectable(Loadout loadout) {
      ArrayList<StoreType> out = new ArrayList<>();

      for (int k = 0; k < 5; k++) {
         for (int i : new int[]{k, 9 - k}) {
            Loadout.Slot s = loadout.slot(i);
            if (!s.empty() && !out.contains(s.type())) {
               out.add(s.type());
            }
         }
      }

      return out;
   }

   public static int count(Loadout loadout, StoreType type) {
      int n = 0;

      for (Loadout.Slot s : loadout.slots()) {
         if (!s.empty() && s.type() == type) {
            n += type.kind() == StoreType.Kind.DROP_TANK ? 1 : s.rounds();
         }
      }

      return n;
   }

   public static enum Use {
      BOMB,
      GUIDED_BOMB,
      ROCKET,
      GUIDED_GROUND,
      GUIDED_AIR,
      GUN_POD,
      DROP_TANK;
   }
}
