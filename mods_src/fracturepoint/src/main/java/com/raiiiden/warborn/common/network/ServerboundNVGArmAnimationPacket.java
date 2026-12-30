package com.raiiiden.warborn.common.network;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;

public class ServerboundNVGArmAnimationPacket {
   public final boolean start;

   public ServerboundNVGArmAnimationPacket(boolean start) {
      this.start = start;
   }

   public ServerboundNVGArmAnimationPacket(FriendlyByteBuf buf) {
      this.start = buf.readBoolean();
   }

   public void encode(FriendlyByteBuf buf) {
      buf.writeBoolean(this.start);
   }

   public static void handle(ServerboundNVGArmAnimationPacket msg, Supplier<Context> ctx) {
      ctx.get().enqueueWork(() -> {
         ServerPlayer sender = ctx.get().getSender();
         if (sender != null && msg.start) {
            ModNetworking.sendToClients(new ClientboundNVGArmAnimationPacket(sender.getId(), true));
         }
      });
      ctx.get().setPacketHandled(true);
   }
}
