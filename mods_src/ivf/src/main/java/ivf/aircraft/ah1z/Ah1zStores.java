package ivf.aircraft.ah1z;

import ivf.aircraft.stores.StoreType;
import ivf.physics.math.Vec3;
import java.util.List;

public final class Ah1zStores {
   public static final StoreType HELLFIRE_X4 = new StoreType(
      "ah1z_hellfire_x4",
      "M299 + 4 AGM-114K Hellfire",
      StoreType.Kind.MISSILE,
      "4xpulon_hellfire",
      "missile_antitank_light",
      65.8,
      4,
      45.4,
      0.0,
      1.63,
      0.178,
      0.9,
      0.33,
      0.1,
      new Vec3(0.0, -0.34, 0.02),
      new Vec3(0.0, -0.08, 0.0),
      true,
      "AGM-114K, M299: Lockheed Martin"
   );
   public static final StoreType HELLFIRE_X2 = new StoreType(
      "ah1z_hellfire_x2",
      "M299 (2 rails) + 2 AGM-114K Hellfire",
      StoreType.Kind.MISSILE,
      "2xpulon_hellfire",
      "missile_antitank_light1",
      45.0,
      2,
      45.4,
      0.0,
      1.63,
      0.178,
      0.9,
      0.33,
      0.1,
      new Vec3(0.0, -0.14, 0.02),
      new Vec3(0.0, 0.12, 0.0),
      true,
      "AGM-114K: Lockheed Martin; two-rail launcher mass: estimate"
   );
   public static final StoreType AIM9 = new StoreType(
      "ah1z_aim9",
      "LAU-7 + AIM-9M Sidewinder",
      StoreType.Kind.AIR_TO_AIR,
      "aim9_pilon",
      "missile_antiair_light",
      36.0,
      1,
      85.3,
      0.0,
      2.87,
      0.127,
      0.9,
      0.63,
      0.2,
      new Vec3(-0.14, 0.0, 0.31),
      new Vec3(0.0, 0.0, 0.0),
      true,
      "AIM-9M: US Navy fact file; LAU-7 mass: estimate"
   );
   public static final List<StoreType> ALL = List.of(HELLFIRE_X4, HELLFIRE_X2, AIM9);

   private Ah1zStores() {
   }

   public static StoreType byId(String id) {
      for (StoreType t : ALL) {
         if (t.id().equals(id)) {
            return t;
         }
      }

      return null;
   }
}
