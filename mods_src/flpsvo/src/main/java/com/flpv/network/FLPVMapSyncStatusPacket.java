package com.flpv.network;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVMapSyncStatusPacket(boolean fullySynced) {
   public static void encode(FLPVMapSyncStatusPacket var0, FriendlyByteBuf var1) {
      var1.writeBoolean(var0.fullySynced);
   }

   public static FLPVMapSyncStatusPacket decode(FriendlyByteBuf var0) {
      return new FLPVMapSyncStatusPacket(var0.readBoolean());
   }

   public static void handle(FLPVMapSyncStatusPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> FLPVNetwork.handleServerPacket(var0, var2));
      var2.setPacketHandled(true);
   }
}
