package com.flpv.vehicledmg.net;

import com.flpv.client.vehicledmg.VehicleDamageClient;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record VehicleHitDebugS2CPacket(double x, double y, double z, byte result, float hull, String headline, List<String> lines) {
   public static void encode(VehicleHitDebugS2CPacket var0, FriendlyByteBuf var1) {
      var1.writeDouble(var0.x);
      var1.writeDouble(var0.y);
      var1.writeDouble(var0.z);
      var1.writeByte(var0.result);
      var1.writeFloat(var0.hull);
      var1.writeUtf(var0.headline, 512);
      int var2 = Math.min(var0.lines.size(), 12);
      var1.writeByte(var2);

      for (int var3 = 0; var3 < var2; var3++) {
         var1.writeUtf(var0.lines.get(var3), 300);
      }
   }

   public static VehicleHitDebugS2CPacket decode(FriendlyByteBuf var0) {
      double var1 = var0.readDouble();
      double var3 = var0.readDouble();
      double var5 = var0.readDouble();
      byte var7 = var0.readByte();
      float var8 = var0.readFloat();
      String var9 = var0.readUtf(512);
      byte var10 = var0.readByte();
      ArrayList var11 = new ArrayList();

      for (int var12 = 0; var12 < var10; var12++) {
         var11.add(var0.readUtf(300));
      }

      return new VehicleHitDebugS2CPacket(var1, var3, var5, var7, var8, var9, var11);
   }

   public static void handle(VehicleHitDebugS2CPacket var0, Supplier<Context> var1) {
      ((Context)var1.get()).enqueueWork(() -> DistExecutor.safeRunWhenOn(Dist.CLIENT, () -> () -> VehicleDamageClient.acceptDebug(var0)));
      ((Context)var1.get()).setPacketHandled(true);
   }
}
