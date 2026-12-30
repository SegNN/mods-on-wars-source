package com.flpv.mixin;

import com.flpv.client.decor.DecorAim;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({GameRenderer.class})
public abstract class GameRendererPickMixin {
   @Inject(
      method = {"pick", "m_109087_"},
      at = {@At("TAIL")},
      remap = false,
      require = 0
   )
   private void flpv$decor(float var1, CallbackInfo var2) {
      DecorAim.afterPick(var1);
   }
}
