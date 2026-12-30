package com.flpv.mixin;

import com.flpv.client.VoxySheet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(
   targets = {"me.cortex.voxy.client.core.gl.GlTexture"},
   remap = false
)
public abstract class VoxySheetMixin {
   @Redirect(
      method = {"store"},
      at = @At(
         value = "INVOKE",
         target = "Lorg/lwjgl/opengl/GL45C;glTextureStorage2D(IIIII)V"
      ),
      remap = false,
      require = 0
   )
   private void flpv$lay(int var1, int var2, int var3, int var4, int var5) {
      VoxySheet.lay(var1, var2, var3, var4, var5);
   }
}
