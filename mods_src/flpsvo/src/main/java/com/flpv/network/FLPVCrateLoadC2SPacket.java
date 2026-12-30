package com.flpv.network;

import com.flpv.haul.FLPVHaul;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVCrateLoadC2SPacket(int mode) {
   public static void encode(FLPVCrateLoadC2SPacket var0, FriendlyByteBuf var1) {
      var1.writeVarInt(var0.mode);
   }

   public static FLPVCrateLoadC2SPacket decode(FriendlyByteBuf var0) {
      return new FLPVCrateLoadC2SPacket(Math.max(0, Math.min(2, var0.readVarInt())));
   }

   public static void handle(FLPVCrateLoadC2SPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> {
         ServerPlayer var2x = var2.getSender();
         if (var2x != null) {
            FLPVHaul.setLoading(var2x, var0.mode);
         }
      });
      var2.setPacketHandled(true);
   }
}
