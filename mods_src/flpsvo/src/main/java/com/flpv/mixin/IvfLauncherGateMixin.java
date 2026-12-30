package com.flpv.mixin;

import com.flpv.server.FLPVWeaponResearchGate;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
   targets = {"ivf.forge.launcher.LauncherServer"},
   remap = false
)
public abstract class IvfLauncherGateMixin {
   @Inject(
      method = {"fire(Lnet/minecraft/server/level/ServerPlayer;II)V"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private static void flpv$fire(ServerPlayer var0, int var1, int var2, CallbackInfo var3) {
      if (FLPVWeaponResearchGate.denyMainHand(var0)) {
         var3.cancel();
      }
   }

   @Inject(
      method = {"reload(Lnet/minecraft/server/level/ServerPlayer;)V"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private static void flpv$reload(ServerPlayer var0, CallbackInfo var1) {
      if (FLPVWeaponResearchGate.denyMainHand(var0)) {
         var1.cancel();
      }
   }
}
