package com.raiiiden.warborn.common.network;

import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.PacketDistributor;

public class ServerNVGArmAnimationHandler {
   public static void broadcastArmAnimation(ServerPlayer sender) {
      ModNetworking.PACKET_CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> sender), new ClientboundNVGArmAnimationPacket(sender.getId(), true));
      ModNetworking.PACKET_CHANNEL.send(PacketDistributor.PLAYER.with(() -> sender), new ClientboundNVGArmAnimationPacket(sender.getId(), true));
   }
}
