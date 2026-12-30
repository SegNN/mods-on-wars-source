package com.fullfud.fullfud.core.network.packet;

import com.fullfud.fullfud.client.QmpManpadClientTickHandler;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record QmpManpadStatePacket(UUID gunId, int bulletNumber, long age, Vec3 position, Vec3 motion, Vec3 aim, boolean impact) {
   public void encode(FriendlyByteBuf buffer) {
      buffer.writeUUID(this.gunId);
      buffer.writeVarInt(this.bulletNumber);
      buffer.writeVarLong(this.age);
      write(buffer, this.position);
      write(buffer, this.motion);
      write(buffer, this.aim);
      buffer.writeBoolean(this.impact);
   }

   public static QmpManpadStatePacket decode(FriendlyByteBuf buffer) {
      return new QmpManpadStatePacket(
         buffer.readUUID(), buffer.readVarInt(), buffer.readVarLong(), read(buffer), read(buffer), read(buffer), buffer.readBoolean()
      );
   }

   public void handle(Supplier<Context> supplier) {
      Context context = supplier.get();
      if (context.getDirection().getReceptionSide().isClient()) {
         context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> QmpManpadClientTickHandler.accept(this)));
      }

      context.setPacketHandled(true);
   }

   private static void write(FriendlyByteBuf buffer, Vec3 vec) {
      buffer.writeDouble(vec.x);
      buffer.writeDouble(vec.y);
      buffer.writeDouble(vec.z);
   }

   private static Vec3 read(FriendlyByteBuf buffer) {
      return new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble());
   }
}
