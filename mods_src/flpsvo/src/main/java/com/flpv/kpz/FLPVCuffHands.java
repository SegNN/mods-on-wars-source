package com.flpv.kpz;

import com.flpv.util.FLPVUtils;
import com.tacz.guns.api.event.common.GunFireEvent;
import com.tacz.guns.api.event.common.GunFireSelectEvent;
import com.tacz.guns.api.event.common.GunMeleeEvent;
import com.tacz.guns.api.event.common.GunReloadEvent;
import com.tacz.guns.api.event.common.GunShootEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVCuffHands {
   private FLPVCuffHands() {
   }

   private static boolean tied(LivingEntity var0) {
      return var0 instanceof ServerPlayer var1 && FLPVKpz.handsTied(var1);
   }

   public static boolean isGun(ItemStack var0) {
      return var0 != null && !var0.isEmpty() && FLPVUtils.isTaczGunItem(var0);
   }

   public static boolean holdsGun(Player var0) {
      return isGun(var0.getMainHandItem()) || isGun(var0.getOffhandItem());
   }

   public static boolean disarm(ServerPlayer var0) {
      Inventory var1 = var0.getInventory();
      boolean var2 = false;
      if (isGun(var1.getSelected())) {
         int var3 = -1;

         for (int var4 = 0; var4 < Inventory.getSelectionSize() && var3 < 0; var4++) {
            if (((ItemStack)var1.items.get(var4)).isEmpty()) {
               var3 = var4;
            }
         }

         for (int var7 = 0; var7 < Inventory.getSelectionSize() && var3 < 0; var7++) {
            if (!isGun((ItemStack)var1.items.get(var7))) {
               var3 = var7;
            }
         }

         if (var3 >= 0) {
            var1.selected = var3;
            if (var0.connection != null) {
               var0.connection.send(new ClientboundSetCarriedItemPacket(var3));
            }

            var2 = true;
         } else {
            int var8 = storeSlot(var1);
            if (var8 >= 0) {
               ItemStack var5 = (ItemStack)var1.items.get(var1.selected);
               var1.items.set(var1.selected, (ItemStack)var1.items.get(var8));
               var1.items.set(var8, var5);
               var2 = true;
            }
         }
      }

      ItemStack var6 = var0.getOffhandItem();
      if (isGun(var6)) {
         int var9 = storeSlot(var1);
         if (var9 >= 0) {
            var0.setItemInHand(InteractionHand.OFF_HAND, (ItemStack)var1.items.get(var9));
            var1.items.set(var9, var6);
            var2 = true;
         }
      }

      if (var2) {
         var0.inventoryMenu.broadcastChanges();
         if (var0.tickCount % 20 == 0 || var0.tickCount < 40) {
            var0.displayClientMessage(Component.literal("§c[Наручники] В наручниках оружие не взять."), true);
         }
      }

      return var2;
   }

   private static int storeSlot(Inventory var0) {
      for (int var1 = Inventory.getSelectionSize(); var1 < var0.items.size(); var1++) {
         if (((ItemStack)var0.items.get(var1)).isEmpty()) {
            return var1;
         }
      }

      for (int var2 = Inventory.getSelectionSize(); var2 < var0.items.size(); var2++) {
         if (!isGun((ItemStack)var0.items.get(var2))) {
            return var2;
         }
      }

      return -1;
   }

   @SubscribeEvent
   public static void onPlayerTick(PlayerTickEvent var0) {
      if (var0.phase == Phase.END && var0.player instanceof ServerPlayer var1) {
         if (FLPVKpz.isCuffed(var1.getUUID())) {
            if (holdsGun(var1)) {
               disarm(var1);
            }
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void reload(GunReloadEvent var0) {
      if (var0.getLogicalSide().isServer() && tied(var0.getEntity())) {
         var0.setCanceled(true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void melee(GunMeleeEvent var0) {
      if (var0.getLogicalSide().isServer() && tied(var0.getShooter())) {
         var0.setCanceled(true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void fireSelect(GunFireSelectEvent var0) {
      if (var0.getLogicalSide().isServer() && tied(var0.getShooter())) {
         var0.setCanceled(true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void fire(GunFireEvent var0) {
      if (var0.getLogicalSide().isServer() && tied(var0.getShooter())) {
         var0.setCanceled(true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void shoot(GunShootEvent var0) {
      if (var0.getLogicalSide().isServer() && tied(var0.getShooter())) {
         var0.setCanceled(true);
      }
   }
}
