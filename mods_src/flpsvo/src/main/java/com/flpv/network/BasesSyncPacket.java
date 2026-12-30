package com.flpv.network;

import com.flpv.client.FLPVClientData;
import com.flpv.data.MapBase;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public record BasesSyncPacket(List<MapBase> bases) {
   public static void encode(BasesSyncPacket var0, FriendlyByteBuf var1) {
      var1.writeVarInt(var0.bases.size());

      for (MapBase var3 : var0.bases) {
         var3.encode(var1);
      }
   }

   public static BasesSyncPacket decode(FriendlyByteBuf var0) {
      int var1 = var0.readVarInt();
      ArrayList var2 = new ArrayList(var1);

      for (int var3 = 0; var3 < var1; var3++) {
         var2.add(MapBase.decode(var0));
      }

      return new BasesSyncPacket(var2);
   }

   public static void handle(BasesSyncPacket var0, Supplier<Context> var1) {
      ((Context)var1.get()).enqueueWork(() -> FLPVClientData.syncBases(var0.bases));
      ((Context)var1.get()).setPacketHandled(true);
   }
}
