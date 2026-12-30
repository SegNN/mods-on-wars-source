package com.flpv.network;

import com.flpv.client.FLPVClientData;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVMatchSummaryPacket(int winnerOrdinal, List<FLPVMatchSummaryPacket.PlayerSummary> topPlayers) {
   public static void encode(FLPVMatchSummaryPacket var0, FriendlyByteBuf var1) {
      var1.writeInt(var0.winnerOrdinal);
      var1.writeInt(var0.topPlayers.size());

      for (FLPVMatchSummaryPacket.PlayerSummary var3 : var0.topPlayers) {
         FLPVMatchSummaryPacket.PlayerSummary.encode(var3, var1);
      }
   }

   public static FLPVMatchSummaryPacket decode(FriendlyByteBuf var0) {
      int var1 = var0.readInt();
      int var2 = var0.readInt();
      ArrayList var3 = new ArrayList(var2);

      for (int var4 = 0; var4 < var2; var4++) {
         var3.add(FLPVMatchSummaryPacket.PlayerSummary.decode(var0));
      }

      return new FLPVMatchSummaryPacket(var1, var3);
   }

   public static void handle(FLPVMatchSummaryPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> DistExecutor.safeRunWhenOn(Dist.CLIENT, () -> () -> FLPVClientData.syncMatchSummary(var0.winnerOrdinal(), var0.topPlayers())));
      var2.setPacketHandled(true);
   }

   public record PlayerSummary(String name, int kills, int deaths, int teamOrdinal, int vehicleKills, int mineKills, double damageDealt) {
      public static void encode(FLPVMatchSummaryPacket.PlayerSummary var0, FriendlyByteBuf var1) {
         var1.writeUtf(var0.name);
         var1.writeInt(var0.kills);
         var1.writeInt(var0.deaths);
         var1.writeInt(var0.teamOrdinal);
         var1.writeInt(var0.vehicleKills);
         var1.writeInt(var0.mineKills);
         var1.writeDouble(var0.damageDealt);
      }

      public static FLPVMatchSummaryPacket.PlayerSummary decode(FriendlyByteBuf var0) {
         return new FLPVMatchSummaryPacket.PlayerSummary(
            var0.readUtf(), var0.readInt(), var0.readInt(), var0.readInt(), var0.readInt(), var0.readInt(), var0.readDouble()
         );
      }
   }
}
