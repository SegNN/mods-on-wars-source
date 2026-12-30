package com.flpv.entity;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class FLPVCarry {
   private static final Map<Integer, FLPVCarry.State> CARRIERS = new ConcurrentHashMap<>();
   private static final long RAISE_MS = 260L;
   private static final long HOLD_MS = 160L;
   private static final long LOWER_MS = 240L;

   private FLPVCarry() {
   }

   public static void mark(int var0, int var1) {
      long var2 = System.currentTimeMillis();
      FLPVCarry.State var4 = CARRIERS.get(var0);
      long var5 = var4 != null && var2 - var4.last() <= 400L ? var4.start() : var2;
      CARRIERS.put(var0, new FLPVCarry.State(var1, var5, var2));
   }

   public static int tier(int var0) {
      FLPVCarry.State var1 = CARRIERS.get(var0);
      return var1 != null && System.currentTimeMillis() - var1.last() <= 400L ? var1.tier() : 0;
   }

   public static float blend(int var0) {
      FLPVCarry.State var1 = CARRIERS.get(var0);
      if (var1 == null) {
         return 0.0F;
      } else {
         long var2 = System.currentTimeMillis();
         float var4 = Math.min(1.0F, (float)(var2 - var1.start()) / 260.0F);
         float var5 = 1.0F - Math.max(0.0F, Math.min(1.0F, (float)(var2 - var1.last() - 160L) / 240.0F));
         var4 = var4 * var4 * (3.0F - 2.0F * var4);
         var5 = var5 * var5 * (3.0F - 2.0F * var5);
         return var4 * var5;
      }
   }

   public static float halfWidth(int var0) {
      return switch (var0) {
         case 2 -> 0.44F;
         case 3 -> 0.36F;
         default -> 0.28F;
      };
   }

   public static void clear() {
      CARRIERS.clear();
   }

   private record State(int tier, long start, long last) {
   }
}
