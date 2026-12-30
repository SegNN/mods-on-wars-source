package com.flpv.network;

import com.flpv.client.FLPVClientData;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVChunkPacket(int index, int totalChunks, byte[] bytes) {
   public static void encode(FLPVChunkPacket var0, FriendlyByteBuf var1) {
      var1.writeVarInt(var0.index);
      var1.writeVarInt(var0.totalChunks);
      var1.writeByteArray(var0.bytes);
   }

   public static FLPVChunkPacket decode(FriendlyByteBuf var0) {
      return new FLPVChunkPacket(var0.readVarInt(), var0.readVarInt(), var0.readByteArray());
   }

   public static void handle(FLPVChunkPacket var0, Supplier<Context> var1) {
      ((Context)var1.get())
         .enqueueWork(() -> DistExecutor.safeRunWhenOn(Dist.CLIENT, () -> () -> FLPVClientData.acceptChunk(var0.index, var0.totalChunks, var0.bytes)));
      ((Context)var1.get()).setPacketHandled(true);
   }
}
