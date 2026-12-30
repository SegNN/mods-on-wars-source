package com.flpv.network;

import com.flpv.client.FLPVClientData;
import com.flpv.data.MapLine;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public record LineAddPacket(MapLine line) {
   public static void encode(LineAddPacket var0, FriendlyByteBuf var1) {
      var0.line.encode(var1);
   }

   public static LineAddPacket decode(FriendlyByteBuf var0) {
      return new LineAddPacket(MapLine.decode(var0));
   }

   public static void handle(LineAddPacket var0, Supplier<Context> var1) {
      ((Context)var1.get()).enqueueWork(() -> FLPVClientData.addLine(var0.line));
      ((Context)var1.get()).setPacketHandled(true);
   }
}
