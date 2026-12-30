package com.flpv.network;

import com.flpv.client.FLPVClientData;
import com.flpv.data.CapturePoint;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVPointsPacket(List<CapturePoint> points) {
   public static void encode(FLPVPointsPacket var0, FriendlyByteBuf var1) {
      var1.writeVarInt(var0.points.size());

      for (CapturePoint var3 : var0.points) {
         var3.encode(var1);
      }
   }

   public static FLPVPointsPacket decode(FriendlyByteBuf var0) {
      int var1 = var0.readVarInt();
      ArrayList<CapturePoint> var2 = new ArrayList<>(var1);

      for (int var3 = 0; var3 < var1; var3++) {
         var2.add(CapturePoint.decode(var0));
      }

      return new FLPVPointsPacket(var2);
   }

   public static void handle(FLPVPointsPacket var0, Supplier<Context> var1) {
      ((Context)var1.get()).enqueueWork(() -> DistExecutor.safeRunWhenOn(Dist.CLIENT, () -> () -> FLPVClientData.acceptPoints(var0.points)));
      ((Context)var1.get()).setPacketHandled(true);
   }
}
