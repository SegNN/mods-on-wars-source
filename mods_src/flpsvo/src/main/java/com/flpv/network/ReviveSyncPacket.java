package com.flpv.network;

import com.flpv.client.FLPVClientData;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record ReviveSyncPacket(String reviverName) {
   public static void encode(ReviveSyncPacket var0, FriendlyByteBuf var1) {
      var1.writeUtf(var0.reviverName);
   }

   public static ReviveSyncPacket decode(FriendlyByteBuf var0) {
      return new ReviveSyncPacket(var0.readUtf());
   }

   public static void handle(ReviveSyncPacket var0, Supplier<Context> var1) {
      ((Context)var1.get()).enqueueWork(() -> DistExecutor.safeRunWhenOn(Dist.CLIENT, () -> () -> FLPVClientData.revivingPlayerName = var0.reviverName()));
      ((Context)var1.get()).setPacketHandled(true);
   }
}
