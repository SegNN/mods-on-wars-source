package ivf.forge.mixin;

import ivf.forge.client.audio.GameAudioCapture;
import net.minecraft.client.Camera;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.client.sounds.SoundEngineExecutor;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({SoundEngine.class})
public abstract class AudioCaptureEngineMixin {
   @Shadow
   @Final
   private SoundEngineExecutor executor;

   @Inject(
      method = {"updateSource"},
      at = {@At("TAIL")}
   )
   private void ivf$capture(Camera camera, CallbackInfo ci) {
      GameAudioCapture.frame(this.executor);
   }
}
