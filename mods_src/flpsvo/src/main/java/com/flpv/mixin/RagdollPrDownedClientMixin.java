package com.flpv.mixin;

import net.minecraft.client.Minecraft;
import net.minecraftforge.client.event.RenderGuiEvent.Post;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(
   targets = {"com.raiiiden.ragdollifiedpr.client.DownedClientEvents"},
   remap = false
)
public class RagdollPrDownedClientMixin {
   @Inject(
      method = {"renderGiveUpPrompt"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private static void flpv$ownPrompt(Post var0, double var1, CallbackInfo var3) {
      var3.cancel();
   }

   @Inject(
      method = {"shouldShowReviveProgress"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private static void flpv$ownReviveBar(Minecraft var0, CallbackInfoReturnable<Boolean> var1) {
      var1.setReturnValue(false);
   }
}
