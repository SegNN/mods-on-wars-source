package com.flpv.network;

import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public record ReviveCompletePacket(UUID targetUuid) {
   public static void encode(ReviveCompletePacket var0, FriendlyByteBuf var1) {
      var1.writeUUID(var0.targetUuid);
   }

   public static ReviveCompletePacket decode(FriendlyByteBuf var0) {
      return new ReviveCompletePacket(var0.readUUID());
   }

   public static void handle(ReviveCompletePacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> FLPVNetwork.handleServerPacket(var0, var2));
      var2.setPacketHandled(true);
   }
}
