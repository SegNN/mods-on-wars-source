package com.fullfud.fullfud.client.sound;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public final class FpvRotorSoundInstance extends AbstractTickableSoundInstance {
   private static final int SILENT_TICKS_BEFORE_STOP = 20;
   private float targetVolume;
   private float targetPitch = 1.0F;
   private float gainHF = 1.0F;
   private int silentTicks;

   public FpvRotorSoundInstance(SoundEvent sound, boolean pilot) {
      super(sound, pilot ? SoundSource.PLAYERS : SoundSource.AMBIENT, SoundInstance.createUnseededRandom());
      this.looping = true;
      this.delay = 0;
      this.relative = pilot;
      this.attenuation = Attenuation.NONE;
      this.volume = 0.0F;
      this.pitch = 1.0F;
   }

   public void update(double px, double py, double pz, float volume, float pitch, float hf) {
      if (!this.relative) {
         this.x = px;
         this.y = py;
         this.z = pz;
      }

      this.targetVolume = Mth.clamp(volume, 0.0F, 1.0F);
      this.targetPitch = Mth.clamp(pitch, 0.5F, 2.0F);
      this.gainHF = Mth.clamp(hf, 0.0F, 1.0F);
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
      if (minecraft.level != null && !minecraft.isPaused()) {
         this.volume = Mth.lerp(0.6F, this.volume, this.targetVolume);
         this.pitch = Mth.lerp(0.7F, this.pitch, this.targetPitch);
         if (OpenALFilters.isAvailable()) {
            OpenALFilters.applyFilterForInstance(this, 1.0F, this.gainHF);
         }

         this.silentTicks = this.targetVolume <= 1.0E-4F ? this.silentTicks + 1 : 0;
         if (this.silentTicks > 20) {
            this.forceStop();
         }
      } else {
         this.forceStop();
      }
   }

   private void removeFilter() {
      if (OpenALFilters.isAvailable()) {
         OpenALFilters.removeFilterForInstance(this);
      }
   }
}
