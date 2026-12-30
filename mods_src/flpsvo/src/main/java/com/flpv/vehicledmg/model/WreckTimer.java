package com.flpv.vehicledmg.model;

import java.util.Locale;

public final class WreckTimer {
   private WreckTimer() {
   }

   public static boolean isDestroyed(long var0) {
      return var0 > 0L;
   }

   public static long remainingMs(long var0, long var2, long var4) {
      return var0 <= 0L ? Long.MAX_VALUE : Math.max(0L, var0 + var4 - var2);
   }

   public static boolean expired(long var0, long var2, long var4) {
      return var0 > 0L && var2 >= var0 + var4;
   }

   public static long sanitize(long var0, long var2) {
      return var0 > var2 + 86400000L ? var2 : var0;
   }

   public static String format(long var0) {
      if (var0 == Long.MAX_VALUE) {
         return "--:--";
      } else {
         long var2 = var0 / 1000L;
         return String.format(Locale.ROOT, "%02d:%02d", var2 / 60L, var2 % 60L);
      }
   }
}
