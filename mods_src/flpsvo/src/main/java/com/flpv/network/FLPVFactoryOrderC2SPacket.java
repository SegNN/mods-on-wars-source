package com.flpv.network;

import com.flpv.economy.FLPVFactoryManager;
import com.flpv.server.FLPVAuthStorage;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVFactoryOrderC2SPacket(int npcId, int payment, List<FLPVFactoryOrderC2SPacket.Line> lines) {
   private static final int MAX_LINES = 24;

   public static void encode(FLPVFactoryOrderC2SPacket var0, FriendlyByteBuf var1) {
      var1.writeVarInt(var0.npcId);
      var1.writeVarInt(var0.payment);
      int var2 = Math.min(24, var0.lines.size());
      var1.writeVarInt(var2);

      for (int var3 = 0; var3 < var2; var3++) {
         var1.writeUtf(var0.lines.get(var3).id(), 160);
         var1.writeVarInt(var0.lines.get(var3).qty());
      }
   }

   public static FLPVFactoryOrderC2SPacket decode(FriendlyByteBuf var0) {
      int var1 = var0.readVarInt();
      int var2 = var0.readVarInt();
      int var3 = Math.min(24, var0.readVarInt());
      ArrayList var4 = new ArrayList(var3);

      for (int var5 = 0; var5 < var3; var5++) {
         var4.add(new FLPVFactoryOrderC2SPacket.Line(var0.readUtf(160), var0.readVarInt()));
      }

      return new FLPVFactoryOrderC2SPacket(var1, var2, var4);
   }

   public static void handle(FLPVFactoryOrderC2SPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> {
         ServerPlayer var2x = var2.getSender();
         if (var2x != null && FLPVAuthStorage.isAuthenticated(var2x.getUUID())) {
            FLPVFactoryManager.order(var2x, var0.npcId, var0.payment, var0.lines);
         }
      });
      var2.setPacketHandled(true);
   }

   public record Line(String id, int qty) {
   }
}
