package com.flpv.mixin;

import net.minecraft.client.GameNarrator;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin({KeyboardHandler.class})
public abstract class NarratorHotkeyMixin {
   @Redirect(
      method = {"keyPress", "m_90893_"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/GameNarrator;isActive()Z",
         remap = false
      ),
      remap = false,
      require = 0
   )
   private boolean flpv$inMenusOnly(GameNarrator var1) {
      return Minecraft.getInstance().screen != null && var1.isActive();
   }

   @Redirect(
      method = {"keyPress", "m_90893_"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/GameNarrator;m_93316_()Z",
         remap = false
      ),
      remap = false,
      require = 0
   )
   private boolean flpv$inMenusOnlySrg(GameNarrator var1) {
      return Minecraft.getInstance().screen != null && var1.isActive();
   }
}
