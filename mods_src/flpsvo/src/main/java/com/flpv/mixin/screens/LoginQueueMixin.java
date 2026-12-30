package com.flpv.mixin.screens;

import com.flpv.client.screens.FPQueue;
import net.minecraft.client.multiplayer.ClientHandshakePacketListenerImpl;
import net.minecraft.network.protocol.login.ClientboundCustomQueryPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({ClientHandshakePacketListenerImpl.class})
public abstract class LoginQueueMixin {
   @Inject(
      method = {"handleCustomQuery(Lnet/minecraft/network/protocol/login/ClientboundCustomQueryPacket;)V", "m_7254_(Lnet/minecraft/network/protocol/login/ClientboundCustomQueryPacket;)V"},
      at = {@At("HEAD")},
      remap = false,
      require = 0
   )
   private void flpv$placeInLine(ClientboundCustomQueryPacket var1, CallbackInfo var2) {
      try {
         if (FPQueue.PLACE.equals(var1.getIdentifier())) {
            FPQueue.told(var1.getData());
         }
      } catch (RuntimeException var4) {
      }
   }
}
