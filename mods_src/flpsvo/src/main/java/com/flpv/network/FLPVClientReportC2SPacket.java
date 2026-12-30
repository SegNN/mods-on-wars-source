package com.flpv.network;

import com.flpv.server.FLPVClientCheck;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVClientReportC2SPacket(String jarHash, List<String> mods) {
   public static final int MAX_MODS = 400;

   public static void encode(FLPVClientReportC2SPacket var0, FriendlyByteBuf var1) {
      var1.writeUtf(var0.jarHash == null ? "" : var0.jarHash, 80);
      int var2 = Math.min(400, var0.mods == null ? 0 : var0.mods.size());
      var1.writeVarInt(var2);

      for (int var3 = 0; var3 < var2; var3++) {
         var1.writeUtf(var0.mods.get(var3), 100);
      }
   }

   public static FLPVClientReportC2SPacket decode(FriendlyByteBuf var0) {
      String var1 = var0.readUtf(80);
      int var2 = Math.min(400, var0.readVarInt());
      ArrayList var3 = new ArrayList(var2);

      for (int var4 = 0; var4 < var2; var4++) {
         var3.add(var0.readUtf(100));
      }

      return new FLPVClientReportC2SPacket(var1, var3);
   }

   public static void handle(FLPVClientReportC2SPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> {
         ServerPlayer var2x = var2.getSender();
         if (var2x != null) {
            FLPVClientCheck.onReport(var2x, var0.jarHash, var0.mods);
         }
      });
      var2.setPacketHandled(true);
   }
}
