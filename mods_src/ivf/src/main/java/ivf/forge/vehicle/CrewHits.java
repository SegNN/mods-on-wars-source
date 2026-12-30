package ivf.forge.vehicle;

import ivf.forge.ForgeGeometry;
import ivf.humvee.ModuleRules;
import ivf.physics.ballistics.ArmorBallistics;
import ivf.physics.math.Vec3;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;

public final class CrewHits {
   private CrewHits() {
   }

   public static List<CrewHits.Rider> onLine(Entity vehicle, Vec3 start, Vec3 end, Entity exclude) {
      ArrayList<CrewHits.Rider> result = new ArrayList<>();
      double length = end.subtract(start).length();
      if (!(length > 1.0E-9)) {
         return result;
      } else {
         net.minecraft.world.phys.Vec3 from = ForgeGeometry.minecraft(start);
         net.minecraft.world.phys.Vec3 to = ForgeGeometry.minecraft(end);

         for (Entity passenger : vehicle.getPassengers()) {
            if (passenger != exclude && passenger.isAlive()) {
               AABB box = body(passenger.getBoundingBox());
               net.minecraft.world.phys.Vec3 hit = box.contains(from) ? from : (net.minecraft.world.phys.Vec3)box.clip(from, to).orElse(null);
               if (hit != null) {
                  Vec3 point = ForgeGeometry.physics(hit);
                  result.add(new CrewHits.Rider(passenger, point.subtract(start).length() / length, point));
               }
            }
         }

         result.sort(Comparator.comparingDouble(CrewHits.Rider::fraction));
         return result;
      }
   }

   public static AABB body(AABB box) {
      return box.deflate(0.1, 0.0, 0.1);
   }

   public static boolean hit(Entity rider, DamageSource source, float amount) {
      return amount > 0.0F && rider.isAlive() && CrewProtection.carried(rider, source) ? CrewProtection.hurtResolved(rider, source, amount) : false;
   }

   public static List<Entity> spall(
      Entity vehicle, Vec3 entry, Vec3 direction, ArmorBallistics.Kind kind, double joules, double remainingMm, DamageSource source, Collection<Entity> skip
   ) {
      ArrayList<Entity> hurt = new ArrayList<>();
      if (vehicle != null && !vehicle.isRemoved() && !(direction.lengthSquared() < 1.0E-12)) {
         Vec3 along = direction.normalized();
         Vec3 end = entry.add(along.multiply(3.5));

         for (Entity passenger : List.copyOf(vehicle.getPassengers())) {
            if (passenger.isAlive() && !skip.contains(passenger) && passenger != source.getEntity()) {
               AABB box = passenger.getBoundingBox();
               Vec3 centre = ForgeGeometry.physics(box.getCenter());
               double radius = Math.min(box.getXsize(), box.getZsize()) / 2.0;
               double distance = Math.max(0.0, distance(centre, entry, end) - radius);
               float damage = ModuleRules.spallDamage(kind, joules, remainingMm, distance);
               if (damage > 0.0F && CrewProtection.hurtResolved(passenger, source, damage)) {
                  hurt.add(passenger);
               }
            }
         }

         return hurt;
      } else {
         return hurt;
      }
   }

   public static void insideBlast(Entity vehicle, Vec3 centre, double power, DamageSource source) {
      if (vehicle != null && power > 0.0) {
         for (Entity passenger : List.copyOf(vehicle.getPassengers())) {
            if (passenger.isAlive()) {
               double distance = ForgeGeometry.physics(passenger.getBoundingBox().getCenter()).subtract(centre).length();
               float damage = ModuleRules.insideCrewDamage(power, distance);
               if (damage > 0.0F) {
                  CrewProtection.hurtResolved(passenger, source, damage);
               }
            }
         }
      }
   }

   public static List<LivingEntity> crew(Entity vehicle) {
      ArrayList<LivingEntity> result = new ArrayList<>();

      for (Entity passenger : vehicle.getPassengers()) {
         if (passenger instanceof LivingEntity living && living.isAlive()) {
            result.add(living);
         }
      }

      return result;
   }

   static double distance(Vec3 point, Vec3 a, Vec3 b) {
      Vec3 ab = b.subtract(a);
      double length = ab.lengthSquared();
      if (length < 1.0E-12) {
         return point.subtract(a).length();
      } else {
         double t = Math.max(0.0, Math.min(1.0, point.subtract(a).dot(ab) / length));
         return point.subtract(a.add(ab.multiply(t))).length();
      }
   }

   public record Rider(Entity entity, double fraction, Vec3 point) {
   }
}
