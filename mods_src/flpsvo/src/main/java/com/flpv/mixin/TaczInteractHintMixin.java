package com.flpv.mixin;

import com.tacz.guns.client.gui.overlay.InteractKeyTextOverlay;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {InteractKeyTextOverlay.class},
   remap = false
)
public abstract class TaczInteractHintMixin {
   @Inject(
      method = {"render"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void flpv$noInteractHint(ForgeGui var1, GuiGraphics var2, float var3, int var4, int var5, CallbackInfo var6) {
      var6.cancel();
   }
}
