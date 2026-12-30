package com.fullfud.fullfud.common.entity;

import com.fullfud.fullfud.client.sound.FpvEngineSoundInstance;
import com.fullfud.fullfud.common.entity.drone.FpvRotationPrediction;
import com.fullfud.fullfud.core.FullfudRegistries;
import com.fullfud.fullfud.core.config.FullfudClientConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.joml.Quaternionf;

@OnlyIn(Dist.CLIENT)
final class FpvDroneClientTick {
   private static final float CLIENT_ROTATION_IDLE_ALPHA = 0.55F;
   private static final float CLIENT_ROTATION_MIN_ALPHA = 0.35F;
   private static final float CLIENT_ROTATION_MAX_ALPHA = 0.72F;
   private static final float CLIENT_ROTATION_SNAP_DOT = 0.15F;

   private FpvDroneClientTick() {
   }

   static void tick(FpvDroneEntity drone) {
      drone.throttleOutput = (Float)drone.getEntityData().get(FpvDroneEntity.DATA_THRUST);
      drone.rotorSpool.tick(drone.isArmed(), Math.max(drone.throttleOutput, drone.airmodeMotor));
      Quaternionf syncedQ = drone.readQuaternionFromData(drone.syncedQuaternionScratch);
      if (drone.lerpSteps > 0) {
         double d0 = drone.getX() + (drone.lerpX - drone.getX()) / drone.lerpSteps;
         double d1 = drone.getY() + (drone.lerpY - drone.getY()) / drone.lerpSteps;
         double d2 = drone.getZ() + (drone.lerpZ - drone.getZ()) / drone.lerpSteps;
         drone.setPos(d0, d1, d2);
         drone.lerpSteps--;
      }

      float dot = drone.qRotation.x * syncedQ.x + drone.qRotation.y * syncedQ.y + drone.qRotation.z * syncedQ.z + drone.qRotation.w * syncedQ.w;
      if (!Float.isFinite(dot)) {
         dot = 1.0F;
      }

      if (dot < 0.0F) {
         syncedQ.mul(-1.0F);
         dot = -dot;
      }

      if (drone.isControlledByLocalPlayer() && drone.isArmed()) {
         if (drone.clientRotationPrediction == null) {
            drone.clientRotationPrediction = new FpvRotationPrediction();
         }

         drone.clientRotationPrediction
            .reconcile(syncedQ, (Integer)drone.getEntityData().get(FpvDroneEntity.DATA_CONTROL_ACK), drone.qRotation, drone.dronePhysics);
      } else if (dot < 0.15F) {
         drone.qRotation.set(syncedQ);
      } else {
         float alpha = drone.lerpSteps > 0 ? Mth.clamp(2.4F / Math.max(1, drone.lerpSteps), 0.35F, 0.72F) : 0.55F;
         drone.qRotation.slerp(syncedQ, alpha);
         drone.qRotation.normalize();
      }

      if (!drone.isControlledByLocalPlayer() || !drone.isArmed()) {
         if (drone.clientRotationPrediction != null) {
            drone.clientRotationPrediction.reset();
         }

         drone.dronePhysics.stopRotation();
      }

      FpvDroneFlight.applyVisualOrientationFromQuaternion(drone, drone.qRotation);
      drone.setRotation(drone.getYRot(), drone.getXRot());
      FpvDroneFlight.trackAirmodeMotor(drone);
      boolean currentlyArmed = drone.isArmed();
      if (!(Boolean)FullfudClientConfig.CLIENT.fpvUseLocalEntityAudio.get()) {
         float currentThrust = drone.getThrust();
         float volumeMult = 0.2F;
         if (currentlyArmed && !drone.wasArmedClient) {
            drone.level()
               .playLocalSound(
                  drone.getX(),
                  drone.getY(),
                  drone.getZ(),
                  (SoundEvent)FullfudRegistries.FPV_ENGINE_START.get(),
                  SoundSource.NEUTRAL,
                  0.2F,
                  1.0F,
                  false
               );
         }

         if (!currentlyArmed && drone.wasArmedClient) {
            drone.level()
               .playLocalSound(
                  drone.getX(),
                  drone.getY(),
                  drone.getZ(),
                  (SoundEvent)FullfudRegistries.FPV_ENGINE_STOP.get(),
                  SoundSource.NEUTRAL,
                  0.2F,
                  1.0F,
                  false
               );
         }

         Minecraft mc = Minecraft.getInstance();
         if (currentlyArmed
            && currentThrust > 0.01F
            && (drone.clientSoundInstance == null || !mc.getSoundManager().isActive((FpvEngineSoundInstance)drone.clientSoundInstance))) {
            FpvEngineSoundInstance sound = new FpvEngineSoundInstance(drone);
            mc.getSoundManager().play(sound);
            drone.clientSoundInstance = sound;
         }

         drone.wasArmedClient = currentlyArmed;
      } else {
         if (drone.clientSoundInstance instanceof FpvEngineSoundInstance sound) {
            sound.stopSound();
         }

         drone.clientSoundInstance = null;
         drone.wasArmedClient = currentlyArmed;
      }
   }
}
