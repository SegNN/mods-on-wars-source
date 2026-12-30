package com.flpv.mixin;

import com.alrex.parcool.util.NetworkUtil;
import com.flpv.FLPV;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.network.NetworkEvent.Context;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(
   value = {NetworkUtil.class},
   remap = false
)
public class ParCoolNetworkUtilMixin {
   @Inject(
      method = {"getPlayerInPhysicalServer"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private static void flpv$onlyTheSender(UUID var0, Context var1, CallbackInfoReturnable<Player> var2) {
      ServerPlayer var3 = var1 == null ? null : var1.getSender();
      if (var3 == null || !var3.getUUID().equals(var0)) {
         FLPV.LOGGER.warn("[FLPV] ParCool packet for another player refused: {} sent {}", var3 == null ? "?" : var3.getGameProfile().getName(), var0);
         var2.setReturnValue(null);
      }
   }
}
