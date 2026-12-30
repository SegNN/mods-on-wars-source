package com.fullfud.fullfud.core;

import com.fullfud.fullfud.common.entity.Fp5FlamingoEntity;
import com.fullfud.fullfud.common.entity.FpvDroneEntity;
import com.fullfud.fullfud.common.entity.Geran5Entity;
import com.fullfud.fullfud.common.entity.Rpg26RocketEntity;
import com.fullfud.fullfud.common.entity.ShahedDroneEntity;
import com.fullfud.fullfud.common.entity.drone.DronePreset;
import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import mcinterface1201.BuilderEntityExisting;
import mcinterface1201.WrapperEntity;
import mcinterface1201.WrapperWorld;
import minecrafttransportsimulator.baseclasses.BoundingBox;
import minecrafttransportsimulator.baseclasses.BoundingBoxHitResult;
import minecrafttransportsimulator.baseclasses.Damage;
import minecrafttransportsimulator.baseclasses.Point3D;
import minecrafttransportsimulator.entities.components.AEntityB_Existing;
import minecrafttransportsimulator.entities.instances.APart;
import minecrafttransportsimulator.entities.instances.EntityVehicleF_Physics;
import minecrafttransportsimulator.jsondefs.JSONVehicle;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public final class MtsVehicleCompat {
   private static final Map<Entity, UUID> directHits = new WeakHashMap<>();

   private MtsVehicleCompat() {
   }

   public static boolean isVehicle(@Nullable Entity entity) {
      return entity instanceof BuilderEntityExisting builder && MtsVehicleAccess.entity(builder) instanceof EntityVehicleF_Physics;
   }

   public static boolean isOccupantProtected(Entity entity) {
      AEntityB_Existing riding = WrapperEntity.getWrapperFor(entity).getEntityRiding();
      EntityVehicleF_Physics vehicle = riding instanceof EntityVehicleF_Physics direct ? direct : (riding instanceof APart part ? part.vehicleOn : null);
      return vehicle != null && vehicle.isValid && !vehicle.outOfHealth;
   }

   public static boolean damageDirectImpact(Entity source, @Nullable LivingEntity attacker, Entity target) {
      if (target instanceof BuilderEntityExisting builder
         && MtsVehicleAccess.entity(builder) instanceof EntityVehicleF_Physics vehicle
         && vehicle.isValid
         && !vehicle.outOfHealth) {
         double maxHp = vehicleHealth(vehicle);
         byte type;
         if (source instanceof FpvDroneEntity fpv) {
            if (fpv.getDronePreset() != DronePreset.STRIKE_7INCH) {
               return false;
            }

            type = 1;
         } else if (source instanceof Rpg26RocketEntity) {
            type = 5;
         } else if (source instanceof ShahedDroneEntity) {
            type = 2;
         } else if (source instanceof Geran5Entity) {
            type = 4;
         } else {
            if (!(source instanceof Fp5FlamingoEntity)) {
               return false;
            }

            type = 3;
         }

         double damageAmount = MtsVehicleDamageModel.directDamage(type, maxHp);
         WrapperEntity owner = attacker != null ? WrapperEntity.getWrapperFor(attacker) : null;
         Damage damage = MtsBlastApi.explosive(new Damage(damageAmount, null, null, owner, MtsBlastApi.deathLanguage()));
         Vec3 motion = source.getDeltaMovement();
         Vec3 direction = motion.lengthSqr() > 1.0E-5 ? motion.normalize() : target.position().subtract(source.position()).normalize();
         Vec3 startVec = source.position().subtract(direction.scale(2.0));
         Vec3 endVec = source.position().add(direction.scale(3.0));
         Point3D start = point(startVec);
         Point3D end = point(endVec);
         damage.knockback = point(direction);
         Collection<BoundingBoxHitResult> boxes = vehicle.getHitBoxes(start, end, new BoundingBox(start, end), true);
         if (boxes != null && !boxes.isEmpty()) {
            vehicle.attackProjectile(damage, null, boxes);
         } else {
            vehicle.attack(damage);
         }

         directHits.put(source, vehicle.uniqueUUID);
         return true;
      } else {
         return false;
      }
   }

   public static void damageBlast(ServerLevel level, Entity source, @Nullable LivingEntity attacker, Vec3 origin, Vec3 normal, byte explosionType) {
      double radius = MtsVehicleDamageModel.radius(explosionType);
      UUID directlyHit = directHits.remove(source);
      WrapperWorld world = WrapperWorld.getWrapperFor(level);
      if (world != null) {
         WrapperEntity owner = attacker != null ? WrapperEntity.getWrapperFor(attacker) : null;

         for (EntityVehicleF_Physics vehicle : world.getEntitiesOfType(EntityVehicleF_Physics.class)) {
            if (vehicle.isValid && !vehicle.outOfHealth && !vehicle.uniqueUUID.equals(directlyHit)) {
               BoundingBox box = vehicle.encompassingBox;
               Point3D center = box.globalCenter;
               double width = MtsBlastApi.widthRadius(box);
               double height = MtsBlastApi.heightRadius(box);
               double depth = MtsBlastApi.depthRadius(box);
               double dx = Math.max(0.0, Math.abs(origin.x - center.x) - width);
               double dy = Math.max(0.0, Math.abs(origin.y - center.y) - height);
               double dz = Math.max(0.0, Math.abs(origin.z - center.z) - depth);
               double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
               if (!(distance >= radius)) {
                  double maxHp = vehicleHealth(vehicle);
                  Vec3 targetPoint = new Vec3(
                     Math.max(center.x - width, Math.min(origin.x, center.x + width)),
                     Math.max(center.y - height, Math.min(origin.y, center.y + height)),
                     Math.max(center.z - depth, Math.min(origin.z, center.z + depth))
                  );
                  Vec3 rayStart = origin.add(normal.scale(0.2));
                  HitResult obstruction = level.clip(new ClipContext(rayStart, targetPoint, Block.COLLIDER, Fluid.NONE, source));
                  double coverFactor = obstruction.getType() != Type.MISS && !(obstruction.getLocation().distanceToSqr(targetPoint) < 0.25) ? 0.25 : 1.0;
                  double damageAmount = MtsVehicleDamageModel.blastDamage(explosionType, maxHp, distance) * coverFactor;
                  if (!(damageAmount < 1.0)) {
                     Damage damage = MtsBlastApi.explosive(new Damage(damageAmount, null, null, owner, MtsBlastApi.deathLanguage()));
                     vehicle.attack(damage);
                  }
               }
            }
         }
      }
   }

   private static double vehicleHealth(EntityVehicleF_Physics vehicle) {
      return Math.max(1.0, (double)((JSONVehicle)vehicle.definition).general.health);
   }

   private static Point3D point(Vec3 vec) {
      return new Point3D(vec.x, vec.y, vec.z);
   }
}
