package com.flpv.network;

import com.flpv.server.FLPVBuild;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVBuildCreativeDestroyPacket(long structureId) {
   public static void encode(FLPVBuildCreativeDestroyPacket var0, FriendlyByteBuf var1) {
      var1.writeLong(var0.structureId);
   }

   public static FLPVBuildCreativeDestroyPacket decode(FriendlyByteBuf var0) {
      return new FLPVBuildCreativeDestroyPacket(var0.readLong());
   }

   public static void handle(FLPVBuildCreativeDestroyPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> {
         ServerPlayer var2x = var2.getSender();
         if (var2x != null) {
            FLPVBuild.destroyStructureCreative(var2x, var0.structureId);
         }
      });
      var2.setPacketHandled(true);
   }
}
