package com.flpv.kpz;

import com.tacz.guns.api.event.common.GunShootEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.EntityMountEvent;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteract;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteractSpecific;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.LeftClickBlock;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickItem;
import net.minecraftforge.event.level.BlockEvent.BreakEvent;
import net.minecraftforge.event.level.BlockEvent.EntityPlaceEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVCuffRestrictions {
   private FLPVCuffRestrictions() {
   }

   private static boolean bound(Player var0) {
      return var0 instanceof ServerPlayer var1 && FLPVKpz.isCuffed(var1.getUUID());
   }

   private static void say(Player var0) {
      if (var0.tickCount % 20 == 0) {
         var0.displayClientMessage(Component.literal("§c[Наручники] В наручниках нельзя."), true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void attack(AttackEntityEvent var0) {
      if (bound(var0.getEntity())) {
         var0.setCanceled(true);
         say(var0.getEntity());
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void hurt(LivingAttackEvent var0) {
      if (var0.getSource().getEntity() instanceof Player var1 && bound(var1)) {
         var0.setCanceled(true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void pickup(EntityItemPickupEvent var0) {
      if (bound(var0.getEntity())) {
         var0.setCanceled(true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void toss(ItemTossEvent var0) {
      if (bound(var0.getPlayer())) {
         ItemStack var1 = var0.getEntity().getItem();
         var0.getPlayer().getInventory().add(var1);
         if (var1.isEmpty()) {
            var0.setCanceled(true);
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void useBlock(RightClickBlock var0) {
      if (bound(var0.getEntity())) {
         var0.setCanceled(true);
         say(var0.getEntity());
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void useItem(RightClickItem var0) {
      if (bound(var0.getEntity())) {
         var0.setCanceled(true);
         say(var0.getEntity());
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void useEntity(EntityInteract var0) {
      if (bound(var0.getEntity())) {
         var0.setCanceled(true);
         say(var0.getEntity());
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void useEntitySpecific(EntityInteractSpecific var0) {
      if (bound(var0.getEntity())) {
         var0.setCanceled(true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void leftBlock(LeftClickBlock var0) {
      if (bound(var0.getEntity())) {
         var0.setCanceled(true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void breakBlock(BreakEvent var0) {
      if (bound(var0.getPlayer())) {
         var0.setCanceled(true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void place(EntityPlaceEvent var0) {
      if (var0.getEntity() instanceof Player var1 && bound(var1)) {
         var0.setCanceled(true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void mount(EntityMountEvent var0) {
      if (!var0.getLevel().isClientSide()) {
         if (var0.isDismounting()) {
            if (var0.getEntityMounting() instanceof ServerPlayer var3 && FLPVKpzVehicles.refusesSelfDismount(var3, var0.getEntityBeingMounted())) {
               var0.setCanceled(true);
               var3.setShiftKeyDown(false);
               var3.displayClientMessage(Component.literal("§c[Наручники] Выйти из техники в наручниках нельзя."), true);
            }
         } else if (!FLPVKpzVehicles.allowing()) {
            if (var0.isMounting() && var0.getEntityBeingMounted() != null) {
               if (var0.getEntityMounting() instanceof ServerPlayer var1 && bound(var1)) {
                  var0.setCanceled(true);
                  var1.displayClientMessage(Component.literal("§c[Наручники] В наручниках нельзя садиться в технику."), true);
               }
            }
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void shoot(GunShootEvent var0) {
      if (var0.getLogicalSide().isServer() && var0.getShooter() instanceof Player var1 && bound(var1)) {
         var0.setCanceled(true);
      }
   }
}
