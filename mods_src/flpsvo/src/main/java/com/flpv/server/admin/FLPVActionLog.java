package com.flpv.server.admin;

import com.flpv.FLPV;
import com.flpv.apps.FLPVJson;
import com.flpv.diag.FLPVDiag;
import com.google.gson.Gson;
import java.io.BufferedWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.server.ServerLifecycleHooks;

public final class FLPVActionLog {
   public static final int MAX = 12000;
   public static final int ACTOR_MAX = 32;
   public static final int TARGET_MAX = 48;
   public static final int ACTION_MAX = 80;
   public static final int DETAILS_MAX = 240;
   public static final int PLACE_MAX = 40;
   private static final long AUTO_HOLD_MS = 3000L;
   private static final long AUTO_WINDOW_MS = 90000L;
   private static final Gson GSON = new Gson();
   private static final ArrayDeque<FLPVActionLog.Entry> ENTRIES = new ArrayDeque<>();
   private static final List<FLPVActionLog.Pending> PENDING = new ArrayList<>();
   private static boolean loaded = false;
   private static Path file;
   private static long testNow = -1L;

   private FLPVActionLog() {
   }

   private static long now() {
      return testNow >= 0L ? testNow : System.currentTimeMillis();
   }

   private static String clean(String var0, int var1) {
      if (var0 == null) {
         return "";
      } else {
         String var2 = var0.replaceAll("[§&\\p{Cntrl}]", "").trim();
         return var2.length() > var1 ? var2.substring(0, var1) : var2;
      }
   }

   public static FLPVActionLog.Entry normalized(FLPVActionLog.Entry var0) {
      if (var0 == null) {
         return null;
      } else if (var0.code() != null && !var0.code().isEmpty() && var0.category() != null && !var0.category().isEmpty()) {
         return var0;
      } else {
         FLPVLogTypes.Type var1 = FLPVLogTypes.Type.byCode(var0.code());
         if (var1 == null) {
            var1 = FLPVLogTypes.classify(var0.actor(), var0.target(), var0.action());
         }

         long var2 = var0.amount();
         String var4 = var0.currency() == null ? "" : var0.currency();
         if (var2 == 0L && var4.isEmpty()) {
            FLPVLogTypes.Amount var5 = FLPVLogTypes.parseAmount(var1, var0.details(), var0.action());
            if (var5 != null) {
               var2 = var5.amount();
               var4 = var5.currency();
            }
         }

         return new FLPVActionLog.Entry(
            var0.time(),
            var0.actor() == null ? "" : var0.actor(),
            var0.target() == null ? "" : var0.target(),
            var0.action() == null ? "" : var0.action(),
            var0.details() == null ? "" : var0.details(),
            var1.name(),
            var1.cat.name(),
            var2,
            var4,
            var0.place() == null ? "" : var0.place(),
            var0.auto()
         );
      }
   }

   private static synchronized void ensureLoaded() {
      if (!loaded) {
         loaded = true;

         try {
            Path var0 = FMLPaths.CONFIGDIR.get().resolve("flpv");
            Files.createDirectories(var0);
            file = var0.resolve("interaction_log.jsonl");
            if (!Files.exists(file)) {
               return;
            }

            List var1 = Files.readAllLines(file, StandardCharsets.UTF_8);
            int var2 = Math.max(0, var1.size() - 12000);

            for (int var3 = var2; var3 < var1.size(); var3++) {
               try {
                  FLPVActionLog.Entry var4 = (FLPVActionLog.Entry)GSON.fromJson((String)var1.get(var3), FLPVActionLog.Entry.class);
                  if (var4 != null && var4.actor() != null && var4.action() != null) {
                     ENTRIES.addLast(normalized(var4));
                  }
               } catch (Exception var8) {
               }
            }

            if (var1.size() > 24000) {
               Path var11 = var0.resolve("log_archive");
               Files.createDirectories(var11);
               Files.copy(
                  file,
                  var11.resolve("interaction_log-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss")) + ".jsonl"),
                  StandardCopyOption.REPLACE_EXISTING
               );

               try (BufferedWriter var12 = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                  for (FLPVActionLog.Entry var6 : ENTRIES) {
                     var12.write(GSON.toJson(var6));
                     var12.newLine();
                  }
               }
            }
         } catch (Exception var10) {
            FLPV.LOGGER.error("Failed to load interaction log", var10);
         }
      }
   }

   private static String placeOf(String var0) {
      if (var0 != null && !var0.isEmpty() && testNow < 0L) {
         try {
            MinecraftServer var1 = ServerLifecycleHooks.getCurrentServer();
            if (var1 != null && var1.isSameThread()) {
               ServerPlayer var2 = var1.getPlayerList().getPlayerByName(var0);
               return var2 == null ? "" : placeOf(var2);
            } else {
               return "";
            }
         } catch (Throwable var3) {
            return "";
         }
      } else {
         return "";
      }
   }

   private static String placeOf(ServerPlayer var0) {
      String var1 = var0.level().dimension().location().getPath();
      String var2 = var1.equals("overworld") ? "" : (var1.equals("the_nether") ? "Незер " : (var1.equals("the_end") ? "Энд " : var1 + " "));
      return clean(var2 + var0.getBlockX() + " " + var0.getBlockY() + " " + var0.getBlockZ(), 40);
   }

   private static FLPVActionLog.Entry located(FLPVActionLog.Entry var0) {
      try {
         MinecraftServer var1 = testNow >= 0L ? null : ServerLifecycleHooks.getCurrentServer();
         if (var1 == null || !var1.isSameThread()) {
            return var0;
         }

         for (ServerPlayer var3 : var1.getPlayerList().getPlayers()) {
            if (var3.getGameProfile().getName().equalsIgnoreCase(var0.actor())) {
               return new FLPVActionLog.Entry(
                  var0.time(),
                  var3.getGameProfile().getName(),
                  var0.target(),
                  var0.action(),
                  var0.details(),
                  var0.code(),
                  var0.category(),
                  var0.amount(),
                  var0.currency(),
                  placeOf(var3),
                  var0.auto()
               );
            }
         }
      } catch (Throwable var4) {
      }

      return var0;
   }

   private static void store(FLPVActionLog.Entry var0) {
      FLPVDiag.log(var0);
      ENTRIES.addLast(var0);

      while (ENTRIES.size() > 12000) {
         ENTRIES.pollFirst();
      }

      if (file != null) {
         FLPVJson.append(file, GSON.toJson(var0));
      }
   }

   private static FLPVActionLog.Entry build(FLPVLogTypes.Type var0, String var1, String var2, String var3, String var4, long var5, String var7, boolean var8) {
      String var9 = clean(var1, 32);
      return new FLPVActionLog.Entry(
         now(),
         var9,
         clean(var2, 48),
         clean(var3, 80),
         clean(var4, 240),
         var0.name(),
         var0.cat.name(),
         var5,
         var5 == 0L ? "" : (var7 == null ? "" : var7),
         placeOf(var9),
         var8
      );
   }

   private static boolean covers(FLPVActionLog.Entry var0, FLPVActionLog.Entry var1) {
      if (var0.auto() || var0.amount() == 0L || var1.amount() == 0L) {
         return false;
      } else if (Math.abs(var0.time() - var1.time()) > 90000L) {
         return false;
      } else if (Math.abs(var0.amount()) != Math.abs(var1.amount())) {
         return false;
      } else {
         return !var0.currency().equals(var1.currency()) ? false : var1.actor().equalsIgnoreCase(var0.actor()) || var1.actor().equalsIgnoreCase(var0.target());
      }
   }

   private static boolean coveredByExplicit(FLPVActionLog.Entry var0) {
      Iterator var1 = ENTRIES.descendingIterator();

      while (var1.hasNext()) {
         FLPVActionLog.Entry var2 = (FLPVActionLog.Entry)var1.next();
         if (var0.time() - var2.time() > 90000L) {
            break;
         }

         if (covers(var2, var0)) {
            return true;
         }
      }

      return false;
   }

   public static synchronized void log(FLPVLogTypes.Type var0, String var1, String var2, String var3, long var4, String var6) {
      ensureLoaded();
      FLPVLogTypes.Type var7 = var0 == null ? FLPVLogTypes.Type.OTHER : var0;
      FLPVActionLog.Entry var8 = build(var7, var1, var2, var7.title, var3, var4, var6, false);
      PENDING.removeIf(var1x -> covers(var8, var1x.entry()));
      store(var8);
   }

   public static synchronized void log(FLPVLogTypes.Type var0, String var1, String var2, String var3) {
      FLPVLogTypes.Amount var4 = FLPVLogTypes.parseAmount(var0, var3);
      log(var0, var1, var2, var3, var4 == null ? 0L : var4.amount(), var4 == null ? "" : var4.currency());
   }

   public static synchronized void log(String var0, String var1, String var2, String var3) {
      ensureLoaded();
      FLPVLogTypes.Type var4 = FLPVLogTypes.classify(var0, var1, var2);
      FLPVLogTypes.Amount var5 = FLPVLogTypes.parseAmount(var4, var3, var2);
      FLPVActionLog.Entry var6 = build(var4, var0, var1, var2, var3, var5 == null ? 0L : var5.amount(), var5 == null ? "" : var5.currency(), false);
      PENDING.removeIf(var1x -> covers(var6, var1x.entry()));
      store(var6);
   }

   public static void log(String var0, String var1, String var2) {
      log(var0, var1, var2, "");
   }

   public static synchronized void logAuto(String var0, String var1, String var2, String var3, long var4, String var6, boolean var7) {
      if (var4 != 0L) {
         ensureLoaded();
         FLPVLogTypes.Type var8 = var7 ? FLPVLogTypes.Type.TREASURY_CHANGE : FLPVLogTypes.classify("", "", var2);
         if (var8 == FLPVLogTypes.Type.OTHER) {
            var8 = FLPVLogTypes.Type.WALLET_CHANGE;
         }

         String var9 = var8 != FLPVLogTypes.Type.WALLET_CHANGE && var8 != FLPVLogTypes.Type.TREASURY_CHANGE
            ? var8.title
            : var8.title + (var2 != null && !var2.isBlank() ? ": " + var2 : "");
         FLPVActionLog.Entry var10 = build(var8, var0, var1, var9, var3 != null && !var3.isBlank() ? var3 : (var2 == null ? "" : var2), var4, var6, true);
         if (!coveredByExplicit(var10)) {
            PENDING.add(new FLPVActionLog.Pending(var10, now() + 3000L, var7));
         }
      }
   }

   public static synchronized void flushAuto(boolean var0) {
      if (!PENDING.isEmpty()) {
         ensureLoaded();
         long var1 = now();
         Iterator var3 = PENDING.iterator();

         while (var3.hasNext()) {
            FLPVActionLog.Pending var4 = (FLPVActionLog.Pending)var3.next();
            if (var0 || var4.due() <= var1) {
               var3.remove();
               if (!coveredByExplicit(var4.entry())) {
                  store(located(var4.entry()));
               }
            }
         }
      }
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

   public static synchronized List<FLPVActionLog.Entry> forPlayer(String var0, int var1) {
      ensureLoaded();
      ArrayList var2 = new ArrayList();
      if (var0 != null && !var0.isBlank()) {
         String var3 = var0.toLowerCase(Locale.ROOT);
         Iterator var4 = ENTRIES.descendingIterator();

         while (var4.hasNext() && var2.size() < var1) {
            FLPVActionLog.Entry var5 = (FLPVActionLog.Entry)var4.next();
            if (var3.equalsIgnoreCase(var5.actor()) || var3.equalsIgnoreCase(var5.target())) {
               var2.add(var5);
            }
         }

         return var2;
      } else {
         return var2;
      }
   }

   public static synchronized List<FLPVActionLog.Entry> all() {
      ensureLoaded();
      ArrayList var0 = new ArrayList(ENTRIES.size());
      Iterator var1 = ENTRIES.descendingIterator();

      while (var1.hasNext()) {
         var0.add((FLPVActionLog.Entry)var1.next());
      }

      return var0;
   }

   public static synchronized List<FLPVActionLog.Entry> allForPlayer(String var0) {
      return forPlayer(var0, Integer.MAX_VALUE);
   }

   public static synchronized void resetForTests(long var0) {
      loaded = true;
      file = null;
      ENTRIES.clear();
      PENDING.clear();
      testNow = var0;
   }

   public static synchronized void setNowForTests(long var0) {
      testNow = var0;
   }

   public static synchronized int pendingAuto() {
      return PENDING.size();
   }

   public record Entry(
      long time,
      String actor,
      String target,
      String action,
      String details,
      String code,
      String category,
      long amount,
      String currency,
      String place,
      boolean auto
   ) {
      public Entry(long var1, String var3, String var4, String var5, String var6) {
         this(var1, var3, var4, var5, var6, "", "", 0L, "", "", false);
      }

      public FLPVLogTypes.Type type() {
         FLPVLogTypes.Type var1 = FLPVLogTypes.Type.byCode(this.code);
         return var1 == null ? FLPVLogTypes.Type.OTHER : var1;
      }

      public FLPVLogTypes.Cat cat() {
         return FLPVLogTypes.Cat.byCode(this.category);
      }
   }

   private record Pending(FLPVActionLog.Entry entry, long due, boolean treasury) {
   }
}
