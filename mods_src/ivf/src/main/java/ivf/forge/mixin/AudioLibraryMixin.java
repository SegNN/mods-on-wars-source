package ivf.forge.mixin;

import com.mojang.blaze3d.audio.Library;
import ivf.forge.client.audio.EfxReverb;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({Library.class})
public abstract class AudioLibraryMixin {
   @Inject(
      method = {"init"},
      at = {@At("TAIL")}
   )
   private void ivf$opened(CallbackInfo ci) {
      EfxReverb.reset();
   }

   @Inject(
      method = {"cleanup"},
      at = {@At("HEAD")}
   )
   private void ivf$closing(CallbackInfo ci) {
      EfxReverb.reset();
   }
}
