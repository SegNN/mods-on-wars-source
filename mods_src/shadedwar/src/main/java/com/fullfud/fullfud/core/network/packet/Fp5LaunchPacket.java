package com.fullfud.fullfud.core.network.packet;

import com.fullfud.fullfud.core.network.ServerPacketGuard;
import com.fullfud.fullfud.core.network.handler.Fp5NetworkHandlers;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public record Fp5LaunchPacket(UUID flamingoId, int targetX, int targetY, int targetZ) {
   public static Fp5LaunchPacket decode(FriendlyByteBuf buffer) {
      return new Fp5LaunchPacket(buffer.readUUID(), buffer.readInt(), buffer.readInt(), buffer.readInt());
   }

   public void encode(FriendlyByteBuf buffer) {
      buffer.writeUUID(this.flamingoId);
      buffer.writeInt(this.targetX);
      buffer.writeInt(this.targetY);
      buffer.writeInt(this.targetZ);
   }

   public void handle(Supplier<Context> contextSupplier) {
      Context context = contextSupplier.get();
      if (context.getSender() != null && context.getDirection().getReceptionSide().isServer()) {
         if (!ServerPacketGuard.accept(context.getSender(), ServerPacketGuard.Action.FLAMINGO_LAUNCH)) {
            context.setPacketHandled(true);
         } else {
            context.enqueueWork(() -> Fp5NetworkHandlers.handleLaunch(this, context.getSender()));
            context.setPacketHandled(true);
         }
      } else {
         context.setPacketHandled(true);
      }
   }
}
