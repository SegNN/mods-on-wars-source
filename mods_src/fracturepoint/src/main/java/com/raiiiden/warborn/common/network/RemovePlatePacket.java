package com.raiiiden.warborn.common.network;

import com.raiiiden.warborn.common.item.ArmorPlateItem;
import com.raiiiden.warborn.common.object.capability.PlateHolderProvider;
import com.raiiiden.warborn.common.object.plate.Plate;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.NetworkEvent.Context;
import software.bernie.geckolib.animatable.GeoItem;

public class RemovePlatePacket {
   private final boolean front;

   public RemovePlatePacket(boolean front) {
      this.front = front;
   }

   public RemovePlatePacket(FriendlyByteBuf buf) {
      this.front = buf.readBoolean();
   }

   public static void handle(RemovePlatePacket packet, Supplier<Context> ctx) {
      ctx.get()
         .enqueueWork(
            () -> {
               ServerPlayer player = ctx.get().getSender();
               if (player != null && player.level() instanceof ServerLevel serverLevel) {
                  ItemStack var16 = player.getMainHandItem();
                  ItemStack off = player.getOffhandItem();
                  ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
                  if (!chest.isEmpty() && ArmorPlateItem.isPlateCompatible(chest)) {
                     if (player.getPersistentData().getBoolean("warborn_processing_removal")
                        || player.getPersistentData().getBoolean("warborn_processing_insert")) {
                        player.displayClientMessage(Component.literal("Please wait for current operation to complete").withStyle(ChatFormatting.YELLOW), true);
                     } else if (!var16.hasTag()
                        || !var16.getTag().getBoolean("warborn_pending_insert") && !var16.getTag().getBoolean("warborn_pending_remove")) {
                        if (!off.hasTag() || !off.getTag().getBoolean("warborn_pending_insert") && !off.getTag().getBoolean("warborn_pending_remove")) {
                           Plate plateToRemove = (Plate)chest.getCapability(PlateHolderProvider.CAP)
                              .map(cap -> packet.front ? cap.getFrontPlate() : cap.getBackPlate())
                              .orElse(null);
                           if (plateToRemove != null) {
                              player.getPersistentData().putBoolean("warborn_processing_removal", true);
                              int animationDuration = 55;
                              ClientboundPhantomPlatePacket phantomPacket = new ClientboundPhantomPlatePacket(
                                 plateToRemove, animationDuration, player.getUUID()
                              );
                              ModNetworking.PACKET_CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), phantomPacket);
                              boolean isHoldingPlate = false;
                              ItemStack heldPlate = null;
                              if (var16.getItem() instanceof ArmorPlateItem) {
                                 isHoldingPlate = true;
                                 heldPlate = var16;
                              } else if (off.getItem() instanceof ArmorPlateItem) {
                                 isHoldingPlate = true;
                                 heldPlate = off;
                              }

                              if (isHoldingPlate && heldPlate != null) {
                                 if (heldPlate.getItem() instanceof ArmorPlateItem plateItem) {
                                    plateItem.startRemoveAnimation(player, heldPlate, packet.front, serverLevel);
                                 }
                              } else {
                                 ItemStack tempPlate = ArmorPlateItem.createPlateWithHitsRemaining(
                                    plateToRemove.getTier(), plateToRemove.getMaterial(), (int)plateToRemove.getCurrentDurability()
                                 );
                                 CompoundTag tag = tempPlate.getOrCreateTag();
                                 tag.putBoolean("warborn_pending_remove", true);
                                 tag.putInt("warborn_remove_delay", 55);
                                 tag.putBoolean("warborn_remove_front", packet.front);
                                 GeoItem.getOrAssignId(tempPlate, serverLevel);
                                 if (tempPlate.getItem() instanceof ArmorPlateItem plateItem) {
                                    plateItem.startRemoveAnimation(player, tempPlate, packet.front, serverLevel);
                                 }

                                 player.getPersistentData().put("warborn_temp_plate", tempPlate.save(new CompoundTag()));
                              }
                           }
                        }
                     }
                  }
               }
            }
         );
      ctx.get().setPacketHandled(true);
   }

   public void encode(FriendlyByteBuf buf) {
      buf.writeBoolean(this.front);
   }
}
