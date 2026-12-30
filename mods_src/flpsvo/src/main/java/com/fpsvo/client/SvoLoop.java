package com.fpsvo.client;

import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

final class SvoLoop extends AbstractTickableSoundInstance {
   private final boolean storm;
   private int quiet;

   SvoLoop(boolean var1) {
      super(SoundEvent.createVariableRangeEvent(new ResourceLocation("fpsvo", var1 ? "blizzard" : "wind")), SoundSource.WEATHER, SoundInstance.createUnseededRandom());
      this.storm = var1;
      this.looping = true;
      this.delay = 0;
      this.volume = 0.01F;
      this.relative = true;
      this.attenuation = Attenuation.NONE;
   }

   public void tick() {
      float var1 = SvoClient.loopVolume(this.storm);
      this.volume = Math.max(0.001F, var1);
      this.quiet = var1 < 0.005F ? this.quiet + 1 : 0;
      if (this.quiet > 20) {
         this.stop();
      }
   }
}
