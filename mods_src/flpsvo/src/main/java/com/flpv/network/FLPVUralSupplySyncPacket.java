package com.flpv.network;

import com.flpv.client.FLPVClientData;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVUralSupplySyncPacket(int truckSupply) {
   public static void encode(FLPVUralSupplySyncPacket var0, FriendlyByteBuf var1) {
      var1.writeInt(var0.truckSupply());
   }

   public static FLPVUralSupplySyncPacket decode(FriendlyByteBuf var0) {
      return new FLPVUralSupplySyncPacket(var0.readInt());
   }

   public static void handle(FLPVUralSupplySyncPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> FLPVClientData.truckSupply = var0.truckSupply());
      var2.setPacketHandled(true);
   }
}
