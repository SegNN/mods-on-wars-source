package com.flpv.network;

import com.flpv.economy.FLPVMineManager;
import com.flpv.server.FLPVAuthStorage;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVMineSellC2SPacket(int npcId, List<FLPVMineSellC2SPacket.SellLine> lines) {
   private static final int MAX_LINES = 24;

   public static void encode(FLPVMineSellC2SPacket var0, FriendlyByteBuf var1) {
      var1.writeVarInt(var0.npcId);
      int var2 = Math.min(24, var0.lines.size());
      var1.writeVarInt(var2);

      for (int var3 = 0; var3 < var2; var3++) {
         var1.writeUtf(var0.lines.get(var3).itemId(), 96);
         var1.writeVarInt(var0.lines.get(var3).qty());
      }
   }

   public static FLPVMineSellC2SPacket decode(FriendlyByteBuf var0) {
      int var1 = var0.readVarInt();
      int var2 = Math.min(24, var0.readVarInt());
      ArrayList var3 = new ArrayList(var2);

      for (int var4 = 0; var4 < var2; var4++) {
         var3.add(new FLPVMineSellC2SPacket.SellLine(var0.readUtf(96), var0.readVarInt()));
      }

      return new FLPVMineSellC2SPacket(var1, var3);
   }

   public static void handle(FLPVMineSellC2SPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> {
         ServerPlayer var2x = var2.getSender();
         if (var2x != null && FLPVAuthStorage.isAuthenticated(var2x.getUUID())) {
            FLPVMineManager.sell(var2x, var0.npcId, var0.lines);
         }
      });
      var2.setPacketHandled(true);
   }

   public record SellLine(String itemId, int qty) {
   }
}
