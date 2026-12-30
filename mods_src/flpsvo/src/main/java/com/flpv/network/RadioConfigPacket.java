package com.flpv.network;

import com.flpv.server.FLPVRadio;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;

public record RadioConfigPacket(int offMask) {
   public static void encode(RadioConfigPacket var0, FriendlyByteBuf var1) {
      var1.writeVarInt(var0.offMask);
   }

   public static RadioConfigPacket decode(FriendlyByteBuf var0) {
      return new RadioConfigPacket(var0.readVarInt());
   }

   public static void handle(RadioConfigPacket var0, Supplier<Context> var1) {
      ((Context)var1.get()).enqueueWork(() -> {
         ServerPlayer var2 = ((Context)var1.get()).getSender();
         if (var2 != null) {
            FLPVRadio.setOffMask(var2.getUUID(), var0.offMask);
         }
      });
      ((Context)var1.get()).setPacketHandled(true);
   }
}
