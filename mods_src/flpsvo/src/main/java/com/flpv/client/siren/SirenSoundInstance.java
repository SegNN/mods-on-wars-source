package com.flpv.client.siren;

import com.flpv.FLPVSoundEvents;
import com.flpv.siren.SirenAcoustics;
import com.flpv.siren.SirenBlockEntity;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

public class SirenSoundInstance extends AbstractTickableSoundInstance {
   private final SirenBlockEntity siren;
   private final SirenSoundInstance.Layer layer;

   public SirenSoundInstance(SirenBlockEntity var1, SirenSoundInstance.Layer var2) {
      super(var2.event(), SoundSource.BLOCKS, SoundInstance.createUnseededRandom());
      this.siren = var1;
      this.layer = var2;
      this.looping = true;
      this.delay = 0;
      this.relative = false;
      this.attenuation = Attenuation.LINEAR;
      this.x = var1.getBlockPos().getX() + 0.5;
      this.y = var1.getBlockPos().getY() + 0.6;
      this.z = var1.getBlockPos().getZ() + 0.5;
      this.update();
   }

   private void update() {
      float var1 = this.siren.getSpeedFraction();
      float var2 = var1 * this.siren.getPitchFactor();
      if (this.layer == SirenSoundInstance.Layer.HI) {
         this.pitch = SirenAcoustics.hiPitch(var2);
         this.volume = SirenAcoustics.hiGain(var1);
      } else {
         this.pitch = SirenAcoustics.loPitch(var2);
         this.volume = SirenAcoustics.loGain(var1);
      }
   }

   public WeighedSoundEvents resolve(SoundManager var1) {
      WeighedSoundEvents var2 = super.resolve(var1);
      Sound var3 = this.sound;
      short var4 = 256;
      if (var3 != null && var3 != SoundManager.EMPTY_SOUND && var3 != SoundManager.INTENTIONALLY_EMPTY_SOUND && var3.getAttenuationDistance() != var4) {
         this.sound = new Sound(
            var3.getLocation().toString(), var3.getVolume(), var3.getPitch(), var3.getWeight(), var3.getType(), var3.shouldStream(), var3.shouldPreload(), var4
         );
      }

      return var2;
   }

   public void tick() {
      if (!this.siren.isRemoved() && this.siren.getLevel() != null && !(this.siren.getSpeedFraction() <= 0.03F)) {
         this.update();
      } else {
         this.stop();
      }
   }

   public boolean canStartSilent() {
      return true;
   }

   public boolean canPlaySound() {
      return !this.siren.isRemoved();
   }

   public static enum Layer {
      HI,
      LO;

      SoundEvent event() {
         return this == HI ? (SoundEvent)FLPVSoundEvents.SIREN_TONE_HI.get() : (SoundEvent)FLPVSoundEvents.SIREN_TONE_LO.get();
      }
   }
}
