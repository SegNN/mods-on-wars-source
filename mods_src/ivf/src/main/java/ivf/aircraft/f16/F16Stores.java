package ivf.aircraft.f16;

import ivf.aircraft.stores.StoreType;
import ivf.physics.math.Vec3;
import java.util.List;
import java.util.Set;

public final class F16Stores {
   public static final StoreType AIM9M = new StoreType(
      "f16_aim9m",
      "AIM-9M Sidewinder",
      StoreType.Kind.AIR_TO_AIR,
      null,
      null,
      0.0,
      1,
      87.0,
      0.0,
      2.87,
      0.127,
      0.9,
      0.64,
      0.2,
      at(-0.09, 0.44),
      at(0.0, 0.0),
      true,
      "87.0 kg, L 2.87, D 0.127 m: USAF Weapons File 2003 ch. 1-3 (S12); rear wing span 0.64 m (US Navy fact file); chord estimate [О]"
   );
   public static final StoreType AIM120C = new StoreType(
      "f16_aim120c",
      "AIM-120C AMRAAM",
      StoreType.Kind.AIR_TO_AIR,
      null,
      null,
      0.0,
      1,
      161.5,
      0.0,
      3.66,
      0.178,
      0.9,
      0.45,
      0.2,
      at(0.08, 0.24),
      at(0.0, 0.0),
      true,
      "161.5 kg (C-5/6/7, US Navy fact file, S18; 156.5 kg A/B, S12 1-8), L 3.66, D 0.178 m (S12); clipped-wing span 0.45 m and chord estimates [О]"
   );
   public static final StoreType MK82 = new StoreType(
      "f16_mk82",
      "Mk 82 LDGP",
      StoreType.Kind.BOMB,
      null,
      null,
      0.0,
      1,
      227.7,
      0.0,
      2.37,
      0.274,
      0.55,
      0.38,
      0.22,
      at(-0.205, -0.479),
      at(-0.205, -0.479),
      true,
      "227.7 kg (502 lb), L 2.37 m with fuze, D 0.274 m: S12 ch. 4-16; conical fin span and the boat-tail ratio estimates [О]"
   );
   public static final StoreType GBU12 = new StoreType(
      "f16_gbu12",
      "GBU-12 Paveway II",
      StoreType.Kind.BOMB,
      null,
      null,
      0.0,
      1,
      275.2,
      0.0,
      3.33,
      0.273,
      0.55,
      0.6,
      0.3,
      at(-0.211, -0.015),
      at(-0.211, -0.015),
      true,
      "275.2 kg (606.7 lb), L 3.33 m, D 0.273 m: S12 ch. 5-8; the airfoil group's folded span on the pylon estimate [О]"
   );
   public static final StoreType TANK370 = new StoreType(
      "f16_tank370",
      "370 gal drop tank",
      StoreType.Kind.DROP_TANK,
      null,
      null,
      220.0,
      0,
      0.0,
      1400.0,
      4.75,
      0.68,
      0.25,
      0.0,
      0.0,
      at(-0.43, 0.0),
      at(-0.43, 0.0),
      true,
      "1400 l (370 US gal); empty about 320 kg with its pylon (S19, unchecked) less A's 100 kg wing pylon; L, D estimates [О]"
   );
   public static final StoreType TANK300 = new StoreType(
      "f16_tank300",
      "300 gal centreline tank",
      StoreType.Kind.DROP_TANK,
      null,
      null,
      230.0,
      0,
      0.0,
      1136.0,
      4.6,
      0.6,
      0.25,
      0.0,
      0.0,
      at(-0.38, 0.0),
      at(-0.38, 0.0),
      true,
      "1136 l (300 US gal); empty about 230 kg with its centreline pylon (S19, unchecked); L, D estimates [О]"
   );
   public static final List<StoreType> ALL = List.of(AIM9M, AIM120C, MK82, GBU12, TANK370, TANK300);
   private static final Set<Integer> OWN_RAIL = Set.of(3, 4, 6, 7);
   public static final double LAU_129 = 40.8;
   private static final String OWN = "ivf:objmodels/f16/stores/";
   private static final String SHEET = "ivf:textures/aircraft/stores_all.png";

   private F16Stores() {
   }

   private static Vec3 at(double y, double z) {
      return new Vec3(0.0, y, z);
   }

   public static StoreType byId(String id) {
      for (StoreType t : ALL) {
         if (t.id().equals(id)) {
            return t;
         }
      }

      return null;
   }

   public static boolean accepts(int station, StoreType type) {
      if (type != null && ALL.contains(type)) {
         return switch (station) {
            case 1, 2, 8, 9 -> type.kind() == StoreType.Kind.AIR_TO_AIR;
            case 3, 7 -> type.kind() == StoreType.Kind.AIR_TO_AIR || type.kind() == StoreType.Kind.BOMB;
            case 4, 6 -> type.kind() == StoreType.Kind.AIR_TO_AIR || type.kind() == StoreType.Kind.BOMB || type == TANK370;
            case 5 -> type == TANK300;
            default -> false;
         };
      } else {
         return false;
      }
   }

   public static double launcherMass(int station, StoreType type) {
      return type != null && type.kind() == StoreType.Kind.AIR_TO_AIR && OWN_RAIL.contains(station) ? 40.8 : 0.0;
   }

   public static double launcherDragArea(int station, StoreType type) {
      if (launcherMass(station, type) <= 0.0) {
         return 0.0;
      } else {
         double l = 2.62;
         double h = 0.15;
         double t = 0.1;
         double tc = t / l;
         return 0.007 * (1.0 + 2.0 * tc + 60.0 * tc * tc * tc * tc) * l * h + 0.139 * h * t;
      }
   }

   public static double machFactor(double mach) {
      if (!(mach > 0.8)) {
         return 1.0;
      } else if (mach < 1.05) {
         double x = (mach - 0.8) / 0.25;
         return 1.0 + 1.5 * x * x * (3.0 - 2.0 * x);
      } else {
         return Math.max(1.8, 2.5 - 0.5 * (mach - 1.05));
      }
   }

   public static F16Stores.Drawn model(StoreType type, int station) {
      if (type != AIM9M) {
         if (type == AIM120C) {
            return new F16Stores.Drawn("ivf:objmodels/f16/stores/aim120.obj", "ivf:textures/aircraft/stores_all.png", true);
         } else if (type == MK82) {
            return new F16Stores.Drawn("ivf:objmodels/f16/stores/mk82.obj", "ivf:textures/aircraft/stores_all.png", false);
         } else if (type == GBU12) {
            return new F16Stores.Drawn("ivf:objmodels/f16/stores/gbu12.obj", "ivf:textures/aircraft/stores_all.png", false);
         } else if (type == TANK370) {
            return new F16Stores.Drawn("ivf:objmodels/f16/stores/tank370.obj", "ivf:textures/aircraft/stores_all.png", false);
         } else {
            return type == TANK300 ? new F16Stores.Drawn("ivf:objmodels/f16/stores/tank300.obj", "ivf:textures/aircraft/stores_all.png", false) : null;
         }
      } else {
         return new F16Stores.Drawn(
            "ivf:objmodels/f16/stores/" + (station != 1 && station != 9 ? "aim9" : "aim9_tip") + ".obj", "ivf:textures/aircraft/stores_all.png", true
         );
      }
   }

   public static String label(StoreType type) {
      if (type == AIM9M) {
         return "AIM-9M";
      } else if (type == AIM120C) {
         return "AIM-120C";
      } else if (type == MK82) {
         return "MK-82";
      } else if (type == GBU12) {
         return "GBU-12";
      } else if (type == TANK370) {
         return "370 TK";
      } else if (type == TANK300) {
         return "300 TK";
      } else {
         return type == null ? "" : type.id();
      }
   }

   public record Drawn(String model, String texture, boolean mirror) {
   }
}
