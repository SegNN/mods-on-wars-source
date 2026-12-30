package com.flpv.network;

import com.flpv.client.FLPVClientData;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVTpsSyncPacket(double tps, double mspt) {
   public static void encode(FLPVTpsSyncPacket var0, FriendlyByteBuf var1) {
      var1.writeDouble(var0.tps);
      var1.writeDouble(var0.mspt);
   }

   public static FLPVTpsSyncPacket decode(FriendlyByteBuf var0) {
      return new FLPVTpsSyncPacket(var0.readDouble(), var0.readDouble());
   }

   public static void handle(FLPVTpsSyncPacket var0, Supplier<Context> var1) {
      ((Context)var1.get()).enqueueWork(() -> DistExecutor.safeRunWhenOn(Dist.CLIENT, () -> () -> FLPVClientData.acceptTps(var0.tps, var0.mspt)));
      ((Context)var1.get()).setPacketHandled(true);
   }
}
