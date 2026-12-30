package com.flpv.mixin;

import com.alrex.parcool.common.network.ActionStateSetPacket;
import com.flpv.compat.parcool.FLPVParCoolGuard;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   targets = {"com.alrex.parcool.common.network.ActionStateSetPacket$Handler"},
   remap = false
)
public class ParCoolActionStateHandlerMixin {
   @Inject(
      method = {"processPlayer"},
      at = {@At("HEAD")}
   )
   private void flpv$checkStarts(ActionStateSetPacket var1, Player var2, CallbackInfo var3) {
      FLPVParCoolGuard.filterIncoming(var1, var2);
   }
}
