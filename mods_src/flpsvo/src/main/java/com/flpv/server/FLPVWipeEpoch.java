package com.flpv.server;

import com.flpv.FLPV;
import com.flpv.apps.FLPVBank;
import com.flpv.apps.FLPVJson;
import com.flpv.economy.FLPVFullReset;
import com.flpv.server.admin.FLPVActionLog;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVWipeEpoch {
   static final FLPVWipeEpoch.Epoch BASELINE = new FLPVWipeEpoch.Epoch(1, 1);
   static final String FULL = "full";
   static final String STATS = "stats";
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
   private static volatile FLPVWipeEpoch.Epoch adopted;
   private static volatile boolean loaded;
   static volatile Path testFile;

   private FLPVWipeEpoch() {
   }

   static Path file() {
      Path var0 = testFile;
      return var0 != null ? var0 : FLPVJson.dir().resolve("wipe_epoch.json");
   }

   public static FLPVWipeEpoch.Epoch adopted() {
      if (!loaded) {
         load();
      }

      return adopted;
   }

   private static synchronized void load() {
      if (!loaded) {
         try {
            FLPVWipeEpoch.State var0 = read();
            adopted = var0 == null ? null : new FLPVWipeEpoch.Epoch(var0.wipeId, var0.statsSeq);
         } catch (Exception var1) {
            adopted = null;
            FLPV.LOGGER
               .error(
                  "[WipeEpoch] config/flpv/wipe_epoch.json cannot be read ({}): the statistics are synced WITHOUT the wipe of the site, nothing is reset",
                  var1.toString()
               );
         }

         loaded = true;
      }
   }

   static synchronized void resetForTests() {
      loaded = false;
      adopted = null;
   }

   public static FLPVWipeEpoch.Action decide(FLPVWipeEpoch.Epoch var0, FLPVWipeEpoch.Epoch var1) {
      if (var1 != null && var1.wipeId() >= 1 && var1.statsSeq() >= 1) {
         if (var0 == null) {
            if (var1.equals(BASELINE)) {
               return FLPVWipeEpoch.Action.ADOPT;
            }

            var0 = BASELINE;
         }

         if (var1.wipeId() > var0.wipeId()) {
            return FLPVWipeEpoch.Action.FULL_RESET;
         } else {
            return var1.wipeId() == var0.wipeId() && var1.statsSeq() > var0.statsSeq() ? FLPVWipeEpoch.Action.STATS_RESET : FLPVWipeEpoch.Action.NONE;
         }
      } else {
         return FLPVWipeEpoch.Action.NONE;
      }
   }

   static FLPVWipeEpoch.State read() throws IOException {
      Path var0 = file();
      if (!Files.exists(var0)) {
         return null;
      } else {
         FLPVWipeEpoch.State var1 = (FLPVWipeEpoch.State)GSON.fromJson(Files.readString(var0, StandardCharsets.UTF_8), FLPVWipeEpoch.State.class);
         if (var1 != null && var1.wipeId != null && var1.statsSeq != null && var1.wipeId >= 1 && var1.statsSeq >= 1) {
            if (var1.applying == null
               || var1.applying.wipeId >= 1 && var1.applying.statsSeq >= 1 && ("full".equals(var1.applying.kind) || "stats".equals(var1.applying.kind))) {
               return var1;
            } else {
               throw new IOException("invalid applying");
            }
         } else {
            throw new IOException("no valid wipeId/statsSeq");
         }
      }
   }

   static void write(FLPVWipeEpoch.State var0) throws IOException {
      Path var1 = file();
      Files.createDirectories(var1.getParent());
      var0.updatedAt = System.currentTimeMillis();
      Path var2 = var1.resolveSibling(var1.getFileName() + ".tmp");
      Files.writeString(var2, GSON.toJson(var0), StandardCharsets.UTF_8);

      try {
         Files.move(var2, var1, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
      } catch (AtomicMoveNotSupportedException var4) {
         Files.move(var2, var1, StandardCopyOption.REPLACE_EXISTING);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOW
   )
   public static void onServerStarted(ServerStartedEvent var0) {
      MinecraftServer var1 = var0.getServer();
      if (var1 != null && var1.isDedicatedServer()) {
         try {
            checkAtStart(var1);
         } catch (FLPVWipeEpoch.ResetIncomplete var3) {
            throw var3;
         } catch (Throwable var4) {
            FLPV.LOGGER.error("[WipeEpoch] the check of the wipe of the site failed: nothing was reset", var4);
         }
      }
   }

   static void checkAtStart(MinecraftServer var0) {
      FLPVWipeEpoch.State var1;
      try {
         var1 = read();
      } catch (Exception var11) {
         loaded = true;
         adopted = null;
         FLPV.LOGGER
            .error(
               "[WipeEpoch] config/flpv/wipe_epoch.json cannot be read ({}): the wipe of the site is NOT checked and nothing is reset. Fix the file: write {\"wipeId\":N,\"statsSeq\":M} of the wipe this server is in (the last '[WipeEpoch] the server is now in' line of the log). Do NOT delete it: a missing file is the baseline wipe #1.1, and a site past it resets the economy (or the statistics) again at the next start",
               var11.toString()
            );
         return;
      }

      if (var1 != null && var1.applying != null) {
         FLPV.LOGGER
            .warn(
               "[WipeEpoch] the reset to the wipe #{}.{} of the site was cut (crash or stop): it is finished now", var1.applying.wipeId, var1.applying.statsSeq
            );
         apply(var0, var1);
      }

      adopted = var1 == null ? null : new FLPVWipeEpoch.Epoch(var1.wipeId, var1.statsSeq);
      loaded = true;
      FLPVBackendClient.WipeInfo var2 = FLPVBackendClient.fetchWipe();
      FLPVWipeEpoch.Epoch var3 = adopted;
      FLPVWipeEpoch.Epoch var4 = var2 == null ? null : new FLPVWipeEpoch.Epoch(var2.id(), var2.statsSeq());
      FLPVWipeEpoch.Action var5 = decide(var3, var4);
      switch (var5) {
         case NONE:
            if (var4 == null) {
               FLPV.LOGGER
                  .info(
                     "[WipeEpoch] the wipe of the site is unknown or none is active: the server stays in {}",
                     var3 == null ? "no wipe of the site" : describe(var3)
                  );
            } else if (var3 == null || var4.wipeId() >= var3.wipeId() && (var4.wipeId() != var3.wipeId() || var4.statsSeq() >= var3.statsSeq())) {
               FLPV.LOGGER.info("[WipeEpoch] the server is in {} of the site", describe(var3));
            } else {
               FLPV.LOGGER
                  .warn(
                     "[WipeEpoch] the site reports {} which is OLDER than {} of this server (a restored database?): ignored, nothing is reset",
                     describe(var4),
                     describe(var3)
                  );
            }
            break;
         case ADOPT:
            FLPVWipeEpoch.State var12 = new FLPVWipeEpoch.State();
            var12.wipeId = var4.wipeId();
            var12.statsSeq = var4.statsSeq();
            var12.note = "adopted without a reset (first start with the wipe of the site)";

            try {
               write(var12);
               adopted = var4;
               FLPV.LOGGER.warn("[WipeEpoch] {} of the site is adopted WITHOUT a reset (no wipe_epoch.json before)", describe(var4));
               FLPVActionLog.log("Сайт", "Вайп", "принят без сброса", "вайп #" + var12.wipeId + ", статистика " + var12.statsSeq);
            } catch (IOException var10) {
               FLPV.LOGGER.error("[WipeEpoch] wipe_epoch.json cannot be written ({}): the wipe of the site is adopted at the next start", var10.toString());
            }
            break;
         case FULL_RESET:
         case STATS_RESET:
            FLPVWipeEpoch.Applying var6 = new FLPVWipeEpoch.Applying();
            var6.wipeId = var4.wipeId();
            var6.statsSeq = var4.statsSeq();
            var6.kind = var5 == FLPVWipeEpoch.Action.FULL_RESET ? "full" : "stats";
            var6.backup = "sitewipe_" + var6.wipeId + "_" + var6.statsSeq + "_" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
            var6.startedAt = System.currentTimeMillis();
            FLPVWipeEpoch.State var7 = var1;
            if (var1 == null) {
               var7 = new FLPVWipeEpoch.State();
               var7.wipeId = BASELINE.wipeId();
               var7.statsSeq = BASELINE.statsSeq();
               var7.note = "baseline (no wipe_epoch.json before)";
            }

            var7.applying = var6;

            try {
               write(var7);
            } catch (IOException var9) {
               FLPV.LOGGER
                  .error(
                     "[WipeEpoch] wipe_epoch.json cannot be written ({}): the reset to {} is NOT done, the next start tries again",
                     var9.toString(),
                     describe(var4)
                  );
               return;
            }

            FLPV.LOGGER
               .warn(
                  "[WipeEpoch] the site has {} (this server: {}): {} reset",
                  new Object[]{describe(var4), var3 == null ? describe(BASELINE) + ", no wipe_epoch.json" : describe(var3), var6.kind}
               );
            apply(var0, var7);
      }
   }

   private static String describe(FLPVWipeEpoch.Epoch var0) {
      return var0 == null ? "-" : "wipe #" + var0.wipeId() + " (statistics " + var0.statsSeq() + ")";
   }

   static void apply(MinecraftServer var0, FLPVWipeEpoch.State var1) {
      FLPVWipeEpoch.Applying var2 = var1.applying;

      try {
         if ("full".equals(var2.kind)) {
            fullReset(var0, var2);
         } else {
            statsReset(var0, var2);
         }

         FLPVBank.flush();
         FLPVJson.flushForTests();
      } catch (Throwable var5) {
         FLPV.LOGGER.error("[WipeEpoch] the reset to the wipe #{}.{} failed", new Object[]{var2.wipeId, var2.statsSeq, var5});
         throw new FLPVWipeEpoch.ResetIncomplete(
            "[FLPV] Сброс под вайп сайта #"
               + var2.wipeId
               + " не завершён ("
               + var5
               + "). Сервер не запущен, чтобы не работать на наполовину сброшенных данных. Устраните причину и запустите снова: сброс продолжится сам. Отказаться от сброса: уберите поле applying из config/flpv/wipe_epoch.json (копии: config/flpv/backup/fullreset_* и config/flpv/backup/"
               + var2.backup
               + ").",
            var5
         );
      }

      var1.wipeId = var2.wipeId;
      var1.statsSeq = var2.statsSeq;
      var1.applying = null;
      var1.note = ("full".equals(var2.kind) ? "full reset" : "statistics reset") + " done";

      try {
         write(var1);
      } catch (IOException var4) {
         throw new FLPVWipeEpoch.ResetIncomplete(
            "[FLPV] Сброс под вайп сайта #"
               + var2.wipeId
               + " выполнен, но config/flpv/wipe_epoch.json не записался ("
               + var4
               + "). Сервер не запущен: освободите диск/права и запустите снова (сброс повторится до входа игроков, это безопасно).",
            var4
         );
      }

      adopted = new FLPVWipeEpoch.Epoch(var2.wipeId, var2.statsSeq);
      loaded = true;
      FLPV.LOGGER.warn("[WipeEpoch] the server is now in {}", describe(adopted));
   }

   private static void fullReset(MinecraftServer var0, FLPVWipeEpoch.Applying var1) throws IOException {
      String var2 = "Сайт: вайп #" + var1.wipeId;
      long var3 = System.currentTimeMillis();
      byte var5 = 0;
      long var6 = System.currentTimeMillis();
      String var8 = FLPVFullReset.reset(var0, var2, true);
      long var9 = System.currentTimeMillis();
      int var11 = resetLevels();
      FLPVStats.reset();
      FLPVWipe.Snapshot var12 = FLPVWipe.snapshot();
      int var13 = (int)Math.max(1L, Math.min(365L, (var12.endMs() - var12.startMs()) / 86400000L));
      FLPVWipe.start(var13, System.currentTimeMillis());
      long var14 = System.currentTimeMillis();
      FLPV.LOGGER
         .warn(
            "[WipeEpoch] full reset #{}: gun skins {} ms, economy and profiles {} ms, XP levels and the rest {} ms",
            new Object[]{var1.wipeId, var6 - var3, var9 - var6, var14 - var9}
         );
      FLPVActionLog.log(
         var2, "Экономика", "вайп сайта", var8 + " XP-уровни: " + var11 + "; скины оружия оставлены (" + var5 + "); вайп игры начат на " + var13 + " дн."
      );
   }

   private static void statsReset(MinecraftServer var0, FLPVWipeEpoch.Applying var1) {
      long var2 = System.currentTimeMillis();
      FLPVStats.reset();
      if (var0 != null) {
         for (ServerPlayer var5 : var0.getPlayerList().getPlayers()) {
            FLPVServerEvents.PLAYTIME_TICKS.put(var5.getUUID(), 0);
         }
      }

      int var10 = resetLevels();
      long var11 = System.currentTimeMillis();
      int var7 = FLPVUserDataManager.wipeStats();
      long var8 = System.currentTimeMillis();
      FLPV.LOGGER
         .warn("[WipeEpoch] statistics reset #{}.{}: XP levels {} ms, profiles {} ms", new Object[]{var1.wipeId, var1.statsSeq, var11 - var2, var8 - var11});
      FLPVActionLog.log(
         "Сайт: вайп #" + var1.wipeId, "Статистика", "сброс статистики", "период " + var1.statsSeq + "; профилей: " + var7 + "; XP-уровни: " + var10
      );
   }

   private static int resetLevels() {
      return FLPVLevels.resetAllPersistentLevelXp();
   }

   public static enum Action {
      NONE,
      ADOPT,
      FULL_RESET,
      STATS_RESET;
   }

   static final class Applying {
      int wipeId;
      int statsSeq;
      String kind;
      String backup;
      long startedAt;
   }

   public record Epoch(int wipeId, int statsSeq) {
   }

   static final class ResetIncomplete extends IllegalStateException {
      ResetIncomplete(String var1, Throwable var2) {
         super(var1, var2);
      }
   }

   static final class State {
      Integer wipeId;
      Integer statsSeq;
      FLPVWipeEpoch.Applying applying;
      long updatedAt;
      String note = "";
   }
}
