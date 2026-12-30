package com.fullfud.fullfud.core.network.packet;

import com.fullfud.fullfud.core.network.ServerPacketGuard;
import com.fullfud.fullfud.core.network.handler.ShahedNetworkHandlers;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public record ShahedControlPacket(UUID droneId, float forward, float strafe, float vertical, float thrustDelta, float mousePitchDelta, float mouseRollDelta) {
   public static ShahedControlPacket decode(FriendlyByteBuf buffer) {
      UUID droneId = buffer.readUUID();
      float forward = buffer.readFloat();
      float strafe = buffer.readFloat();
      float vertical = buffer.readFloat();
      float thrustDelta = buffer.readFloat();
      float mousePitchDelta = buffer.readFloat();
      float mouseRollDelta = buffer.readFloat();
      return new ShahedControlPacket(droneId, forward, strafe, vertical, thrustDelta, mousePitchDelta, mouseRollDelta);
   }

   public void encode(FriendlyByteBuf buffer) {
      buffer.writeUUID(this.droneId);
      buffer.writeFloat(this.forward);
      buffer.writeFloat(this.strafe);
      buffer.writeFloat(this.vertical);
      buffer.writeFloat(this.thrustDelta);
      buffer.writeFloat(this.mousePitchDelta);
      buffer.writeFloat(this.mouseRollDelta);
   }

   public void handle(Supplier<Context> contextSupplier) {
      Context context = contextSupplier.get();
      if (context.getSender() != null && context.getDirection().getReceptionSide().isServer()) {
         if (!ServerPacketGuard.accept(context.getSender(), ServerPacketGuard.Action.SHAHED_CONTROL)) {
            context.setPacketHandled(true);
         } else {
            context.enqueueWork(() -> ShahedNetworkHandlers.handleControl(this, context.getSender()));
            context.setPacketHandled(true);
         }
      } else {
         context.setPacketHandled(true);
      }
   }
}
