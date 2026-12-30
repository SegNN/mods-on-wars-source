package com.flpv.mixin;

import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.client.event.sound.PlaySoundSourceEvent;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
   targets = {"me.xjqsh.lrtactical.client.audio.SoundHandler"},
   remap = false
)
public class LrTacticalSoundHandlerMixin {
   @Inject(
      method = {"onPlaySoundSource"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private void flpv$onPlaySoundSourceSafe(PlaySoundSourceEvent var1, CallbackInfo var2) {
      var2.cancel();
   }

   @Inject(
      method = {"lowerInitialVolume"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private void flpv$onLowerInitialVolume(PlaySoundEvent var1, CallbackInfo var2) {
      var2.cancel();
   }

   @Inject(
      method = {"deafenPlayer"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private void flpv$onDeafenPlayer(ClientTickEvent var1, CallbackInfo var2) {
      var2.cancel();
   }
}
