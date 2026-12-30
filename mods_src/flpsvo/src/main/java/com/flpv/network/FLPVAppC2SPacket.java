package com.flpv.network;

import com.flpv.apps.FLPVApps;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVAppC2SPacket(String app, int op, byte[] data) {
   public static final int MAX_BODY = 28000;

   public static void encode(FLPVAppC2SPacket var0, FriendlyByteBuf var1) {
      var1.writeUtf(var0.app, 16);
      var1.writeVarInt(var0.op);
      var1.writeByteArray(var0.data);
   }

   public static FLPVAppC2SPacket decode(FriendlyByteBuf var0) {
      return new FLPVAppC2SPacket(var0.readUtf(16), var0.readVarInt(), var0.readByteArray(28000));
   }

   public static void handle(FLPVAppC2SPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> {
         ServerPlayer var2x = var2.getSender();
         if (var2x != null) {
            FLPVApps.handle(var2x, var0.app, var0.op, var0.data);
         }
      });
      var2.setPacketHandled(true);
   }
}
