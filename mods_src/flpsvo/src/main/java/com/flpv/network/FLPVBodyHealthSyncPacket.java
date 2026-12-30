package com.flpv.network;

import com.flpv.medical.FLPVBodyDamageSystem;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVBodyHealthSyncPacket(float[] healths) {
   public static void encode(FLPVBodyHealthSyncPacket var0, FriendlyByteBuf var1) {
      int var2 = var0.healths != null ? var0.healths.length : 0;
      var1.writeVarInt(var2);

      for (int var3 = 0; var3 < var2; var3++) {
         var1.writeFloat(var0.healths[var3]);
      }
   }

   public static FLPVBodyHealthSyncPacket decode(FriendlyByteBuf var0) {
      int var1 = var0.readVarInt();
      float[] var2 = new float[var1];

      for (int var3 = 0; var3 < var1; var3++) {
         var2[var3] = var0.readFloat();
      }

      return new FLPVBodyHealthSyncPacket(var2);
   }

   public static void handle(FLPVBodyHealthSyncPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> DistExecutor.safeRunWhenOn(Dist.CLIENT, () -> () -> FLPVBodyDamageSystem.setClientHealths(var0.healths)));
      var2.setPacketHandled(true);
   }
}
