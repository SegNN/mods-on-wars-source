package ivf.forge;

import ivf.physics.bridge.CollisionBox;
import ivf.physics.math.Vec3;
import net.minecraft.world.phys.AABB;

public final class ForgeGeometry {
   private ForgeGeometry() {
   }

   public static Vec3 physics(net.minecraft.world.phys.Vec3 v) {
      return new Vec3(v.x, v.y, v.z);
   }

   public static net.minecraft.world.phys.Vec3 minecraft(Vec3 v) {
      return new net.minecraft.world.phys.Vec3(v.x(), v.y(), v.z());
   }

   public static CollisionBox physics(AABB b) {
      return new CollisionBox(new Vec3(b.minX, b.minY, b.minZ), new Vec3(b.maxX, b.maxY, b.maxZ));
   }

   public static AABB minecraft(CollisionBox b) {
      return new AABB(b.minimum().x(), b.minimum().y(), b.minimum().z(), b.maximum().x(), b.maximum().y(), b.maximum().z());
   }
}
