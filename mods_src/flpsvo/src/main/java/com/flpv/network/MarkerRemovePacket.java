package com.flpv.network;

import com.flpv.client.FLPVClientData;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public record MarkerRemovePacket(UUID id) {
   public static void encode(MarkerRemovePacket var0, FriendlyByteBuf var1) {
      var1.writeUUID(var0.id);
   }

   public static MarkerRemovePacket decode(FriendlyByteBuf var0) {
      return new MarkerRemovePacket(var0.readUUID());
   }

   public static void handle(MarkerRemovePacket var0, Supplier<Context> var1) {
      ((Context)var1.get()).enqueueWork(() -> FLPVClientData.removeMarker(var0.id));
      ((Context)var1.get()).setPacketHandled(true);
   }
}
