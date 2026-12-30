package ivf.forge.mixin;

import com.mojang.blaze3d.audio.Library;
import ivf.forge.client.audio.GameAudioCapture;
import java.nio.IntBuffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({Library.class})
public abstract class AudioCaptureLibraryMixin {
   @Inject(
      method = {"openDeviceOrFallback"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private static void ivf$device(String name, CallbackInfoReturnable<Long> ci) {
      ci.setReturnValue(GameAudioCapture.open());
   }

   @Inject(
      method = {"setHrtf"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void ivf$hrtf(boolean enabled, CallbackInfo ci) {
      ci.cancel();
   }

   @Redirect(
      method = {"init"},
      at = @At(
         value = "INVOKE",
         target = "Lorg/lwjgl/openal/ALC10;alcCreateContext(JLjava/nio/IntBuffer;)J",
         remap = false
      )
   )
   private long ivf$context(long device, IntBuffer attributes) {
      return GameAudioCapture.context(device);
   }
}
