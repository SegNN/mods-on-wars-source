package com.flpv.mixin;

import net.minecraft.advancements.Advancement;
import net.minecraft.server.PlayerAdvancements;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({PlayerAdvancements.class})
public abstract class NoAdvancementsMixin {
   @Unique
   private static final boolean flpv$DEAF = !"true".equals(System.getProperty("flpv.advancementListeners"));

   @Inject(
      method = {"award", "m_135988_"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private void flpv$noAdvancements(Advancement var1, String var2, CallbackInfoReturnable<Boolean> var3) {
      if (var1 != null && var1.getDisplay() != null) {
         var3.setReturnValue(false);
      }
   }

   @Inject(
      method = {"registerListeners(Lnet/minecraft/advancements/Advancement;)V", "m_136004_(Lnet/minecraft/advancements/Advancement;)V"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private void flpv$noListeners(Advancement var1, CallbackInfo var2) {
      if (flpv$DEAF && var1.getDisplay() != null) {
         var2.cancel();
      }
   }
}
