package com.flpv.faction;

import com.flpv.apps.FLPVJson;
import com.flpv.data.FLPVTeam;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class FLPVFactionLog {
   public static final int CAP = 800;
   private static final Map<String, List<FLPVFactionLog.Entry>> LOG = new HashMap<>();
   private static boolean loaded;
   private static long testNow = -1L;
   private static final ThreadLocal<String> ACTOR = new ThreadLocal<>();

   private FLPVFactionLog() {
   }

   public static void setNowForTests(long var0) {
      testNow = var0;
   }

   public static void asActor(String var0, Runnable var1) {
      String var2 = ACTOR.get();
      ACTOR.set(var0);

      try {
         var1.run();
      } finally {
         if (var2 == null) {
            ACTOR.remove();
         } else {
            ACTOR.set(var2);
         }
      }
   }

   public static String actor() {
      String var0 = ACTOR.get();
      return var0 != null && !var0.isBlank() ? var0 : "Администратор";
   }

   private static Path file() {
      return FLPVJson.dir().resolve("faction_log.json");
   }

   private static synchronized void ensureLoaded() {
      if (!loaded) {
         loaded = true;
         FLPVFactionLog.FileState var0 = FLPVJson.read(file(), FLPVFactionLog.FileState.class);
         if (var0 != null && var0.teams != null) {
            LOG.putAll(var0.teams);
         }
      }
   }

   private static void save() {
      FLPVFactionLog.FileState var0 = new FLPVFactionLog.FileState();

      for (Map.Entry var2 : LOG.entrySet()) {
         var0.teams.put((String)var2.getKey(), new ArrayList<>((Collection<? extends FLPVFactionLog.Entry>)var2.getValue()));
      }

      FLPVJson.write(file(), var0, false);
   }

   public static synchronized void resetForTests() {
      loaded = true;
      LOG.clear();
      testNow = -1L;
      save();
   }

   private static String cut(String var0, int var1) {
      if (var0 == null) {
         return "";
      } else {
         String var2 = var0.replaceAll("[§\\p{Cntrl}]", "").trim();
         return var2.length() > var1 ? var2.substring(0, var1) : var2;
      }
   }

   public static synchronized void record(FLPVTeam var0, FLPVFactionLog.Kind var1, String var2, String var3, String var4) {
      if (var0 != null && var0.isPlayable()) {
         ensureLoaded();
         FLPVFactionLog.Entry var5 = new FLPVFactionLog.Entry();
         var5.ts = testNow >= 0L ? testNow : System.currentTimeMillis();
         var5.team = var0.configName();
         var5.kind = var1.ordinal();
         var5.actor = cut(var2, 32);
         var5.target = cut(var3, 32);
         var5.text = cut(var4, 90);
         List var6 = LOG.computeIfAbsent(var0.configName(), var0x -> new ArrayList<>());
         var6.add(var5);

         while (var6.size() > 800) {
            var6.remove(0);
         }

         save();
      }
   }

   public static synchronized List<FLPVFactionLog.Entry> latest(FLPVTeam var0, int var1) {
      ensureLoaded();
      ArrayList var2 = new ArrayList();
      if (var0 != null && var0.isPlayable()) {
         List var3 = LOG.get(var0.configName());
         if (var3 == null) {
            return var2;
         } else {
            for (int var4 = var3.size() - 1; var4 >= 0 && var2.size() < var1; var4--) {
               var2.add((FLPVFactionLog.Entry)var3.get(var4));
            }

            return var2;
         }
      } else {
         return var2;
      }
   }

   public static final class Entry {
      public long ts;
      public String team = "";
      public int kind;
      public String actor = "";
      public String target = "";
      public String text = "";
   }

   private static final class FileState {
      Map<String, List<FLPVFactionLog.Entry>> teams = new HashMap<>();
   }

   public static enum Kind {
      PROMOTION("ПОВЫШЕНИЕ"),
      DEMOTION("ПОНИЖЕНИЕ"),
      JOIN("ПРИЁМ"),
      KICK("ИСКЛЮЧЕНИЕ"),
      UNIT("ПОДРАЗДЕЛЕНИЕ"),
      ROLE("НАЗНАЧЕНИЕ"),
      CUFF("НАРУЧНИКИ"),
      JAIL("КПЗ"),
      RELEASE("ОСВОБОЖДЕНИЕ"),
      FINE("ШТРАФ"),
      OTHER("СОБЫТИЕ"),
      EXECUTION("КАЗНЬ");

      public final String label;

      private Kind(String var3) {
         this.label = var3;
      }

      public static FLPVFactionLog.Kind byId(int var0) {
         FLPVFactionLog.Kind[] var1 = values();
         return var0 >= 0 && var0 < var1.length ? var1[var0] : OTHER;
      }
   }
}
