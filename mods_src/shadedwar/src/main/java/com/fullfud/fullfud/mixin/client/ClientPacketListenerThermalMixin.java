package com.fullfud.fullfud.mixin.client;

import com.fullfud.fullfud.client.ThermalSignatures;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundExplodePacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({ClientPacketListener.class})
public abstract class ClientPacketListenerThermalMixin {
   @Inject(
      method = {"handleExplosion"},
      at = {@At("TAIL")}
   )
   private void fullfud$thermalBlast(ClientboundExplodePacket packet, CallbackInfo ci) {
      ThermalSignatures.addExplosion(packet.getX(), packet.getY(), packet.getZ(), packet.getPower());
   }
}
