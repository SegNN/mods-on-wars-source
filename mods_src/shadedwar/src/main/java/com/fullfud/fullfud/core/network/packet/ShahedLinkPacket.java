package com.fullfud.fullfud.core.network.packet;

import com.fullfud.fullfud.core.network.handler.ShahedNetworkHandlers;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public record ShahedLinkPacket(UUID droneId, boolean linked) {
   public static ShahedLinkPacket decode(FriendlyByteBuf buffer) {
      UUID droneId = buffer.readUUID();
      boolean linked = buffer.readBoolean();
      return new ShahedLinkPacket(droneId, linked);
   }

   public void encode(FriendlyByteBuf buffer) {
      buffer.writeUUID(this.droneId);
      buffer.writeBoolean(this.linked);
   }

   public void handle(Supplier<Context> contextSupplier) {
      Context context = contextSupplier.get();
      if (!context.getDirection().getReceptionSide().isClient()) {
         context.setPacketHandled(true);
      } else {
         context.enqueueWork(() -> ShahedNetworkHandlers.handleLinkUpdate(this));
         context.setPacketHandled(true);
      }
   }
}
