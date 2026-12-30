package com.fullfud.fullfud.core.network.packet;

import com.fullfud.fullfud.core.network.handler.FpvNetworkHandlers;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public record OpenFpvConfiguratorPacket(UUID droneId, CompoundTag configTag) {
   public static OpenFpvConfiguratorPacket decode(FriendlyByteBuf buffer) {
      return new OpenFpvConfiguratorPacket(buffer.readUUID(), buffer.readNbt());
   }

   public void encode(FriendlyByteBuf buffer) {
      buffer.writeUUID(this.droneId);
      buffer.writeNbt(this.configTag);
   }

   public void handle(Supplier<Context> contextSupplier) {
      Context context = contextSupplier.get();
      if (!context.getDirection().getReceptionSide().isClient()) {
         context.setPacketHandled(true);
      } else {
         context.enqueueWork(() -> FpvNetworkHandlers.handleOpenConfigurator(this));
         context.setPacketHandled(true);
      }
   }
}
