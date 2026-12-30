package ivf.forge.vehicle;

import java.util.List;
import java.util.function.Function;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class LooseTracks {
   public static Function<AABB, List<VoxelShape>> near;

   private LooseTracks() {
   }

   public static Vec3 clip(Entity entity, Vec3 moved) {
      Function<AABB, List<VoxelShape>> near = LooseTracks.near;
      if (near != null && entity instanceof Player player && player.isLocalPlayer() && !player.isPassenger() && !player.noPhysics) {
         double step = entity.getStepHeight();
         AABB box = entity.getBoundingBox();
         List<VoxelShape> shapes = near.apply(box.expandTowards(moved).expandTowards(0.0, step, 0.0).inflate(0.001));
         if (shapes.isEmpty()) {
            return moved;
         } else {
            Level level = entity.level();
            Vec3 flat = Entity.collideBoundingBox(entity, moved, box, level, shapes);
            boolean aside = flat.x != moved.x || flat.z != moved.z;
            if (aside && (entity.onGround() || moved.y < 0.0 && flat.y != moved.y)) {
               Vec3 up = Entity.collideBoundingBox(entity, new Vec3(moved.x, step, moved.z), box, level, shapes);
               Vec3 lift = Entity.collideBoundingBox(entity, new Vec3(0.0, step, 0.0), box.expandTowards(moved.x, 0.0, moved.z), level, shapes);
               if (lift.y < step) {
                  Vec3 over = Entity.collideBoundingBox(entity, new Vec3(moved.x, 0.0, moved.z), box.move(lift), level, shapes).add(lift);
                  if (over.horizontalDistanceSqr() > up.horizontalDistanceSqr()) {
                     up = over;
                  }
               }

               return up.horizontalDistanceSqr() > flat.horizontalDistanceSqr()
                  ? up.add(Entity.collideBoundingBox(entity, new Vec3(0.0, -up.y + moved.y, 0.0), box.move(up), level, shapes))
                  : flat;
            } else {
               return flat;
            }
         }
      } else {
         return moved;
      }
   }
}
