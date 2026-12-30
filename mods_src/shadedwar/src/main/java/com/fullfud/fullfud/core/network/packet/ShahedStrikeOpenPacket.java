package com.fullfud.fullfud.core.network.packet;

import com.fullfud.fullfud.client.screen.ShahedStrikeScreen;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record ShahedStrikeOpenPacket(UUID droneId, double x, double y, double z, float yaw, boolean jet, double flightScale) {
   public static ShahedStrikeOpenPacket decode(FriendlyByteBuf buffer) {
      return new ShahedStrikeOpenPacket(
         buffer.readUUID(), buffer.readDouble(), buffer.readDouble(), buffer.readDouble(), buffer.readFloat(), buffer.readBoolean(), buffer.readDouble()
      );
   }

   public void encode(FriendlyByteBuf buffer) {
      buffer.writeUUID(this.droneId);
      buffer.writeDouble(this.x);
      buffer.writeDouble(this.y);
      buffer.writeDouble(this.z);
      buffer.writeFloat(this.yaw);
      buffer.writeBoolean(this.jet);
      buffer.writeDouble(this.flightScale);
   }

   public void handle(Supplier<Context> contextSupplier) {
      Context context = contextSupplier.get();
      if (context.getDirection().getReceptionSide().isClient()) {
         context.enqueueWork(
            () -> DistExecutor.unsafeRunWhenOn(
               Dist.CLIENT, () -> () -> ShahedStrikeScreen.open(this.droneId, this.x, this.y, this.z, this.yaw, this.jet, this.flightScale)
            )
         );
      }

      context.setPacketHandled(true);
   }
}
