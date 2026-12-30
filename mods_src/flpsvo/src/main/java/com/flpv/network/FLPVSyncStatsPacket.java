package com.flpv.network;

import com.flpv.client.FLPVClientData;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVSyncStatsPacket(int kills, int deaths, int wins, int playtimeSeconds, int level) {
   public static void encode(FLPVSyncStatsPacket var0, FriendlyByteBuf var1) {
      var1.writeInt(var0.kills());
      var1.writeInt(var0.deaths());
      var1.writeInt(var0.wins());
      var1.writeInt(var0.playtimeSeconds());
      var1.writeInt(var0.level());
   }

   public static FLPVSyncStatsPacket decode(FriendlyByteBuf var0) {
      return new FLPVSyncStatsPacket(var0.readInt(), var0.readInt(), var0.readInt(), var0.readInt(), var0.readInt());
   }

   public static void handle(FLPVSyncStatsPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> DistExecutor.safeRunWhenOn(Dist.CLIENT, () -> () -> {
         FLPVClientData.clientKills = var0.kills();
         FLPVClientData.clientDeaths = var0.deaths();
         FLPVClientData.clientWins = var0.wins();
         FLPVClientData.clientPlaytimeSeconds = var0.playtimeSeconds();
         FLPVClientData.clientLevel = var0.level();
      }));
      var2.setPacketHandled(true);
   }
}
