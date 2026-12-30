package com.flpv.network;

import com.flpv.client.FLPVClientData;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVLeaderOrderPacket(String action, char pointLetter, boolean showNotification) {
   public static void encode(FLPVLeaderOrderPacket var0, FriendlyByteBuf var1) {
      var1.writeUtf(var0.action != null ? var0.action : "none", 32);
      var1.writeByte(var0.pointLetter);
      var1.writeBoolean(var0.showNotification);
   }

   public static FLPVLeaderOrderPacket decode(FriendlyByteBuf var0) {
      return new FLPVLeaderOrderPacket(var0.readUtf(32), (char)var0.readByte(), var0.readBoolean());
   }

   public static void handle(FLPVLeaderOrderPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(
         () -> DistExecutor.unsafeRunWhenOn(
            Dist.CLIENT, () -> () -> FLPVClientData.handleLeaderOrder(var0.action(), var0.pointLetter(), var0.showNotification())
         )
      );
      var2.setPacketHandled(true);
   }
}
