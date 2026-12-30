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

public record UniformSyncPacket(Map<UUID, String> uniforms) {
   public static void encode(UniformSyncPacket var0, FriendlyByteBuf var1) {
      var1.writeVarInt(var0.uniforms.size());

      for (Entry var3 : var0.uniforms.entrySet()) {
         var1.writeUUID((UUID)var3.getKey());
         var1.writeUtf((String)var3.getValue());
      }
   }

   public static UniformSyncPacket decode(FriendlyByteBuf var0) {
      int var1 = var0.readVarInt();
      HashMap<UUID, String> var2 = new HashMap<>(var1);

      for (int var3 = 0; var3 < var1; var3++) {
         var2.put(var0.readUUID(), var0.readUtf());
      }

      return new UniformSyncPacket(var2);
   }

   public static void handle(UniformSyncPacket var0, Supplier<Context> var1) {
      ((Context)var1.get()).enqueueWork(() -> DistExecutor.safeRunWhenOn(Dist.CLIENT, () -> () -> FLPVClientData.syncUniforms(var0.uniforms)));
      ((Context)var1.get()).setPacketHandled(true);
   }
}
