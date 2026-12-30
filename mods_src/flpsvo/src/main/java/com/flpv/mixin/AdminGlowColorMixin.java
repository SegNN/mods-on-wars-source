package com.flpv.mixin;

import com.flpv.client.hud.FLPVAdminTagsClient;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({Entity.class})
public class AdminGlowColorMixin {
   @Inject(
      method = {"getTeamColor", "m_19876_"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private void flpv$sideColor(CallbackInfoReturnable<Integer> var1) {
      int var2 = FLPVAdminTagsClient.glowColor((Entity)(Object)this);
      if (var2 != 0) {
         var1.setReturnValue(var2);
      }
   }
}
