package com.flpv.network;

import com.flpv.client.FLPVClientData;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public record LineRemovePacket(UUID id) {
   public static void encode(LineRemovePacket var0, FriendlyByteBuf var1) {
      var1.writeUUID(var0.id);
   }

   public static LineRemovePacket decode(FriendlyByteBuf var0) {
      return new LineRemovePacket(var0.readUUID());
   }

   public static void handle(LineRemovePacket var0, Supplier<Context> var1) {
      ((Context)var1.get()).enqueueWork(() -> FLPVClientData.removeLine(var0.id));
      ((Context)var1.get()).setPacketHandled(true);
   }
}
