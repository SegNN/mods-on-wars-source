package com.flpv.network;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public record KitCountsRequestPacket(boolean open) {
   public KitCountsRequestPacket() {
      this(true);
   }

   public static void encode(KitCountsRequestPacket var0, FriendlyByteBuf var1) {
      var1.writeBoolean(var0.open);
   }

   public static KitCountsRequestPacket decode(FriendlyByteBuf var0) {
      return new KitCountsRequestPacket(var0.readBoolean());
   }

   public static void handle(KitCountsRequestPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> FLPVNetwork.handleServerPacket(var0, var2));
      var2.setPacketHandled(true);
   }
}
