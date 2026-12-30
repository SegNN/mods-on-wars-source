package com.raiiiden.warborn.common.event;

import com.raiiiden.warborn.common.item.ArmorPlateItem;
import com.raiiiden.warborn.common.object.capability.PlateHolderProvider;
import com.raiiiden.warborn.common.object.plate.Plate;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@EventBusSubscriber(
   modid = "fracturepoint",
   bus = Bus.FORGE
)
public class PhantomPlateServerHandler {
   private static final Logger LOGGER = LogManager.getLogger();

   @SubscribeEvent
   public static void onPlayerTick(PlayerTickEvent event) {
      if (event.phase == Phase.END) {
         if (event.player instanceof ServerPlayer serverPlayer) {
            CompoundTag playerData = serverPlayer.getPersistentData();
            if (playerData.getBoolean("warborn_processing_removal")) {
               if (!playerData.contains("warborn_temp_plate")) {
                  playerData.remove("warborn_processing_removal");
               } else {
                  CompoundTag plateNBT = playerData.getCompound("warborn_temp_plate");
                  ItemStack tempPlate = ItemStack.of(plateNBT);
                  if (!tempPlate.isEmpty() && tempPlate.getItem() instanceof ArmorPlateItem) {
                     CompoundTag tag = tempPlate.getTag();
                     if (tag != null && tag.getBoolean("warborn_pending_remove")) {
                        int delay = tag.getInt("warborn_remove_delay") - 1;
                        tag.putInt("warborn_remove_delay", delay);
                        if (delay > 0) {
                           playerData.put("warborn_temp_plate", tempPlate.save(new CompoundTag()));
                        } else {
                           boolean removeFront = tag.getBoolean("warborn_remove_front");
                           ItemStack chest = serverPlayer.getItemBySlot(EquipmentSlot.CHEST);
                           if (!chest.isEmpty() && ArmorPlateItem.isPlateCompatible(chest)) {
                              chest.getCapability(PlateHolderProvider.CAP)
                                 .ifPresent(
                                    cap -> {
                                       if (removeFront && cap.hasFrontPlate()) {
                                          Plate plate = cap.getFrontPlate();
                                          if (plate != null) {
                                             ItemStack plateStack = ArmorPlateItem.createPlateWithHitsRemaining(
                                                plate.getTier(), plate.getMaterial(), (int)plate.getCurrentDurability()
                                             );
                                             serverPlayer.addItem(plateStack);
                                             cap.removeFrontPlate();
                                          }
                                       } else if (!removeFront && cap.hasBackPlate()) {
                                          Plate plate = cap.getBackPlate();
                                          if (plate != null) {
                                             ItemStack plateStack = ArmorPlateItem.createPlateWithHitsRemaining(
                                                plate.getTier(), plate.getMaterial(), (int)plate.getCurrentDurability()
                                             );
                                             serverPlayer.addItem(plateStack);
                                             cap.removeBackPlate();
                                          }
                                       }
                                    }
                                 );
                           }

                           cleanupPhantomRemoval(serverPlayer);
                        }
                     } else {
                        cleanupPhantomRemoval(serverPlayer);
                     }
                  } else {
                     cleanupPhantomRemoval(serverPlayer);
                  }
               }
            }
         }
      }
   }

   private static void cleanupPhantomRemoval(Player player) {
      CompoundTag playerData = player.getPersistentData();
      playerData.remove("warborn_temp_plate");
      playerData.remove("warborn_processing_removal");
   }
}
