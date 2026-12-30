package com.flpv.mixin;

import com.alrex.parcool.util.NetworkUtil;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.fml.LogicalSide;
import net.minecraftforge.network.NetworkEvent.Context;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(
   value = {NetworkUtil.class},
   remap = false
)
public class ParCoolNetworkUtilClientMixin {
   @Inject(
      method = {"getPlayerInPhysicalClient"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private static void flpv$onlyTheSender(UUID var0, Context var1, boolean var2, CallbackInfoReturnable<Player> var3) {
      if (var1.getDirection().getReceptionSide() == LogicalSide.SERVER) {
         ServerPlayer var4 = var1.getSender();
         if (var4 == null || !var4.getUUID().equals(var0)) {
            var3.setReturnValue(null);
         }
      }
   }
}
