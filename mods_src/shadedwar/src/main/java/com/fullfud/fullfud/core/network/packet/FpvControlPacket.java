package com.fullfud.fullfud.core.network.packet;

import com.fullfud.fullfud.core.network.ServerPacketGuard;
import com.fullfud.fullfud.core.network.handler.FpvNetworkHandlers;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.util.Mth;
import net.minecraftforge.network.NetworkEvent.Context;

public record FpvControlPacket(
   UUID droneId,
   float pitchInput,
   float rollInput,
   float yawInput,
   float rollRate,
   float rollSuper,
   float rollExpo,
   float pitchRate,
   float pitchSuper,
   float pitchExpo,
   float yawRate,
   float yawSuper,
   float yawExpo,
   float mousePitchDelta,
   float mouseRollDelta,
   float throttle,
   byte armAction,
   int sequence
) {
   public static float accumulateMouse(float pending, float incoming) {
      return Mth.clamp(pending + Mth.clamp(incoming, -2.5F, 2.5F), -10.0F, 10.0F);
   }

   public static FpvControlPacket decode(FriendlyByteBuf buffer) {
      UUID droneId = buffer.readUUID();
      float pitch = buffer.readFloat();
      float roll = buffer.readFloat();
      float yaw = buffer.readFloat();
      float rollRate = buffer.readFloat();
      float rollSuper = buffer.readFloat();
      float rollExpo = buffer.readFloat();
      float pitchRate = buffer.readFloat();
      float pitchSuper = buffer.readFloat();
      float pitchExpo = buffer.readFloat();
      float yawRate = buffer.readFloat();
      float yawSuper = buffer.readFloat();
      float yawExpo = buffer.readFloat();
      float mousePitchDelta = buffer.readFloat();
      float mouseRollDelta = buffer.readFloat();
      float throttle = buffer.readFloat();
      byte arm = buffer.readByte();
      int sequence = buffer.readVarInt();
      return new FpvControlPacket(
         droneId,
         pitch,
         roll,
         yaw,
         rollRate,
         rollSuper,
         rollExpo,
         pitchRate,
         pitchSuper,
         pitchExpo,
         yawRate,
         yawSuper,
         yawExpo,
         mousePitchDelta,
         mouseRollDelta,
         throttle,
         arm,
         sequence
      );
   }

   public void encode(FriendlyByteBuf buffer) {
      buffer.writeUUID(this.droneId);
      buffer.writeFloat(this.pitchInput);
      buffer.writeFloat(this.rollInput);
      buffer.writeFloat(this.yawInput);
      buffer.writeFloat(this.rollRate);
      buffer.writeFloat(this.rollSuper);
      buffer.writeFloat(this.rollExpo);
      buffer.writeFloat(this.pitchRate);
      buffer.writeFloat(this.pitchSuper);
      buffer.writeFloat(this.pitchExpo);
      buffer.writeFloat(this.yawRate);
      buffer.writeFloat(this.yawSuper);
      buffer.writeFloat(this.yawExpo);
      buffer.writeFloat(this.mousePitchDelta);
      buffer.writeFloat(this.mouseRollDelta);
      buffer.writeFloat(this.throttle);
      buffer.writeByte(this.armAction);
      buffer.writeVarInt(this.sequence);
   }

   public void handle(Supplier<Context> contextSupplier) {
      Context context = contextSupplier.get();
      if (context.getSender() != null && context.getDirection().getReceptionSide().isServer()) {
         if (!ServerPacketGuard.accept(context.getSender(), ServerPacketGuard.Action.FPV_CONTROL)) {
            context.setPacketHandled(true);
         } else {
            context.enqueueWork(() -> FpvNetworkHandlers.handleControl(this, context.getSender()));
            context.setPacketHandled(true);
         }
      } else {
         context.setPacketHandled(true);
      }
   }
}
