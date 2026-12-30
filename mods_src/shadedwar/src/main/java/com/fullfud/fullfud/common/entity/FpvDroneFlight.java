package com.fullfud.fullfud.common.entity;

import com.fullfud.fullfud.core.FullfudRegistries;
import com.fullfud.fullfud.core.Wind;
import java.util.Optional;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import org.joml.Quaternionf;
import org.joml.Vector3f;

final class FpvDroneFlight {
   static final float YAW_SINGULARITY_PITCH_DEG = 89.0F;
   static final double YAW_SINGULARITY_HORIZ_EPS = 0.001;
   private static final int FAILSAFE_HOLD_TICKS = 20;
   private static final float TURTLE_UPRIGHT_DEG = 20.0F;
   private static final float TURTLE_RATE_DEG_PER_SEC = 220.0F;
   private static final float GROUND_SETTLE_PER_TICK = 0.35F;
   private static final float AIRMODE_FULL_RATE_DEG_PER_SEC = 900.0F;
   private static final float AIRMODE_MAX_MOTOR = 0.55F;
   private static final int BEEPER_INTERVAL_TICKS = 30;
   private static final double GROUND_EFFECT_REACH = 2.0;
   private static final int LOW_BATTERY_BEEP_INTERVAL_TICKS = 20;

   private FpvDroneFlight() {
   }

   static void applyVisualOrientationFromQuaternion(FpvDroneEntity drone, Quaternionf orientationQuaternion) {
      drone.cameraForwardScratch.set(0.0F, 0.0F, 1.0F);
      drone.cameraUpScratch.set(0.0F, 1.0F, 0.0F);
      orientationQuaternion.transform(drone.cameraForwardScratch);
      orientationQuaternion.transform(drone.cameraUpScratch);
      double horiz = Math.sqrt(drone.cameraForwardScratch.x * drone.cameraForwardScratch.x + drone.cameraForwardScratch.z * drone.cameraForwardScratch.z);
      float newPitch = (float)Math.toDegrees(Math.atan2(-drone.cameraForwardScratch.y, horiz));
      float newYaw = resolveStableYaw(drone, drone.cameraForwardScratch, newPitch);
      drone.zeroRollQuaternionScratch.rotationYXZ((float)Math.toRadians(-newYaw), (float)Math.toRadians(newPitch), 0.0F);
      drone.zeroRollUpScratch.set(0.0F, 1.0F, 0.0F);
      drone.zeroRollQuaternionScratch.transform(drone.zeroRollUpScratch);
      drone.rollCrossScratch.set(drone.zeroRollUpScratch).cross(drone.cameraUpScratch);
      float newRoll = (float)Math.toDegrees(
         Math.atan2(drone.rollCrossScratch.dot(drone.cameraForwardScratch), drone.zeroRollUpScratch.dot(drone.cameraUpScratch))
      );
      if (Float.isNaN(newYaw)) {
         newYaw = drone.getYRot();
      }

      if (Float.isNaN(newPitch)) {
         newPitch = drone.getXRot();
      }

      if (Float.isNaN(newRoll)) {
         newRoll = (float)drone.droneRoll;
      }

      drone.setYRot(Mth.wrapDegrees(newYaw));
      drone.setXRot(Mth.wrapDegrees(newPitch));
      drone.droneRoll = Mth.wrapDegrees(newRoll);
   }

   static void updateSimplePhysics(FpvDroneEntity drone) {
      float dt = 0.05F;
      boolean freeFall = drone.getBatteryTicks() <= 0 || !drone.hasBattery() || !drone.isArmed() || drone.getDamage().controllerLost();
      boolean resting = drone.isRestingOnGround();
      boolean noAttitudeControl = freeFall || resting;
      float throttle = freeFall ? 0.0F : drone.throttleOutput;
      float pInput = noAttitudeControl ? 0.0F : drone.inputPitch;
      float rInput = noAttitudeControl ? 0.0F : drone.inputRoll;
      float yInput = noAttitudeControl ? 0.0F : drone.inputYaw;
      float mousePitchDelta = noAttitudeControl ? 0.0F : drone.inputMousePitchDelta;
      float mouseRollDelta = noAttitudeControl ? 0.0F : drone.inputMouseRollDelta;
      drone.dronePhysics.setVelocity(drone.linearVelocity);
      drone.dronePhysics.setEnvironment(resting ? Vec3.ZERO : Wind.at(drone.level(), drone.position()), groundClearance(drone));
      drone.dronePhysics.setOrientation(drone.qRotation);
      drone.dronePhysics.setBatteryCharge(drone.getBatteryCharge());
      drone.dronePhysics.setMotorsLive(!noAttitudeControl);
      if (resting) {
         drone.dronePhysics.stopRotation();
      }

      if (drone.attitudeStepsThisTick == 0) {
         drone.ticksWithoutControl++;
         if (freeFall || !resting && drone.ticksWithoutControl >= 2) {
            drone.dronePhysics.setCommandThrottle(throttle);
            drone.dronePhysics.applyRotationInput(rInput, pInput, yInput, mousePitchDelta, mouseRollDelta, 0.05F);
            drone.inputMousePitchDelta = 0.0F;
            drone.inputMouseRollDelta = 0.0F;
         }
      }

      drone.attitudeStepsThisTick = 0;
      Vec3 displacement = drone.dronePhysics.simulateTranslation(0.05F, throttle, drone.dronePhysics.isFlightMode3d());
      Quaternionf physQ = drone.dronePhysics.getOrientation();
      drone.qRotation.set(physQ);
      drone.qRotation.normalize();
      if (resting && !drone.isP1Sun() && drone.tiltDegrees() < 60.0F) {
         settleLevel(drone);
      }

      drone.getEntityData().set(FpvDroneEntity.DATA_BATTERY_AMPS, freeFall ? 0.0F : Math.round(drone.dronePhysics.getBatteryAmps() * 10.0F) / 10.0F);
      Vector3f physVel = drone.dronePhysics.getVelocity();
      drone.linearVelocity = new Vec3(physVel.x, physVel.y, physVel.z);
      Vector3f forward = drone.dronePhysics.getForward();
      Vector3f up = drone.dronePhysics.getUp();
      double horiz = Math.sqrt(forward.x * forward.x + forward.z * forward.z);
      float newPitch = (float)Math.toDegrees(Math.atan2(-forward.y, horiz));
      float newYaw = resolveStableYaw(drone, forward, newPitch);
      Quaternionf zeroRoll = new Quaternionf().rotateYXZ((float)Math.toRadians(-newYaw), (float)Math.toRadians(newPitch), 0.0F);
      Vector3f zeroRollUp = new Vector3f(0.0F, 1.0F, 0.0F);
      zeroRoll.transform(zeroRollUp);
      Vector3f cross = new Vector3f(zeroRollUp).cross(up);
      float newRoll = (float)Math.toDegrees(Math.atan2(cross.dot(forward), zeroRollUp.dot(up)));
      if (Float.isNaN(newYaw)) {
         newYaw = drone.getYRot();
      }

      if (Float.isNaN(newPitch)) {
         newPitch = drone.getXRot();
      }

      if (Float.isNaN(newRoll)) {
         newRoll = (float)drone.droneRoll;
      }

      drone.setYRot(Mth.wrapDegrees(newYaw));
      drone.setXRot(Mth.wrapDegrees(newPitch));
      drone.droneRoll = Mth.wrapDegrees(newRoll);
      drone.setDeltaMovement(displacement);
   }

   private static float groundClearance(FpvDroneEntity drone) {
      Vec3 props = drone.position().add(0.0, drone.getBbHeight() * 0.5, 0.0);
      BlockHitResult hit = drone.level().clip(new ClipContext(props, props.subtract(0.0, 2.0, 0.0), Block.COLLIDER, Fluid.ANY, drone));
      return hit.getType() == Type.MISS ? Float.MAX_VALUE : (float)(props.y - hit.getLocation().y);
   }

   static void trackAirmodeMotor(FpvDroneEntity drone) {
      float dot = Math.min(1.0F, Math.abs(drone.lastTickRotation.dot(drone.qRotation)));
      float degPerSec = (float)Math.toDegrees(2.0 * Math.acos(dot)) / 0.05F;
      drone.lastTickRotation.set(drone.qRotation);
      drone.airmodeMotor = drone.isArmed() && !drone.onGround() && Float.isFinite(degPerSec) ? Mth.clamp(degPerSec / 900.0F, 0.0F, 1.0F) * 0.55F : 0.0F;
   }

   private static void settleLevel(FpvDroneEntity drone) {
      Vector3f forward = drone.dronePhysics.getForward();
      double horiz = Math.sqrt(forward.x * forward.x + forward.z * forward.z);
      float pitch = (float)Math.toDegrees(Math.atan2(-forward.y, horiz));
      float heading = resolveStableYaw(drone, forward, pitch);
      if (Float.isFinite(heading)) {
         Quaternionf level = new Quaternionf().rotateYXZ((float)Math.toRadians(-heading), 0.0F, 0.0F);
         drone.qRotation.slerp(level, 0.35F).normalize();
         drone.dronePhysics.setOrientation(drone.qRotation);
      }
   }

   static void updateTurtle(FpvDroneEntity drone) {
      float roll = drone.inputRoll + Math.signum(drone.inputMouseRollDelta);
      float pitch = drone.inputPitch + Math.signum(drone.inputMousePitchDelta);
      drone.inputMousePitchDelta = 0.0F;
      drone.inputMouseRollDelta = 0.0F;
      float step = (float)Math.toRadians(11.0);
      if (Math.abs(roll) >= Math.abs(pitch) && Math.abs(roll) > 0.2F) {
         drone.qRotation.rotateZ(Math.signum(roll) * step);
      } else if (Math.abs(pitch) > 0.2F) {
         drone.qRotation.rotateX(Math.signum(pitch) * step);
      }

      drone.qRotation.normalize();
      drone.dronePhysics.setOrientation(drone.qRotation);
      applyVisualOrientationFromQuaternion(drone, drone.qRotation);
      drone.linearVelocity = new Vec3(0.0, -2.0, 0.0);
      drone.dronePhysics.setVelocity(drone.linearVelocity);
      drone.setDeltaMovement(drone.linearVelocity.scale(0.05));
      if (drone.tiltDegrees() <= 20.0F || !drone.isArmed()) {
         drone.setStatus((byte)2, false);
         drone.setArmed(false);
         drone.dronePhysics.stopRotation();
      }
   }

   static void tickFailsafe(FpvDroneEntity drone) {
      boolean linkLost = ((Optional)drone.getEntityData().get(FpvDroneEntity.DATA_CONTROLLER)).isPresent() && drone.getSignalQuality() < 0.05F;
      if (!drone.isArmed() || drone.isTurtle()) {
         drone.failsafeTicks = 0;
         if (!linkLost) {
            drone.setStatus((byte)1, false);
         }
      } else if (!linkLost) {
         drone.failsafeTicks = 0;
         drone.setStatus((byte)1, false);
      } else {
         drone.setStatus((byte)1, true);
         if (++drone.failsafeTicks >= 20) {
            drone.setArmed(false);
         }
      }
   }

   static void tickBeeper(FpvDroneEntity drone) {
      if (drone.beeperCooldown > 0) {
         drone.beeperCooldown--;
      } else if (drone.hasBattery() && drone.getBatteryTicks() > 0) {
         boolean lowBattery = drone.isArmed() && drone.getBatteryTicks() < 2400.0F;
         boolean lost = !drone.isArmed()
            && drone.everArmed
            && (drone.isFailsafe() || ((Optional)drone.getEntityData().get(FpvDroneEntity.DATA_CONTROLLER)).isEmpty());
         if (lowBattery || lost) {
            drone.level()
               .playSound(
                  null,
                  drone.getX(),
                  drone.getY(),
                  drone.getZ(),
                  (SoundEvent)FullfudRegistries.FPV_BEEPER.get(),
                  SoundSource.NEUTRAL,
                  1.0F,
                  lowBattery ? 1.12F : 1.0F
               );
            drone.beeperCooldown = lowBattery ? 20 : 30;
         }
      }
   }

   static float resolveStableYaw(FpvDroneEntity drone, Vector3f forward, float newPitch) {
      double horiz = Math.sqrt(forward.x * forward.x + forward.z * forward.z);
      if (horiz > 0.001 && Math.abs(newPitch) < 89.0F) {
         float computed = (float)Math.toDegrees(Math.atan2(-forward.x, forward.z));
         drone.headingYaw = Mth.wrapDegrees(computed);
         return drone.headingYaw;
      } else {
         return drone.headingYaw;
      }
   }

   private static float approach(float current, float target, float maxDelta) {
      float delta = target - current;
      if (delta > maxDelta) {
         return current + maxDelta;
      } else {
         return delta < -maxDelta ? current - maxDelta : target;
      }
   }

   static void stepAttitude(FpvDroneEntity drone) {
      if (drone.isArmed() && !drone.isTurtle() && drone.hasBattery() && drone.getBatteryTicks() > 0 && !drone.isRestingOnGround()) {
         drone.dronePhysics.setOrientation(drone.qRotation);
         drone.dronePhysics.setBatteryCharge(drone.getBatteryCharge());
         drone.dronePhysics.setMotorsLive(true);
         drone.dronePhysics.setCommandThrottle(drone.targetThrottle);
         drone.dronePhysics.applyRotationInput(drone.inputRoll, drone.inputPitch, drone.inputYaw, drone.inputMousePitchDelta, drone.inputMouseRollDelta, 0.05F);
         drone.inputMousePitchDelta = 0.0F;
         drone.inputMouseRollDelta = 0.0F;
         drone.qRotation.set(drone.dronePhysics.getOrientation()).normalize();
         drone.attitudeStepsThisTick++;
         drone.ticksWithoutControl = 0;
      }
   }

   static FpvDroneEntity.CameraOrientation cameraOrientation(FpvDroneEntity drone, float partialTick) {
      float clampedPartial = Mth.clamp(partialTick, 0.0F, 1.0F);
      Quaternionf interpolated = drone.getCameraQuaternion(clampedPartial);
      Vector3f forwardVec = new Vector3f(0.0F, 0.0F, 1.0F);
      Vector3f upVec = new Vector3f(0.0F, 1.0F, 0.0F);
      Vector3f rightVec = new Vector3f(1.0F, 0.0F, 0.0F);
      interpolated.transform(forwardVec);
      interpolated.transform(upVec);
      interpolated.transform(rightVec);
      double horiz = Math.sqrt(forwardVec.x * forwardVec.x + forwardVec.z * forwardVec.z);
      float pitch = (float)Math.toDegrees(Math.atan2(-forwardVec.y, horiz));
      float fallbackYaw = Mth.rotLerp(clampedPartial, drone.yRotO, drone.getYRot());
      float yaw;
      if (horiz > 0.001 && Math.abs(pitch) < 89.0F) {
         yaw = Mth.wrapDegrees((float)Math.toDegrees(Math.atan2(-forwardVec.x, forwardVec.z)));
      } else {
         yaw = fallbackYaw;
      }

      Quaternionf zeroRoll = new Quaternionf().rotationYXZ((float)Math.toRadians(-yaw), (float)Math.toRadians(pitch), 0.0F);
      Vector3f zeroRollUp = new Vector3f(0.0F, 1.0F, 0.0F);
      zeroRoll.transform(zeroRollUp);
      Vector3f cross = new Vector3f(zeroRollUp).cross(upVec);
      float roll = (float)Math.toDegrees(Math.atan2(cross.dot(forwardVec), zeroRollUp.dot(upVec)));
      if (!Float.isFinite(roll)) {
         roll = Mth.rotLerp(clampedPartial, (float)drone.droneRollO, (float)drone.droneRoll);
      }

      return new FpvDroneEntity.CameraOrientation(
         Mth.wrapDegrees(yaw),
         Mth.wrapDegrees(pitch),
         Mth.wrapDegrees(roll),
         new Vec3(forwardVec.x, forwardVec.y, forwardVec.z),
         new Vec3(upVec.x, upVec.y, upVec.z),
         new Vec3(rightVec.x, rightVec.y, rightVec.z)
      );
   }
}
