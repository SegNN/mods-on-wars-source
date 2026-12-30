package com.flpv.network;

import com.flpv.client.FLPVTitleScreen;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVPurchaseResultPacket(int caseIdx, boolean success) {
   public static void encode(FLPVPurchaseResultPacket var0, FriendlyByteBuf var1) {
      var1.writeInt(var0.caseIdx());
      var1.writeBoolean(var0.success());
   }

   public static FLPVPurchaseResultPacket decode(FriendlyByteBuf var0) {
      return new FLPVPurchaseResultPacket(var0.readInt(), var0.readBoolean());
   }

   public static void handle(FLPVPurchaseResultPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> DistExecutor.safeRunWhenOn(Dist.CLIENT, () -> () -> FLPVTitleScreen.handlePurchaseResult(var0.caseIdx(), var0.success())));
      var2.setPacketHandled(true);
   }
}
