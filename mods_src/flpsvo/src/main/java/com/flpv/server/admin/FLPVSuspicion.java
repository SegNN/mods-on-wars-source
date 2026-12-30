package com.flpv.server.admin;

import com.flpv.FLPV;
import com.flpv.apps.FLPVJson;
import com.google.gson.Gson;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.fml.loading.FMLPaths;

public final class FLPVSuspicion {
   public static final int MAX = 2000;
   private static final long REPEAT_MS = 60000L;
   private static final Gson GSON = new Gson();
   private static final ArrayDeque<FLPVActionLog.Entry> ENTRIES = new ArrayDeque<>();
   private static final Map<String, Long> LAST = new HashMap<>();
   private static boolean loaded;
   private static Path file;
   private static long testNow = -1L;

   private FLPVSuspicion() {
   }

   private static String clean(String var0, int var1) {
      if (var0 == null) {
         return "";
      } else {
         String var2 = var0.replaceAll("[§&\\p{Cntrl}]", "").trim();
         return var2.length() > var1 ? var2.substring(0, var1) : var2;
      }
   }

   private static long now() {
      return testNow >= 0L ? testNow : System.currentTimeMillis();
   }

   private static synchronized void ensureLoaded() {
      if (!loaded) {
         loaded = true;

         try {
            Path var0 = FMLPaths.CONFIGDIR.get().resolve("flpv");
            Files.createDirectories(var0);
            file = var0.resolve("suspicions.jsonl");
            if (!Files.exists(file)) {
               return;
            }

            List var1 = Files.readAllLines(file, StandardCharsets.UTF_8);

            for (int var2 = Math.max(0, var1.size() - 2000); var2 < var1.size(); var2++) {
               try {
                  FLPVActionLog.Entry var3 = (FLPVActionLog.Entry)GSON.fromJson((String)var1.get(var2), FLPVActionLog.Entry.class);
                  if (var3 != null && var3.actor() != null && var3.action() != null) {
                     ENTRIES.addLast(var3);
                  }
               } catch (Exception var4) {
               }
            }
         } catch (Exception var5) {
            FLPV.LOGGER.error("Failed to load the suspicion journal", var5);
         }
      }
   }

   public static synchronized void report(String var0, String var1, String var2, String var3) {
      ensureLoaded();
      String var4 = clean(var0, 32);
      if (var4.isEmpty()) {
         var4 = "?";
      }

      String var5 = (var4 + "|" + var1 + "|" + var2).toLowerCase(Locale.ROOT);
      long var6 = now();
      Long var8 = LAST.get(var5);
      if (var8 == null || var6 - var8 >= 60000L) {
         LAST.put(var5, var6);
         if (LAST.size() > 4000) {
            LAST.clear();
         }

         FLPVActionLog.Entry var9 = new FLPVActionLog.Entry(var6, var4, clean(var1, 32), clean(var2, 48), clean(var3, 120));
         ENTRIES.addLast(var9);

         while (ENTRIES.size() > 2000) {
            ENTRIES.pollFirst();
         }

         FLPV.LOGGER.warn("[Suspicion] {} · {} · {} {}", new Object[]{var9.actor(), var9.target(), var9.action(), var9.details()});
         if (file != null) {
            FLPVJson.append(file, GSON.toJson(var9));
         }
      }
   }

   public static void report(ServerPlayer var0, String var1, String var2, String var3) {
      report(var0 == null ? "?" : var0.getGameProfile().getName(), var1, var2, var3);
   }

   public static synchronized List<FLPVActionLog.Entry> latest(int var0) {
      ensureLoaded();
      ArrayList var1 = new ArrayList();
      Iterator var2 = ENTRIES.descendingIterator();

      while (var2.hasNext() && var1.size() < var0) {
         var1.add((FLPVActionLog.Entry)var2.next());
      }

      return var1;
   }

   public static synchronized int count() {
      ensureLoaded();
      return ENTRIES.size();
   }

   public static synchronized void resetForTests(long var0) {
      loaded = true;
      file = null;
      ENTRIES.clear();
      LAST.clear();
      testNow = var0;
   }
}
