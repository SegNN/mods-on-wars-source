package com.flpv.vehicledmg;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class VehicleDamageGuard {
   private static final ThreadLocal<int[]> DEPTH = ThreadLocal.withInitial(() -> new int[1]);
   private static final Map<UUID, Long> SWALLOW = new ConcurrentHashMap<>();
   private static final Map<UUID, Long> BLAST_RESOLVED = new ConcurrentHashMap<>();
   private static final Map<String, Long> BULLET_SEEN = new ConcurrentHashMap<>();
   private static final VehicleDamageGuard.Scope SCOPE = new VehicleDamageGuard.Scope();

   private VehicleDamageGuard() {
   }

   public static boolean active() {
      return DEPTH.get()[0] > 0;
   }

   public static VehicleDamageGuard.Scope enter() {
      DEPTH.get()[0]++;
      return SCOPE;
   }

   public static void swallowHurtsOf(UUID var0, long var1) {
      SWALLOW.put(var0, var1 + 2L);
   }

   public static boolean isSwallowed(UUID var0, long var1) {
      Long var3 = SWALLOW.get(var0);
      return var3 != null && var1 <= var3;
   }

   public static void markBlastResolved(UUID var0, long var1) {
      BLAST_RESOLVED.put(var0, var1 + 2L);
   }

   public static boolean isBlastResolved(UUID var0, long var1) {
      Long var3 = BLAST_RESOLVED.get(var0);
      return var3 != null && var1 <= var3;
   }

   public static boolean firstHit(UUID var0, UUID var1, long var2) {
      String var4 = var0 + "|" + var1;
      Long var5 = BULLET_SEEN.put(var4, var2);
      return var5 == null || var2 - var5 > 40L;
   }

   public static void prune(long var0) {
      SWALLOW.values().removeIf(var2 -> var2 < var0);
      BLAST_RESOLVED.values().removeIf(var2 -> var2 < var0);
      BULLET_SEEN.values().removeIf(var2 -> var0 - var2 > 80L);
   }

   public static void clearAll() {
      SWALLOW.clear();
      BLAST_RESOLVED.clear();
      BULLET_SEEN.clear();
      DEPTH.get()[0] = 0;
   }

   public static final class Scope implements AutoCloseable {
      @Override
      public void close() {
         int[] var1 = VehicleDamageGuard.DEPTH.get();
         if (var1[0] > 0) {
            var1[0]--;
         }
      }
   }
}
