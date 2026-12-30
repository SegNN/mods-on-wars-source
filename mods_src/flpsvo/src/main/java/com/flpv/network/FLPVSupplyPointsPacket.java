package com.flpv.network;

import com.flpv.client.FLPVClientData;
import com.flpv.data.SupplyPoint;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVSupplyPointsPacket(List<SupplyPoint> points) {
   public static void encode(FLPVSupplyPointsPacket var0, FriendlyByteBuf var1) {
      var1.writeVarInt(var0.points.size());

      for (SupplyPoint var3 : var0.points) {
         var3.encode(var1);
      }
   }

   public static FLPVSupplyPointsPacket decode(FriendlyByteBuf var0) {
      int var1 = var0.readVarInt();
      ArrayList<SupplyPoint> var2 = new ArrayList<>(var1);

      for (int var3 = 0; var3 < var1; var3++) {
         var2.add(SupplyPoint.decode(var0));
      }

      return new FLPVSupplyPointsPacket(var2);
   }

   public static void handle(FLPVSupplyPointsPacket var0, Supplier<Context> var1) {
      ((Context)var1.get()).enqueueWork(() -> DistExecutor.safeRunWhenOn(Dist.CLIENT, () -> () -> FLPVClientData.acceptSupplyPoints(var0.points)));
      ((Context)var1.get()).setPacketHandled(true);
   }
}
