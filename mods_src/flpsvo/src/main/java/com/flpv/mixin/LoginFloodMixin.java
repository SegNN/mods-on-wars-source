package com.flpv.mixin;

import com.flpv.server.LoginFlood;
import net.minecraft.network.Connection;
import net.minecraft.network.ConnectionProtocol;
import net.minecraft.network.protocol.handshake.ClientIntentionPacket;
import net.minecraftforge.network.ConnectionType;
import net.minecraftforge.server.ServerLifecycleHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(
   value = {ServerLifecycleHooks.class},
   remap = false
)
public abstract class LoginFloodMixin {
   @Inject(
      method = {"handleServerLogin"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private static void flpv$flood(ClientIntentionPacket var0, Connection var1, CallbackInfoReturnable<Boolean> var2) {
      if (var0.getIntention() == ConnectionProtocol.LOGIN && ConnectionType.forVersionFlag(var0.getFMLVersion()) == ConnectionType.VANILLA && LoginFlood.over()) {
         if (var1.channel() != null) {
            var1.channel().close();
         }

         var2.setReturnValue(false);
      }
   }
}
