package ivf.forge.vehicle;

import ivf.humvee.HumveeLivery;
import ivf.humvee.VehiclePaints;
import java.util.List;

public interface Paintable {
   String paintFamily();

   HumveeLivery livery();

   void setPaint(HumveeLivery var1);

   default List<VehiclePaints.Paint> paints() {
      return VehiclePaints.of(this.paintFamily());
   }
}
