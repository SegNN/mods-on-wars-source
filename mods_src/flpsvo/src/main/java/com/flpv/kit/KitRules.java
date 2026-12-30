package com.flpv.kit;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ArmorItem.Type;
import net.minecraftforge.registries.ForgeRegistries;

public final class KitRules {
   private KitRules() {
   }

   public static boolean ownedOnly(Item var0) {
      if (var0 == null) {
         return false;
      } else {
         ResourceLocation var1 = ForgeRegistries.ITEMS.getKey(var0);
         if (var1 != null && "fracturepoint".equals(var1.getNamespace())) {
            return true;
         } else if (KitDonate.is(var0)) {
            return false;
         } else {
            return var0 instanceof KitPartItem var2 && var2.piece().fits(KitAnchor.NVG)
               ? true
               : var0 instanceof KitArmorItem var3 && (var3.getType() == Type.HELMET || var3.getType() == Type.CHESTPLATE);
         }
      }
   }

   public static int slotOf(Player var0, Item var1) {
      if (var0 != null && var1 != null) {
         Inventory var2 = var0.getInventory();

         for (int var3 = 0; var3 < var2.items.size(); var3++) {
            if (((ItemStack)var2.items.get(var3)).is(var1)) {
               return var3;
            }
         }

         return -1;
      } else {
         return -1;
      }
   }

   public static boolean has(Player var0, Item var1) {
      return slotOf(var0, var1) >= 0;
   }

   public static ItemStack take(Player var0, Item var1) {
      int var2 = slotOf(var0, var1);
      return var2 < 0 ? ItemStack.EMPTY : var0.getInventory().removeItem(var2, 1);
   }
}
