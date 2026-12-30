package com.flpv.network;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVAirstrikeRequestPacket(double x, double z, float radius) {
   public static void encode(FLPVAirstrikeRequestPacket var0, FriendlyByteBuf var1) {
      var1.writeDouble(var0.x);
      var1.writeDouble(var0.z);
      var1.writeFloat(var0.radius);
   }

   public static FLPVAirstrikeRequestPacket decode(FriendlyByteBuf var0) {
      return new FLPVAirstrikeRequestPacket(var0.readDouble(), var0.readDouble(), var0.readFloat());
   }

   public static void handle(FLPVAirstrikeRequestPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> FLPVNetwork.handleServerPacket(var0, var2));
      var2.setPacketHandled(true);
   }
}
