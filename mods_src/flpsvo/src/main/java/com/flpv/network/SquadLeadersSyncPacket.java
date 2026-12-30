package com.flpv.network;

import com.flpv.client.FLPVClientData;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record SquadLeadersSyncPacket(List<LeaderInfo> leaders) {
   public static void encode(SquadLeadersSyncPacket var0, FriendlyByteBuf var1) {
      var1.writeVarInt(var0.leaders.size());

      for (LeaderInfo var3 : var0.leaders) {
         var3.encode(var1);
      }
   }

   public static SquadLeadersSyncPacket decode(FriendlyByteBuf var0) {
      int var1 = var0.readVarInt();
      ArrayList<LeaderInfo> var2 = new ArrayList<>(var1);

      for (int var3 = 0; var3 < var1; var3++) {
         var2.add(LeaderInfo.decode(var0));
      }

      return new SquadLeadersSyncPacket(var2);
   }

   public static void handle(SquadLeadersSyncPacket var0, Supplier<Context> var1) {
      ((Context)var1.get()).enqueueWork(() -> DistExecutor.safeRunWhenOn(Dist.CLIENT, () -> () -> FLPVClientData.syncSquadLeaders(var0.leaders)));
      ((Context)var1.get()).setPacketHandled(true);
   }
}
