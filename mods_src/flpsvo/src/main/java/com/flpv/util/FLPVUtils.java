package com.flpv.util;

import com.flpv.compat.FLPVVehicleResupplyCompat;
import com.flpv.ivf.IvfFleet;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

public final class FLPVUtils {
   private static Field cachedBuilderEntityField = null;
   private static boolean builderFieldSearched = false;
   private static volatile Method[] mtsRiding;
   private static volatile boolean mtsRidingLooked;

   private FLPVUtils() {
   }

   public static boolean isBandage(ItemStack var0) {
      if (var0 != null && !var0.isEmpty()) {
         ResourceLocation var1 = ForgeRegistries.ITEMS.getKey(var0.getItem());
         if (var1 == null) {
            return false;
         } else {
            String var2 = var1.getPath();
            return var2.contains("bandage")
               || var2.contains("bandaid")
               || var2.contains("medkit")
               || var2.contains("first_aid")
               || var2.contains("medical_bag");
         }
      } else {
         return false;
      }
   }

   public static boolean isHealingItem(ItemStack var0) {
      if (var0 != null && !var0.isEmpty()) {
         try {
            if (var0.getItem().getClass().getName().contains("ItemHealing")) {
               return true;
            }
         } catch (Throwable var3) {
         }

         try {
            ResourceLocation var1 = ForgeRegistries.ITEMS.getKey(var0.getItem());
            if (var1 != null) {
               String var2 = var1.toString().toLowerCase(Locale.ROOT);
               if (var2.contains("bandage")
                  || var2.contains("medkit")
                  || var2.contains("med_kit")
                  || var2.contains("pills")
                  || var2.contains("morphine")
                  || var2.contains("firstaid")
                  || var2.contains("бинт")
                  || var2.contains("аптечк")
                  || var2.contains("plaster")
                  || var2.contains("tourniquet")
                  || var2.contains("жгут")
                  || var2.contains("splint")
                  || var2.contains("gauze")
                  || var2.contains("salve")
                  || var2.contains("injector")
                  || var2.contains("marbledsfirstaid")
                  || var2.contains("heal")) {
                  return true;
               }
            }
         } catch (Throwable var4) {
         }

         return false;
      } else {
         return false;
      }
   }

   private static Method[] mtsRiding() {
      if (!mtsRidingLooked) {
         Method[] var0 = null;

         try {
            Class var1 = Class.forName("mcinterface1201.WrapperEntity");
            var0 = new Method[]{var1.getMethod("getWrapperFor", Object.class), var1.getMethod("getEntityRiding")};
         } catch (Throwable var2) {
         }

         mtsRiding = var0;
         mtsRidingLooked = true;
      }

      return mtsRiding;
   }

   public static boolean isRidingIVVehicle(Player var0) {
      if (var0 == null) {
         return false;
      } else if (var0.getVehicle() == null) {
         return false;
      } else {
         try {
            if (IvfFleet.forbidsHandheldWeapon(var0)) {
               return true;
            }
         } catch (Throwable var5) {
         }

         try {
            if (FLPVVehicleResupplyCompat.getPlayerVehicle(var0) != null) {
               return true;
            }
         } catch (Throwable var4) {
         }

         try {
            Method[] var1 = mtsRiding();
            if (var1 != null) {
               Object var2 = var1[0].invoke(null, var0);
               if (var2 != null && var1[1].invoke(var2) != null) {
                  return true;
               }
            }
         } catch (Throwable var3) {
         }

         if (var0.getVehicle() != null) {
            String var6 = var0.getVehicle().getClass().getName();
            if (var6.contains("minecrafttransportsimulator") || var6.contains("mts") || var6.contains("Vehicle") || var6.contains("PartSeat")) {
               return true;
            }
         }

         return false;
      }
   }

   public static boolean isTaczGunItem(ItemStack var0) {
      if (var0 != null && !var0.isEmpty()) {
         try {
            Class var1 = Class.forName("com.tacz.guns.api.item.IGun");
            if (var1.isInstance(var0.getItem())) {
               return true;
            }
         } catch (Throwable var3) {
         }

         try {
            ResourceLocation var5 = ForgeRegistries.ITEMS.getKey(var0.getItem());
            if (var5 != null) {
               String var2 = var5.toString();
               return var2.startsWith("tacz:")
                  || var2.contains("gun")
                  || var2.contains("rpg")
                  || var2.contains("javelin")
                  || var2.contains("igla")
                  || var2.contains("stinger")
                  || var2.contains("mark153")
                  || var2.contains("smaw")
                  || var2.equals("ivf:at4")
                  || var2.equals("ivf:m72")
                  || var2.equals("ivf:rpo_a")
                  || var2.equals("ivf:mk153");
            }
         } catch (Throwable var4) {
         }

         return false;
      } else {
         return false;
      }
   }

   public static Object getMtsVehicleFromEntity(Entity var0) {
      if (var0 != null && var0.getClass().getName().equals("mcinterface1201.BuilderEntityExisting")) {
         try {
            if (!builderFieldSearched) {
               builderFieldSearched = true;

               try {
                  cachedBuilderEntityField = var0.getClass().getDeclaredField("entity");
                  cachedBuilderEntityField.setAccessible(true);
               } catch (Throwable var2) {
               }
            }

            if (cachedBuilderEntityField != null) {
               return cachedBuilderEntityField.get(var0);
            }
         } catch (Throwable var3) {
         }

         return null;
      } else {
         return null;
      }
   }

   public static float getGuiScaleCompensation() {
      try {
         double var0 = Minecraft.getInstance().getWindow().getGuiScale();
         if (var0 > 4.0) {
            return (float)(4.0 / var0);
         }
      } catch (Throwable var2) {
      }

      return 1.0F;
   }
}
