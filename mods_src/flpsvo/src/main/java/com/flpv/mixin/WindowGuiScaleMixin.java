package com.flpv.mixin;

import com.mojang.blaze3d.platform.Window;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({Window.class})
public class WindowGuiScaleMixin {
   private static final int MAX_GUI_SCALE = 4;

   @Inject(
      method = {"calculateScale(IZ)I", "m_85385_(IZ)I"},
      at = {@At("RETURN")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private void flpv$capGuiScale(int var1, boolean var2, CallbackInfoReturnable<Integer> var3) {
      if ((Integer)var3.getReturnValue() > 4) {
         var3.setReturnValue(4);
      }
   }
}
