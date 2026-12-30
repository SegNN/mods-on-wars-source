package com.flpv.network;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public record TeamLeaderCandidatePacket(boolean optIn) {
   public static void encode(TeamLeaderCandidatePacket var0, FriendlyByteBuf var1) {
      var1.writeBoolean(var0.optIn);
   }

   public static TeamLeaderCandidatePacket decode(FriendlyByteBuf var0) {
      return new TeamLeaderCandidatePacket(var0.readBoolean());
   }

   public static void handle(TeamLeaderCandidatePacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> FLPVNetwork.handleServerPacket(var0, var2));
      var2.setPacketHandled(true);
   }
}
