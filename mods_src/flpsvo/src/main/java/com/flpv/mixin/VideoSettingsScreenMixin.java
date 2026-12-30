package com.flpv.mixin;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.VideoSettingsScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({VideoSettingsScreen.class})
public abstract class VideoSettingsScreenMixin extends Screen {
   protected VideoSettingsScreenMixin(Component var1) {
      super(var1);
   }

   @Inject(
      method = {"init", "m_7856_", "a"},
      at = {@At("TAIL")},
      remap = false
   )
   private void flpv$removeShaderButtons(CallbackInfo var1) {
   }
}
