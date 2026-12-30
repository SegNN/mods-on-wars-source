package com.flpv.donate;

import com.flpv.apps.FLPVJson;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class FLPVRentPass {
   private static final long DAY_MS = 86400000L;
   private static FLPVRentPass.Store store;

   private FLPVRentPass() {
   }

   private static Path file() {
      return FLPVJson.dir().resolve("rent_pass.json");
   }

   private static FLPVRentPass.Store store() {
      if (store == null) {
         store = FLPVJson.read(file(), FLPVRentPass.Store.class);
         if (store == null) {
            store = new FLPVRentPass.Store();
         }

         if (store.until == null) {
            store.until = new HashMap<>();
         }
      }

      return store;
   }

   public static synchronized boolean active(UUID var0, long var1) {
      return store().until.getOrDefault(var0.toString(), 0L) > var1;
   }

   public static synchronized int daysLeft(UUID var0, long var1) {
      long var3 = store().until.getOrDefault(var0.toString(), 0L) - var1;
      return var3 <= 0L ? -1 : (int)Math.max(1L, (var3 + 86400000L - 1L) / 86400000L);
   }

   public static synchronized void extend(UUID var0, int var1) {
      store().until.put(var0.toString(), Math.max(System.currentTimeMillis(), store().until.getOrDefault(var0.toString(), 0L)) + Math.max(1, var1) * 86400000L);
      FLPVJson.write(file(), store(), true);
   }

   public static synchronized void end(UUID var0) {
      if (store().until.remove(var0.toString()) != null) {
         FLPVJson.write(file(), store(), true);
      }
   }

   public static synchronized void reloadForTests() {
      FLPVJson.finishAndGoSync();
      store = null;
   }

   private static final class Store {
      int version = 1;
      Map<String, Long> until = new HashMap<>();
   }
}
