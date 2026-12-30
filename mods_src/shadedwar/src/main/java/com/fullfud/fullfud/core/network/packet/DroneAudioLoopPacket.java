package com.fullfud.fullfud.core.network.packet;

import com.fullfud.fullfud.core.network.handler.DroneAudioNetworkHandlers;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public record DroneAudioLoopPacket(byte droneType, UUID droneId, double x, double y, double z, float volume, float pitch, float strain, boolean active) {
   public DroneAudioLoopPacket(byte droneType, UUID droneId, double x, double y, double z, float volume, float pitch, boolean active) {
      this(droneType, droneId, x, y, z, volume, pitch, 0.0F, active);
   }

   public static DroneAudioLoopPacket decode(FriendlyByteBuf buffer) {
      byte type = buffer.readByte();
      UUID id = buffer.readUUID();
      double x = buffer.readDouble();
      double y = buffer.readDouble();
      double z = buffer.readDouble();
      float volume = buffer.readFloat();
      float pitch = buffer.readFloat();
      float strain = buffer.readFloat();
      boolean active = buffer.readBoolean();
      return new DroneAudioLoopPacket(type, id, x, y, z, volume, pitch, strain, active);
   }

   public void encode(FriendlyByteBuf buffer) {
      buffer.writeByte(this.droneType);
      buffer.writeUUID(this.droneId);
      buffer.writeDouble(this.x);
      buffer.writeDouble(this.y);
      buffer.writeDouble(this.z);
      buffer.writeFloat(this.volume);
      buffer.writeFloat(this.pitch);
      buffer.writeFloat(this.strain);
      buffer.writeBoolean(this.active);
   }

   public void handle(Supplier<Context> contextSupplier) {
      Context context = contextSupplier.get();
      if (!context.getDirection().getReceptionSide().isClient()) {
         context.setPacketHandled(true);
      } else {
         context.enqueueWork(() -> DroneAudioNetworkHandlers.handleLoop(this));
         context.setPacketHandled(true);
      }
   }
}
