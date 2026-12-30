package com.flpv.network;

import com.flpv.client.FLPVAirstrikeFx;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVAirstrikeFxPacket(double x, double y, double z, float radius) {
   public static void encode(FLPVAirstrikeFxPacket var0, FriendlyByteBuf var1) {
      var1.writeDouble(var0.x);
      var1.writeDouble(var0.y);
      var1.writeDouble(var0.z);
      var1.writeFloat(var0.radius);
   }

   public static FLPVAirstrikeFxPacket decode(FriendlyByteBuf var0) {
      return new FLPVAirstrikeFxPacket(var0.readDouble(), var0.readDouble(), var0.readDouble(), var0.readFloat());
   }

   public static void handle(FLPVAirstrikeFxPacket var0, Supplier<Context> var1) {
      ((Context)var1.get())
         .enqueueWork(() -> DistExecutor.safeRunWhenOn(Dist.CLIENT, () -> () -> FLPVAirstrikeFx.play(var0.x(), var0.y(), var0.z(), var0.radius())));
      ((Context)var1.get()).setPacketHandled(true);
   }
}
