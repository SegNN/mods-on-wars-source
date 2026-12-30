package com.flpv.network;

import com.flpv.client.gui.economy.FLPVEconomyClient;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVNpcResultS2CPacket(boolean ok, String message, int dollars, int personalMaterials, int factionMaterials) {
   private static String cut(String var0, int var1) {
      if (var0 == null) {
         return "";
      } else {
         return var0.length() > var1 ? var0.substring(0, var1) : var0;
      }
   }

   public static void encode(FLPVNpcResultS2CPacket var0, FriendlyByteBuf var1) {
      var1.writeBoolean(var0.ok);
      var1.writeUtf(cut(var0.message, 200), 200);
      var1.writeVarInt(var0.dollars);
      var1.writeVarInt(var0.personalMaterials);
      var1.writeVarInt(var0.factionMaterials);
   }

   public static FLPVNpcResultS2CPacket decode(FriendlyByteBuf var0) {
      return new FLPVNpcResultS2CPacket(var0.readBoolean(), var0.readUtf(200), var0.readVarInt(), var0.readVarInt(), var0.readVarInt());
   }

   public static void handle(FLPVNpcResultS2CPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> FLPVEconomyClient.onNpcResult(var0)));
      var2.setPacketHandled(true);
   }
}
