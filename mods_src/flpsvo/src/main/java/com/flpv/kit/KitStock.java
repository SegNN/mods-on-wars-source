package com.flpv.kit;

import com.flpv.apps.FLPVJson;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.ForgeRegistries;

public final class KitStock {
   public static final int MAX = 999;
   private static final Map<UUID, Map<String, Integer>> STOCK = new ConcurrentHashMap<>();
   private static boolean loaded;
   private static boolean dirty;

   private KitStock() {
   }

   private static Path file() {
      return FLPVJson.dir().resolve("kit_stock.json");
   }

   public static String key(ResourceLocation var0, KitCamo var1) {
      return var0 + "|" + (var1 == null ? "" : var1.id);
   }

   public static String key(ItemStack var0) {
      ResourceLocation var1 = ForgeRegistries.ITEMS.getKey(var0.getItem());
      KitCamo var2 = var0.getItem() instanceof KitModelItem var3 && !var3.piece().camos().isEmpty() ? var3.piece().camoOr(KitData.camo(var0)) : null;
      return key(var1, var2);
   }

   public static String key(KitData.Part var0) {
      KitCamo var1 = var0.item() instanceof KitModelItem var2 && !var2.piece().camos().isEmpty() ? var2.piece().camoOr(var0.camo()) : null;
      return key(ForgeRegistries.ITEMS.getKey(var0.item()), var1);
   }

   private static synchronized void ensureLoaded() {
      if (!loaded) {
         loaded = true;
         STOCK.clear();
         KitStock.Store var0 = FLPVJson.read(file(), KitStock.Store.class);
         if (var0 != null && var0.stock != null) {
            for (Entry<String, Map<String, Integer>> var2 : var0.stock.entrySet()) {
               try {
                  ConcurrentHashMap<String, Integer> var3 = new ConcurrentHashMap<>();
                  if (var2.getValue() != null) {
                     for (Entry<String, Integer> var5 : var2.getValue().entrySet()) {
                        if (var5.getKey() != null && var5.getValue() != null && var5.getValue() > 0) {
                           var3.put(var5.getKey(), Math.min(999, var5.getValue()));
                        }
                     }
                  }

                  if (!var3.isEmpty()) {
                     STOCK.put(UUID.fromString(var2.getKey()), var3);
                  }
               } catch (IllegalArgumentException var6) {
               }
            }
         }
      }
   }

   private static synchronized void save() {
      KitStock.Store var0 = new KitStock.Store();

      for (Entry var2 : STOCK.entrySet()) {
         if (!((Map)var2.getValue()).isEmpty()) {
            var0.stock.put(((UUID)var2.getKey()).toString(), new LinkedHashMap<>((Map<? extends String, ? extends Integer>)var2.getValue()));
         }
      }

      FLPVJson.write(file(), var0, false);
      dirty = false;
   }

   public static int count(UUID var0, String var1) {
      ensureLoaded();
      Map var2 = STOCK.get(var0);
      Integer var3 = var2 == null ? null : (Integer)var2.get(var1);
      return var3 == null ? 0 : var3;
   }

   public static int countAll(UUID var0, ResourceLocation var1) {
      ensureLoaded();
      Map<String, Integer> var2 = STOCK.get(var0);
      if (var2 != null && var1 != null) {
         String var3 = var1 + "|";
         int var4 = 0;

         for (Entry<String, Integer> var6 : var2.entrySet()) {
            if (var6.getKey().startsWith(var3)) {
               var4 += var6.getValue();
            }
         }

         return var4;
      } else {
         return 0;
      }
   }

   public static synchronized void add(UUID var0, String var1, int var2) {
      if (var0 != null && var1 != null && var2 > 0) {
         ensureLoaded();
         STOCK.computeIfAbsent(var0, var0x -> new ConcurrentHashMap<>()).merge(var1, var2, (var0x, var1x) -> Math.min(999, var0x + var1x));
         dirty = true;
         save();
      }
   }

   public static synchronized boolean take(UUID var0, String var1, int var2) {
      if (var0 != null && var1 != null && var2 > 0) {
         ensureLoaded();
         Map var3 = STOCK.get(var0);
         Integer var4 = var3 == null ? null : (Integer)var3.get(var1);
         if (var4 != null && var4 >= var2) {
            if (var4 == var2) {
               var3.remove(var1);
            } else {
               var3.put(var1, var4 - var2);
            }

            if (var3.isEmpty()) {
               STOCK.remove(var0);
            }

            dirty = true;
            save();
            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public static Map<String, Integer> all(UUID var0) {
      ensureLoaded();
      Map var1 = STOCK.get(var0);
      return var1 == null ? new LinkedHashMap<>() : new LinkedHashMap<>(var1);
   }

   @SubscribeEvent
   public static void onServerStopping(ServerStoppingEvent var0) {
      if (loaded && dirty) {
         save();
      }
   }

   public static void testReset() {
      STOCK.clear();
      loaded = true;
      dirty = false;
   }

   private static final class Store {
      int version = 1;
      Map<String, Map<String, Integer>> stock = new HashMap<>();
   }
}
