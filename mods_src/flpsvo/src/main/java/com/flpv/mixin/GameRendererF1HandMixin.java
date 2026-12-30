package com.flpv.mixin;

import net.minecraft.client.Options;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin({GameRenderer.class})
public abstract class GameRendererF1HandMixin {
   @Redirect(
      method = {"renderItemInHand", "m_109120_"},
      at = @At(
         value = "FIELD",
         target = "Lnet/minecraft/client/Options;hideGui:Z"
      ),
      remap = false,
      require = 0
   )
   private boolean flpv$handsUnderF1(Options var1) {
      return false;
   }

   @Redirect(
      method = {"renderItemInHand", "m_109120_"},
      at = @At(
         value = "FIELD",
         target = "Lnet/minecraft/client/Options;f_92062_:Z"
      ),
      remap = false,
      require = 0
   )
   private boolean flpv$handsUnderF1Srg(Options var1) {
      return false;
   }
}
