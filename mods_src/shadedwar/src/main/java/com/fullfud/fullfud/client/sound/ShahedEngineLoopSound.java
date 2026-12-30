package com.fullfud.fullfud.client.sound;

import com.fullfud.fullfud.common.entity.ShahedDroneEntity;
import com.fullfud.fullfud.core.FullfudRegistries;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

public class ShahedEngineLoopSound extends AbstractTickableSoundInstance {
   private final ShahedDroneEntity drone;
   private float targetVolume = 0.0F;
   private float targetPitch = 1.0F;
   private float smoothedTurn = 0.0F;

   public ShahedEngineLoopSound(ShahedDroneEntity drone) {
      super((SoundEvent)FullfudRegistries.SHAHED_ENGINE_LOOP.get(), SoundSource.NEUTRAL, RandomSource.create());
      this.drone = drone;
      this.looping = true;
      this.attenuation = Attenuation.NONE;
      this.relative = false;
      this.delay = 0;
      this.volume = 0.0F;
      this.pitch = 1.0F;
   }

   public void setEngineMix(float thrust) {
      float clamped = Mth.clamp(thrust, 0.0F, 1.0F);
      this.targetVolume = 0.3F + clamped * 0.7F;
      this.targetPitch = 0.85F + clamped * 0.35F;
      this.volume = this.targetVolume;
      this.pitch = this.targetPitch;
   }

   public void tick() {
      if (!this.drone.isRemoved() && this.drone.isAlive()) {
         this.x = this.drone.getX();
         this.y = this.drone.getY();
         this.z = this.drone.getZ();
         Vec3 motion = this.drone.getDeltaMovement();
         double speed = motion.length();
         float diveFactor = (float)Mth.clamp(-motion.y / 1.4, 0.0, 1.4);
         float climbFactor = (float)Mth.clamp(motion.y / 1.8, 0.0, 1.0);
         float speedFactor = (float)Mth.clamp(speed / 40.0, 0.0, 1.0);
         float rawTurn = (float)Mth.clamp(Math.abs(Mth.wrapDegrees(this.drone.getYRot() - this.drone.yRotO)) / 8.0F, 0.0, 1.0);
         this.smoothedTurn = Mth.lerp(0.08F, this.smoothedTurn, rawTurn);
         float flightVolumeMult = 1.0F + diveFactor * 0.9F + speedFactor * 0.35F + this.smoothedTurn * 0.25F;
         float flightPitchOffset = diveFactor * 1.15F - climbFactor * 0.25F + speedFactor * 0.18F + this.smoothedTurn * 0.75F;
         float distanceFactor = 1.0F;
         Minecraft minecraft = Minecraft.getInstance();
         if (minecraft != null && minecraft.getCameraEntity() != null) {
            double dist = minecraft.getCameraEntity().distanceTo(this.drone);
            double norm = Mth.clamp(dist / 700.0, 0.0, 1.0);
            distanceFactor = (float)Math.pow(1.0 - norm, 1.4);
         }

         float desiredVolume = this.targetVolume * flightVolumeMult * distanceFactor;
         float desiredPitch = this.targetPitch + flightPitchOffset;
         this.volume = Mth.lerp(0.2F, this.volume, desiredVolume);
         this.pitch = Mth.lerp(0.25F, this.pitch, desiredPitch);
      } else {
         this.stop();
      }
   }

   public void stopSound() {
      this.stop();
   }
}
