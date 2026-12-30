package ivf.aircraft.mi8;

import ivf.aircraft.stores.StoreCatalog;
import ivf.aircraft.stores.StoreType;
import ivf.physics.math.Vec3;
import java.util.List;
import java.util.Map;

public final class Mi8Stores {
   public static final StoreType UPK_23_250 = new StoreType(
      "mi8_upk23_250",
      "УПК-23-250 (ГШ-23Л, 250 патронов)",
      StoreType.Kind.GUN_POD,
      "upk23",
      null,
      136.75,
      250,
      0.325,
      0.0,
      3.0,
      0.43,
      1.0,
      0.0,
      0.0,
      new Vec3(0.0, -0.14, 0.497),
      new Vec3(0.0, -0.14, 0.497),
      true,
      "218 kg loaded, 250 rounds: ru.wikipedia (S1); length, diameter: estimates"
   );
   public static final List<StoreType> OWN = List.of(UPK_23_250);
   public static final List<StoreType> ACCEPTED = List.of(
      StoreCatalog.B_8M1, StoreCatalog.B_13L, UPK_23_250, StoreCatalog.SPPU_22, StoreCatalog.FAB_250, StoreCatalog.FAB_500
   );
   public static final Map<String, Mi8Stores.Drawn> DRAWN = Map.of(
      StoreCatalog.B_8M1.id(),
      new Mi8Stores.Drawn("b8v20", new Vec3(0.0, -0.277, 0.198), 1.187),
      StoreCatalog.FAB_500.id(),
      new Mi8Stores.Drawn("fab500", new Vec3(0.0, -0.22, 0.21), 1.326),
      UPK_23_250.id(),
      new Mi8Stores.Drawn("upk23", new Vec3(0.0, -0.14, 0.497), 1.493)
   );

   private Mi8Stores() {
   }

   public static StoreType byId(String id) {
      for (StoreType t : ACCEPTED) {
         if (t.id().equals(id)) {
            return t;
         }
      }

      return null;
   }

   public static Vec3 centre(StoreType type, int rounds, double fuel) {
      Mi8Stores.Drawn d = DRAWN.get(type.id());
      return d != null ? d.centre() : type.center(rounds, fuel);
   }

   public static Vec3 front(StoreType type) {
      Mi8Stores.Drawn d = DRAWN.get(type.id());
      return d != null ? new Vec3(0.0, d.centre().y(), d.front()) : type.hang().add(new Vec3(0.0, 0.0, type.length() / 2.0));
   }

   public record Drawn(String mesh, Vec3 centre, double front) {
   }
}
