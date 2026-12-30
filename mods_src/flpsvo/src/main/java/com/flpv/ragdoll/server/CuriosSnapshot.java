package com.flpv.ragdoll.server;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.ModList;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;

final class CuriosSnapshot {
   private CuriosSnapshot() {
   }

   static List<ItemStack> capture(ServerPlayer var0, int var1) {
      return var0 != null && var1 > 0 && ModList.get().isLoaded("curios") ? CuriosSnapshot.Holder.capture(var0, var1) : List.of();
   }

   private static final class Holder {
      static List<ItemStack> capture(ServerPlayer var0, int var1) {
         return CuriosApi.getCuriosInventory(var0).map(var1x -> {
            ArrayList var2 = new ArrayList(var1);

            for (ICurioStacksHandler var4 : var1x.getCurios().values()) {
               if (var4 != null) {
                  for (int var5 = 0; var5 < var4.getStacks().getSlots() && var2.size() < var1; var5++) {
                     ItemStack var7 = var4.getCosmeticStacks().getStackInSlot(var5);
                     ItemStack var8 = var4.getStacks().getStackInSlot(var5);
                     ItemStack var6 = var7.isEmpty() ? var8 : var7;
                     if (!var6.isEmpty()) {
                        var2.add(var6.copy());
                     }
                  }

                  if (var2.size() >= var1) {
                     break;
                  }
               }
            }

            return List.copyOf(var2);
         }).orElse(List.of());
      }
   }
}
