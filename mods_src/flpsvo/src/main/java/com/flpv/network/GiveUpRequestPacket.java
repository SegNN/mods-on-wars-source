package com.flpv.network;

import com.flpv.server.FLPVServerEvents;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;

public record GiveUpRequestPacket(boolean holding) {
   public static void encode(GiveUpRequestPacket var0, FriendlyByteBuf var1) {
      var1.writeBoolean(var0.holding);
   }

   public static GiveUpRequestPacket decode(FriendlyByteBuf var0) {
      return new GiveUpRequestPacket(var0.readBoolean());
   }

   public static void handle(GiveUpRequestPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> {
         ServerPlayer var2x = var2.getSender();
         if (var2x != null) {
            FLPVServerEvents.handlePlayerSuicideHold(var2x, var0.holding());
         }
      });
      var2.setPacketHandled(true);
   }
}
