package ivf.forge.vehicle;

import ivf.forge.ForgeGeometry;
import ivf.humvee.HumveePicker;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.bridge.CompoundRaycast;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.tracks.Bmp2Boarding;
import ivf.physics.tracks.Bmp2Rig;
import ivf.physics.tracks.TrackedSpec;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.Map.Entry;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;

public final class Bmp2Interaction {
   private static final Map<Bmp2Entity, Bmp2Interaction.Geometry> CACHE = new WeakHashMap<>();

   private Bmp2Interaction() {
   }

   public static Bmp2Interaction.Hit pick(Bmp2Entity vehicle, Map<String, BodyState> poses, Vec3 start, Vec3 end) {
      Bmp2Rig rig = vehicle.rig();
      Bmp2Interaction.Geometry geometry = CACHE.get(vehicle);
      if (geometry == null || !geometry.root().equals(rig.hull())) {
         LinkedHashMap<BodyHandle, CompoundRaycast> queries = new LinkedHashMap<>();
         HashMap<BodyHandle, Integer> hatches = new HashMap<>();

         for (BodyHandle body : rig.bodies()) {
            queries.put(body, new CompoundRaycast(vehicle.assembly().owner().physics().definition(body).shapes()));
         }

         for (Bmp2Rig.Hatch hatch : rig.hatches()) {
            hatches.put(hatch.body(), hatch.index());
         }

         geometry = new Bmp2Interaction.Geometry(rig.hull(), Map.copyOf(queries), Map.copyOf(hatches));
         CACHE.put(vehicle, geometry);
      }

      double fraction = 1.0;
      int hatch = -1;
      boolean found = false;

      for (Entry<BodyHandle, CompoundRaycast> entry : geometry.queries().entrySet()) {
         BodyState pose = poses.get(entry.getKey().id());
         if (pose != null) {
            CompoundRaycast.Hit hit = entry.getValue().cast(pose.position(), pose.rotation(), start, end);
            if (hit != null && hit.fraction() < fraction) {
               fraction = hit.fraction();
               hatch = geometry.hatches().getOrDefault(entry.getKey(), -1);
               found = true;
            }
         }
      }

      int seat = -1;
      TrackedSpec spec = vehicle.spec();

      for (Bmp2Boarding.Portal portal : Bmp2Boarding.portals(spec)) {
         int index = portal.hatch();
         Bmp2Rig.Hatch panel = rig.hatches().get(index);
         BodyState parent = poses.get((panel.spec().turret() ? rig.turret() : rig.hull()).id());
         Quat inverse = parent.rotation().conjugate();
         Vec3 a = inverse.rotate(start.subtract(parent.position()));
         Vec3 b = inverse.rotate(end.subtract(parent.position()));
         double t = portal.intersect(a, b);
         if (Double.isFinite(t) && (!(t >= fraction) || portal.mouth(a, b, spec.entryWell()) <= fraction + 1.0E-9)) {
            if (!vehicle.crew().open(index)) {
               if (found && hatch < 0 && seat < 0) {
                  hatch = index;
               }
            } else if (!(vehicle.crew().lid(index, 1.0) < 0.95)) {
               for (int candidate = 0; candidate < spec.seats().size(); candidate++) {
                  if (portal.admits(spec, candidate) && !vehicle.seatMap().containsValue(candidate)) {
                     fraction = t;
                     seat = candidate;
                     hatch = -1;
                     found = true;
                     break;
                  }
               }
            }
         }
      }

      return found ? new Bmp2Interaction.Hit(fraction, start.lerp(end, fraction), hatch, seat) : null;
   }

   public static Bmp2Interaction.Hit target(Bmp2Entity vehicle, Player player) {
      return target(vehicle, player, null);
   }

   public static Bmp2Interaction.Hit target(Bmp2Entity vehicle, Player player, net.minecraft.world.phys.Vec3 claimed) {
      if (!vehicle.isRemoved() && player.level() == vehicle.level()) {
         double reach = player.getEntityReach();
         if (Double.isFinite(reach) && !(reach <= 0.0)) {
            boolean inside = player.getVehicle() == vehicle;
            net.minecraft.world.phys.Vec3 start = inside ? ForgeGeometry.minecraft(vehicle.eye(player)) : player.getEyePosition();
            net.minecraft.world.phys.Vec3 end = start.add(
               (inside ? player.getLookAngle() : VehicleInteraction.aim(start, claimed, reach, player.getLookAngle())).scale(reach)
            );
            Bmp2Interaction.Hit hit = pick(
               vehicle, vehicle.assembly().owner().physics().snapshot().bodies(), ForgeGeometry.physics(start), ForgeGeometry.physics(end)
            );
            if (hit == null) {
               return null;
            } else {
               BlockHitResult block = vehicle.level().clip(new ClipContext(start, end, Block.OUTLINE, Fluid.NONE, player));
               if (block.getType() != Type.MISS && start.distanceTo(block.getLocation()) <= reach * hit.fraction() + 1.0E-6) {
                  return null;
               } else {
                  AABB bounds = new AABB(start, end).inflate(1.0);
                  Vec3 a = ForgeGeometry.physics(start);
                  Vec3 b = ForgeGeometry.physics(end);

                  for (Bmp2Entity other : VehicleInteraction.near(vehicle.level(), Bmp2Entity.class, bounds, e -> e != vehicle && !e.isRemoved())) {
                     Bmp2Interaction.Hit obstruction = pick(other, other.assembly().owner().physics().snapshot().bodies(), a, b);
                     if (obstruction != null && obstruction.fraction() < hit.fraction() - 1.0E-6) {
                        return null;
                     }
                  }

                  for (HumveeEntity otherx : VehicleInteraction.near(vehicle.level(), HumveeEntity.class, bounds, e -> !e.isRemoved())) {
                     HumveePicker.Hit obstruction = VehicleWorld.get(vehicle.level()).pick(otherx, a, b, false);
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

   private record Geometry(BodyHandle root, Map<BodyHandle, CompoundRaycast> queries, Map<BodyHandle, Integer> hatches) {
   }

   public record Hit(double fraction, Vec3 point, int hatch, int seat) {
      public Hit(double fraction, Vec3 point, int hatch) {
         this(fraction, point, hatch, -1);
      }
   }
}
