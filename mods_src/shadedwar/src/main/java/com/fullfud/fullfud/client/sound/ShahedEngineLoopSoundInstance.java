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
public class ShahedEngineLoopSoundInstance extends AbstractTickableSoundInstance {
   protected static final int MAX_FADE_TICKS = 60;
   protected static final long TIMEOUT_TICKS = 20L;
   protected long lastUpdateTick = -1L;
   protected boolean dying;
   protected int fadeTicks;
   protected float targetVolume;
   protected float targetPitch = 1.0F;
   protected float targetDopplerPitch = 1.0F;
   protected float currentDopplerPitch = 1.0F;
   protected float targetGainHF = 1.0F;
   protected float currentGainHF = 1.0F;
   protected final double maxAudibleDistance;
   protected final DroneSoundEffects.SoundProfile soundProfile;

   public ShahedEngineLoopSoundInstance(SoundEvent sound, double maxAudibleDistance, DroneSoundEffects.SoundProfile soundProfile) {
      super(sound, SoundSource.AMBIENT, SoundInstance.createUnseededRandom());
      this.looping = true;
      this.delay = 0;
      this.relative = false;
      this.attenuation = Attenuation.NONE;
      this.volume = 0.0F;
      this.pitch = 1.0F;
      this.maxAudibleDistance = maxAudibleDistance;
      this.soundProfile = soundProfile;
   }

   public void update(
      double x,
      double y,
      double z,
      float engineMix,
      float diveFactor,
      float climbFactor,
      float speedFactor,
      float turnFactor,
      float dopplerPitch,
      float gainHF,
      long gameTick
   ) {
      this.x = x;
      this.y = y;
      this.z = z;
      this.lastUpdateTick = gameTick;
      this.dying = false;
      this.targetDopplerPitch = dopplerPitch;
      this.targetGainHF = gainHF;
      float mix = Mth.clamp(engineMix, 0.0F, 1.0F);
      float flightVolumeMult = 1.0F + diveFactor * 0.9F + speedFactor * 0.35F + turnFactor * 0.25F;
      float flightPitchOffset = diveFactor * 0.8F - climbFactor * 0.2F + turnFactor * 0.4F;
      float baseVolume = 1.5F + 2.5F * mix;
      float basePitch = 0.7F + 0.25F * mix;
      this.targetVolume = Mth.clamp(baseVolume * flightVolumeMult, 0.0F, 8.0F);
      float speedPitchMult = Mth.clamp(speedFactor * 0.3F, 0.0F, 0.5F);
      this.targetPitch = Mth.clamp(basePitch + flightPitchOffset + speedPitchMult, 0.2F, 2.0F);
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
         if (this.lastUpdateTick >= 0L && now - this.lastUpdateTick > 20L) {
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
         } else if (this.fadeTicks < 60) {
            this.fadeTicks++;
         }

         this.currentDopplerPitch = Mth.lerp(0.2F, this.currentDopplerPitch, this.targetDopplerPitch);
         this.currentGainHF = Mth.lerp(0.15F, this.currentGainHF, this.targetGainHF);
         float distanceVolumeFactor = 1.0F;
         if (minecraft.getCameraEntity() != null) {
            double distance = minecraft.getCameraEntity().position().distanceTo(new Vec3(this.x, this.y, this.z));
            distanceVolumeFactor = DroneSoundEffects.computeDistanceVolumeFactor(distance, this.maxAudibleDistance, this.soundProfile);
         }

         float fadeMultiplier = this.fadeTicks / 60.0F;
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

   protected void applyFilter() {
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
