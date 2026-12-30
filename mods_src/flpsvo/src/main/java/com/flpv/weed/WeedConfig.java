package com.flpv.weed;

import com.flpv.FLPV;
import com.flpv.apps.FLPVJson;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Map.Entry;

public final class WeedConfig {
   public static final int VERSION = 8;
   public static final Map<String, Integer> KIT = kit();
   private static WeedConfig.Data data;

   private static Map<String, Integer> kit() {
      LinkedHashMap var0 = new LinkedHashMap();

      for (String var4 : new String[]{
         "weed_table", "weed_pot", "weed_bucket", "weed_watering_can", "weed_pruner", "weed_tape_black", "weed_tape_orange", "weed_seed"
      }) {
         var0.put(var4, 1);
      }

      var0.put("weed_zipbag", 9);
      return var0;
   }

   private WeedConfig() {
   }

   private static Map<String, Integer> defaultGoods() {
      LinkedHashMap var0 = new LinkedHashMap();
      var0.put("weed_table", 250);
      var0.put("weed_pot", 50);
      var0.put("weed_bucket", 25);
      var0.put("weed_watering_can", 25);
      var0.put("weed_seed", 100);
      var0.put("weed_pruner", 25);
      var0.put("weed_zipbag", 5);
      var0.put("weed_tape_black", 40);
      var0.put("weed_tape_orange", 40);
      var0.putAll(smokeGoods());
      return var0;
   }

   private static Map<String, Integer> smokeGoods() {
      LinkedHashMap var0 = new LinkedHashMap();
      var0.put("minecraft:paper", 5);
      var0.put("tobacco_seed", 60);
      var0.put("minecraft:glass_bottle", 10);
      var0.put("pipe_blank", 40);
      var0.put("vape", 300);
      return var0;
   }

   static WeedConfig.Data oldDefaults() {
      WeedConfig.Data var0 = new WeedConfig.Data();
      var0.goods = new LinkedHashMap<>();
      var0.goods.put("weed_table", 150);
      var0.goods.put("weed_pot", 25);
      var0.goods.put("weed_bucket", 10);
      var0.goods.put("weed_watering_can", 10);
      var0.goods.put("weed_seed", 50);
      var0.goods.put("weed_pruner", 5);
      var0.goods.put("weed_zipbag", 3);
      var0.goods.put("weed_tape_black", 10);
      var0.goods.put("weed_tape_orange", 10);
      var0.priceMin = 30;
      var0.priceMax = 60;
      var0.fine = 60;
      var0.hourCap = 500;
      return var0;
   }

   static void migrate(WeedConfig.Data var0) {
      WeedConfig.Data var1 = oldDefaults();
      WeedConfig.Data var2 = new WeedConfig.Data();
      if (var0.priceMin == var1.priceMin) {
         var0.priceMin = var2.priceMin;
      }

      if (var0.priceMax == var1.priceMax) {
         var0.priceMax = var2.priceMax;
      }

      if (var0.fine == var1.fine) {
         var0.fine = var2.fine;
      }

      if (var0.hourCap == var1.hourCap || var0.hourCap == 1600) {
         var0.hourCap = var2.hourCap;
      }

      if (var0.goods != null) {
         for (Entry var4 : var0.goods.entrySet()) {
            Integer var5 = var1.goods.get(var4.getKey());
            if (var5 != null && var5.equals(var4.getValue())) {
               var4.setValue(var2.goods.get(var4.getKey()));
            }
         }
      }
   }

   public static int kitCost() {
      return kitCost(get());
   }

   static int kitCost(WeedConfig.Data var0) {
      int var1 = 0;

      for (Entry<String, Integer> var3 : KIT.entrySet()) {
         var1 += var0.goods.getOrDefault(var3.getKey(), 0) * var3.getValue();
      }

      return var1;
   }

   private static Path file() {
      return FLPVJson.dir().resolve("weed_config.json");
   }

   public static synchronized WeedConfig.Data get() {
      if (data == null) {
         load();
      }

      return data;
   }

   public static synchronized void reload() {
      data = null;
      load();
   }

   private static void load() {
      WeedConfig.Data var0 = null;

      try {
         var0 = FLPVJson.read(file(), WeedConfig.Data.class);
      } catch (Throwable var4) {
         FLPV.LOGGER.warn("weed_config.json could not be read, the defaults are used: {}", var4.toString());
      }

      boolean var1 = var0 == null || var0.version < 8;
      if (var0 == null) {
         var0 = new WeedConfig.Data();
      } else if (var0.version < 8) {
         migrate(var0);
      }

      if (var0.version < 5) {
         var0.hourCap = 650;
         var0.priceMin = Math.min(var0.priceMin, 135);
         var0.priceMax = Math.min(var0.priceMax, 175);
      }

      if (var0.version < 6) {
         var0.hourCap = 1800;
      }

      if (var0.version < 7) {
         var0.hourCap = (int)Math.round(var0.hourCap * 1.2);
         var0.priceMin = (int)Math.round(var0.priceMin * 1.2 / 5.0) * 5;
         var0.priceMax = (int)Math.round(var0.priceMax * 1.2 / 5.0) * 5;
      }

      if (var0.goods == null || var0.goods.isEmpty()) {
         var0.goods = defaultGoods();
      }

      if (var0.version < 8) {
         for (Entry var3 : smokeGoods().entrySet()) {
            var0.goods.putIfAbsent((String)var3.getKey(), (Integer)var3.getValue());
         }
      }

      var0.goods.values().removeIf(var0x -> var0x == null || var0x < 1 || var0x > 100000);
      if (var0.goods.isEmpty()) {
         var0.goods = defaultGoods();
      }

      var0.dealerPeriodHours = Math.max(0.1, var0.dealerPeriodHours);
      var0.dealerStayHours = Math.max(0.05, var0.dealerStayHours);
      var0.maxBuyCount = Math.max(1, Math.min(64, var0.maxBuyCount));
      var0.customers = Math.max(1, Math.min(20, var0.customers));
      var0.minCount = Math.max(1, var0.minCount);
      var0.maxCount = Math.max(var0.minCount, Math.min(32, var0.maxCount));
      var0.priceStep = Math.max(1, var0.priceStep);
      var0.priceMin = Math.max(0, var0.priceMin);
      var0.priceMin = Math.min(var0.priceMin, 10000);
      var0.priceMax = Math.min(Math.max(var0.priceMin, var0.priceMax), 10000);
      var0.fine = Math.min(Math.max(0, var0.fine), 10000);
      var0.cooldownMinutes = Math.max(0, var0.cooldownMinutes);
      var0.secondsPerStash = Math.max(30, var0.secondsPerStash);
      var0.hourCap = Math.min(Math.max(0, var0.hourCap), 1000000);
      var0.minRankLevel = Math.max(0, var0.minRankLevel);
      var0.version = 8;
      data = var0;
      if (var1) {
         FLPVJson.write(file(), var0, true);
      }
   }

   public static long dealerPeriodMs() {
      return (long)(get().dealerPeriodHours * 3600000.0);
   }

   public static long dealerStayMs() {
      return (long)(get().dealerStayHours * 3600000.0);
   }

   public static long cooldownMs() {
      return get().cooldownMinutes * 60000L;
   }

   public static long msPerStash() {
      return get().secondsPerStash * 1000L;
   }

   public static final class Data {
      public int version = 8;
      public double dealerPeriodHours = 5.0;
      public double dealerStayHours = 2.0;
      public Map<String, Integer> goods = WeedConfig.defaultGoods();
      public int maxBuyCount = 16;
      public int customers = 6;
      public int minCount = 3;
      public int maxCount = 8;
      public int priceMin = 160;
      public int priceMax = 210;
      public int priceStep = 5;
      public int fine = 100;
      public int cooldownMinutes = 40;
      public int secondsPerStash = 210;
      public int hourCap = 2160;
      public int minRankLevel = 1;
   }
}
