package com.flpv.mixin;

import com.tacz.guns.api.item.IGun;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
   targets = {"com.locknar.taczammocheck.client.AmmoCheckThirdPersonClient"},
   remap = false
)
public class LocknarAmmoPoseMixin {
   @Inject(
      method = {"apply"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private static void flpv$gunInHand(AbstractClientPlayer var0, PlayerModel<?> var1, CallbackInfo var2) {
      if (IGun.getIGunOrNull(var0.getMainHandItem()) == null) {
         var2.cancel();
      }
   }

   @ModifyVariable(
      method = {"apply"},
      at = @At("STORE"),
      ordinal = 0,
      remap = false,
      require = 0
   )
   private static String flpv$named(String var0) {
      return var0 == null ? "" : var0;
   }
}
