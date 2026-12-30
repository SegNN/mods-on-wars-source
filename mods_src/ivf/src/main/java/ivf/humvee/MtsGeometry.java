package ivf.humvee;

import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;

final class MtsGeometry {
   private MtsGeometry() {
   }

   static MtsGeometry.Solid box(String mesh, String id, double cx, double cy, double cz, double hx, double hy, double hz) {
      return new MtsGeometry.Solid(mesh, id, new Vec3(cx, cy, cz), new Vec3(hx, hy, hz));
   }

   record SeatSite(Vec3 anchor, Vec3 drawPos, Vec3 scale, boolean visible) {
   }

   record Solid(String mesh, String id, Vec3 center, Vec3 half) {
      Quat rotation() {
         return Quat.IDENTITY;
      }

      CubeVehicleBuilder.Cube cube() {
         return new CubeVehicleBuilder.Cube(this.mesh, this.id, this.center, this.half, this.rotation());
      }
   }

   record Wheel(String id, Vec3 hub, double radius, double width) {
   }
}
