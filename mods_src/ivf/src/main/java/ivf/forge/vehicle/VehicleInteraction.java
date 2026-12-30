package ivf.forge.vehicle;

import ivf.forge.ForgeGeometry;
import ivf.humvee.HumveePicker;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public final class VehicleInteraction {
   public static final double VEHICLE_REACH = 8.0;
   static final double CLAIM_SLACK = 0.6;
   static final double CLAIM_COS = Math.cos(Math.toRadians(25.0));

   private VehicleInteraction() {
   }

   public static HumveePicker.SurfaceHit surface(HumveeEntity vehicle, Player player) {
      if (!vehicle.isRemoved() && player.level() == vehicle.level()) {
         double reach = player.getEntityReach();
         if (Double.isFinite(reach) && !(reach <= 0.0)) {
            Vec3 start = player.getEyePosition();
            Vec3 end = start.add(player.getLookAngle().scale(reach));
            return VehicleWorld.get(vehicle.level()).surface(vehicle, ForgeGeometry.physics(start), ForgeGeometry.physics(end));
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   public static HumveePicker.Hit target(HumveeEntity vehicle, Player player, boolean seats) {
      return target(vehicle, player, seats, null);
   }

   public static HumveePicker.Hit target(HumveeEntity vehicle, Player player, boolean seats, Vec3 claimed) {
      if (!vehicle.isRemoved() && player.level() == vehicle.level()) {
         double reach = player.getEntityReach();
         if (Double.isFinite(reach) && !(reach <= 0.0)) {
            Vec3 start = player.getEyePosition();
            Vec3 direction = aim(start, claimed, reach, player.getLookAngle());
            Vec3 end = start.add(direction.scale(reach));
            ivf.physics.math.Vec3 a = ForgeGeometry.physics(start);
            ivf.physics.math.Vec3 b = ForgeGeometry.physics(end);
            VehicleWorld manager = VehicleWorld.get(vehicle.level());
            HumveePicker.Hit hit = manager.pick(vehicle, a, b, seats && player.getVehicle() != vehicle);
            if (hit == null) {
               return null;
            } else {
               double distance = reach * hit.fraction();
               BlockHitResult block = vehicle.level().clip(new ClipContext(start, end, Block.OUTLINE, Fluid.NONE, player));
               if (block.getType() != Type.MISS && start.distanceTo(block.getLocation()) <= distance + 1.0E-6) {
                  return null;
               } else {
                  for (HumveeEntity other : near(vehicle.level(), HumveeEntity.class, new AABB(start, end).inflate(1.0), e -> e != vehicle && !e.isRemoved())) {
                     HumveePicker.Hit obstruction = manager.pick(other, a, b, false);
                     if (obstruction != null && obstruction.fraction() < hit.fraction() - 1.0E-6) {
                        return null;
                     }
                  }

                  return hit;
               }
            }
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   public static <T extends Entity> List<T> near(Level level, Class<T> type, AABB box, Predicate<T> filter) {
      return level.getEntitiesOfClass(type, box.inflate(8.0), e -> e.getBoundingBox().intersects(box) && filter.test((T)e));
   }

   public static Vec3 aim(Vec3 eye, Vec3 claimed, double reach, Vec3 look) {
      if (claimed != null && Double.isFinite(claimed.x) && Double.isFinite(claimed.y) && Double.isFinite(claimed.z)) {
         Vec3 d = claimed.subtract(eye);
         double length = d.length();
         if (!(length < 0.001) && !(length > reach + 0.6)) {
            Vec3 direction = d.scale(1.0 / length);
            return direction.dot(look.normalize()) < CLAIM_COS ? look : direction;
         } else {
            return look;
         }
      } else {
         return look;
      }
   }
}
