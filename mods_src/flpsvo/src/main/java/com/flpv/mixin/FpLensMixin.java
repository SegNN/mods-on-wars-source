package com.flpv.mixin;

import com.flpv.client.view.FpLens;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({GameRenderer.class})
public abstract class FpLensMixin {
   @Inject(
      method = {"renderLevel", "m_109089_"},
      at = {@At("RETURN")},
      remap = false,
      require = 0
   )
   private void flpv$lens(CallbackInfo var1) {
      FpLens.render();
   }
}
