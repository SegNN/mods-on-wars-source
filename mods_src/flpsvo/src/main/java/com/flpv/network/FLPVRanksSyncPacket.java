package com.flpv.network;

import com.flpv.client.FLPVClientData;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVRanksSyncPacket(Map<UUID, Integer> ranks) {
   public static void encode(FLPVRanksSyncPacket var0, FriendlyByteBuf var1) {
      var1.writeVarInt(var0.ranks.size());

      for (Entry var3 : var0.ranks.entrySet()) {
         var1.writeUUID((UUID)var3.getKey());
         var1.writeVarInt((Integer)var3.getValue());
      }
   }

   public static FLPVRanksSyncPacket decode(FriendlyByteBuf var0) {
      int var1 = var0.readVarInt();
      HashMap<UUID, Integer> var2 = new HashMap<>(var1);

      for (int var3 = 0; var3 < var1; var3++) {
         var2.put(var0.readUUID(), var0.readVarInt());
      }

      return new FLPVRanksSyncPacket(var2);
   }

   public static void handle(FLPVRanksSyncPacket var0, Supplier<Context> var1) {
      ((Context)var1.get()).enqueueWork(() -> DistExecutor.safeRunWhenOn(Dist.CLIENT, () -> () -> FLPVClientData.syncAllPlayerRanks(var0.ranks)));
      ((Context)var1.get()).setPacketHandled(true);
   }
}
