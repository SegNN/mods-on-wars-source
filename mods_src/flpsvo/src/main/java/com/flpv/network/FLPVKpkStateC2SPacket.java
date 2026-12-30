package com.flpv.network;

import com.flpv.kpk.FLPVKpkState;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVKpkStateC2SPacket(boolean open) {
   public static void encode(FLPVKpkStateC2SPacket var0, FriendlyByteBuf var1) {
      var1.writeBoolean(var0.open);
   }

   public static FLPVKpkStateC2SPacket decode(FriendlyByteBuf var0) {
      return new FLPVKpkStateC2SPacket(var0.readBoolean());
   }

   public static void handle(FLPVKpkStateC2SPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> {
         ServerPlayer var2x = var2.getSender();
         if (var2x != null) {
            FLPVKpkState.set(var2x, var0.open);
         }
      });
      var2.setPacketHandled(true);
   }
}
