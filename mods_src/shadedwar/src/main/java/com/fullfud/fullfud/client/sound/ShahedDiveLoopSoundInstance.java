package com.fullfud.fullfud.client.sound;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public final class ShahedDiveLoopSoundInstance extends AbstractTickableSoundInstance {
   private static final int MAX_FADE_TICKS = 50;
   private static final long TIMEOUT_TICKS = 15L;
   private long lastUpdateTick = -1L;
   private boolean dying;
   private int fadeTicks;
   private float targetVolume;
   private float targetPitch = 0.9F;
   private float targetDopplerPitch = 1.0F;
   private float currentDopplerPitch = 1.0F;
   private float targetGainHF = 1.0F;
   private float currentGainHF = 1.0F;
   private final double maxAudibleDistance;
   private final DroneSoundEffects.SoundProfile soundProfile;

   public ShahedDiveLoopSoundInstance(SoundEvent sound, double maxAudibleDistance, DroneSoundEffects.SoundProfile soundProfile) {
      super(sound, SoundSource.AMBIENT, SoundInstance.createUnseededRandom());
      this.looping = true;
      this.delay = 0;
      this.relative = false;
      this.attenuation = Attenuation.NONE;
      this.volume = 0.0F;
      this.pitch = 0.9F;
      this.maxAudibleDistance = maxAudibleDistance;
      this.soundProfile = soundProfile;
   }

   public void update(double x, double y, double z, float diveIntensity, float speedFactor, float dopplerPitch, float gainHF, long gameTick) {
      this.x = x;
      this.y = y;
      this.z = z;
      this.lastUpdateTick = gameTick;
      this.dying = false;
      this.targetDopplerPitch = dopplerPitch;
      this.targetGainHF = gainHF;
      float dive = Mth.clamp(diveIntensity, 0.0F, 1.6F);
      float speed = Mth.clamp(speedFactor, 0.0F, 1.0F);
      this.targetVolume = Mth.clamp(2.0F + dive * 2.5F + speed * 0.5F, 0.0F, 8.0F);
      float speedPitchMult = Mth.clamp(speed * 0.3F, 0.0F, 0.4F);
      this.targetPitch = Mth.clamp(0.9F + dive * 0.5F + speedPitchMult, 0.2F, 2.0F);
   }

   public void requestFadeOut() {
      this.dying = true;
   }

   public void keepAlive(long gameTick) {
      this.lastUpdateTick = gameTick;
   }

   public void extrapolate(double newX, double newY, double newZ, float dopplerPitch, float gainHF, long gameTick) {
      this.x = newX;
      this.y = newY;
      this.z = newZ;
      this.targetDopplerPitch = dopplerPitch;
      this.targetGainHF = gainHF;
      this.lastUpdateTick = gameTick;
   }

   public void forceStop() {
      this.removeFilter();
      this.stop();
   }

   public boolean canStartSilent() {
      return true;
   }

   public void tick() {
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft != null && minecraft.level != null && !minecraft.isPaused()) {
         long now = minecraft.level.getGameTime();
         if (this.lastUpdateTick >= 0L && now - this.lastUpdateTick > 15L) {
            this.dying = true;
         }

         if (this.dying) {
            if (this.fadeTicks <= 0) {
               this.removeFilter();
               this.stop();
               return;
            }

            this.fadeTicks--;
            this.targetGainHF = 1.0F;
            this.targetDopplerPitch = 1.0F;
         } else if (this.fadeTicks < 50) {
            this.fadeTicks++;
         }

         this.currentDopplerPitch = Mth.lerp(0.2F, this.currentDopplerPitch, this.targetDopplerPitch);
         this.currentGainHF = Mth.lerp(0.15F, this.currentGainHF, this.targetGainHF);
         float distanceVolumeFactor = 1.0F;
         if (minecraft.getCameraEntity() != null) {
            double distance = minecraft.getCameraEntity().position().distanceTo(new Vec3(this.x, this.y, this.z));
            distanceVolumeFactor = DroneSoundEffects.computeDistanceVolumeFactor(distance, this.maxAudibleDistance, this.soundProfile);
         }

         float fadeMultiplier = this.fadeTicks / 50.0F;
         float desiredVolume = this.targetVolume * fadeMultiplier * distanceVolumeFactor;
         this.volume = Mth.lerp(0.25F, this.volume, desiredVolume);
         this.pitch = Mth.lerp(0.25F, this.pitch, this.targetPitch * this.currentDopplerPitch);
         this.applyFilter();
         if (this.volume <= 5.0E-4F && this.dying) {
            this.removeFilter();
            this.stop();
         }
      } else {
         this.removeFilter();
         this.stop();
      }
   }

   private void applyFilter() {
      if (OpenALFilters.isAvailable()) {
         OpenALFilters.applyFilterForInstance(this, 1.0F, this.currentGainHF);
      }
   }

   private void removeFilter() {
      if (OpenALFilters.isAvailable()) {
         OpenALFilters.removeFilterForInstance(this);
      }
   }
}
