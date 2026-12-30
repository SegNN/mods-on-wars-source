package com.flpv.network;

import com.flpv.client.FLPVClientData;
import com.flpv.data.FLPVSquadSnapshot;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record SquadSyncPacket(FLPVSquadSnapshot snapshot) {
   public static void encode(SquadSyncPacket var0, FriendlyByteBuf var1) {
      var0.snapshot.encode(var1);
   }

   public static SquadSyncPacket decode(FriendlyByteBuf var0) {
      return new SquadSyncPacket(FLPVSquadSnapshot.decode(var0));
   }

   public static void handle(SquadSyncPacket var0, Supplier<Context> var1) {
      ((Context)var1.get()).enqueueWork(() -> DistExecutor.safeRunWhenOn(Dist.CLIENT, () -> () -> FLPVClientData.syncSquad(var0.snapshot)));
      ((Context)var1.get()).setPacketHandled(true);
   }
}
