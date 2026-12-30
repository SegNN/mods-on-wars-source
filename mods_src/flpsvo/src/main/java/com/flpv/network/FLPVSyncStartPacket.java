package com.flpv.network;

import com.flpv.client.FLPVClientData;
import com.flpv.data.FLPVSettings;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVSyncStartPacket(FLPVSettings settings, int byteLength, int totalChunks, String hash) {
   public static void encode(FLPVSyncStartPacket var0, FriendlyByteBuf var1) {
      var1.writeDouble(var0.settings.minX());
      var1.writeDouble(var0.settings.minZ());
      var1.writeDouble(var0.settings.maxX());
      var1.writeDouble(var0.settings.maxZ());
      var1.writeVarInt(var0.settings.gridSize());
      var1.writeBoolean(var0.settings.showPlayerRotation());
      var1.writeUtf(var0.settings.mapFile());
      var1.writeVarInt(var0.byteLength);
      var1.writeVarInt(var0.totalChunks);
      var1.writeUtf(var0.hash);
   }

   public static FLPVSyncStartPacket decode(FriendlyByteBuf var0) {
      FLPVSettings var1 = new FLPVSettings(
         var0.readDouble(), var0.readDouble(), var0.readDouble(), var0.readDouble(), var0.readVarInt(), var0.readBoolean(), var0.readUtf()
      );
      return new FLPVSyncStartPacket(var1, var0.readVarInt(), var0.readVarInt(), var0.readUtf());
   }

   public static void handle(FLPVSyncStartPacket var0, Supplier<Context> var1) {
      ((Context)var1.get())
         .enqueueWork(
            () -> DistExecutor.safeRunWhenOn(Dist.CLIENT, () -> () -> FLPVClientData.beginSync(var0.settings, var0.byteLength, var0.totalChunks, var0.hash))
         );
      ((Context)var1.get()).setPacketHandled(true);
   }
}
