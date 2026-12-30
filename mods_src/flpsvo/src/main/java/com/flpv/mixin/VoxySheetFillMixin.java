package com.flpv.mixin;

import com.flpv.client.VoxySheet;
import org.lwjgl.opengl.ARBDirectStateAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(
   targets = {"me.cortex.voxy.client.core.model.ModelFactory$ModelBakeResultUpload"},
   remap = false
)
public abstract class VoxySheetFillMixin {
   @Redirect(
      method = {"upload"},
      at = @At(
         value = "INVOKE",
         target = "Lorg/lwjgl/opengl/ARBDirectStateAccess;nglTextureSubImage2D(IIIIIIIIJ)V"
      ),
      remap = false,
      require = 0
   )
   private void flpv$need(int var1, int var2, int var3, int var4, int var5, int var6, int var7, int var8, long var9) {
      VoxySheet.need(var1, var4 + var6 << var2);
      ARBDirectStateAccess.nglTextureSubImage2D(var1, var2, var3, var4, var5, var6, var7, var8, var9);
   }
}
