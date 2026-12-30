package com.flpv.mixin.screens;

import com.flpv.client.screens.FPLoadingBrand;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.LoadingOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({LoadingOverlay.class})
public abstract class LoadingOverlayScreensMixin {
   @Inject(
      method = {"render(Lnet/minecraft/client/gui/GuiGraphics;IIF)V", "m_88315_(Lnet/minecraft/client/gui/GuiGraphics;IIF)V"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private void flpv$screensPaint(GuiGraphics var1, int var2, int var3, float var4, CallbackInfo var5) {
      if (FPLoadingBrand.instead((LoadingOverlay)(Object)this, var1, var2, var3, var4)) {
         var5.cancel();
      }
   }
}
