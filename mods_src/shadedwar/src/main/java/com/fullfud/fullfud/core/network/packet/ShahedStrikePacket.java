package com.fullfud.fullfud.core.network.packet;

import com.fullfud.fullfud.common.item.ShahedStrikePlannerItem;
import com.fullfud.fullfud.core.network.ServerPacketGuard;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;

public record ShahedStrikePacket(UUID droneId, int[] xs, int[] zs, int cruise) {
   public static ShahedStrikePacket decode(FriendlyByteBuf buffer) {
      UUID id = buffer.readUUID();
      int count = Math.min(buffer.readVarInt(), 16);
      int[] xs = new int[count];
      int[] zs = new int[count];

      for (int i = 0; i < count; i++) {
         xs[i] = buffer.readInt();
         zs[i] = buffer.readInt();
      }

      return new ShahedStrikePacket(id, xs, zs, buffer.readVarInt());
   }

   public void encode(FriendlyByteBuf buffer) {
      buffer.writeUUID(this.droneId);
      int count = Math.min(Math.min(this.xs.length, this.zs.length), 16);
      buffer.writeVarInt(count);

      for (int i = 0; i < count; i++) {
         buffer.writeInt(this.xs[i]);
         buffer.writeInt(this.zs[i]);
      }

      buffer.writeVarInt(this.cruise);
   }

   public void handle(Supplier<Context> contextSupplier) {
      Context context = contextSupplier.get();
      ServerPlayer sender = context.getSender();
      if (sender != null && context.getDirection().getReceptionSide().isServer() && ServerPacketGuard.accept(sender, ServerPacketGuard.Action.SHAHED_STRIKE)) {
         context.enqueueWork(() -> ShahedStrikePlannerItem.handleStrike(this, sender));
      }

      context.setPacketHandled(true);
   }
}
