package com.fullfud.fullfud.common.entity;

import com.fullfud.fullfud.core.FullfudRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

final class ShahedLauncherMount {
   private static final double LAUNCHER_VERTICAL_OFFSET = 0.3125;
   static final double SEAT_HEIGHT = 0.938;
   static final float RAIL_PITCH = -12.5F;
   static final double RAIL_LENGTH = 2.5;
   private static final float GROUND_LAUNCH_PITCH = -15.0F;
   private static final double GROUND_LAUNCH_LIFT = 0.4;
   private static final int LAUNCHER_GRACE_TICKS = 60;

   private ShahedLauncherMount() {
   }

   static void mountLauncher(ShahedDroneEntity drone, ShahedLauncherEntity launcher) {
      drone.mountedLauncherId = launcher.getId();
      drone.mountedLauncherUuid = launcher.getUUID();
      drone.getEntityData().set(ShahedDroneEntity.DATA_ON_LAUNCHER, true);
      drone.setNoGravity(true);
      drone.linearVelocity = Vec3.ZERO;
      drone.setDeltaMovement(Vec3.ZERO);
      updateLauncherPose(drone, launcher);
   }

   static void launchFromLauncher(ShahedDroneEntity drone, ShahedLauncherEntity launcher) {
      float yaw = launcher.getYRot();
      Vec3 seat = launcher.position().add(0.0, 1.2505, 0.0);
      drone.releaseFromLauncher(Vec3.ZERO, yaw);
      drone.setPos(seat.x, seat.y, seat.z);
      drone.xo = seat.x;
      drone.yo = seat.y;
      drone.zo = seat.z;
      drone.bodyPitch = -12.5;
      drone.bodyPitchO = -12.5;
      drone.setXRot(-12.5F);
      drone.xRotO = -12.5F;
      drone.launcherGraceTicks = 60;
      ShahedFlight.ignite(drone, 2.5);
      playIgnition(drone);
   }

   static void launchFromGround(ShahedDroneEntity drone) {
      drone.getEntityData().set(ShahedDroneEntity.DATA_ON_LAUNCHER, false);
      drone.setNoGravity(false);
      drone.setPos(drone.getX(), drone.getY() + 0.4, drone.getZ());
      drone.bodyYaw = drone.getYRot();
      drone.bodyRoll = 0.0;
      drone.bodyRollO = 0.0;
      drone.bodyPitch = -15.0;
      drone.bodyPitchO = -15.0;
      drone.setXRot(-15.0F);
      ShahedFlight.ignite(drone, 0.0);
      playIgnition(drone);
   }

   private static void playIgnition(ShahedDroneEntity drone) {
      if (!drone.level().isClientSide()) {
         drone.level()
            .playSound(
               null,
               drone.getX(),
               drone.getY(),
               drone.getZ(),
               (SoundEvent)FullfudRegistries.SHAHED_BOOSTER.get(),
               SoundSource.NEUTRAL,
               6.0F,
               0.9F + drone.randomSource().nextFloat() * 0.1F
            );
      }
   }

   static void releaseFromLauncher(ShahedDroneEntity drone, Vec3 velocity, float launcherYaw) {
      drone.getEntityData().set(ShahedDroneEntity.DATA_ON_LAUNCHER, false);
      drone.setNoGravity(false);
      drone.mountedLauncherId = -1;
      drone.mountedLauncherUuid = null;
      drone.setLaunchVelocity(velocity);
      drone.setYRot(launcherYaw);
      drone.setYBodyRot(launcherYaw);
      drone.setYHeadRot(launcherYaw);
      drone.bodyYaw = launcherYaw;
      drone.bodyPitch = -10.0;
      drone.bodyRoll = 0.0;
      drone.bodyRollO = 0.0;
      drone.setXRot((float)drone.bodyPitch);
   }

   static void handleLauncherAttachment(ShahedDroneEntity drone) {
      drone.setDeltaMovement(Vec3.ZERO);
      ShahedLauncherEntity launcher = resolveLauncher(drone);
      if (launcher != null) {
         updateLauncherPose(drone, launcher);
      } else {
         if (!drone.level().isClientSide) {
            ItemStack stack = drone.createItemStack();
            drone.spawnAtLocation(stack);
            drone.discard();
         }
      }
   }

   static ShahedLauncherEntity resolveLauncher(ShahedDroneEntity drone) {
      if (drone.mountedLauncherId > 0 && drone.level().getEntity(drone.mountedLauncherId) instanceof ShahedLauncherEntity launcher) {
         return launcher;
      } else if (drone.mountedLauncherUuid != null
         && drone.level() instanceof ServerLevel serverLevel
         && serverLevel.getEntity(drone.mountedLauncherUuid) instanceof ShahedLauncherEntity launcher) {
         drone.mountedLauncherId = launcher.getId();
         return launcher;
      } else {
         return null;
      }
   }

   private static void updateLauncherPose(ShahedDroneEntity drone, ShahedLauncherEntity launcher) {
      Vec3 anchor = launcher.position().add(0.0, 0.3125, 0.0);
      drone.setPos(anchor.x, anchor.y, anchor.z);
      float yaw = launcher.getYRot();
      drone.setYRot(yaw);
      drone.setYBodyRot(yaw);
      drone.setYHeadRot(yaw);
      drone.bodyYaw = yaw;
      drone.bodyPitch = 0.0;
      drone.bodyRoll = 0.0;
      drone.bodyRollO = 0.0;
      drone.setXRot(0.0F);
      if (!drone.level().isClientSide) {
         drone.getEntityData().set(ShahedDroneEntity.DATA_SERVER_YAW, yaw);
         drone.getEntityData().set(ShahedDroneEntity.DATA_SERVER_PITCH, 0.0F);
      }
   }
}
