package com.flpv.mixin;

import com.flpv.server.admin.FLPVVanish;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(
   targets = {"de.maxhenkel.voicechat.intercompatibility.ForgeCommonCompatibilityManager"},
   remap = false
)
public class VoicechatVanishMixin {
   @Inject(
      method = {"canSee"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private void flpv$vanished(ServerPlayer var1, ServerPlayer var2, CallbackInfoReturnable<Boolean> var3) {
      try {
         if (FLPVVanish.hides(var2, var1)) {
            var3.setReturnValue(false);
         }
      } catch (Throwable var5) {
      }
   }
}
