package com.fullfud.fullfud.core.network.packet;

import com.fullfud.fullfud.core.network.handler.ShahedNetworkHandlers;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public record ShahedGhostUpdatePacket(
   UUID droneId,
   double x,
   double y,
   double z,
   double velocityX,
   double velocityY,
   double velocityZ,
   float yaw,
   float pitch,
   float roll,
   float thrust,
   int colorId,
   boolean onLauncher,
   boolean isJet,
   boolean removed,
   byte damageFlags
) {
   public static ShahedGhostUpdatePacket decode(FriendlyByteBuf buffer) {
      UUID droneId = buffer.readUUID();
      double x = buffer.readDouble();
      double y = buffer.readDouble();
      double z = buffer.readDouble();
      double velocityX = buffer.readDouble();
      double velocityY = buffer.readDouble();
      double velocityZ = buffer.readDouble();
      float yaw = buffer.readFloat();
      float pitch = buffer.readFloat();
      float roll = buffer.readFloat();
      float thrust = buffer.readFloat();
      int colorId = buffer.readVarInt();
      boolean onLauncher = buffer.readBoolean();
      boolean isJet = buffer.readableBytes() > 0 && buffer.readBoolean();
      boolean removed = buffer.readableBytes() > 0 && buffer.readBoolean();
      byte damageFlags = buffer.readableBytes() > 0 ? buffer.readByte() : 0;
      return new ShahedGhostUpdatePacket(
         droneId, x, y, z, velocityX, velocityY, velocityZ, yaw, pitch, roll, thrust, colorId, onLauncher, isJet, removed, damageFlags
      );
   }

   public void encode(FriendlyByteBuf buffer) {
      buffer.writeUUID(this.droneId);
      buffer.writeDouble(this.x);
      buffer.writeDouble(this.y);
      buffer.writeDouble(this.z);
      buffer.writeDouble(this.velocityX);
      buffer.writeDouble(this.velocityY);
      buffer.writeDouble(this.velocityZ);
      buffer.writeFloat(this.yaw);
      buffer.writeFloat(this.pitch);
      buffer.writeFloat(this.roll);
      buffer.writeFloat(this.thrust);
      buffer.writeVarInt(this.colorId);
      buffer.writeBoolean(this.onLauncher);
      buffer.writeBoolean(this.isJet);
      buffer.writeBoolean(this.removed);
      buffer.writeByte(this.damageFlags);
   }

   public void handle(Supplier<Context> contextSupplier) {
      Context context = contextSupplier.get();
      if (!context.getDirection().getReceptionSide().isClient()) {
         context.setPacketHandled(true);
      } else {
         context.enqueueWork(() -> ShahedNetworkHandlers.handleGhostUpdate(this));
         context.setPacketHandled(true);
      }
   }
}
