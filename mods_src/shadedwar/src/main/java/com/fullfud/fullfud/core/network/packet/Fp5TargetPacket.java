package com.fullfud.fullfud.core.network.packet;

import com.fullfud.fullfud.core.network.ServerPacketGuard;
import com.fullfud.fullfud.core.network.handler.Fp5NetworkHandlers;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;

public record Fp5TargetPacket(UUID flamingoId, int x, int y, int z) {
   public static Fp5TargetPacket decode(FriendlyByteBuf buffer) {
      return new Fp5TargetPacket(buffer.readUUID(), buffer.readInt(), buffer.readInt(), buffer.readInt());
   }

   public void encode(FriendlyByteBuf buffer) {
      buffer.writeUUID(this.flamingoId);
      buffer.writeInt(this.x);
      buffer.writeInt(this.y);
      buffer.writeInt(this.z);
   }

   public void handle(Supplier<Context> contextSupplier) {
      Context context = contextSupplier.get();
      ServerPlayer sender = context.getSender();
      if (sender != null && context.getDirection().getReceptionSide().isServer() && ServerPacketGuard.accept(sender, ServerPacketGuard.Action.FLAMINGO_TARGET)) {
         context.enqueueWork(() -> Fp5NetworkHandlers.handleTarget(this, sender));
      }

      context.setPacketHandled(true);
   }
}
