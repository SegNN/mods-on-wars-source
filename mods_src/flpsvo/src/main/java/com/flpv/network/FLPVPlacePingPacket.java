package com.flpv.network;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVPlacePingPacket(double x, double y, double z, boolean map) {
   public static void encode(FLPVPlacePingPacket var0, FriendlyByteBuf var1) {
      var1.writeDouble(var0.x);
      var1.writeDouble(var0.y);
      var1.writeDouble(var0.z);
      var1.writeBoolean(var0.map);
   }

   public static FLPVPlacePingPacket decode(FriendlyByteBuf var0) {
      return new FLPVPlacePingPacket(var0.readDouble(), var0.readDouble(), var0.readDouble(), var0.isReadable() && var0.readBoolean());
   }

   public static void handle(FLPVPlacePingPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> FLPVNetwork.handleServerPacket(var0, var2));
      var2.setPacketHandled(true);
   }
}
