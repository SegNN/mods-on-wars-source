package com.flpv.client.view;

import com.flpv.FLPV;
import java.util.HashMap;
import java.util.Map;

public final class DrawFaults {
   private static final long REST_MS = 5000L;
   private static final Map<String, Long> UNTIL = new HashMap<>();
   private static final Map<String, Integer> TIMES = new HashMap<>();

   private DrawFaults() {
   }

   public static boolean rests(String var0) {
      if (UNTIL.isEmpty()) {
         return false;
      } else {
         Long var1 = UNTIL.get(var0);
         if (var1 == null) {
            return false;
         } else if (System.currentTimeMillis() < var1) {
            return true;
         } else {
            UNTIL.remove(var0);
            return false;
         }
      }
   }

   public static void failed(String var0, Throwable var1) {
      UNTIL.put(var0, System.currentTimeMillis() + 5000L);
      int var2 = TIMES.merge(var0, 1, Integer::sum);
      if (var2 <= 3) {
         FLPV.LOGGER.error("[FLPV] first person: {} failed to draw, next try in 5 s", var0, var1);
      }
   }
}
