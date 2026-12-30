package com.flpv.economy;

import com.flpv.apps.FLPVJson;
import com.flpv.data.FLPVRanks;
import com.flpv.data.FLPVTeam;
import com.flpv.goals.FLPVSideGoals;
import com.flpv.server.admin.FLPVActionLog;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class FLPVTreasuryLog {
   public static final int CAP = 600;
   private static final long MERGE_MS = 120000L;
   private static final Map<String, List<FLPVTreasuryLog.Entry>> LOG = new HashMap<>();
   private static boolean loaded;
   private static long testNow = -1L;

   public static synchronized void setNowForTests(long var0) {
      testNow = var0;
   }

   private FLPVTreasuryLog() {
   }

   private static Path file() {
      return FLPVJson.dir().resolve("treasury_log.json");
   }

   private static synchronized void ensureLoaded() {
      if (!loaded) {
         loaded = true;
         FLPVTreasuryLog.FileState var0 = FLPVJson.read(file(), FLPVTreasuryLog.FileState.class);
         if (var0 != null && var0.teams != null) {
            LOG.putAll(var0.teams);
         }
      }
   }

   private static void save() {
      FLPVTreasuryLog.FileState var0 = new FLPVTreasuryLog.FileState();

      for (Map.Entry var2 : LOG.entrySet()) {
         var0.teams.put((String)var2.getKey(), new ArrayList<>((Collection<? extends FLPVTreasuryLog.Entry>)var2.getValue()));
      }

      FLPVJson.write(file(), var0, false);
   }

   public static synchronized void resetForTests() {
      loaded = true;
      LOG.clear();
      testNow = -1L;
      save();
   }

   public static synchronized void clearAll() {
      ensureLoaded();
      LOG.clear();
      save();
   }

   public static synchronized void record(FLPVTeam var0, int var1, FLPVTreasuryLog.Kind var2, String var3, long var4, int var6, String var7) {
      if (var0 != null && var0.isPlayable()) {
         if (var4 != 0L || var6 != 0) {
            if (var2 == FLPVTreasuryLog.Kind.DEPOSIT && var1 == 0) {
               FLPVSideGoals.onSideDeposit(var0, Math.max(0L, var4), Math.max(0, var6));
            }

            ensureLoaded();
            long var8 = testNow >= 0L ? testNow : System.currentTimeMillis();
            List var10 = LOG.computeIfAbsent(var0.configName(), var0x -> new ArrayList<>());
            String var11 = var3 == null ? "" : var3;
            String var12 = var7 == null ? "" : var7;
            mirror(var0, var1, var2, var11, var4, var6, var12);
            if (var2 == FLPVTreasuryLog.Kind.INCOME && !var10.isEmpty()) {
               FLPVTreasuryLog.Entry var13 = (FLPVTreasuryLog.Entry)var10.get(var10.size() - 1);
               if (var13.kind == var2.ordinal()
                  && var13.scope == var1
                  && var11.equals(var13.actor)
                  && var12.equals(var13.text)
                  && var8 - var13.ts <= 120000L
                  && Long.signum(var13.dollars) * Long.signum(var4) >= 0
                  && Math.abs(var13.dollars + var4) < 2147483647L
                  && (long)var13.materials + var6 < 2147483647L) {
                  var13.dollars += var4;
                  var13.materials += var6;
                  var13.ts = var8;
                  save();
                  return;
               }
            }

            FLPVTreasuryLog.Entry var14 = new FLPVTreasuryLog.Entry();
            var14.ts = var8;
            var14.team = var0.configName();
            var14.scope = Math.max(0, Math.min(6, var1));
            var14.kind = var2.ordinal();
            var14.actor = var11.length() > 32 ? var11.substring(0, 32) : var11;
            var14.dollars = var4;
            var14.materials = var6;
            var14.text = var12.length() > 70 ? var12.substring(0, 70) : var12;
            var10.add(var14);

            while (var10.size() > 600) {
               var10.remove(0);
            }

            save();
         }
      }
   }

   private static void mirror(FLPVTeam var0, int var1, FLPVTreasuryLog.Kind var2, String var3, long var4, int var6, String var7) {
      String var8 = var3.isEmpty() ? "Казна" : var3;
      String var9 = "Казна " + var0.label() + (var1 > 0 ? ", подразделение " + var1 : "");
      String var10 = var2.label + " (" + var9 + "): " + var7;
      if (var4 != 0L) {
         FLPVActionLog.logAuto(var8, var9, var7, var10 + (var6 != 0 ? ", трофеи " + (var6 > 0 ? "+" : "") + var6 : ""), var4, "$", true);
      } else {
         FLPVActionLog.logAuto(var8, var9, var7, var10, var6, "троф", true);
      }
   }

   public static void record(FLPVTeam var0, FLPVRanks.Subdivision var1, FLPVTreasuryLog.Kind var2, String var3, long var4, int var6, String var7) {
      record(var0, var1 != null && var1 != FLPVRanks.Subdivision.NONE ? var1.getId() : 0, var2, var3, var4, var6, var7);
   }

   public static synchronized List<FLPVTreasuryLog.Entry> latest(FLPVTeam var0, int var1) {
      ensureLoaded();
      ArrayList var2 = new ArrayList();
      if (var0 != null && var0.isPlayable()) {
         List var3 = LOG.get(var0.configName());
         if (var3 == null) {
            return var2;
         } else {
            for (int var4 = var3.size() - 1; var4 >= 0 && var2.size() < var1; var4--) {
               var2.add((FLPVTreasuryLog.Entry)var3.get(var4));
            }

            return var2;
         }
      } else {
         return var2;
      }
   }

   public static synchronized int size(FLPVTeam var0) {
      ensureLoaded();
      List var1 = var0 == null ? null : LOG.get(var0.configName());
      return var1 == null ? 0 : var1.size();
   }

   public static final class Entry {
      public long ts;
      public String team = "";
      public int scope;
      public int kind;
      public String actor = "";
      public long dollars;
      public int materials;
      public String text = "";
   }

   private static final class FileState {
      Map<String, List<FLPVTreasuryLog.Entry>> teams = new HashMap<>();
   }

   public static enum Kind {
      DEPOSIT("ПОПОЛНЕНИЕ"),
      TRANSFER("ПЕРЕВОД"),
      SPEND("ТРАТА"),
      INCOME("ДОХОД"),
      ADMIN("АДМИН");

      public final String label;

      private Kind(String var3) {
         this.label = var3;
      }

      public static FLPVTreasuryLog.Kind byId(int var0) {
         FLPVTreasuryLog.Kind[] var1 = values();
         return var0 >= 0 && var0 < var1.length ? var1[var0] : ADMIN;
      }
   }
}
