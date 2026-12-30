package com.flpv.network;

import com.flpv.client.FLPVClientData;
import com.flpv.data.FLPVTeam;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record TeamSyncPacket(FLPVTeam team) {
   public static void encode(TeamSyncPacket var0, FriendlyByteBuf var1) {
      var1.writeByte(var0.team.ordinal());
   }

   public static TeamSyncPacket decode(FriendlyByteBuf var0) {
      return new TeamSyncPacket(FLPVTeam.byId(var0.readByte()));
   }

   public static void handle(TeamSyncPacket var0, Supplier<Context> var1) {
      ((Context)var1.get()).enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> handleClient(var0.team)));
      ((Context)var1.get()).setPacketHandled(true);
   }

   private static void handleClient(FLPVTeam var0) {
      FLPVClientData.syncTeam(var0);
   }
}
