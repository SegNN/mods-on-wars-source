package com.flpv.network;

import com.flpv.client.FLPVClientData;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record AutobalanceNotifyPacket() {
   public static void encode(AutobalanceNotifyPacket var0, FriendlyByteBuf var1) {
   }

   public static AutobalanceNotifyPacket decode(FriendlyByteBuf var0) {
      return new AutobalanceNotifyPacket();
   }

   public static void handle(AutobalanceNotifyPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> DistExecutor.safeRunWhenOn(Dist.CLIENT, () -> () -> FLPVClientData.showAutobalanceNotice = true));
      var2.setPacketHandled(true);
   }
}
