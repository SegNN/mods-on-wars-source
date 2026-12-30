package com.flpv.network;

import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public record ElementDeleteRequestPacket(UUID id, boolean isLine) {
   public static void encode(ElementDeleteRequestPacket var0, FriendlyByteBuf var1) {
      var1.writeUUID(var0.id);
      var1.writeBoolean(var0.isLine);
   }

   public static ElementDeleteRequestPacket decode(FriendlyByteBuf var0) {
      UUID var1 = var0.readUUID();
      boolean var2 = var0.readBoolean();
      return new ElementDeleteRequestPacket(var1, var2);
   }

   public static void handle(ElementDeleteRequestPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> FLPVNetwork.handleServerPacket(var0, var2));
      var2.setPacketHandled(true);
   }
}
