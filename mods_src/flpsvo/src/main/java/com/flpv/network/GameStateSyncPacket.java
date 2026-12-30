package com.flpv.network;

import com.flpv.client.FLPVClientData;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public record GameStateSyncPacket(int stateOrdinal, long timerEndMillis) {
   public static void encode(GameStateSyncPacket var0, FriendlyByteBuf var1) {
      var1.writeInt(var0.stateOrdinal);
      var1.writeLong(var0.timerEndMillis);
   }

   public static GameStateSyncPacket decode(FriendlyByteBuf var0) {
      return new GameStateSyncPacket(var0.readInt(), var0.readLong());
   }

   public static void handle(GameStateSyncPacket var0, Supplier<Context> var1) {
      ((Context)var1.get()).enqueueWork(() -> FLPVClientData.syncGameState(var0.stateOrdinal, var0.timerEndMillis));
      ((Context)var1.get()).setPacketHandled(true);
   }
}
