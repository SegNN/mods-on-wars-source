package com.fullfud.fullfud.core.network.packet;

import com.fullfud.fullfud.core.network.ServerPacketGuard;
import com.fullfud.fullfud.core.network.handler.FpvNetworkHandlers;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public record FpvReleasePacket(UUID droneId) {
   public static FpvReleasePacket decode(FriendlyByteBuf buffer) {
      return new FpvReleasePacket(buffer.readUUID());
   }

   public void encode(FriendlyByteBuf buffer) {
      buffer.writeUUID(this.droneId);
   }

   public void handle(Supplier<Context> contextSupplier) {
      Context context = contextSupplier.get();
      if (context.getSender() != null && context.getDirection().getReceptionSide().isServer()) {
         if (!ServerPacketGuard.accept(context.getSender(), ServerPacketGuard.Action.FPV_RELEASE)) {
            context.setPacketHandled(true);
         } else {
            context.enqueueWork(() -> FpvNetworkHandlers.handleRelease(this, context.getSender()));
            context.setPacketHandled(true);
         }
      } else {
         context.setPacketHandled(true);
      }
   }
}
