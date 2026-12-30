package com.flpv.network;

import com.flpv.client.FLPVClientData;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVBuildRemovedPacket(long id) {
   public static void encode(FLPVBuildRemovedPacket var0, FriendlyByteBuf var1) {
      var1.writeLong(var0.id);
   }

   public static FLPVBuildRemovedPacket decode(FriendlyByteBuf var0) {
      return new FLPVBuildRemovedPacket(var0.readLong());
   }

   public static void handle(FLPVBuildRemovedPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> FLPVClientData.removePlacedStructure(var0.id));
      var2.setPacketHandled(true);
   }
}
