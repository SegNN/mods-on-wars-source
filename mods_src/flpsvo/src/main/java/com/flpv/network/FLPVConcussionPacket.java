package com.flpv.network;

import com.flpv.client.FLPVConcussionFX;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVConcussionPacket(float strength) {
   public static void encode(FLPVConcussionPacket var0, FriendlyByteBuf var1) {
      var1.writeFloat(var0.strength);
   }

   public static FLPVConcussionPacket decode(FriendlyByteBuf var0) {
      return new FLPVConcussionPacket(var0.readFloat());
   }

   public static void handle(FLPVConcussionPacket var0, Supplier<Context> var1) {
      ((Context)var1.get()).enqueueWork(() -> DistExecutor.safeRunWhenOn(Dist.CLIENT, () -> () -> FLPVConcussionFX.apply(var0.strength())));
      ((Context)var1.get()).setPacketHandled(true);
   }
}
