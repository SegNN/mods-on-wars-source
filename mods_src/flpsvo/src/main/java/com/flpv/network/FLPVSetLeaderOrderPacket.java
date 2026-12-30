package com.flpv.network;

import com.flpv.server.FLPVAuthStorage;
import com.flpv.server.FLPVTeamLeaderManager;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVSetLeaderOrderPacket(String action, char pointLetter) {
   public static void encode(FLPVSetLeaderOrderPacket var0, FriendlyByteBuf var1) {
      var1.writeUtf(var0.action != null ? var0.action : "none", 32);
      var1.writeByte(var0.pointLetter);
   }

   public static FLPVSetLeaderOrderPacket decode(FriendlyByteBuf var0) {
      return new FLPVSetLeaderOrderPacket(var0.readUtf(32), (char)var0.readByte());
   }

   public static void handle(FLPVSetLeaderOrderPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> {
         ServerPlayer var2x = var2.getSender();
         if (var2x != null && FLPVAuthStorage.isAuthenticated(var2x.getUUID())) {
            FLPVTeamLeaderManager.handleSetLeaderOrder(var2x, var0.action(), var0.pointLetter());
         }
      });
      var2.setPacketHandled(true);
   }
}
