package com.flpv.mixin;

import net.minecraft.client.Options;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(
   targets = {"net.irisshaders.iris.pathways.HandRenderer"},
   remap = false
)
public abstract class OculusHandF1Mixin {
   @Redirect(
      method = {"canRender"},
      at = @At(
         value = "FIELD",
         target = "Lnet/minecraft/client/Options;f_92062_:Z"
      ),
      remap = false,
      require = 0
   )
   private boolean flpv$handsUnderF1(Options var1) {
      return false;
   }

   @Redirect(
      method = {"canRender"},
      at = @At(
         value = "FIELD",
         target = "Lnet/minecraft/client/Options;hideGui:Z"
      ),
      remap = false,
      require = 0
   )
   private boolean flpv$handsUnderF1Dev(Options var1) {
      return false;
   }
}
