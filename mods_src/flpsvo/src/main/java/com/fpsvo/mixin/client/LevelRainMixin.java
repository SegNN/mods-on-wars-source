package com.fpsvo.mixin.client;

import com.fpsvo.client.SvoClient;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({Level.class})
public class LevelRainMixin {
   @Inject(
      method = {"getRainLevel", "m_46722_"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private void fpsvo$rain(float var1, CallbackInfoReturnable<Float> var2) {
      if (SvoClient.rainOverride >= 0.0F && ((Level)(Object)this).isClientSide) {
         var2.setReturnValue(SvoClient.rainOverride);
      }
   }

   @Inject(
      method = {"getThunderLevel", "m_46661_"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private void fpsvo$thunder(float var1, CallbackInfoReturnable<Float> var2) {
      if (SvoClient.rainOverride >= 0.0F && ((Level)(Object)this).isClientSide) {
         var2.setReturnValue(SvoClient.shaderThunder);
      }
   }
}
