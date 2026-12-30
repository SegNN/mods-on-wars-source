package com.flpv.network;

import com.flpv.client.FLPVClientData;
import java.util.HashMap;
import java.util.Map;
import java.util.Map.Entry;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVSupplySyncPacket(Map<String, int[]> pools) {
   public static void encode(FLPVSupplySyncPacket var0, FriendlyByteBuf var1) {
      var1.writeVarInt(var0.pools.size());

      for (Entry var3 : var0.pools.entrySet()) {
         var1.writeUtf((String)var3.getKey());
         var1.writeVarInt(((int[])var3.getValue())[0]);
         var1.writeVarInt(((int[])var3.getValue())[1]);
      }
   }

   public static FLPVSupplySyncPacket decode(FriendlyByteBuf var0) {
      int var1 = var0.readVarInt();
      HashMap var2 = new HashMap();

      for (int var3 = 0; var3 < var1; var3++) {
         String var4 = var0.readUtf();
         int var5 = var0.readVarInt();
         int var6 = var0.readVarInt();
         var2.put(var4, new int[]{var5, var6});
      }

      return new FLPVSupplySyncPacket(var2);
   }

   public static void handle(FLPVSupplySyncPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> FLPVClientData.syncSupply(var0.pools));
      var2.setPacketHandled(true);
   }
}
