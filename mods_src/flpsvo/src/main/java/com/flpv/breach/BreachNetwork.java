package com.flpv.breach;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public final class BreachNetwork {
   private static final String PROTOCOL_VERSION = "1";
   public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
      new ResourceLocation("flpv", "breach"), () -> "1", NetworkRegistry.acceptMissingOr("1"), NetworkRegistry.acceptMissingOr("1")
   );
   private static int nextMessageId;

   private BreachNetwork() {
   }

   public static void register() {
      CHANNEL.messageBuilder(ImpactFxPacket.class, nextMessageId++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(ImpactFxPacket::encode)
         .decoder(ImpactFxPacket::decode)
         .consumerMainThread(ImpactFxPacket::handle)
         .add();
      CHANNEL.messageBuilder(ArmorHitFxPacket.class, nextMessageId++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(ArmorHitFxPacket::encode)
         .decoder(ArmorHitFxPacket::decode)
         .consumerMainThread(ArmorHitFxPacket::handle)
         .add();
      CHANNEL.messageBuilder(BloodHitFxPacket.class, nextMessageId++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(BloodHitFxPacket::encode)
         .decoder(BloodHitFxPacket::decode)
         .consumerMainThread(BloodHitFxPacket::handle)
         .add();
   }
}
