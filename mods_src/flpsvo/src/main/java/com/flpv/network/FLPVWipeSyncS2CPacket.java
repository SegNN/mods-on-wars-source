package com.flpv.network;

import com.flpv.client.hud.FLPVWipeBarHud;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVWipeSyncS2CPacket(boolean active, long startMs, long endMs, long serverNowMs, String label, String note) {
   public static void encode(FLPVWipeSyncS2CPacket var0, FriendlyByteBuf var1) {
      var1.writeBoolean(var0.active);
      var1.writeLong(var0.startMs);
      var1.writeLong(var0.endMs);
      var1.writeLong(var0.serverNowMs);
      var1.writeUtf(var0.label, 64);
      var1.writeUtf(var0.note, 256);
   }

   public static FLPVWipeSyncS2CPacket decode(FriendlyByteBuf var0) {
      return new FLPVWipeSyncS2CPacket(var0.readBoolean(), var0.readLong(), var0.readLong(), var0.readLong(), var0.readUtf(64), var0.readUtf(256));
   }

   public static void handle(FLPVWipeSyncS2CPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(
         () -> DistExecutor.unsafeRunWhenOn(
            Dist.CLIENT, () -> () -> FLPVWipeBarHud.accept(var0.active, var0.startMs, var0.endMs, var0.serverNowMs, var0.label, var0.note)
         )
      );
      var2.setPacketHandled(true);
   }
}
