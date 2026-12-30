package com.flpv.explosives.network;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry.ChannelBuilder;
import net.minecraftforge.network.simple.SimpleChannel;

public class ExplosivesChannel {
   private static final String PROTOCOL_VERSION = "1";
   public static final SimpleChannel CHANNEL = ChannelBuilder.named(new ResourceLocation("explosives", "main"))
      .networkProtocolVersion(() -> "1")
      .clientAcceptedVersions("1"::equals)
      .serverAcceptedVersions("1"::equals)
      .simpleChannel();
   private static int id = 0;

   public static void register() {
      CHANNEL.messageBuilder(ThrowGrenadeC2SPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
         .encoder(ThrowGrenadeC2SPacket::encode)
         .decoder(ThrowGrenadeC2SPacket::decode)
         .consumerMainThread(ThrowGrenadeC2SPacket::handle)
         .add();
      CHANNEL.messageBuilder(UnderhandThrowC2SPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
         .encoder(UnderhandThrowC2SPacket::encode)
         .decoder(UnderhandThrowC2SPacket::decode)
         .consumerMainThread(UnderhandThrowC2SPacket::handle)
         .add();
      CHANNEL.messageBuilder(MineExplosionS2CPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(MineExplosionS2CPacket::encode)
         .decoder(MineExplosionS2CPacket::decode)
         .consumerMainThread(MineExplosionS2CPacket::handle)
         .add();
      CHANNEL.messageBuilder(GrenadeExplosionS2CPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(GrenadeExplosionS2CPacket::encode)
         .decoder(GrenadeExplosionS2CPacket::decode)
         .consumerMainThread(GrenadeExplosionS2CPacket::handle)
         .add();
   }
}
