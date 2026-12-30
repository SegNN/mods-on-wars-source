package ivf.forge.vehicle;

import ivf.humvee.VehicleKit;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public interface Kitted {
   String kitKey();

   int kitMask();

   void setKits(Collection<VehicleKit> var1);

   default List<VehicleKit> kits() {
      return VehicleKit.fromMask(this.kitMask());
   }

   default List<VehicleKit> fittingKits() {
      return VehicleKit.forFamily(this.kitKey());
   }

   static int fittingMask(String key, Collection<VehicleKit> kits) {
      List<VehicleKit> fitting = VehicleKit.forFamily(key);
      ArrayList<VehicleKit> taken = new ArrayList<>();
      int mask = 0;

      for (VehicleKit kit : kits) {
         if (fitting.contains(kit) && !taken.contains(kit) && kit.slotTakenBy(taken).isEmpty() && kit.clashWith(key, taken).isEmpty()) {
            taken.add(kit);
            mask |= kit.bit();
         }
      }

      return mask;
   }
}
