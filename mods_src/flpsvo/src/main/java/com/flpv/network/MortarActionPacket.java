package com.flpv.network;

import com.flpv.server.network.ServerPacketHandler;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public record MortarActionPacket(MortarActionPacket.Action action, double x, double y, double z, float yaw, UUID vehicleUuid) {
   public static void encode(MortarActionPacket var0, FriendlyByteBuf var1) {
      var1.writeByte(var0.action.ordinal());
      var1.writeDouble(var0.x);
      var1.writeDouble(var0.y);
      var1.writeDouble(var0.z);
      var1.writeFloat(var0.yaw);
      var1.writeBoolean(var0.vehicleUuid != null);
      if (var0.vehicleUuid != null) {
         var1.writeUUID(var0.vehicleUuid);
      }
   }

   public static MortarActionPacket decode(FriendlyByteBuf var0) {
      MortarActionPacket.Action var1 = MortarActionPacket.Action.values()[var0.readByte()];
      double var2 = var0.readDouble();
      double var4 = var0.readDouble();
      double var6 = var0.readDouble();
      float var8 = var0.readFloat();
      UUID var9 = var0.readBoolean() ? var0.readUUID() : null;
      return new MortarActionPacket(var1, var2, var4, var6, var8, var9);
   }

   public static void handle(MortarActionPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> ServerPacketHandler.handle(var0, var2));
      var2.setPacketHandled(true);
   }

   public static enum Action {
      DEPLOY_START,
      DEPLOY_FINISH,
      PACK_START,
      PACK_FINISH,
      CANCEL;
   }
}
