package com.fullfud.fullfud.common.entity;

import com.fullfud.fullfud.core.DroneExplosionEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;

final class ShahedDamage {
   private static final double PROJECTILE_DAMAGE_DECEL_PER_SEC = 24.0;
   private static final double DAMAGE_SMOKE_PARTICLES_PER_TICK = 0.35;
   private static final double DAMAGE_SMOKE_SPREAD = 0.875;
   private static final float SHAHED_FIREBALL_POWER = 15.0F;

   private ShahedDamage() {
   }

   static double wingFallPitch(
      double initialPitch, double distanceFallen, double distanceToGround, double horizontalSpeed, double downwardSpeed, int brokenWings
   ) {
      if (brokenWings <= 0) {
         return Mth.clamp(initialPitch, -85.0, 85.0);
      } else {
         double fallen = Math.max(0.0, distanceFallen);
         double remaining = Math.max(0.0, distanceToGround);
         double dropFraction = fallen / Math.max(0.001, fallen + remaining);
         double descent = Math.max(0.0, downwardSpeed);
         double velocityFraction = descent / (descent + Math.max(8.0, Math.max(0.0, horizontalSpeed) * 0.55));
         double progress = Math.max(Math.pow(dropFraction, 0.8), velocityFraction);
         if (brokenWings >= 2) {
            progress = Math.sqrt(progress);
         }

         return Mth.lerp(Mth.clamp(progress, 0.0, 1.0), Mth.clamp(initialPitch, -85.0, 85.0), 85.0);
      }
   }

   static double advanceWingFallPitch(double currentPitch, double targetPitch, int brokenWings, double dt) {
      double maxRate = brokenWings >= 2 ? 110.0 : 65.0;
      return Mth.clamp(Math.max(currentPitch, ShahedFlight.approach(currentPitch, targetPitch, maxRate * Math.max(0.0, dt))), -85.0, 85.0);
   }

   static void beginWingDamageFall(ShahedDroneEntity drone) {
      drone.wingDamageStartPitch = drone.bodyPitch;
      drone.wingDamageStartY = drone.getY();
      drone.wingDamageGroundY = drone.getY() - 32.0;
      sampleWingImpactGroundY(drone);
   }

   static double sampleWingImpactGroundY(ShahedDroneEntity drone) {
      BlockPos current = drone.blockPosition();
      if (drone.level().hasChunkAt(current)) {
         drone.wingDamageGroundY = drone.level().getHeight(Types.MOTION_BLOCKING, current.getX(), current.getZ());
      }

      return drone.wingDamageGroundY;
   }

   static double wingLiftFraction(int brokenWings, double pitchDegrees) {
      if (brokenWings >= 2) {
         return 0.0;
      } else if (brokenWings == 1) {
         double dive = Mth.clamp(Math.max(0.0, pitchDegrees) / 85.0, 0.0, 1.0);
         return 0.08 * (1.0 - 0.8 * dive);
      } else {
         return 1.0;
      }
   }

   static double wingDragFraction(int brokenWings, double pitchDegrees) {
      if (brokenWings >= 2) {
         return 0.25;
      } else if (brokenWings == 1) {
         double dive = Mth.clamp(Math.max(0.0, pitchDegrees) / 85.0, 0.0, 1.0);
         return 0.65 * (1.0 - 0.35 * dive);
      } else {
         return 1.0;
      }
   }

   static void applyProjectileDamageEffects(ShahedDroneEntity drone, double dt) {
      if (drone.isDamaged()) {
         if (drone.isWingBroken()) {
            drone.setThrust(0.0F);
         } else if (drone.isFuselageBurning()) {
            drone.burnTicks++;
            if (drone.burnTicks >= 180) {
               detonate(drone, drone.position());
               return;
            }

            Vec3 linearVelocity = drone.linearVelocity;
            double horizontalSpeed = Math.sqrt(linearVelocity.x * linearVelocity.x + linearVelocity.z * linearVelocity.z);
            if (drone.crippledHorizontalTargetSpeed < 0.0) {
               drone.crippledHorizontalTargetSpeed = Math.max(horizontalSpeed * 0.65, 0.45);
            }

            double slowdown = 24.0 * dt * 0.5;
            drone.crippledHorizontalTargetSpeed = Math.max(0.35, drone.crippledHorizontalTargetSpeed - slowdown);
            if (horizontalSpeed > drone.crippledHorizontalTargetSpeed) {
               Vec3 horizontal = new Vec3(linearVelocity.x, 0.0, linearVelocity.z).normalize();
               Vec3 clamped = horizontal.scale(drone.crippledHorizontalTargetSpeed);
               drone.linearVelocity = new Vec3(clamped.x, Math.max(linearVelocity.y - 1.2 * dt, -3.0), clamped.z);
            }

            drone.setThrust(0.12F);
         }

         spawnDamageSmokeParticles(drone);
      }
   }

   private static void spawnDamageSmokeParticles(ShahedDroneEntity drone) {
   }

   static void shootDownByManpad(ShahedDroneEntity drone, Vec3 impactPos) {
      if (!drone.level().isClientSide() && !drone.isRemoved()) {
         if (drone.isOnLauncher()) {
            detonate(drone, impactPos);
         } else {
            if (drone.isTestHover()) {
               drone.setTestHover(false);
               drone.setNoGravity(false);
            }

            byte previous = drone.getDamageFlags();
            byte flags = ShahedDroneEntity.manpadShootdownFlags(previous);
            drone.projectileHitCount = Math.max(drone.projectileHitCount, 1);
            drone.targetSpinRate = 0.0;
            drone.getEntityData().set(ShahedDroneEntity.DATA_DAMAGE_FLAGS, flags);
            if (ShahedDroneEntity.brokenWingCount(previous) < 2) {
               beginWingDamageFall(drone);
            }
         }
      }
   }

   static void handleDamageHit(ShahedDroneEntity drone, DamageSource source, float amount) {
      Entity directEntity = source.getDirectEntity();
      if (directEntity == null || directEntity.getId() != drone.lastDamageSourceEntityId || drone.tickCount - drone.lastDamageSourceTick > 5) {
         if (directEntity != null) {
            drone.lastDamageSourceEntityId = directEntity.getId();
            drone.lastDamageSourceTick = drone.tickCount;
         }

         drone.projectileHitCount++;
         if (drone.isTestHover()) {
            drone.setTestHover(false);
            drone.setNoGravity(false);
         }

         Vec3 impactPos = DroneImpactPosition.fromDamageSource(drone, source);
         Vec3 delta = impactPos.subtract(drone.getBoundingBox().getCenter());
         ShahedFlight.syncQuaternionFromBodyAngles(drone);
         Vec3 localRight = ShahedFlight.directionFromQuaternion(drone, -1.0F, 0.0F, 0.0F);
         double lateralOffset = delta.dot(localRight);
         byte flags = drone.getDamageFlags();
         int previousBrokenWings = ShahedDroneEntity.brokenWingCount(flags);
         if (drone.projectileHitCount < 3 && (!drone.isFuselageBurning() || !(Math.abs(lateralOffset) <= 0.35) || drone.projectileHitCount < 2)) {
            if (lateralOffset < -0.35) {
               flags = (byte)(flags | 2);
               flags = (byte)(flags | 8);
               flags = (byte)(flags | 1);
               drone.targetSpinRate = -Math.toRadians(270.0);
            } else if (lateralOffset > 0.35) {
               flags = (byte)(flags | 4);
               flags = (byte)(flags | 8);
               flags = (byte)(flags | 1);
               drone.targetSpinRate = Math.toRadians(270.0);
            } else {
               flags = (byte)(flags | 1);
               double horizontalSpeed = Math.sqrt(
                  drone.linearVelocity.x * drone.linearVelocity.x + drone.linearVelocity.z * drone.linearVelocity.z
               );
               drone.crippledHorizontalTargetSpeed = Math.max(horizontalSpeed * 0.65, 0.45);
            }

            if (ShahedDroneEntity.brokenWingCount(flags) > previousBrokenWings) {
               beginWingDamageFall(drone);
            }

            drone.getEntityData().set(ShahedDroneEntity.DATA_DAMAGE_FLAGS, flags);
         } else {
            detonate(drone, drone.position());
         }
      }
   }

   static boolean detectImpact(ShahedDroneEntity drone) {
      if (!drone.horizontalCollision && !drone.verticalCollision) {
         BlockState state = drone.level().getBlockState(drone.blockPosition());
         BlockState below = drone.level().getBlockState(drone.blockPosition().below());
         if (state.isAir() && below.isAir()) {
            int x = Mth.floor(drone.getX());
            int z = Mth.floor(drone.getZ());
            int terrainY = drone.level().getHeight(Types.MOTION_BLOCKING, x, z);
            return drone.getY() <= terrainY + 0.15 && hasDangerousSpeed(drone);
         } else {
            return hasDangerousSpeed(drone);
         }
      } else {
         return hasDangerousSpeed(drone);
      }
   }

   private static boolean hasDangerousSpeed(ShahedDroneEntity drone) {
      return drone.linearVelocity.lengthSqr() > 1.0;
   }

   static void detonate(ShahedDroneEntity drone) {
      detonate(drone, drone.position());
   }

   static void detonate(ShahedDroneEntity drone, Vec3 impactOrigin) {
      if (!drone.level().isClientSide()) {
         if (!drone.detonating && !drone.isRemoved()) {
            drone.detonating = true;
            drone.setPos(impactOrigin.x, impactOrigin.y, impactOrigin.z);
            Vec3 explosionDirection = resolveExplosionDirection(drone);
            ServerPlayer controller = drone.getControllingPlayer();
            if (drone.level() instanceof ServerLevel serverLevel) {
               ShahedBroadcast.broadcastGhostRemoval(drone, serverLevel);
               DroneExplosionEffects.ImpactPresentation var6 = DroneExplosionEffects.presentShahedExplosion(serverLevel, drone, controller, explosionDirection);
               if (controller != null) {
                  ShahedRemoteControl.forceReturnCamera(controller);
                  drone.endRemoteControl(controller);
               } else {
                  drone.endRemoteControl(null);
               }

               DroneExplosionEffects.finishShahedExplosion(serverLevel, drone, controller, explosionDirection, var6);
               drone.discard();
            } else {
               drone.discard();
            }
         }
      }
   }

   private static Vec3 resolveExplosionDirection(ShahedDroneEntity drone) {
      ShahedFlight.syncQuaternionFromBodyAngles(drone);
      Vec3 forward = ShahedFlight.directionFromQuaternion(drone, 0.0F, 0.0F, 1.0F);
      if (forward.lengthSqr() > 1.0E-6) {
         return forward.normalize();
      } else {
         Vec3 look = drone.getLookAngle();
         if (look.lengthSqr() > 1.0E-6) {
            return look.normalize();
         } else {
            return drone.linearVelocity.lengthSqr() > 1.0E-6 ? drone.linearVelocity.normalize() : new Vec3(0.0, 0.0, 1.0);
         }
      }
   }

   static Vec3 resolveEntityImpactOrigin(Vec3 start, Vec3 end, Entity target) {
      return target != null && !(start.distanceToSqr(end) < 1.0E-6) ? target.getBoundingBox().inflate(0.05).clip(start, end).orElse(end) : end;
   }
}
