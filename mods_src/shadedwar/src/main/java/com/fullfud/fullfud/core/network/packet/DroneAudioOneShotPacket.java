package com.fullfud.fullfud.core.network.packet;

import com.fullfud.fullfud.core.network.handler.DroneAudioNetworkHandlers;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public record DroneAudioOneShotPacket(byte droneType, byte soundKind, UUID droneId, double x, double y, double z, float volume, float pitch) {
   public static DroneAudioOneShotPacket decode(FriendlyByteBuf buffer) {
      byte type = buffer.readByte();
      byte kind = buffer.readByte();
      UUID id = buffer.readUUID();
      double x = buffer.readDouble();
      double y = buffer.readDouble();
      double z = buffer.readDouble();
      float volume = buffer.readFloat();
      float pitch = buffer.readFloat();
      return new DroneAudioOneShotPacket(type, kind, id, x, y, z, volume, pitch);
   }

   public void encode(FriendlyByteBuf buffer) {
      buffer.writeByte(this.droneType);
      buffer.writeByte(this.soundKind);
      buffer.writeUUID(this.droneId);
      buffer.writeDouble(this.x);
      buffer.writeDouble(this.y);
      buffer.writeDouble(this.z);
      buffer.writeFloat(this.volume);
      buffer.writeFloat(this.pitch);
   }

   public void handle(Supplier<Context> contextSupplier) {
      Context context = contextSupplier.get();
      if (!context.getDirection().getReceptionSide().isClient()) {
         context.setPacketHandled(true);
      } else {
         context.enqueueWork(() -> DroneAudioNetworkHandlers.handleOneShot(this));
         context.setPacketHandled(true);
      }
   }
}
