package com.flpv.compat;

import com.flpv.FLPV;
import com.flpv.economy.FLPVUnitPerks;
import com.flpv.server.FLPVAdventureUse;
import com.flpv.server.FLPVSpawnZone;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickItem;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.ForgeRegistries;

public final class FLPVDroneLaunchers {
   private FLPVDroneLaunchers() {
   }

   public static boolean isLauncher(ItemStack var0) {
      if (var0 != null && !var0.isEmpty()) {
         ResourceLocation var1 = ForgeRegistries.ITEMS.getKey(var0.getItem());
         return var1 != null && "fullfud".equals(var1.getNamespace()) && ("shahed_launcher".equals(var1.getPath()) || "launcherfp5".equals(var1.getPath()));
      } else {
         return false;
      }
   }

   public static boolean isPlaceable(ItemStack var0) {
      if (var0 != null && !var0.isEmpty()) {
         String var1 = var0.getItem().getClass().getName();
         return "com.fullfud.fullfud.common.item.FpvDroneItem".equals(var1)
            || "com.fullfud.fullfud.common.item.RebEmitterItem".equals(var1)
            || "com.fullfud.fullfud.common.item.CameraDroneItem".equals(var1);
      } else {
         return false;
      }
   }

   private static boolean isIvfGun(ItemStack var0) {
      ResourceLocation var1 = var0 != null && !var0.isEmpty() ? ForgeRegistries.ITEMS.getKey(var0.getItem()) : null;
      return var1 != null
         && "ivf".equals(var1.getNamespace())
         && (
            "zu23".equals(var1.getPath())
               || "tow_m220".equals(var1.getPath())
               || "mortar_2b14".equals(var1.getPath())
               || "mortar_2b11".equals(var1.getPath())
         );
   }

   private static int droneKind(ItemStack var0) {
      if (var0 != null && !var0.isEmpty()) {
         String var1 = var0.getItem().getClass().getName();
         if ("com.fullfud.fullfud.common.item.FpvDroneItem".equals(var1) || "com.fullfud.fullfud.common.item.FpvControllerItem".equals(var1)) {
            return 1;
         } else {
            return !"com.fullfud.fullfud.common.item.CameraDroneItem".equals(var1) && !"com.fullfud.fullfud.common.item.CameraDroneControllerItem".equals(var1)
               ? 0
               : 2;
         }
      } else {
         return 0;
      }
   }

   private static void classGate(Event var0, Player var1, ItemStack var2) {
      if (var1 instanceof ServerPlayer var3) {
         int var4 = droneKind(var2);
         if (var4 != 0) {
            String var5 = FLPVUnitPerks.droneUseRefusal(var3, var4 == 2);
            if (var5 != null) {
               var0.setCanceled(true);
               var3.displayClientMessage(Component.literal("§c" + var5), true);
            }
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void classGateBlock(RightClickBlock var0) {
      classGate(var0, var0.getEntity(), var0.getItemStack());
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void classGateItem(RightClickItem var0) {
      classGate(var0, var0.getEntity(), var0.getItemStack());
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void place(RightClickBlock var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         if (!var1.isSpectator() && !var1.getAbilities().mayBuild) {
            InteractionHand var8 = var0.getHand();
            ItemStack var3 = var1.getItemInHand(var8);
            boolean var4 = isIvfGun(var3);
            if (var4 || isLauncher(var3) || isPlaceable(var3)) {
               InteractionResult var5;
               try {
                  var5 = FLPVAdventureUse.use(var1, var8, var0.getHitVec());
               } catch (Throwable var7) {
                  FLPV.LOGGER.warn("A drone item could not be put down by {}: {}", var1.getGameProfile().getName(), var7.toString());
                  return;
               }

               if (var4
                  && var5 == InteractionResult.FAIL
                  && !FLPVSpawnZone.protectsBlock(var1.level(), var0.getPos().relative(var0.getHitVec().getDirection()), var1)) {
                  var1.displayClientMessage(Component.literal("§cЗдесь не поставить: нужно ровное место без стен и других установок"), true);
               }

               var0.setCanceled(true);
               var0.setCancellationResult(var5);
            }
         }
      }
   }
}
