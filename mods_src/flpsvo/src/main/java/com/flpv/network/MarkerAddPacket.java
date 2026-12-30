package com.flpv.network;

import com.flpv.client.FLPVClientData;
import com.flpv.data.MapMarker;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public record MarkerAddPacket(MapMarker marker) {
   public static void encode(MarkerAddPacket var0, FriendlyByteBuf var1) {
      var0.marker.encode(var1);
   }

   public static MarkerAddPacket decode(FriendlyByteBuf var0) {
      return new MarkerAddPacket(MapMarker.decode(var0));
   }

   public static void handle(MarkerAddPacket var0, Supplier<Context> var1) {
      ((Context)var1.get()).enqueueWork(() -> FLPVClientData.addMarker(var0.marker));
      ((Context)var1.get()).setPacketHandled(true);
   }
}
