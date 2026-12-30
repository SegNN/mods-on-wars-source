package com.flpv.network;

import com.flpv.client.FLPVClientData;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVEconomySyncPacket(int redMS, int blueMS, int redTickets, int blueTickets) {
   public static void encode(FLPVEconomySyncPacket var0, FriendlyByteBuf var1) {
      var1.writeInt(var0.redMS);
      var1.writeInt(var0.blueMS);
      var1.writeInt(var0.redTickets);
      var1.writeInt(var0.blueTickets);
   }

   public static FLPVEconomySyncPacket decode(FriendlyByteBuf var0) {
      return new FLPVEconomySyncPacket(var0.readInt(), var0.readInt(), var0.readInt(), var0.readInt());
   }

   public static void handle(FLPVEconomySyncPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> FLPVClientData.syncEconomy(var0.redMS, var0.blueMS, var0.redTickets, var0.blueTickets));
      var2.setPacketHandled(true);
   }
}
