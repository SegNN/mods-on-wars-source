package com.flpv.network;

import com.flpv.compat.FLPVUralSupplyManager;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVUralSupplyActionPacket(int amount, boolean isLoad) {
   public static void encode(FLPVUralSupplyActionPacket var0, FriendlyByteBuf var1) {
      var1.writeInt(var0.amount());
      var1.writeBoolean(var0.isLoad());
   }

   public static FLPVUralSupplyActionPacket decode(FriendlyByteBuf var0) {
      return new FLPVUralSupplyActionPacket(var0.readInt(), var0.readBoolean());
   }

   public static void handle(FLPVUralSupplyActionPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> {
         ServerPlayer var2x = var2.getSender();
         if (var2x != null) {
            FLPVUralSupplyManager.handleSupplyAction(var2x, var0.amount(), var0.isLoad());
         }
      });
      var2.setPacketHandled(true);
   }
}
