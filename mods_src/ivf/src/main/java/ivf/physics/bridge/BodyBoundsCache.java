package ivf.physics.bridge;

import ivf.physics.body.BodyDefinition;
import ivf.physics.body.BodyState;
import ivf.physics.math.Mat3;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;

public final class BodyBoundsCache {
   private BodyDefinition definition;
   private Vec3 center;
   private Vec3 half;
   private Vec3 position;
   private Quat rotation;
   private CollisionBox bounds;

   public CollisionBox get(BodyDefinition current, BodyState pose) {
      if (this.definition != current) {
         CollisionBox local = CollisionBox.of(current, new BodyState(Vec3.ZERO, Quat.IDENTITY, Vec3.ZERO, Vec3.ZERO, Vec3.ZERO, false));
         this.definition = current;
         this.center = local.center();
         this.half = local.halfExtents();
         this.bounds = null;
      }

      if (this.bounds != null && pose.position().equals(this.position) && pose.rotation().equals(this.rotation)) {
         return this.bounds;
      } else {
         this.position = pose.position();
         this.rotation = pose.rotation();
         Mat3 r = this.rotation.matrix();
         Vec3 extent = new Vec3(
            Math.abs(r.xx()) * this.half.x() + Math.abs(r.xy()) * this.half.y() + Math.abs(r.xz()) * this.half.z(),
            Math.abs(r.yx()) * this.half.x() + Math.abs(r.yy()) * this.half.y() + Math.abs(r.yz()) * this.half.z(),
            Math.abs(r.zx()) * this.half.x() + Math.abs(r.zy()) * this.half.y() + Math.abs(r.zz()) * this.half.z()
         );
         double margin = Math.max(1.0E-7, Math.max(Math.ulp(this.position.x()), Math.max(Math.ulp(this.position.y()), Math.ulp(this.position.z()))) * 2.0);
         this.bounds = CollisionBox.centered(pose.worldPoint(this.center), extent).expanded(margin);
         return this.bounds;
      }
   }
}
