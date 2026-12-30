package com.flpv.mixin;

import com.tacz.guns.client.event.RenderHeadShotAABB;
import net.minecraft.client.Minecraft;
import net.minecraftforge.client.event.RenderLivingEvent.Post;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {RenderHeadShotAABB.class},
   remap = false
)
public class TaczRenderHeadShotAABBMixin {
   @Inject(
      method = {"onRenderEntity"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private static void disableReducedDebugHeadshotHitbox(Post<?, ?> var0, CallbackInfo var1) {
      Minecraft var2 = Minecraft.getInstance();
      if (var2 != null && var2.showOnlyReducedInfo()) {
         var1.cancel();
      }
   }
}
