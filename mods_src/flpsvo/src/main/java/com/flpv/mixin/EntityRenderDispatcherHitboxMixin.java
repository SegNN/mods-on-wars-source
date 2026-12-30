package com.flpv.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({EntityRenderDispatcher.class})
public class EntityRenderDispatcherHitboxMixin {
   @Inject(
      method = {"setRenderHitBoxes", "m_114473_"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 1
   )
   private void flpv$noHitboxesWithoutOp(boolean var1, CallbackInfo var2) {
      if (var1) {
         LocalPlayer var3 = Minecraft.getInstance().player;
         if (var3 != null && !var3.hasPermissions(2)) {
            var2.cancel();
         }
      }
   }
}
