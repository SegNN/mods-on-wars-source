package com.flpv.network;

import com.flpv.data.MapMarkerType;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public record MarkerCreateRequestPacket(MapMarkerType type, double x, double z, String name, int ttlOrdinal) {
   private static final int MAX_NAME_LENGTH = 64;

   public static void encode(MarkerCreateRequestPacket var0, FriendlyByteBuf var1) {
      var1.writeByte(var0.type.ordinal());
      var1.writeDouble(var0.x);
      var1.writeDouble(var0.z);
      var1.writeUtf(var0.name == null ? "" : var0.name, 64);
      var1.writeByte(var0.ttlOrdinal);
   }

   public static MarkerCreateRequestPacket decode(FriendlyByteBuf var0) {
      MapMarkerType var1 = MapMarkerType.byId(var0.readByte());
      double var2 = var0.readDouble();
      double var4 = var0.readDouble();
      String var6 = var0.readUtf(64);
      byte var7 = var0.readByte();
      return new MarkerCreateRequestPacket(var1, var2, var4, var6, var7);
   }

   public static void handle(MarkerCreateRequestPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> FLPVNetwork.handleServerPacket(var0, var2));
      var2.setPacketHandled(true);
   }
}
