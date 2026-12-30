package ivf.physics.vehicle;

import ivf.physics.math.Vec3;

public interface WaterSurface {
   double surface(double var1, double var3, double var5);

   default Vec3 flow(double x, double z) {
      return Vec3.ZERO;
   }
}
