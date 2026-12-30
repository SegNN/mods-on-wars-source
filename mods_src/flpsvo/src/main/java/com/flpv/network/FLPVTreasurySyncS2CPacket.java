package com.flpv.network;

import com.flpv.client.FLPVClientData;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVTreasurySyncS2CPacket(long factionDollars) {
   public static void encode(FLPVTreasurySyncS2CPacket var0, FriendlyByteBuf var1) {
      var1.writeVarLong(var0.factionDollars);
   }

   public static FLPVTreasurySyncS2CPacket decode(FriendlyByteBuf var0) {
      return new FLPVTreasurySyncS2CPacket(var0.readVarLong());
   }

   public static void handle(FLPVTreasurySyncS2CPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> FLPVClientData.factionDollars = var0.factionDollars));
      var2.setPacketHandled(true);
   }
}
