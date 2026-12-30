package com.flpv.network;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public record OpenReforgerInventoryPacket(int corpseEntityId) {
   public static void encode(OpenReforgerInventoryPacket var0, FriendlyByteBuf var1) {
      var1.writeInt(var0.corpseEntityId);
   }

   public static OpenReforgerInventoryPacket decode(FriendlyByteBuf var0) {
      return new OpenReforgerInventoryPacket(var0.readInt());
   }

   public static void handle(OpenReforgerInventoryPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> FLPVNetwork.handleServerPacket(var0, var2));
      var2.setPacketHandled(true);
   }
}
