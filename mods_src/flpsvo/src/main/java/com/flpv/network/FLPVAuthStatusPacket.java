package com.flpv.network;

import com.flpv.client.FLPVAuthScreen;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVAuthStatusPacket(boolean registered) {
   public static void encode(FLPVAuthStatusPacket var0, FriendlyByteBuf var1) {
      var1.writeBoolean(var0.registered);
   }

   public static FLPVAuthStatusPacket decode(FriendlyByteBuf var0) {
      return new FLPVAuthStatusPacket(var0.readBoolean());
   }

   public static void handle(FLPVAuthStatusPacket var0, Supplier<Context> var1) {
      ((Context)var1.get()).enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> FLPVAuthScreen.handleStatus(var0.registered)));
      ((Context)var1.get()).setPacketHandled(true);
   }
}
