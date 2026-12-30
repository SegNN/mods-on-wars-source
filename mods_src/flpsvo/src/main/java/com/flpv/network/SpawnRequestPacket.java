package com.flpv.network;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public record SpawnRequestPacket(boolean base, char pointLetter) {
   public static void encode(SpawnRequestPacket var0, FriendlyByteBuf var1) {
      var1.writeBoolean(var0.base);
      var1.writeByte(var0.pointLetter);
   }

   public static SpawnRequestPacket decode(FriendlyByteBuf var0) {
      return new SpawnRequestPacket(var0.readBoolean(), (char)var0.readByte());
   }

   public static void handle(SpawnRequestPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> FLPVNetwork.handleServerPacket(var0, var2));
      var2.setPacketHandled(true);
   }
}
