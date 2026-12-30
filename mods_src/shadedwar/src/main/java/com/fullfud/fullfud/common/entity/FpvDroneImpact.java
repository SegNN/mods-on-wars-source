package com.fullfud.fullfud.common.entity;

import com.fullfud.fullfud.common.entity.drone.DronePreset;
import com.fullfud.fullfud.core.DroneEntityIndex;
import com.fullfud.fullfud.core.DroneExplosionEffects;
import com.fullfud.fullfud.core.FullfudRegistries;
import com.fullfud.fullfud.core.QmpManpadMath;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import org.joml.Vector3f;

final class FpvDroneImpact {
   private static final double RPG_MUZZLE_FORWARD = 0.52;
   private static final double RPG_MUZZLE_UP = 0.09;
   private static final double RPG_KICK_BACK = 3.5;
   private static final double RPG_KICK_UP = 1.5;
   private static final float RPG_KICK_PITCH = 9.0F;
   private static final float RPG_KICK_ROLL = 4.0F;
   private static final float FPV_FIREBALL_POWER = 3.0F;
   private static final double INTERCEPT_FUSE_RADIUS = 1.5;
   private static final double INTERCEPT_DIRECT_RADIUS = 0.5;
   private static final double SHAHED_FUSE_RADIUS = 4.0;
   private static final double SHAHED_DIRECT_RADIUS = 1.5;

   private FpvDroneImpact() {
   }

   static void destroyOnImpact(FpvDroneEntity drone) {
      destroyOnImpact(drone, drone.position());
   }

   static void destroyOnImpact(FpvDroneEntity drone, Vec3 impactOrigin) {
      drone.setPos(impactOrigin.x, impactOrigin.y, impactOrigin.z);
      if (isExplosivePreset(drone)) {
         explode(drone);
      } else {
         crashAndDrop(drone);
      }
   }

   static boolean isExplosivePreset(FpvDroneEntity drone) {
      return drone.getDronePreset().explodesOnDestroy || drone.isRpgLoaded();
   }

   private static void prepareForDestruction(FpvDroneEntity drone) {
      if (!drone.detonating && !drone.isRemoved()) {
         drone.detonating = true;
         ServerPlayer controller = drone.getController();
         if (controller != null) {
            drone.endRemoteControl(controller);
         } else if (((Optional)drone.getEntityData().get(FpvDroneEntity.DATA_CONTROLLER)).isPresent() || drone.session != null) {
            drone.endRemoteControl(null);
         }
      }
   }

   private static void crashAndDrop(FpvDroneEntity drone) {
      if (!drone.detonating && !drone.isRemoved()) {
         prepareForDestruction(drone);
         drone.dropAsItem();
         drone.discard();
      }
   }

   private static void explode(FpvDroneEntity drone) {
      if (!drone.detonating && !drone.isRemoved()) {
         ServerPlayer controller = drone.getController();
         DronePreset preset = drone.getDronePreset();
         Vec3 explosionDirection = resolveExplosionDirection(drone);
         if (drone.level() instanceof ServerLevel serverLevel) {
            DroneExplosionEffects.ImpactPresentation var6 = DroneExplosionEffects.presentFpvExplosion(
               serverLevel, drone, controller, preset, explosionDirection
            );
            prepareForDestruction(drone);
            DroneExplosionEffects.finishFpvExplosion(serverLevel, drone, controller, preset, explosionDirection, var6);
            drone.discard();
         } else {
            prepareForDestruction(drone);
            drone.discard();
         }
      }
   }

   static boolean tryInterceptAirTarget(FpvDroneEntity drone, Vec3 start, Vec3 end, ServerPlayer controller) {
      if (!(drone.level() instanceof ServerLevel serverLevel)) {
         return false;
      } else {
         AABB var17 = new AABB(start, end).inflate(24.0);
         Entity target = null;
         Vec3 hit = null;
         double closest = Double.MAX_VALUE;
         List<Entity> candidates = new ArrayList<>();
         candidates.addAll(DroneEntityIndex.shaheds(serverLevel));
         candidates.addAll(DroneEntityIndex.flamingos(serverLevel));

         for (Entity candidate : candidates) {
            if (candidate.isAlive()
               && var17.intersects(candidate.getBoundingBox())
               && !(candidate instanceof ShahedDroneEntity shahed && shahed.isOnLauncher())
               && !(candidate instanceof Fp5FlamingoEntity flamingo && flamingo.isOnLauncher())) {
               Vec3 movement = candidate.tickCount > 1
                  ? candidate.position().subtract(candidate.xo, candidate.yo, candidate.zo)
                  : Vec3.ZERO;
               double fuseRadius = candidate instanceof ShahedDroneEntity ? 4.0 : 1.5;
               Optional<Vec3> crossing = QmpManpadMath.crossing(start, end, candidate.getBoundingBox(), movement, fuseRadius);
               if (crossing.isPresent() && start.distanceToSqr(crossing.get()) < closest) {
                  closest = start.distanceToSqr(crossing.get());
                  target = candidate;
                  hit = crossing.get();
               }
            }
         }

         if (target == null) {
            return false;
         } else {
            HitResult obstruction = drone.level().clip(new ClipContext(start, hit, Block.COLLIDER, Fluid.NONE, drone));
            if (obstruction.getType() != Type.MISS) {
               return false;
            } else {
               double directRadius = target instanceof ShahedDroneEntity ? 1.5 : 0.5;
               boolean direct = target.getBoundingBox().inflate(directRadius).contains(hit);
               if (target instanceof ShahedDroneEntity shahedx) {
                  shahedx.interceptedAt(hit, direct);
               } else if (target instanceof Fp5FlamingoEntity flamingox) {
                  flamingox.interceptedAt(hit);
               }

               destroyOnImpact(drone, hit);
               return true;
            }
         }
      }
   }

   static Vec3 resolveBlockImpactOrigin(FpvDroneEntity drone, Vec3 start, Vec3 end) {
      if (start.distanceToSqr(end) < 1.0E-6) {
         return end;
      } else {
         HitResult hitResult = drone.level().clip(new ClipContext(start, end, Block.COLLIDER, Fluid.NONE, drone));
         return hitResult.getType() == Type.BLOCK ? hitResult.getLocation() : end;
      }
   }

   static Vec3 resolveEntityImpactOrigin(Vec3 start, Vec3 end, Entity target) {
      return target != null && !(start.distanceToSqr(end) < 1.0E-6) ? target.getBoundingBox().inflate(0.05).clip(start, end).orElse(end) : end;
   }

   private static Vec3 resolveExplosionDirection(FpvDroneEntity drone) {
      Vector3f forward = drone.dronePhysics.getForward();
      Vec3 forwardVec = new Vec3(forward.x, forward.y, forward.z);
      if (forwardVec.lengthSqr() > 1.0E-6) {
         return forwardVec.normalize();
      } else if (drone.linearVelocity.lengthSqr() > 1.0E-6) {
         return drone.linearVelocity.normalize();
      } else {
         Vec3 motion = drone.getDeltaMovement();
         return motion.lengthSqr() > 1.0E-6 ? motion.normalize() : new Vec3(0.0, 0.0, 1.0);
      }
   }

   static void fireLauncher(FpvDroneEntity drone, ServerPlayer pilot) {
      if (drone.isRpgLoaded() && drone.isArmed() && drone.level() instanceof ServerLevel serverLevel) {
         Vector3f var8 = drone.dronePhysics.getForward();
         Vector3f up = drone.dronePhysics.getUp();
         Vec3 heading = new Vec3(var8.x, var8.y, var8.z).normalize();
         Vec3 muzzle = drone.position().add(heading.scale(0.52)).add(new Vec3(up.x, up.y, up.z).scale(0.09));
         Rpg26RocketEntity.launch(serverLevel, drone, pilot, muzzle, heading);
         Vec3 tubeCentre = drone.position().add(new Vec3(up.x, up.y, up.z).scale(0.009999999999999995)).add(heading.scale(0.12));
         Rpg26TubeEntity.release(
            serverLevel,
            tubeCentre,
            drone.getDeltaMovement(),
            (float)Math.toDegrees(Math.atan2(-heading.x, heading.z)),
            (float)(-Math.toDegrees(Math.asin(heading.y)))
         );
         drone.setStatus((byte)8, true);
         drone.applyLauncherMass();
         drone.linearVelocity = drone.linearVelocity.add(heading.scale(-3.5)).add(new Vec3(up.x, up.y, up.z).scale(1.5));
         drone.dronePhysics.setVelocity(drone.linearVelocity);
         drone.qRotation.rotateX((float)Math.toRadians(-9.0F * (0.8F + drone.randomSource().nextFloat() * 0.4F)));
         drone.qRotation.rotateZ((float)Math.toRadians(4.0F * (drone.randomSource().nextFloat() * 2.0F - 1.0F)));
         drone.qRotation.normalize();
         drone.dronePhysics.setOrientation(drone.qRotation);
         drone.syncQuaternionToData();
         serverLevel.playSound(
            null,
            muzzle.x,
            muzzle.y,
            muzzle.z,
            (SoundEvent)FullfudRegistries.RPG26_LAUNCH.get(),
            SoundSource.PLAYERS,
            6.0F,
            0.95F + drone.randomSource().nextFloat() * 0.1F
         );
         serverLevel.playSound(
            null,
            muzzle.x,
            muzzle.y,
            muzzle.z,
            (SoundEvent)FullfudRegistries.RPG26_LAUNCH_FAR.get(),
            SoundSource.PLAYERS,
            1.0F,
            0.95F + drone.randomSource().nextFloat() * 0.1F
         );
      }
   }
}
