package com.flpv.convoy.bot;

import com.flpv.FLPV;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.builder.AmmoItemBuilder;
import com.tacz.guns.api.item.builder.GunItemBuilder;
import com.tacz.guns.api.item.gun.FireMode;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;

public final class ConvoyLoot {
   public static final int MAG_MAX = 3;
   public static final int AMMO_MIN = 20;
   public static final int AMMO_MAX = 120;

   private ConvoyLoot() {
   }

   public static List<ItemStack> stacksFor(ConvoyBotEntity var0) {
      ArrayList var1 = new ArrayList();
      ResourceLocation var2 = var0.gunId();
      if (var2 == null) {
         return var1;
      } else {
         ItemStack var3 = GunItemBuilder.create().setId(var2).setCount(1).setAmmoCount(var0.getRandom().nextInt(4)).setFireMode(FireMode.AUTO).forceBuild();
         if (IGun.getIGunOrNull(var3) == null) {
            return var1;
         } else {
            var1.add(var3);
            ResourceLocation var4 = TimelessAPI.getCommonGunIndex(var2).map(var0x -> var0x.getGunData().getAmmoId()).orElse(null);
            if (var4 == null) {
               return var1;
            } else {
               int var5 = 20 + var0.getRandom().nextInt(101);

               while (var5 > 0) {
                  ItemStack var6 = AmmoItemBuilder.create().setId(var4).setCount(1).build();
                  int var7 = Math.min(var5, Math.max(1, var6.getMaxStackSize()));
                  var1.add(AmmoItemBuilder.create().setId(var4).setCount(var7).build());
                  var5 -= var7;
               }

               return var1;
            }
         }
      }
   }

   static void drop(ConvoyBotEntity var0) {
      try {
         for (ItemStack var2 : stacksFor(var0)) {
            if (!var2.isEmpty()) {
               ItemEntity var3 = var0.spawnAtLocation(var2);
               if (var3 != null) {
                  var3.setDeltaMovement((var0.getRandom().nextDouble() - 0.5) * 0.15, 0.2, (var0.getRandom().nextDouble() - 0.5) * 0.15);
               }
            }
         }
      } catch (Throwable var4) {
         FLPV.LOGGER.warn("Convoys: the loot of a bot could not be dropped: {}", var4.toString());
      }
   }
}
