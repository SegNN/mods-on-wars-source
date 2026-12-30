package com.fullfud.fullfud.common.entity;

import com.fullfud.fullfud.common.item.FpvBatteryItem;
import com.fullfud.fullfud.common.item.FpvConfiguratorItem;
import com.fullfud.fullfud.common.item.FpvControllerItem;
import com.fullfud.fullfud.common.item.FpvGogglesItem;
import com.fullfud.fullfud.common.item.FpvThermalCameraItem;
import com.fullfud.fullfud.core.FullfudRegistries;
import com.fullfud.fullfud.core.network.FpvConfiguratorSessions;
import com.fullfud.fullfud.core.network.FullfudNetwork;
import com.fullfud.fullfud.core.network.packet.OpenFpvConfiguratorPacket;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.network.PacketDistributor;

final class FpvDroneInteraction {
   private FpvDroneInteraction() {
   }

   static InteractionResult interact(FpvDroneEntity drone, Player player, InteractionHand hand) {
      ItemStack held = player.getItemInHand(hand);
      if (drone.level().isClientSide()) {
         return InteractionResult.SUCCESS;
      } else if (!drone.canAccess(player)) {
         return InteractionResult.FAIL;
      } else if (held.getItem() instanceof FpvConfiguratorItem) {
         if (player instanceof ServerPlayer serverPlayer) {
            FpvConfiguratorSessions.open(serverPlayer, drone);
            FullfudNetwork.getChannel()
               .send(PacketDistributor.PLAYER.with(() -> serverPlayer), new OpenFpvConfiguratorPacket(drone.getUUID(), drone.droneConfig.save()));
         }

         return InteractionResult.sidedSuccess(drone.level().isClientSide());
      } else if (held.getItem() instanceof FpvControllerItem controller) {
         controller.link(held, drone, player);
         if (player instanceof ServerPlayer serverPlayer && !player.isShiftKeyDown()) {
            drone.beginControl(serverPlayer);
         }

         return InteractionResult.SUCCESS;
      } else if (held.getItem() instanceof FpvGogglesItem) {
         FpvGogglesItem.setLinked(held, drone.getUUID());
         player.displayClientMessage(Component.translatable("message.fullfud.fpv.goggles_linked"), true);
         drone.playSound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.value(), 0.4F, 1.6F);
         return InteractionResult.SUCCESS;
      } else if (held.getItem() instanceof FpvBatteryItem) {
         if (drone.hasBattery()) {
            player.displayClientMessage(Component.translatable("message.fullfud.fpv.battery_present"), true);
            return InteractionResult.FAIL;
         } else {
            insertBattery(drone, FpvBatteryItem.getCharge(held));
            if (!player.getAbilities().instabuild) {
               held.shrink(1);
            }

            return InteractionResult.SUCCESS;
         }
      } else if (held.getItem() instanceof FpvThermalCameraItem) {
         if (drone.hasThermalCamera()) {
            player.displayClientMessage(Component.translatable("message.fullfud.fpv.thermal_present"), true);
            return InteractionResult.FAIL;
         } else {
            drone.setStatus((byte)4, true);
            if (!player.getAbilities().instabuild) {
               held.shrink(1);
            }

            player.displayClientMessage(Component.translatable("message.fullfud.fpv.thermal_fitted"), true);
            drone.playSound(SoundEvents.ITEM_FRAME_ADD_ITEM, 0.8F, 1.3F);
            return InteractionResult.SUCCESS;
         }
      } else if (player.isShiftKeyDown() && held.isEmpty() && !drone.isArmed()) {
         drone.dropAsItem();
         drone.discard();
         return InteractionResult.SUCCESS;
      } else if (held.isEmpty() && !drone.isArmed() && drone.hasBattery()) {
         ItemStack pack = removeBattery(drone);
         if (!player.addItem(pack)) {
            drone.spawnAtLocation(pack);
         }

         return InteractionResult.SUCCESS;
      } else {
         return InteractionResult.PASS;
      }
   }

   private static void insertBattery(FpvDroneEntity drone, float charge) {
      drone.getEntityData().set(FpvDroneEntity.DATA_HAS_BATTERY, true);
      drone.getEntityData().set(FpvDroneEntity.DATA_BATTERY, Math.round(Mth.clamp(charge, 0.0F, 1.0F) * 12000.0F));
      drone.batteryDrainCarry = 0.0;
      drone.playSound(SoundEvents.ITEM_FRAME_ADD_ITEM, 0.8F, 0.9F);
   }

   private static ItemStack removeBattery(FpvDroneEntity drone) {
      ItemStack pack = FpvBatteryItem.withCharge(new ItemStack((ItemLike)FullfudRegistries.FPV_BATTERY_ITEM.get()), drone.getBatteryCharge());
      drone.getEntityData().set(FpvDroneEntity.DATA_HAS_BATTERY, false);
      drone.getEntityData().set(FpvDroneEntity.DATA_BATTERY, 0);
      drone.setArmed(false);
      drone.playSound(SoundEvents.ITEM_FRAME_REMOVE_ITEM, 0.8F, 0.9F);
      return pack;
   }
}
