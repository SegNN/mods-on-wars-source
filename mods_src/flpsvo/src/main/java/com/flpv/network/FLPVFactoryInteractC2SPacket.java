package com.flpv.network;

import com.flpv.economy.FLPVFactoryPlant;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVFactoryInteractC2SPacket(int kind, int id) {
   public static final int KIND_REPAIR = 0;
   public static final int KIND_MACHINE = 1;

   public static void encode(FLPVFactoryInteractC2SPacket var0, FriendlyByteBuf var1) {
      var1.writeVarInt(var0.kind);
      var1.writeVarInt(var0.id);
   }

   public static FLPVFactoryInteractC2SPacket decode(FriendlyByteBuf var0) {
      return new FLPVFactoryInteractC2SPacket(var0.readVarInt(), var0.readVarInt());
   }

   public static void handle(FLPVFactoryInteractC2SPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> {
         ServerPlayer var2x = var2.getSender();
         if (var2x != null) {
            FLPVFactoryPlant.interact(var2x, var0.kind, var0.id);
         }
      });
      var2.setPacketHandled(true);
   }
}
