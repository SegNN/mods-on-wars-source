package com.flpv.network;

import com.flpv.client.FLPVClientData;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVRankXpNotificationPacket(int xpAmount, String reason) {
   public static void encode(FLPVRankXpNotificationPacket var0, FriendlyByteBuf var1) {
      var1.writeInt(var0.xpAmount);
      var1.writeUtf(var0.reason);
   }

   public static FLPVRankXpNotificationPacket decode(FriendlyByteBuf var0) {
      return new FLPVRankXpNotificationPacket(var0.readInt(), var0.readUtf());
   }

   public static void handle(FLPVRankXpNotificationPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> DistExecutor.safeRunWhenOn(Dist.CLIENT, () -> () -> {
         FLPVClientData.lastXpGainAmount = var0.xpAmount;
         FLPVClientData.lastXpGainReason = var0.reason;
         FLPVClientData.xpReasonTimer = 100;
      }));
      var2.setPacketHandled(true);
   }
}
