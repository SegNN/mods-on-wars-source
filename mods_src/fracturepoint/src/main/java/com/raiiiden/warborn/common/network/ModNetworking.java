package com.raiiiden.warborn.common.network;

import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public class ModNetworking {
   private static final String VER = "1";
   public static final SimpleChannel PACKET_CHANNEL = NetworkRegistry.newSimpleChannel(
      new ResourceLocation("fracturepoint", "main"), () -> "1", "1"::equals, "1"::equals
   );
   public static final SimpleChannel CHANNEL = PACKET_CHANNEL;

   public static void openBackpack(ItemStack backpackItem) {
      sendToServer(new OpenBackpackPacket(backpackItem));
   }

   public static void sendRemovePlatePacket(boolean front) {
      sendToServer(new RemovePlatePacket(front));
   }

   public static void registerPackets() {
      int id = 0;
      PACKET_CHANNEL.registerMessage(id++, OpenBackpackPacket.class, OpenBackpackPacket::encode, OpenBackpackPacket::new, OpenBackpackPacket::handle);
      PACKET_CHANNEL.registerMessage(id++, RemovePlatePacket.class, RemovePlatePacket::encode, RemovePlatePacket::new, RemovePlatePacket::handle);
      PACKET_CHANNEL.registerMessage(
         id++, ToggleHelmetTopPacket.class, ToggleHelmetTopPacket::encode, ToggleHelmetTopPacket::new, ToggleHelmetTopPacket::handle
      );
      PACKET_CHANNEL.registerMessage(
         id++,
         ServerboundNVGArmAnimationPacket.class,
         ServerboundNVGArmAnimationPacket::encode,
         ServerboundNVGArmAnimationPacket::new,
         ServerboundNVGArmAnimationPacket::handle,
         Optional.of(NetworkDirection.PLAY_TO_SERVER)
      );
      PACKET_CHANNEL.registerMessage(
         id++,
         ClientboundNVGArmAnimationPacket.class,
         ClientboundNVGArmAnimationPacket::encode,
         ClientboundNVGArmAnimationPacket::new,
         ClientboundNVGArmAnimationPacket::handle,
         Optional.of(NetworkDirection.PLAY_TO_CLIENT)
      );
      PACKET_CHANNEL.registerMessage(
         id++,
         ClientboundPhantomPlatePacket.class,
         ClientboundPhantomPlatePacket::encode,
         ClientboundPhantomPlatePacket::new,
         ClientboundPhantomPlatePacket::handle,
         Optional.of(NetworkDirection.PLAY_TO_CLIENT)
      );
      PACKET_CHANNEL.registerMessage(
         id++,
         PatchCatalogPacket.class,
         PatchCatalogPacket::encode,
         PatchCatalogPacket::new,
         PatchCatalogPacket::handle,
         Optional.of(NetworkDirection.PLAY_TO_CLIENT)
      );
      PACKET_CHANNEL.registerMessage(
         id++,
         PatchTexturePacket.class,
         PatchTexturePacket::encode,
         PatchTexturePacket::new,
         PatchTexturePacket::handle,
         Optional.of(NetworkDirection.PLAY_TO_CLIENT)
      );
      PACKET_CHANNEL.registerMessage(
         id++,
         RequestPatchTexturePacket.class,
         RequestPatchTexturePacket::encode,
         RequestPatchTexturePacket::new,
         RequestPatchTexturePacket::handle,
         Optional.of(NetworkDirection.PLAY_TO_SERVER)
      );
      PACKET_CHANNEL.registerMessage(
         id++, ApplyPatchPacket.class, ApplyPatchPacket::encode, ApplyPatchPacket::new, ApplyPatchPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER)
      );
      PACKET_CHANNEL.registerMessage(
         id++,
         OpenPatchMenuPacket.class,
         OpenPatchMenuPacket::encode,
         OpenPatchMenuPacket::new,
         OpenPatchMenuPacket::handle,
         Optional.of(NetworkDirection.PLAY_TO_CLIENT)
      );
      PACKET_CHANNEL.registerMessage(
         id++,
         OpenPatchAdjustPacket.class,
         OpenPatchAdjustPacket::encode,
         OpenPatchAdjustPacket::new,
         OpenPatchAdjustPacket::handle,
         Optional.of(NetworkDirection.PLAY_TO_CLIENT)
      );
   }

   public static <MSG> void sendToServer(MSG message) {
      PACKET_CHANNEL.sendToServer(message);
   }

   public static <MSG> void sendToPlayer(MSG message, ServerPlayer serverPlayer) {
      PACKET_CHANNEL.send(PacketDistributor.PLAYER.with(() -> serverPlayer), message);
   }

   public static <MSG> void sendToClients(MSG message) {
      PACKET_CHANNEL.send(PacketDistributor.ALL.noArg(), message);
   }

   public static void sendToggleHelmetTop(boolean open) {
      sendToServer(new ToggleHelmetTopPacket(open));
   }
}
