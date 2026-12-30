package com.flpv.network;

import com.flpv.client.hud.FLPVServerTimerHud;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVServerTimerS2CPacket(boolean active, String kind, long millisLeft, String at, String reason) {
   public static void encode(FLPVServerTimerS2CPacket var0, FriendlyByteBuf var1) {
      var1.writeBoolean(var0.active);
      var1.writeUtf(var0.kind, 32);
      var1.writeLong(var0.millisLeft);
      var1.writeUtf(var0.at, 32);
      var1.writeUtf(var0.reason, 160);
   }

   public static FLPVServerTimerS2CPacket decode(FriendlyByteBuf var0) {
      return new FLPVServerTimerS2CPacket(var0.readBoolean(), var0.readUtf(32), var0.readLong(), var0.readUtf(32), var0.readUtf(160));
   }

   public static void handle(FLPVServerTimerS2CPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(
         () -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> FLPVServerTimerHud.accept(var0.active, var0.kind, var0.millisLeft, var0.at, var0.reason))
      );
      var2.setPacketHandled(true);
   }
}
