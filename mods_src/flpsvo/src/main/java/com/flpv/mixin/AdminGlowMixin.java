package com.flpv.mixin;

import com.flpv.client.hud.FLPVAdminTagsClient;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({Minecraft.class})
public class AdminGlowMixin {
   @Inject(
      method = {"shouldEntityAppearGlowing", "m_91314_"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private void flpv$adminGlow(Entity var1, CallbackInfoReturnable<Boolean> var2) {
      if (FLPVAdminTagsClient.glows(var1)) {
         var2.setReturnValue(true);
      }
   }
}
