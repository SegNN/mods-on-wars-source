package com.flpv.server;

import com.flpv.FLPV;
import com.flpv.gunkeep.FLPVGunKeep;
import com.flpv.loadout.FLPVLoadoutManager;
import com.flpv.server.admin.FLPVIdentityLog;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.registries.ForgeRegistries;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;

public final class FLPVKits {
   public static final Set<UUID> KEEP_ONCE = ConcurrentHashMap.newKeySet();
   private static final Set<UUID> MENU_VIEWERS = ConcurrentHashMap.newKeySet();

   private FLPVKits() {
   }

   public static void resetForSpawn(ServerPlayer var0) {
      if (KEEP_ONCE.remove(var0.getUUID())) {
         var0.removeAllEffects();
      } else {
         FLPVGunKeep.beforeWipe(var0);
         FLPVIdentityLog.inventory(var0, "сброс при возрождении");
         var0.getInventory().clearContent();
         var0.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
         var0.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
         var0.setItemSlot(EquipmentSlot.LEGS, ItemStack.EMPTY);
         var0.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
         clearCuriosSlots(var0);
         var0.removeAllEffects();
         var0.containerMenu.broadcastChanges();
         var0.inventoryMenu.broadcastChanges();
         var0.getInventory().setChanged();
      }
   }

   public static void clearCuriosSlots(ServerPlayer var0) {
      try {
         Class var1 = Class.forName("top.theillusivec4.curios.api.CuriosApi");
         Optional var2 = (Optional)var1.getMethod("getCuriosInventory", LivingEntity.class).invoke(null, var0);
         if (var2 != null && var2.isPresent()) {
            Object var3 = var2.get();
            Map var4 = (Map)var3.getClass().getMethod("getCurios").invoke(var3);

            for (Object var6 : var4.values()) {
               if (var6 != null) {
                  Object var7 = var6.getClass().getMethod("getStacks").invoke(var6);
                  int var8 = (Integer)var7.getClass().getMethod("getSlots").invoke(var7);

                  for (int var9 = 0; var9 < var8; var9++) {
                     var7.getClass().getMethod("setStackInSlot", int.class, ItemStack.class).invoke(var7, var9, ItemStack.EMPTY);
                  }
               }
            }
         }
      } catch (Throwable var10) {
      }
   }

   public static boolean tryEquipCuriosSlot(ServerPlayer var0, ItemStack var1, List<String> var2) {
      if (var0 != null && var1 != null && !var1.isEmpty()) {
         try {
            LazyOptional var3 = CuriosApi.getCuriosInventory(var0);
            if (var3.isPresent()) {
               ICuriosItemHandler var14 = (ICuriosItemHandler)var3.resolve().get();
               Map var15 = var14.getCurios();

               for (String var17 : var2) {
                  ICurioStacksHandler var18 = (ICurioStacksHandler)var15.get(var17);
                  if (var18 != null && var18.getStacks().getSlots() > 0) {
                     var18.getStacks().setStackInSlot(0, var1);
                     return true;
                  }
               }
            }
         } catch (Throwable var13) {
            try {
               Class var4 = Class.forName("top.theillusivec4.curios.api.CuriosApi");
               Optional var5 = (Optional)var4.getMethod("getCuriosInventory", LivingEntity.class).invoke(null, var0);
               if (var5 != null && var5.isPresent()) {
                  Object var6 = var5.get();
                  Map var7 = (Map)var6.getClass().getMethod("getCurios").invoke(var6);

                  for (String var9 : var2) {
                     Object var10 = var7.get(var9);
                     if (var10 != null) {
                        Object var11 = var10.getClass().getMethod("getStacks").invoke(var10);
                        var11.getClass().getMethod("setStackInSlot", int.class, ItemStack.class).invoke(var11, 0, var1);
                        return true;
                     }
                  }
               }
            } catch (Throwable var12) {
               FLPV.LOGGER.error("Failed to equip curio item: " + var1, var12);
            }
         }

         return false;
      } else {
         return false;
      }
   }

   public static ItemStack getKitItemStackForName(String var0) {
      if (var0 == null) {
         return ItemStack.EMPTY;
      } else {
         String var1 = var0.toLowerCase(Locale.ROOT);
         if (var1.contains("рпо") || var1.contains("шмель")) {
            Item var2 = (Item)ForgeRegistries.ITEMS.getValue(new ResourceLocation("ivf", "rpo_a"));
            if (var2 != null) {
               return new ItemStack(var2);
            }
         }

         if (var1.contains("рпг-27") || var1.contains("таволга") || var1.contains("rpg27")) {
            Item var8 = (Item)ForgeRegistries.ITEMS.getValue(new ResourceLocation("ivf", "rpg27"));
            if (var8 != null) {
               return new ItemStack(var8);
            }
         }

         if (var1.contains("рпг-26") || var1.contains("аглень") || var1.contains("rpg26")) {
            Item var9 = (Item)ForgeRegistries.ITEMS.getValue(new ResourceLocation("ivf", "rpg26"));
            if (var9 != null) {
               return new ItemStack(var9);
            }
         }

         if (var1.contains("рпг-18") || var1.contains("муха") || var1.contains("rpg18")) {
            Item var10 = (Item)ForgeRegistries.ITEMS.getValue(new ResourceLocation("ivf", "rpg18"));
            if (var10 != null) {
               return new ItemStack(var10);
            }
         }

         if (var1.contains("m72") || var1.contains("м72") || var1.contains("law")) {
            Item var11 = (Item)ForgeRegistries.ITEMS.getValue(new ResourceLocation("ivf", "m72"));
            if (var11 != null) {
               return new ItemStack(var11);
            }
         }

         if (var1.contains("броня бмд") || var1.contains("bmd_armor")) {
            Item var12 = (Item)ForgeRegistries.ITEMS.getValue(new ResourceLocation("mts", "qmp_d.bmd_armor"));
            if (var12 != null) {
               return new ItemStack(var12);
            }
         }

         if (var1.contains("кустарн") || var1.contains("bmd_kustar")) {
            Item var13 = (Item)ForgeRegistries.ITEMS.getValue(new ResourceLocation("mts", "qmp_d.bmd_kustar"));
            if (var13 != null) {
               return new ItemStack(var13);
            }
         }

         if (var1.contains("бревно") || var1.contains("brevno")) {
            Item var14 = (Item)ForgeRegistries.ITEMS.getValue(new ResourceLocation("mts", "qmp_d.brevno"));
            if (var14 != null) {
               return new ItemStack(var14);
            }
         }

         if (var1.contains("маскировочн") || var1.contains("сеть") || var1.contains("mask_set")) {
            Item var15 = (Item)ForgeRegistries.ITEMS.getValue(new ResourceLocation("mts", "qmp_d.mask_set"));
            if (var15 != null) {
               return new ItemStack(var15);
            }
         }

         if (var1.contains("мангал") || var1.contains("mangal")) {
            Item var16 = (Item)ForgeRegistries.ITEMS.getValue(new ResourceLocation("mts", "qmp_d.mangal"));
            if (var16 != null) {
               return new ItemStack(var16);
            }
         }

         String var17 = null;
         if ("Glock-17".equals(var0)) {
            var17 = "tacz:glock_17";
         } else if ("Glock-18 | Градиент".equals(var0)) {
            var17 = "maxstuff:glock_18c";
         } else if ("Desert Eagle | Пламя".equals(var0) || "Deagle | Пламя".equals(var0)) {
            var17 = "tacz:deagle";
         } else if ("M92".equals(var0)) {
            var17 = "tacz:m9a4";
         } else if ("USP-S | Подтвержденное убийство".equals(var0)) {
            var17 = "tacz:hk_mk23";
         } else if ("Револьвер".equals(var0)) {
            var17 = "tacz:rhino357";
         } else if ("AWP | История о драконе".equals(var0)) {
            var17 = "tacz:ai_awp";
         } else if ("M4A4 | Вой".equals(var0)) {
            var17 = "tacz:m4a1";
         } else if ("AK-47 | Вулкан".equals(var0)) {
            var17 = "tacz:ak47";
         } else if ("Walter P99".equalsIgnoreCase(var0)
            || "Walther P99".equalsIgnoreCase(var0)
            || "P99".equalsIgnoreCase(var0)
            || "p99_nohak".equalsIgnoreCase(var0)) {
            var17 = "daffas_arsenal:p99_nohak";
         } else if ("HK45 Tactical".equalsIgnoreCase(var0) || "HK45".equalsIgnoreCase(var0) || "HK 45".equalsIgnoreCase(var0) || "hk45".equalsIgnoreCase(var0)) {
            var17 = "daffas_arsenal:hk45";
         }

         if (var17 != null) {
            ItemStack var3 = FLPVLoadoutManager.createGunStack(var17);
            if (!var3.isEmpty()) {
               return var3;
            }
         }

         String var18 = null;
         if ("Пламегаситель Конус".equals(var0) || "Пламегаситель".equals(var0) || "Пластмаститель".equals(var0)) {
            var18 = "tacz:muzzle_compensator_trident";
         } else if ("Глушитель Тень".equals(var0)) {
            var18 = "tacz:muzzle_silencer_phantom_s1";
         } else if ("Прицел ОП-4".equals(var0)) {
            var18 = "tacz:scope_pso_1";
         } else if ("Прицел ELCAN 4x".equals(var0)) {
            var18 = "tacz:scope_elcan_4x";
         } else if ("Прицел Retro 2x".equals(var0)) {
            var18 = "tacz:scope_retro_2x";
         } else if ("Коллиматор 552".equals(var0)) {
            var18 = "tacz:sight_552";
         } else if ("Коллиматор Coyote".equals(var0)) {
            var18 = "tacz:sight_coyote";
         } else if ("Глушитель Heknah".equals(var0)) {
            var18 = "daffas_arsenal:muzzle_silencer_heknah";
         } else if ("Глушитель Ursus".equals(var0)) {
            var18 = "tacz:muzzle_silencer_ursus";
         } else if ("Легкий приклад OEM".equals(var0)) {
            var18 = "tacz:oem_stock_light";
         } else if ("Тактический приклад".equals(var0)) {
            var18 = "tacz:stock_tactical_ar";
         } else if ("Рукоятка TD".equals(var0)) {
            var18 = "tacz:grip_td";
         } else if ("Рукоятка Осовец (Черная)".equals(var0)) {
            var18 = "tacz:grip_osovets_black";
         } else if ("Рукоятка SE-5".equals(var0)) {
            var18 = "tacz:grip_se_5";
         } else if ("Снайперский увел. магазин 2".equals(var0)) {
            var18 = "tacz:sniper_extended_mag_2";
         } else if ("Дробовой увел. магазин 2".equals(var0)) {
            var18 = "tacz:shotgun_extended_mag_2";
         } else if ("Увеличенный магазин 2".equals(var0)) {
            var18 = "tacz:extended_mag_2";
         } else if ("Снайперский увел. магазин 3".equals(var0)) {
            var18 = "tacz:sniper_extended_mag_3";
         } else if ("Дробовой увел. магазин 3".equals(var0)) {
            var18 = "tacz:shotgun_extended_mag_3";
         } else if ("Увеличенный магазин 3".equals(var0)) {
            var18 = "tacz:extended_mag_3";
         }

         if (var18 != null) {
            Item var4 = (Item)ForgeRegistries.ITEMS.getValue(new ResourceLocation("tacz", "attachment"));
            if (var4 != null) {
               ItemStack var20 = new ItemStack(var4);
               CompoundTag var21 = new CompoundTag();
               var21.putString("AttachmentId", var18);
               var20.setTag(var21);
               return var20;
            }
         }

         String var19 = FLPVCaseOpener.getKnifeIdByName(var0);
         if (var19 != null || "Дефолтный нож".equals(var0)) {
            Item var5 = (Item)ForgeRegistries.ITEMS.getValue(new ResourceLocation("lrtactical", "melee"));
            if (var5 != null) {
               ItemStack var6 = new ItemStack(var5);
               CompoundTag var7 = new CompoundTag();
               if (var19 != null && !var19.isEmpty()) {
                  var7.putString("MeleeWeaponId", "cs2_wt:" + var19);
               } else {
                  var7.putString("MeleeWeaponId", "lrtactical:dagger");
               }

               var6.setTag(var7);
               return var6;
            }
         }

         return ItemStack.EMPTY;
      }
   }

   public static synchronized void registerMenuViewer(ServerPlayer var0, boolean var1) {
      if (var1) {
         MENU_VIEWERS.add(var0.getUUID());
      } else {
         MENU_VIEWERS.remove(var0.getUUID());
      }
   }

   public static synchronized void cleanupMenuViewer(UUID var0) {
      MENU_VIEWERS.remove(var0);
   }

   public static synchronized boolean isInMenu(UUID var0) {
      return MENU_VIEWERS.contains(var0);
   }
}
