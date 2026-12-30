package com.flpv.compat;

import com.flpv.FLPV;
import com.flpv.ivf.IvfFleet;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.ForgeRegistries;

public final class FLPVWrenchGuard {
   public static final TagKey<Item> WRENCHES = TagKey.create(Registries.ITEM, new ResourceLocation("ivf", "wrenches"));

   private FLPVWrenchGuard() {
   }

   public static boolean isWrench(ItemStack var0) {
      if (var0 == null || var0.isEmpty()) {
         return false;
      } else if (var0.is(WRENCHES)) {
         return true;
      } else {
         ResourceLocation var1 = ForgeRegistries.ITEMS.getKey(var0.getItem());
         return var1 != null
            && ("ivf".equals(var1.getNamespace()) && var1.getPath().equals("wrench") || "mts".equals(var1.getNamespace()) && var1.getPath().equals("mts.wrench"));
      }
   }

   public static boolean isVehicle(Entity var0) {
      if (var0 == null) {
         return false;
      } else {
         return IvfFleet.isIvfVehicle(var0)
            ? true
            : var0.getClass().getName().startsWith("mcinterface") && var0.getClass().getSimpleName().startsWith("BuilderEntity");
      }
   }

   public static boolean refused(ServerPlayer var0, Entity var1) {
      return !var0.hasPermissions(2) && isWrench(var0.getMainHandItem()) && isVehicle(var1);
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void attack(AttackEntityEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1 && refused(var1, var0.getTarget())) {
         var0.setCanceled(true);
         var1.displayClientMessage(Component.literal("§c[Техника] Разбирать и упаковывать технику ключом может только администратор."), true);
      }
   }

   @SubscribeEvent
   public static void serverStarted(ServerStartedEvent var0) {
      try {
         Class var1 = Class.forName("minecrafttransportsimulator.systems.ConfigSystem");
         Object var2 = var1.getField("settings").get(null);
         if (var2 == null) {
            return;
         }

         Object var3 = var2.getClass().getField("general").get(var2);
         Object var4 = var3.getClass().getField("opPickupVehiclesOnly").get(var3);
         var4.getClass().getField("value").set(var4, Boolean.TRUE);
         FLPV.LOGGER.info("[Техника] Immersive Vehicles: подбирать технику ключом могут только операторы (opPickupVehiclesOnly=true).");
      } catch (ClassNotFoundException var5) {
      } catch (Throwable var6) {
         FLPV.LOGGER.warn("[Техника] Could not switch on opPickupVehiclesOnly of Immersive Vehicles", var6);
      }
   }
}
