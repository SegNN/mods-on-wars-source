package com.flpv.network;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVAuthRequestPacket(String password) {
   public static void encode(FLPVAuthRequestPacket var0, FriendlyByteBuf var1) {
      var1.writeUtf(var0.password);
   }

   public static FLPVAuthRequestPacket decode(FriendlyByteBuf var0) {
      return new FLPVAuthRequestPacket(var0.readUtf(256));
   }

   public static void handle(FLPVAuthRequestPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> FLPVNetwork.handleServerPacket(var0, var2));
      var2.setPacketHandled(true);
   }
}
