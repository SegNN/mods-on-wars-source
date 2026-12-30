package com.flpv.mixin;

import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({Gui.class})
public abstract class GuiSelectedItemNameMixin {
   @Inject(
      method = {"renderSelectedItemName", "m_280295_"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private void flpv$hideSelectedItemName(GuiGraphics var1, CallbackInfo var2) {
      var2.cancel();
   }

   @Inject(
      method = {"renderSelectedItemName(Lnet/minecraft/client/gui/GuiGraphics;I)V"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private void flpv$hideSelectedItemNameForge(GuiGraphics var1, int var2, CallbackInfo var3) {
      var3.cancel();
   }
}
