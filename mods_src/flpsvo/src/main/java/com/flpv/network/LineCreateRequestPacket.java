package com.flpv.network;

import com.flpv.data.MapLinePoint;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public record LineCreateRequestPacket(List<MapLinePoint> points, String name, int ttlOrdinal) {
   private static final int MAX_POINTS = 64;
   private static final int MAX_NAME_LENGTH = 64;

   public static void encode(LineCreateRequestPacket var0, FriendlyByteBuf var1) {
      var1.writeVarInt(var0.points.size());

      for (MapLinePoint var3 : var0.points) {
         var3.encode(var1);
      }

      var1.writeUtf(var0.name == null ? "" : var0.name, 64);
      var1.writeByte(var0.ttlOrdinal);
   }

   public static LineCreateRequestPacket decode(FriendlyByteBuf var0) {
      int var1 = var0.readVarInt();
      if (var1 >= 0 && var1 <= 64) {
         ArrayList var2 = new ArrayList(var1);

         for (int var3 = 0; var3 < var1; var3++) {
            var2.add(MapLinePoint.decode(var0));
         }

         String var5 = var0.readUtf(64);
         byte var4 = var0.readByte();
         return new LineCreateRequestPacket(var2, var5, var4);
      } else {
         throw new IllegalArgumentException("Invalid map line point count: " + var1);
      }
   }

   public static void handle(LineCreateRequestPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> FLPVNetwork.handleServerPacket(var0, var2));
      var2.setPacketHandled(true);
   }
}
