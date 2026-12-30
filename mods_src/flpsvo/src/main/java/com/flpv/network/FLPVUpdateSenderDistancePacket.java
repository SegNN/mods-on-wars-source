package com.flpv.network;

import com.flpv.client.FLPVClientData;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVUpdateSenderDistancePacket(UUID senderId, double distance) {
   public static void encode(FLPVUpdateSenderDistancePacket var0, FriendlyByteBuf var1) {
      var1.writeUUID(var0.senderId);
      var1.writeDouble(var0.distance);
   }

   public static FLPVUpdateSenderDistancePacket decode(FriendlyByteBuf var0) {
      return new FLPVUpdateSenderDistancePacket(var0.readUUID(), var0.readDouble());
   }

   public static void handle(FLPVUpdateSenderDistancePacket var0, Supplier<Context> var1) {
      ((Context)var1.get())
         .enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> FLPVClientData.updateSenderDistance(var0.senderId, var0.distance)));
      ((Context)var1.get()).setPacketHandled(true);
   }
}
