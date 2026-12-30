package com.flpv.network;

import com.flpv.client.FLPVAuthScreen;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVAuthResponsePacket(boolean success, String message) {
   public static void encode(FLPVAuthResponsePacket var0, FriendlyByteBuf var1) {
      var1.writeBoolean(var0.success);
      var1.writeUtf(var0.message);
   }

   public static FLPVAuthResponsePacket decode(FriendlyByteBuf var0) {
      return new FLPVAuthResponsePacket(var0.readBoolean(), var0.readUtf(256));
   }

   public static void handle(FLPVAuthResponsePacket var0, Supplier<Context> var1) {
      ((Context)var1.get()).enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> FLPVAuthScreen.handleResponse(var0.success, var0.message)));
      ((Context)var1.get()).setPacketHandled(true);
   }
}
