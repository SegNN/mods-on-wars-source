package com.flpv.diag;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;

final class DiagFaults {
   private static final Map<String, int[]> SEEN = new ConcurrentHashMap<>();
   static volatile BiConsumer<String, Throwable> log = (var0, var1) -> {};

   private DiagFaults() {
   }

   static void note(String var0, Throwable var1) {
      String var2 = var0 + ": " + var1.getClass().getSimpleName();
      if (SEEN.size() <= 200) {
         int[] var3 = SEEN.computeIfAbsent(var2, var0x -> new int[1]);
         if (var3[0]++ == 0) {
            log.accept(var0, var1);
         }
      }
   }

   static void write(StringBuilder var0) {
      if (!SEEN.isEmpty()) {
         var0.append("Сбои самой диагностики: ");
         SEEN.forEach((var1, var2) -> var0.append(var1).append(" x").append(var2[0]).append("; "));
         var0.append('\n');
      }
   }
}
