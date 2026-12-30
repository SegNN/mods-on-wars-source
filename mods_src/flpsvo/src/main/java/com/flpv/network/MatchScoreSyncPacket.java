package com.flpv.network;

import com.flpv.client.FLPVClientData;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public record MatchScoreSyncPacket(int redScore, int blueScore) {
   public static void encode(MatchScoreSyncPacket var0, FriendlyByteBuf var1) {
      var1.writeInt(var0.redScore);
      var1.writeInt(var0.blueScore);
   }

   public static MatchScoreSyncPacket decode(FriendlyByteBuf var0) {
      return new MatchScoreSyncPacket(var0.readInt(), var0.readInt());
   }

   public static void handle(MatchScoreSyncPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> FLPVClientData.syncScores(var0.redScore, var0.blueScore));
      var2.setPacketHandled(true);
   }
}
