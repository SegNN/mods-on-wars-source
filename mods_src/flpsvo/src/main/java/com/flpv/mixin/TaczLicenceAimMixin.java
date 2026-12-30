package com.flpv.mixin;

import com.flpv.client.FLPVLicenceClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Pseudo
@Mixin(
   targets = {"com.tacz.guns.client.gameplay.LocalPlayerAim"},
   remap = false
)
public abstract class TaczLicenceAimMixin {
   @ModifyVariable(
      method = {"aim"},
      at = @At("HEAD"),
      argsOnly = true,
      remap = false,
      require = 0
   )
   private boolean flpv$noAimWithoutLicence(boolean var1) {
      return var1 && !FLPVLicenceClient.refuseAim();
   }
}
