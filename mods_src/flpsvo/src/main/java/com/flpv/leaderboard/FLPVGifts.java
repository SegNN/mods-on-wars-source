package com.flpv.leaderboard;

import com.flpv.apps.FLPVJson;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class FLPVGifts {
   private static FLPVGifts.Data data;
   private static boolean dirty;

   private FLPVGifts() {
   }

   private static Path file() {
      return FLPVJson.dir().resolve("gifts.json");
   }

   private static FLPVGifts.Data data() {
      if (data == null) {
         data = FLPVJson.read(file(), FLPVGifts.Data.class);
         if (data == null) {
            data = new FLPVGifts.Data();
         }

         if (data.net == null) {
            data.net = new HashMap<>();
         }
      }

      return data;
   }

   public static synchronized void moved(UUID var0, UUID var1, long var2) {
      if (var2 > 0L && var0 != null && var1 != null && !var0.equals(var1)) {
         data().net.merge(var0.toString(), -var2, Long::sum);
         data().net.merge(var1.toString(), var2, Long::sum);
         dirty = true;
      }
   }

   public static synchronized long own(UUID var0, long var1) {
      Long var3 = data().net.get(var0.toString());
      if (var3 != null && var3 > 0L) {
         if (var3 > var1) {
            var3 = Math.max(0L, var1);
            data().net.put(var0.toString(), var3);
            dirty = true;
         }

         return var1 - var3;
      } else {
         return var1;
      }
   }

   static synchronized void flush() {
      if (dirty) {
         dirty = false;
         FLPVJson.write(file(), data(), false);
      }
   }

   private static final class Data {
      Map<String, Long> net = new HashMap<>();
   }
}
