package com.flpv.network;

import com.flpv.client.FLPVClientData;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record TeamLeaderSyncPacket(
   boolean electionActive, long electionEndMillis, UUID redLeaderUuid, String redLeaderName, UUID blueLeaderUuid, String blueLeaderName
) {
   public static void encode(TeamLeaderSyncPacket var0, FriendlyByteBuf var1) {
      var1.writeBoolean(var0.electionActive);
      var1.writeLong(var0.electionEndMillis);
      var1.writeBoolean(var0.redLeaderUuid != null);
      if (var0.redLeaderUuid != null) {
         var1.writeUUID(var0.redLeaderUuid);
         var1.writeUtf(var0.redLeaderName == null ? "" : var0.redLeaderName, 64);
      }

      var1.writeBoolean(var0.blueLeaderUuid != null);
      if (var0.blueLeaderUuid != null) {
         var1.writeUUID(var0.blueLeaderUuid);
         var1.writeUtf(var0.blueLeaderName == null ? "" : var0.blueLeaderName, 64);
      }
   }

   public static TeamLeaderSyncPacket decode(FriendlyByteBuf var0) {
      boolean var1 = var0.readBoolean();
      long var2 = var0.readLong();
      UUID var4 = null;
      String var5 = "";
      if (var0.readBoolean()) {
         var4 = var0.readUUID();
         var5 = var0.readUtf(64);
      }

      UUID var6 = null;
      String var7 = "";
      if (var0.readBoolean()) {
         var6 = var0.readUUID();
         var7 = var0.readUtf(64);
      }

      return new TeamLeaderSyncPacket(var1, var2, var4, var5, var6, var7);
   }

   public static void handle(TeamLeaderSyncPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(
         () -> DistExecutor.safeRunWhenOn(
            Dist.CLIENT,
            () -> () -> FLPVClientData.syncTeamLeaders(
               var0.electionActive, var0.electionEndMillis, var0.redLeaderUuid, var0.redLeaderName, var0.blueLeaderUuid, var0.blueLeaderName
            )
         )
      );
      var2.setPacketHandled(true);
   }
}
