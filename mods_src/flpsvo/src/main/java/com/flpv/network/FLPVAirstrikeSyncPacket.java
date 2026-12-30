package com.flpv.network;

import com.flpv.client.FLPVClientData;
import com.flpv.data.AirstrikeTrack;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVAirstrikeSyncPacket(List<AirstrikeTrack> tracks) {
   public static void encode(FLPVAirstrikeSyncPacket var0, FriendlyByteBuf var1) {
      var1.writeVarInt(var0.tracks.size());

      for (AirstrikeTrack var3 : var0.tracks) {
         var3.encode(var1);
      }
   }

   public static FLPVAirstrikeSyncPacket decode(FriendlyByteBuf var0) {
      int var1 = var0.readVarInt();
      ArrayList<AirstrikeTrack> var2 = new ArrayList<>(var1);

      for (int var3 = 0; var3 < var1; var3++) {
         var2.add(AirstrikeTrack.decode(var0));
      }

      return new FLPVAirstrikeSyncPacket(var2);
   }

   public static void handle(FLPVAirstrikeSyncPacket var0, Supplier<Context> var1) {
      ((Context)var1.get()).enqueueWork(() -> DistExecutor.safeRunWhenOn(Dist.CLIENT, () -> () -> FLPVClientData.syncAirstrikes(var0.tracks())));
      ((Context)var1.get()).setPacketHandled(true);
   }
}
