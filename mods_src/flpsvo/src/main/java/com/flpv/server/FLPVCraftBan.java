package com.flpv.server;

import com.flpv.config.FLPVConfig;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.BrewingStandMenu;
import net.minecraft.world.inventory.CartographyTableMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.inventory.ItemCombinerMenu;
import net.minecraft.world.inventory.LoomMenu;
import net.minecraft.world.inventory.StonecutterMenu;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.player.PlayerContainerEvent.Open;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVCraftBan {
   private static final long TELL_MS = 30000L;
   private static final String TACZ_TABLE = "com.tacz.guns.inventory.GunSmithTableMenu";
   private static final Map<UUID, Long> TOLD = new ConcurrentHashMap<>();

   private FLPVCraftBan() {
   }

   public static boolean enabled() {
      try {
         return (Boolean)FLPVConfig.CRAFTING_BAN.get();
      } catch (Exception var1) {
         return true;
      }
   }

   public static boolean banned(Player var0) {
      return var0 instanceof ServerPlayer var1 && !(var1 instanceof FakePlayer) && !var1.hasPermissions(2) && !var1.isCreative() && enabled();
   }

   public static void tell(ServerPlayer var0) {
      long var1 = System.currentTimeMillis();
      Long var3 = TOLD.get(var0.getUUID());
      if (var3 == null || var1 - var3 >= 30000L) {
         TOLD.put(var0.getUUID(), var1);
         var0.sendSystemMessage(Component.literal("§c[FLPV] Крафт отключён: снаряжение берут на заводе и у поставщика."));
      }
   }

   public static void gridRefused(ServerPlayer var0, CraftingContainer var1) {
      Long var2 = TOLD.get(var0.getUUID());
      if (!var1.isEmpty() && (var2 == null || System.currentTimeMillis() - var2 >= 30000L)) {
         if (var0.server.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, var1, var0.level()).isPresent()) {
            tell(var0);
         }
      }
   }

   private static boolean station(AbstractContainerMenu var0) {
      if (var0 instanceof BrewingStandMenu) {
         for (int var1 = 0; var1 < 5; var1++) {
            if (var0.getSlot(var1).hasItem()) {
               return false;
            }
         }

         return true;
      } else {
         return var0 instanceof CraftingMenu
            || var0 instanceof StonecutterMenu
            || var0 instanceof ItemCombinerMenu
            || var0 instanceof LoomMenu
            || var0 instanceof CartographyTableMenu
            || var0 instanceof GrindstoneMenu
            || var0 instanceof EnchantmentMenu
            || var0.getClass().getName().equals("com.tacz.guns.inventory.GunSmithTableMenu");
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onOpen(Open var0) {
      if (var0.getEntity() instanceof ServerPlayer var1 && station(var0.getContainer()) && banned(var1)) {
         var1.closeContainer();
         tell(var1);
      }
   }

   @SubscribeEvent
   public static void onLogout(PlayerLoggedOutEvent var0) {
      TOLD.remove(var0.getEntity().getUUID());
   }
}
