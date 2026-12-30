package com.fullfud.fullfud.client.sound;

import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public final class ConcussionRingSoundInstance extends AbstractTickableSoundInstance {
   private final float ear;

   public ConcussionRingSoundInstance(SoundEvent sound, float ear) {
      super(sound, SoundSource.MASTER, RandomSource.create());
      this.ear = ear;
      this.looping = true;
      this.delay = 0;
      this.relative = true;
      this.attenuation = Attenuation.NONE;
      this.x = ear;
      this.y = 0.0;
      this.z = 0.0;
      this.volume = 1.0E-4F;
      this.pitch = ConcussionEffect.ringPitch(ear);
   }

   public void tick() {
      if (!ConcussionEffect.isActive()) {
         this.stop();
      } else {
         this.volume = Math.max(1.0E-4F, ConcussionEffect.ringVolume(this.ear));
         this.pitch = ConcussionEffect.ringPitch(this.ear);
      }
   }

   public boolean canStartSilent() {
      return true;
   }
}
