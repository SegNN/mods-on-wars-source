package com.fullfud.fullfud.core.network.packet;

import com.fullfud.fullfud.core.network.ServerPacketGuard;
import com.fullfud.fullfud.core.network.handler.FpvNetworkHandlers;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public record UpdateFpvDroneConfigPacket(UUID droneId, CompoundTag configTag) {
   public static UpdateFpvDroneConfigPacket decode(FriendlyByteBuf buffer) {
      return new UpdateFpvDroneConfigPacket(buffer.readUUID(), buffer.readNbt(new NbtAccounter(4096L)));
   }

   public void encode(FriendlyByteBuf buffer) {
      buffer.writeUUID(this.droneId);
      buffer.writeNbt(this.configTag);
   }

   public void handle(Supplier<Context> contextSupplier) {
      Context context = contextSupplier.get();
      if (!context.getDirection().getReceptionSide().isServer()) {
         context.setPacketHandled(true);
      } else if (!ServerPacketGuard.accept(context.getSender(), ServerPacketGuard.Action.FPV_CONFIG)) {
         context.setPacketHandled(true);
      } else {
         context.enqueueWork(() -> FpvNetworkHandlers.handleUpdateConfigurator(this, context.getSender()));
         context.setPacketHandled(true);
      }
   }
}
