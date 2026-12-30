package com.flpv.network;

import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public record ReviveStatePacket(UUID targetUuid, boolean active) {
   public static void encode(ReviveStatePacket var0, FriendlyByteBuf var1) {
      var1.writeUUID(var0.targetUuid);
      var1.writeBoolean(var0.active);
   }

   public static ReviveStatePacket decode(FriendlyByteBuf var0) {
      return new ReviveStatePacket(var0.readUUID(), var0.readBoolean());
   }

   public static void handle(ReviveStatePacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> FLPVNetwork.handleServerPacket(var0, var2));
      var2.setPacketHandled(true);
   }
}
