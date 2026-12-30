package com.fullfud.fullfud.common.entity;

import java.util.Optional;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class DroneImpactPosition {
   private DroneImpactPosition() {
   }

   public static Vec3 fromDamageSource(Entity target, DamageSource source) {
      AABB bounds = target.getBoundingBox().inflate(0.65, 0.35, 0.65);
      Vec3 center = target.getBoundingBox().getCenter();
      Entity directEntity = source.getDirectEntity();
      Entity causingEntity = source.getEntity();
      if (directEntity instanceof LivingEntity shooter) {
         Vec3 eye = shooter.getEyePosition();
         Vec3 look = shooter.getViewVector(1.0F).normalize();
         Vec3 far = eye.add(look.scale(256.0));
         Optional<Vec3> hit = bounds.clip(eye, far);
         if (hit.isPresent()) {
            return hit.get();
         }
      } else if (causingEntity instanceof LivingEntity shooterx) {
         Vec3 eye = shooterx.getEyePosition();
         Vec3 look = shooterx.getViewVector(1.0F).normalize();
         Vec3 far = eye.add(look.scale(256.0));
         Optional<Vec3> hit = bounds.clip(eye, far);
         if (hit.isPresent()) {
            return hit.get();
         }
      }

      if (directEntity != null && !(directEntity instanceof LivingEntity)) {
         Vec3 current = directEntity.position();
         Vec3 movement = directEntity.getDeltaMovement();
         return fromTrajectory(target.getBoundingBox(), center, current, movement);
      } else {
         Vec3 sourcePos = source.getSourcePosition();
         if (sourcePos != null) {
            Vec3 dir = center.subtract(sourcePos).normalize();
            Optional<Vec3> hit = bounds.clip(sourcePos, sourcePos.add(dir.scale(128.0)));
            if (hit.isPresent()) {
               return hit.get();
            }
         }

         return center;
      }
   }

   public static Vec3 fromTrajectory(AABB targetBounds, Vec3 targetCenter, Vec3 current, Vec3 movement) {
      AABB bounds = targetBounds.inflate(0.65, 0.35, 0.65);
      if (!bounds.contains(current) && !(movement.lengthSqr() <= 1.0E-4)) {
         Vec3 previous = current.subtract(movement);
         if (bounds.contains(previous)) {
            return previous;
         } else {
            Optional<Vec3> entry = bounds.clip(previous, current);
            if (entry.isPresent()) {
               return entry.get();
            } else {
               Vec3 segment = current.subtract(previous);
               double lenSq = segment.lengthSqr();
               if (lenSq > 1.0E-6) {
                  double t = Math.max(0.0, Math.min(1.0, targetCenter.subtract(previous).dot(segment) / lenSq));
                  return previous.add(segment.scale(t));
               } else {
                  return current;
               }
            }
         }
      } else {
         return current;
      }
   }
}
