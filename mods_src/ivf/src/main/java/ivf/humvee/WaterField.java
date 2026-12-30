package ivf.humvee;

import ivf.physics.vehicle.WaterSurface;

public interface WaterField extends WaterSurface {
   WaterField NONE = (x, z, bottom) -> Double.NaN;

   static WaterField lake(double level) {
      return (x, z, bottom) -> level;
   }
}
