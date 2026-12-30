package ivf.aircraft.preflight;

import ivf.aircraft.f16.F16Loadout;
import ivf.aircraft.f16.F16Points;
import ivf.aircraft.stores.Loadout;
import ivf.aircraft.stores.StoreType;

public final class F16StoresCategory {
   public static final double TANK_SHARE = 0.1;
   public static final double DEPARTURE_ALPHA = 19.0;
   public static final double CN_BETA_LOSS = 0.05;
   public static final double PYLON_G = 7.5;
   public static final double PYLON_ROLL = 210.0;
   public static final double PYLON_TIME = 0.3;
   public static final double WING_LEFT_AFTER = 0.8;

   private F16StoresCategory() {
   }

   public static boolean heavy(StoreType type, double fuel) {
      if (type == null) {
         return false;
      } else {
         return switch (type.kind()) {
            case BOMB -> true;
            case DROP_TANK -> fuel > 0.1 * type.fuelLitres() * 0.78;
            default -> false;
         };
      }
   }

   public static boolean catIII(F16Loadout loadout) {
      for (int i = 0; i < 9; i++) {
         Loadout.Slot s = loadout.slot(i);
         if (!s.empty() && heavy(s.type(), s.fuel())) {
            return true;
         }
      }

      return false;
   }

   public static int weakest(F16Loadout loadout) {
      int best = -1;
      double mass = 0.0;

      for (int i = 0; i < 9; i++) {
         Loadout.Slot s = loadout.slot(i);
         if (!s.empty() && F16Points.PYLONS.get(i).x() != 0.0 && heavy(s.type(), s.fuel())) {
            double m = loadout.stationMass(i);
            if (m > mass) {
               mass = m;
               best = i;
            }
         }
      }

      return best;
   }

   public static double yawStabilityLoss(boolean heavyLoad, boolean catIII, double alphaDeg) {
      return heavyLoad && !catIII ? 0.05 * Math.max(0.0, alphaDeg - 19.0) : 0.0;
   }

   public static final class Overstress {
      private double over;

      public boolean step(double dt, boolean heavyLoad, double loadFactor, double rollRateDeg) {
         if (!heavyLoad) {
            this.over = 0.0;
            return false;
         } else {
            if (!(loadFactor > 7.5) && !(Math.abs(rollRateDeg) > 210.0)) {
               this.over = Math.max(0.0, this.over - dt);
            } else {
               this.over += dt;
            }

            if (this.over >= 0.3) {
               this.over = 0.0;
               return true;
            } else {
               return false;
            }
         }
      }

      public double over() {
         return this.over;
      }
   }
}
