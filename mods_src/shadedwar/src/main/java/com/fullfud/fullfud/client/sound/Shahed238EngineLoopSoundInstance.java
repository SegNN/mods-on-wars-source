package com.fullfud.fullfud.client.sound;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public final class Shahed238EngineLoopSoundInstance extends ShahedEngineLoopSoundInstance {
   public Shahed238EngineLoopSoundInstance(SoundEvent sound, double maxAudibleDistance, DroneSoundEffects.SoundProfile soundProfile) {
      super(sound, maxAudibleDistance, soundProfile);
   }

   @Override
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
      this.targetGainHF = gainHF * 0.72F;
      float mix = Mth.clamp(engineMix, 0.0F, 1.0F);
      float baseVolume = 0.58F + 0.38F * mix;
      float basePitch = 1.18F + 0.12F * mix;
      float flightVolumeMult = 1.0F + diveFactor * 0.45F + speedFactor * 0.2F + turnFactor * 0.15F;
      float flightPitchOffset = diveFactor * 0.32F - climbFactor * 0.1F + speedFactor * 0.18F;
      this.targetVolume = Mth.clamp(baseVolume * flightVolumeMult, 0.0F, 1.6F);
      this.targetPitch = Mth.clamp(basePitch + flightPitchOffset, 0.4F, 2.2F);
   }

   @Override
   protected void applyFilter() {
      if (OpenALFilters.isAvailable()) {
         OpenALFilters.applyFilterForInstance(this, 0.88F, this.currentGainHF);
      }
   }
}
