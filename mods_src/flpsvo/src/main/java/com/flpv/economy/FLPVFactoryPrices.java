package com.flpv.economy;

import com.flpv.apps.FLPVJson;
import com.flpv.entity.FLPVDummyEntity;
import com.flpv.server.admin.FLPVActionLog;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public final class FLPVFactoryPrices {
   public static final String APP = "fprice";
   public static final int C_SET = 1;
   public static final int C_RESET = 2;
   public static final int MAX = 10000000;
   private static FLPVFactoryPrices.Data data;

   private FLPVFactoryPrices() {
   }

   private static Path file() {
      return FLPVJson.dir().resolve("factory_price_overrides.json");
   }

   private static synchronized FLPVFactoryPrices.Data get() {
      if (data == null) {
         FLPVFactoryPrices.Data var0 = FLPVJson.read(file(), FLPVFactoryPrices.Data.class);
         if (var0 == null) {
            var0 = new FLPVFactoryPrices.Data();
         }

         if (var0.dollars == null) {
            var0.dollars = new HashMap<>();
         }

         if (var0.materials == null) {
            var0.materials = new HashMap<>();
         }

         data = var0;
      }

      return data;
   }

   public static int dollars(String var0) {
      Integer var1 = var0 == null ? null : get().dollars.get(var0);
      return var1 == null ? -1 : var1;
   }

   public static int materials(String var0) {
      Integer var1 = var0 == null ? null : get().materials.get(var0);
      return var1 == null ? -1 : var1;
   }

   public static synchronized void set(String var0, int var1, int var2) {
      FLPVFactoryPrices.Data var3 = get();
      if (var1 >= 0) {
         var3.dollars.put(var0, Math.min(10000000, var1));
      }

      if (var2 >= 0) {
         var3.materials.put(var0, Math.min(10000000, var2));
      }

      FLPVJson.write(file(), var3, true);
   }

   static synchronized void clearMaterials() {
      FLPVFactoryPrices.Data var0 = get();
      if (!var0.materials.isEmpty()) {
         var0.materials.clear();
         FLPVJson.write(file(), var0, true);
      }
   }

   public static synchronized boolean reset(String var0) {
      FLPVFactoryPrices.Data var1 = get();
      boolean var2 = var1.dollars.remove(var0) != null | var1.materials.remove(var0) != null;
      if (var2) {
         FLPVJson.write(file(), var1, true);
      }

      return var2;
   }

   public static synchronized void resetForTests() {
      data = new FLPVFactoryPrices.Data();
   }

   public static void handle(ServerPlayer var0, int var1, FriendlyByteBuf var2) {
      int var3 = var2.readInt();
      String var4 = var2.readUtf(128);
      if (!var0.hasPermissions(2)) {
         var0.sendSystemMessage(Component.literal("§c[Завод] Цены меняют только операторы."));
      } else if (var0.level().getEntity(var3) instanceof FLPVDummyEntity var5 && (var5.isFactory() || var5.isPlant())) {
         FLPVFactoryCatalog.Entry var10 = FLPVFactoryCatalog.get(var4);
         if (var10 == null) {
            var0.sendSystemMessage(Component.literal("§c[Завод] Нет такой позиции: " + var4));
         } else {
            String var7 = var0.getGameProfile().getName();
            if (var1 == 1) {
               int var8 = var2.readVarInt() - 1;
               int var9 = var2.readVarInt() - 1;
               if (var8 < 0 && var9 < 0) {
                  return;
               }

               set(var4, var8, var9);
               FLPVActionLog.log(var7, "Завод", "изменил цену", var10.name + ": " + (var8 >= 0 ? var8 + " $" : "") + (var9 >= 0 ? " " + var9 + " троф." : ""));
               var0.sendSystemMessage(
                  Component.literal(
                     "§a[Завод] Цена «"
                        + var10.name
                        + "»: "
                        + (var8 >= 0 ? var8 + " $ " : "")
                        + (var9 >= 0 ? var9 + " троф." : "")
                        + " (итоговая для всех, при любой прочности завода)."
                  )
               );
            } else {
               if (var1 != 2) {
                  return;
               }

               reset(var4);
               FLPVActionLog.log(var7, "Завод", "сбросил цену", var10.name);
            }

            FLPVFactoryManager.refresh(var0, var5);
         }
      } else {
         var0.sendSystemMessage(Component.literal("§c[Завод] Терминал завода не найден рядом: цена не изменена."));
      }
   }

   public static final class Data {
      public int version = 1;
      public Map<String, Integer> dollars = new HashMap<>();
      public Map<String, Integer> materials = new HashMap<>();
   }
}
