package ivf.forge.aircraft.frame;

import ivf.aircraft.frame.HitboxSpec;
import ivf.forge.ForgeGeometry;
import ivf.forge.vehicle.VehicleRegistry;
import ivf.forge.vehicle.VehicleWorld;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public final class AircraftInteraction {
   private AircraftInteraction() {
   }

   public static AircraftHitboxes.Hit target(AircraftEntity aircraft, Player player) {
      if (!aircraft.isRemoved() && player.level() == aircraft.level() && player.getVehicle() != aircraft) {
         double reach = player.getEntityReach();
         if (Double.isFinite(reach) && !(reach <= 0.0)) {
            Vec3 start = player.getEyePosition();
            Vec3 end = start.add(player.getLookAngle().scale(reach));
            ivf.physics.math.Vec3 a = ForgeGeometry.physics(start);
            ivf.physics.math.Vec3 b = ForgeGeometry.physics(end);
            AircraftHitboxes.Hit hit = AircraftHitboxes.cast(
               aircraft, VehicleWorld.get(aircraft.level()).physics().snapshot().bodies(), 1.0, a, b, r -> usable(aircraft, player, r)
            );
            if (hit == null) {
               return null;
            } else {
               BlockHitResult block = aircraft.level().clip(new ClipContext(start, end, Block.OUTLINE, Fluid.NONE, player));
               if (block.getType() != Type.MISS && start.distanceTo(block.getLocation()) <= reach * hit.fraction() + 1.0E-6) {
                  return null;
               } else {
                  for (AircraftEntity other : aircraft.level()
                     .getEntitiesOfClass(AircraftEntity.class, new AABB(start, end).inflate(1.0), e -> e != aircraft && !e.isRemoved())) {
                     AircraftHitboxes.Hit obstruction = AircraftHitboxes.cast(
                        other, VehicleWorld.get(other.level()).physics().snapshot().bodies(), 1.0, a, b, r -> r.kind() != HitboxSpec.Kind.SEAT
                     );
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

   public static boolean usable(AircraftEntity aircraft, Player player, AircraftHitboxes.Region region) {
      return region.kind() != HitboxSpec.Kind.SEAT
         || aircraft.seatFree(region.spec().index()) && player.getVehicle() != aircraft && !VehicleRegistry.isWrench(player.getMainHandItem());
   }
}
