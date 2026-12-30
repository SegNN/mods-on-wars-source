package com.flpv.network;

import com.flpv.client.FLPVClientData;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record TeamLeaderAssignedPacket(boolean isYou, String leaderName, String teamName) {
   public static void encode(TeamLeaderAssignedPacket var0, FriendlyByteBuf var1) {
      var1.writeBoolean(var0.isYou);
      var1.writeUtf(var0.leaderName == null ? "" : var0.leaderName, 64);
      var1.writeUtf(var0.teamName == null ? "" : var0.teamName, 32);
   }

   public static TeamLeaderAssignedPacket decode(FriendlyByteBuf var0) {
      return new TeamLeaderAssignedPacket(var0.readBoolean(), var0.readUtf(64), var0.readUtf(32));
   }

   public static void handle(TeamLeaderAssignedPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(
         () -> DistExecutor.safeRunWhenOn(Dist.CLIENT, () -> () -> FLPVClientData.onTeamLeaderAssigned(var0.isYou, var0.leaderName, var0.teamName))
      );
      var2.setPacketHandled(true);
   }
}
