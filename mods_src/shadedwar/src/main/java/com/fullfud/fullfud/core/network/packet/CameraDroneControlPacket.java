package com.fullfud.fullfud.core.network.packet;

import com.fullfud.fullfud.common.entity.CameraDroneControl;
import com.fullfud.fullfud.common.entity.CameraDroneEntity;
import com.fullfud.fullfud.core.network.ServerPacketGuard;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;

public record CameraDroneControlPacket(UUID droneId, CameraDroneControl control, int sequence) {
   private static final double MAX_CONTROL_DISTANCE = 5064.0;

   public static CameraDroneControlPacket decode(FriendlyByteBuf buffer) {
      return new CameraDroneControlPacket(
         buffer.readUUID(),
         new CameraDroneControl(
            buffer.readFloat(),
            buffer.readFloat(),
            buffer.readFloat(),
            buffer.readFloat(),
            buffer.readFloat(),
            buffer.readFloat(),
            buffer.readByte(),
            buffer.readVarInt()
         ),
         buffer.readInt()
      );
   }

   public void encode(FriendlyByteBuf buffer) {
      buffer.writeUUID(this.droneId);
      buffer.writeFloat(this.control.forward());
      buffer.writeFloat(this.control.right());
      buffer.writeFloat(this.control.throttle());
      buffer.writeFloat(this.control.yaw());
      buffer.writeFloat(this.control.gimbal());
      buffer.writeFloat(this.control.zoom());
      buffer.writeByte(this.control.zoomStep());
      buffer.writeVarInt(this.control.commands());
      buffer.writeInt(this.sequence);
   }

   public void handle(Supplier<Context> contextSupplier) {
      Context context = contextSupplier.get();
      ServerPlayer player = context.getSender();
      if (player != null && context.getDirection().getReceptionSide().isServer()) {
         boolean release = this.control.has(512);
         if (!release && !ServerPacketGuard.accept(player, ServerPacketGuard.Action.CAMERA_DRONE_CONTROL)) {
            context.setPacketHandled(true);
         } else {
            context.enqueueWork(() -> {
               if (player.level() instanceof ServerLevel level) {
                  if (level.getEntity(this.droneId) instanceof CameraDroneEntity drone && !(drone.distanceToSqr(player) > 2.5644096E7)) {
                     if (release) {
                        drone.endControl(player);
                     } else if (drone.holdsLinkedRemote(player)) {
                        drone.acceptControl(player, this.control, this.sequence);
                     }
                  }
               }
            });
            context.setPacketHandled(true);
         }
      } else {
         context.setPacketHandled(true);
      }
   }
}
