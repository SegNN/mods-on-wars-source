package com.flpv.mixin;

import com.flpv.client.FLPVClientForgeEvents;
import com.flpv.client.face.LighterClient;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({EntityRenderer.class})
public class EntityRendererMixin {
   @Inject(
      method = {"shouldShowName", "m_6512_"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 1
   )
   private void onShouldShowName(Entity var1, CallbackInfoReturnable<Boolean> var2) {
      if (FLPVClientForgeEvents.hidesName(var1)) {
         var2.setReturnValue(false);
      }
   }

   @Inject(
      method = {"getPackedLightCoords", "m_114505_"},
      at = {@At("RETURN")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private void flpv$flame(Entity var1, float var2, CallbackInfoReturnable<Integer> var3) {
      if (LighterClient.anyLight()) {
         int var4 = LighterClient.lit(var1, var3.getReturnValueI());
         if (var4 != var3.getReturnValueI()) {
            var3.setReturnValue(var4);
         }
      }
   }
}
