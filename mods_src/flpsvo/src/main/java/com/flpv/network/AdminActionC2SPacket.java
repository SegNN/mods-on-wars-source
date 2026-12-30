package com.flpv.network;

import com.flpv.server.FLPVAuthStorage;
import com.flpv.server.admin.FLPVAdminManager;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;

public record AdminActionC2SPacket(String targetPlayer, String action, String itemName, int amount) {
   public static void encode(AdminActionC2SPacket var0, FriendlyByteBuf var1) {
      var1.writeUtf(var0.targetPlayer() != null ? var0.targetPlayer() : "");
      var1.writeUtf(var0.action() != null ? var0.action() : "");
      var1.writeUtf(var0.itemName() != null ? var0.itemName() : "");
      var1.writeInt(var0.amount());
   }

   public static AdminActionC2SPacket decode(FriendlyByteBuf var0) {
      return new AdminActionC2SPacket(var0.readUtf(), var0.readUtf(), var0.readUtf(), var0.readInt());
   }

   public static void handle(AdminActionC2SPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> {
         ServerPlayer var2x = var2.getSender();
         if (var2x != null && var2x.hasPermissions(2) && FLPVAuthStorage.isAuthenticated(var2x.getUUID())) {
            FLPVAdminManager.handleAdminAction(var2x, var0.targetPlayer(), var0.action(), var0.itemName(), var0.amount());
         }
      });
      var2.setPacketHandled(true);
   }
}
