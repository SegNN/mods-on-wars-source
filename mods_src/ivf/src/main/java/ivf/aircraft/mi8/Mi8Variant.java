package ivf.aircraft.mi8;

import ivf.physics.math.Vec3;
import java.util.List;

public enum Mi8Variant {
   AMT("mi8", "ivf:objmodels/mi8/mi8.obj", List.of(), 0.0),
   AMTSH("mi8amtsh", "ivf:objmodels/mi8/mi8sh.obj", Mi8Points.PYLONS, 220.0);

   public final String id;
   public final String model;
   private final List<Vec3> pylons;
   public final double outriggerMass;

   private Mi8Variant(String id, String model, List<Vec3> pylons, double outriggerMass) {
      this.id = id;
      this.model = model;
      this.pylons = pylons;
      this.outriggerMass = outriggerMass;
   }

   public List<Vec3> pylons() {
      return this.pylons;
   }

   public int stations() {
      return this.pylons.size();
   }

   public static Mi8Variant of(int ordinal) {
      Mi8Variant[] all = values();
      return ordinal >= 0 && ordinal < all.length ? all[ordinal] : AMT;
   }

   public static Mi8Variant byId(String id) {
      for (Mi8Variant v : values()) {
         if (v.id.equals(id)) {
            return v;
         }
      }

      return AMT;
   }
}
