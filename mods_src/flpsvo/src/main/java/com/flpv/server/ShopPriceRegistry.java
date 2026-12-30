package com.flpv.server;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class ShopPriceRegistry {
   private static final Map<Integer, Integer> PRICES = new ConcurrentHashMap<>();

   private ShopPriceRegistry() {
   }

   public static int getPrice(int var0) {
      return PRICES.getOrDefault(var0, getDefaultPrice(var0));
   }

   public static int getDefaultPrice(int var0) {
      return switch (var0) {
         case 0, 1 -> 75;
         case 2 -> 150;
         case 3 -> 100;
         default -> 100;
         case 10 -> 2000;
         case 11 -> 200;
      };
   }

   public static void setPrice(int var0, int var1) {
      if (var1 > 0) {
         PRICES.put(var0, var1);
      }
   }

   public static Map<Integer, Integer> getAllPrices() {
      return new ConcurrentHashMap<>(PRICES);
   }

   static {
      PRICES.put(0, 75);
      PRICES.put(1, 75);
      PRICES.put(2, 150);
      PRICES.put(3, 100);
      PRICES.put(10, 2000);
      PRICES.put(11, 200);
   }
}
