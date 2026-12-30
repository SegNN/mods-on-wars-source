package com.flpv.network;

import com.flpv.client.FLPVClientData;
import com.flpv.data.MapLine;
import com.flpv.data.MapMarker;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public record MarkersSyncPacket(List<MapMarker> markers, List<MapLine> lines) {
   public static void encode(MarkersSyncPacket var0, FriendlyByteBuf var1) {
      var1.writeVarInt(var0.markers.size());

      for (MapMarker var3 : var0.markers) {
         var3.encode(var1);
      }

      var1.writeVarInt(var0.lines.size());

      for (MapLine var5 : var0.lines) {
         var5.encode(var1);
      }
   }

   public static MarkersSyncPacket decode(FriendlyByteBuf var0) {
      int var1 = var0.readVarInt();
      ArrayList var2 = new ArrayList(var1);

      for (int var3 = 0; var3 < var1; var3++) {
         var2.add(MapMarker.decode(var0));
      }

      int var6 = var0.readVarInt();
      ArrayList var4 = new ArrayList(var6);

      for (int var5 = 0; var5 < var6; var5++) {
         var4.add(MapLine.decode(var0));
      }

      return new MarkersSyncPacket(var2, var4);
   }

   public static void handle(MarkersSyncPacket var0, Supplier<Context> var1) {
      ((Context)var1.get()).enqueueWork(() -> FLPVClientData.syncMarkersAndLines(var0.markers, var0.lines));
      ((Context)var1.get()).setPacketHandled(true);
   }
}
