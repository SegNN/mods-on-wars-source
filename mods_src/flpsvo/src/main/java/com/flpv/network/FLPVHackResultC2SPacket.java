package com.flpv.network;

import com.flpv.haul.FLPVHaul;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVHackResultC2SPacket(int sessionId, int kind, int clientMs) {
   public static void encode(FLPVHackResultC2SPacket var0, FriendlyByteBuf var1) {
      var1.writeVarInt(var0.sessionId);
      var1.writeByte(var0.kind);
      var1.writeVarInt(Math.max(0, var0.clientMs));
   }

   public static FLPVHackResultC2SPacket decode(FriendlyByteBuf var0) {
      return new FLPVHackResultC2SPacket(var0.readVarInt(), var0.readByte(), var0.readVarInt());
   }

   public static void handle(FLPVHackResultC2SPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> {
         ServerPlayer var2x = var2.getSender();
         if (var2x != null) {
            FLPVHaul.handleHackInput(var2x, var0.sessionId, var0.kind, var0.clientMs);
         }
      });
      var2.setPacketHandled(true);
   }
}
