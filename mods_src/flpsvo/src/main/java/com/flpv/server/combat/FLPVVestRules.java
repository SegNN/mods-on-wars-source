package com.flpv.server.combat;

import com.flpv.FLPV;
import java.util.List;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.event.ItemStackedOnOtherEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.items.IItemHandler;

public final class FLPVVestRules {
   private static final TagKey<Item> PLATE_VEST = TagKey.create(Registries.ITEM, new ResourceLocation("fracturepoint", "plate_compatible"));

   private FLPVVestRules() {
   }

   public static boolean isVest(ItemStack var0) {
      return var0 != null && !var0.isEmpty() && var0.is(PLATE_VEST);
   }

   public static boolean refuses(boolean var0, boolean var1, boolean var2, boolean var3) {
      return !var2 && !var3 ? var0 || var1 : false;
   }

   @SubscribeEvent
   public static void onStackedOnOther(ItemStackedOnOtherEvent var0) {
      ItemStack var1 = var0.getCarriedItem();
      ItemStack var2 = var0.getStackedOnItem();
      if (refuses(isVest(var1), isVest(var2), var1.isEmpty(), var2.isEmpty())) {
         var0.setCanceled(true);
         if (var0.getPlayer() instanceof ServerPlayer var3) {
            var3.displayClientMessage(Component.literal("§cВ бронежилет ничего не кладут: только пластины (ПКМ пластиной)."), true);
         }
      }
   }

   @SubscribeEvent
   public static void onTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END && var0.getServer().getTickCount() % 40 == 23) {
         for (ServerPlayer var2 : var0.getServer().getPlayerList().getPlayers()) {
            try {
               Inventory var3 = var2.getInventory();

               for (NonNullList<ItemStack> var5 : List.of(var3.items, var3.armor, var3.offhand)) {
                  for (ItemStack var7 : var5) {
                     if (isVest(var7) && holdsItems(var7)) {
                        empty(var2, var7);
                     }
                  }
               }
            } catch (RuntimeException var8) {
               FLPV.LOGGER.warn("[FLPV] vest sweep failed for {}: {}", var2.getGameProfile().getName(), var8.toString());
            }
         }
      }
   }

   private static boolean holdsItems(ItemStack var0) {
      CompoundTag var1 = var0.getTag();
      if (var1 != null && var1.contains("Items")) {
         Tag var2 = var1.get("Items");
         if (var2 instanceof ListTag var4) {
            return !var4.isEmpty();
         } else if (var2 instanceof CompoundTag var3) {
            return var3.contains("Items") ? !var3.getList("Items", 10).isEmpty() : !var3.isEmpty();
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private static void empty(ServerPlayer var0, ItemStack var1) {
      IItemHandler var2 = (IItemHandler)var1.getCapability(ForgeCapabilities.ITEM_HANDLER).orElse(null);
      if (var2 != null) {
         int var3 = 0;

         for (int var4 = 0; var4 < var2.getSlots(); var4++) {
            ItemStack var5 = var2.extractItem(var4, Integer.MAX_VALUE, false);
            if (!var5.isEmpty()) {
               var3++;
               if (!var0.getInventory().add(var5)) {
                  var0.drop(var5, false);
               }
            }
         }

         if (var3 > 0) {
            var0.inventoryMenu.broadcastChanges();
            var0.sendSystemMessage(Component.literal("§e[Броня] §fВещи из бронежилета возвращены в инвентарь: хранить в нём больше нельзя."));
            FLPV.LOGGER.info("[FLPV] {}: {} stacks taken out of a vest", var0.getGameProfile().getName(), var3);
         }
      }
   }
}
