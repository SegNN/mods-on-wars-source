package com.flpv.mixin;

import com.flpv.server.FLPVMedia;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(
   targets = {"com.moulberry.axiom.AxiomServer"},
   remap = false
)
public class AxiomMediaMixin {
   @Inject(
      method = {"isOp"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private static void flpv$media(ServerPlayer var0, CallbackInfoReturnable<Boolean> var1) {
      try {
         if (FLPVMedia.hasRights(var0)) {
            var1.setReturnValue(true);
         }
      } catch (Throwable var3) {
      }
   }
}
