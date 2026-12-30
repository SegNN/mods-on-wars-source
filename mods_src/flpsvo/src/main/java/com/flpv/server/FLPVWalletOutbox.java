package com.flpv.server;

import com.flpv.FLPV;
import com.flpv.apps.FLPVJson;
import com.flpv.server.admin.FLPVSuspicion;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class FLPVWalletOutbox {
   private static FLPVWalletOutbox.Config config = new FLPVWalletOutbox.Config();
   private static FLPVWalletOutbox.State state = new FLPVWalletOutbox.State();
   private static boolean loaded;
   private static FLPVWalletOutbox.Transport transport = FLPVBackendClient::postWalletOp;
   private static long testNow = -1L;
   private static ScheduledExecutorService worker;
   private static volatile MinecraftServer server;
   private static final Map<String, long[]> HELD = new ConcurrentHashMap<>();
   private static final Map<String, Long> ACTIVITY = new ConcurrentHashMap<>();
   private static final ThreadLocal<String> REASON = new ThreadLocal<>();
   private static long lastAlert;

   private FLPVWalletOutbox() {
   }

   private static Path configFile() {
      return FLPVJson.dir().resolve("wallet.json");
   }

   private static Path stateFile() {
      return FLPVJson.dir().resolve("wallet_outbox.json");
   }

   private static long now() {
      return testNow >= 0L ? testNow : System.currentTimeMillis();
   }

   private static synchronized void ensureLoaded() {
      if (!loaded) {
         loaded = true;
         FLPVWalletOutbox.Config var0 = FLPVJson.read(configFile(), FLPVWalletOutbox.Config.class);
         if (var0 != null) {
            config = var0;
         } else {
            FLPVJson.write(configFile(), config, true);
         }

         FLPVWalletOutbox.State var1 = FLPVJson.read(stateFile(), FLPVWalletOutbox.State.class);
         if (var1 != null) {
            state = var1;
            if (state.ops == null) {
               state.ops = new ArrayList<>();
            }

            if (state.rejected == null) {
               state.rejected = new ArrayList<>();
            }

            if (state.base == null) {
               state.base = new HashMap<>();
            }
         }
      }
   }

   private static void save() {
      FLPVJson.write(stateFile(), state, false);
   }

   public static synchronized FLPVWalletOutbox.Config config() {
      ensureLoaded();
      return config;
   }

   public static boolean enabled() {
      return config().enabled;
   }

   public static boolean dollarsOn() {
      FLPVWalletOutbox.Config var0 = config();
      return var0.enabled && var0.dollars;
   }

   public static FLPVWalletOutbox.Scope reason(String var0) {
      String var1 = REASON.get();
      REASON.set(var0);
      return () -> {
         if (var1 == null) {
            REASON.remove();
         } else {
            REASON.set(var1);
         }
      };
   }

   public static void setHeld(String var0, long var1, long var3) {
      if (var0 != null) {
         HELD.put(var0.toLowerCase(Locale.ROOT), new long[]{var1, var3});
      }
   }

   public static long[] held(String var0) {
      long[] var1 = var0 == null ? null : HELD.get(var0.toLowerCase(Locale.ROOT));
      return var1 == null ? new long[]{0L, 0L} : var1;
   }

   public static void note(String var0, FLPVUserDataManager.UserData var1) {
      if (var0 != null && var1 != null && enabled()) {
         long[] var2 = held(var0);
         note(var0, var1.coins + var2[0], var1.dollars + var2[1]);
      }
   }

   public static synchronized void note(String var0, long var1, long var3) {
      ensureLoaded();
      if (config.enabled && var0 != null) {
         String var5 = var0.toLowerCase(Locale.ROOT);
         long[] var6 = state.base.get(var5);
         boolean var7 = config.dollars;
         if (var6 == null) {
            state.base.put(var5, new long[]{var1, var3});
            save();
         } else {
            long var8 = var1 - var6[0];
            long var10 = var7 ? var3 - var6[1] : 0L;
            var6[0] = var1;
            var6[1] = var3;
            if (var8 != 0L || var10 != 0L) {
               long var12 = now();
               String var14 = REASON.get() == null ? "game" : REASON.get();
               FLPVWalletOutbox.Op var15 = null;

               for (int var16 = state.ops.size() - 1; var16 >= 0; var16--) {
                  if (state.ops.get(var16).nickname.equalsIgnoreCase(var0)) {
                     var15 = state.ops.get(var16);
                     break;
                  }
               }

               if (var15 != null && var15.attempts == 0 && var12 - var15.createdAt < config.coalesceSeconds * 1000L && var15.reason.equals(var14)) {
                  var15.coins += var8;
                  var15.dollars += var10;
                  if (var15.coins == 0L && var15.dollars == 0L) {
                     state.ops.remove(var15);
                  }
               } else {
                  FLPVWalletOutbox.Op var17 = new FLPVWalletOutbox.Op();
                  var17.opId = UUID.randomUUID().toString();
                  var17.nickname = var0;
                  var17.coins = var8;
                  var17.dollars = var10;
                  var17.reason = var14;
                  var17.createdAt = var12;
                  var17.nextAt = var12;
                  state.ops.add(var17);
               }

               save();
            }
         }
      }
   }

   public static synchronized void rebase(String var0, FLPVUserDataManager.UserData var1) {
      ensureLoaded();
      if (var0 != null && var1 != null) {
         long[] var2 = held(var0);
         state.base.put(var0.toLowerCase(Locale.ROOT), new long[]{var1.coins + var2[0], var1.dollars + var2[1]});
         save();
      }
   }

   public static synchronized long[] pending(String var0) {
      ensureLoaded();
      long var1 = 0L;
      long var3 = 0L;
      if (var0 != null) {
         for (FLPVWalletOutbox.Op var6 : state.ops) {
            if (var6.nickname.equalsIgnoreCase(var0)) {
               var1 += var6.coins;
               var3 += var6.dollars;
            }
         }
      }

      return new long[]{var1, var3};
   }

   public static synchronized int queued() {
      ensureLoaded();
      return state.ops.size();
   }

   public static synchronized List<FLPVWalletOutbox.Op> rejected() {
      ensureLoaded();
      return new ArrayList<>(state.rejected);
   }

   public static boolean touchedSince(String var0, long var1) {
      Long var3 = var0 == null ? null : ACTIVITY.get(var0.toLowerCase(Locale.ROOT));
      return var3 != null && var3 >= var1;
   }

   public static synchronized boolean applyRemote(String var0, FLPVUserDataManager.UserData var1, long var2, long var4, long var6) {
      ensureLoaded();
      if (!config.enabled || var0 == null || var1 == null) {
         return false;
      } else if (touchedSince(var0, var6)) {
         return false;
      } else {
         long[] var8 = pending(var0);
         long[] var9 = held(var0);
         long var10 = var2 + var8[0] - var9[0];
         var1.coins = (int)Math.max(0L, Math.min(2147483647L, var10));
         if (config.dollars) {
            long var12 = var4 + var8[1] - var9[1];
            var1.dollars = (int)Math.max(0L, Math.min(2147483647L, var12));
         }

         state.base.put(var0.toLowerCase(Locale.ROOT), new long[]{var1.coins + var9[0], var1.dollars + var9[1]});
         save();
         return true;
      }
   }

   public static void start(MinecraftServer var0) {
      server = var0;
      ensureLoaded();
      FLPVBackendClient.validateConfig();
      if (config.enabled) {
         if (worker != null) {
            worker.shutdownNow();
         }

         worker = Executors.newSingleThreadScheduledExecutor(var0x -> {
            Thread var1 = new Thread(var0x, "flpv-wallet-outbox");
            var1.setDaemon(true);
            return var1;
         });
         worker.scheduleWithFixedDelay(() -> {
            try {
               process();
            } catch (Throwable var1) {
               FLPV.LOGGER.error("[Wallet] the sender failed: {}", var1.toString());
            }
         }, 1L, 1L, TimeUnit.SECONDS);
         FLPV.LOGGER.info("[Wallet] wallet operations are ON: {} queued", queued());
      }
   }

   public static void stop() {
      if (worker != null) {
         worker.shutdownNow();
      }

      worker = null;
      synchronized (FLPVWalletOutbox.class) {
         if (loaded) {
            save();
         }
      }
   }

   public static void process() {
      ArrayList<FLPVWalletOutbox.Op> var0 = new ArrayList<>();
      synchronized (FLPVWalletOutbox.class) {
         ensureLoaded();
         long var2 = now();

         for (FLPVWalletOutbox.Op var5 : state.ops) {
            if (var5.nextAt <= var2) {
               var0.add(var5);
            }
         }
      }

      for (FLPVWalletOutbox.Op var9 : var0) {
         if (FLPVUserDataManager.flush(var9.nickname)) {
            send(var9);
         }
      }
   }

   private static void send(FLPVWalletOutbox.Op var0) {
      String var1 = var0.nickname.toLowerCase(Locale.ROOT);
      ACTIVITY.put(var1, now());
      synchronized (FLPVWalletOutbox.class) {
         var0.attempts++;
         save();
      }

      FLPVBackendClient.Reply var2 = transport.send(var0.opId, var0.nickname, var0.coins, var0.dollars, var0.reason);
      ACTIVITY.put(var1, now());
      synchronized (FLPVWalletOutbox.class) {
         if (var2.code() == 200 && accepted(var2.body())) {
            state.ops.remove(var0);
            save();
         } else if (var2.code() != 409 && var2.code() != 400 && var2.code() != 422 && var2.code() != 200) {
            var0.lastError = var2.code() == 0 ? var2.error() : "HTTP " + var2.code();
            long var4 = Math.min((long)config.maxBackoffSeconds, 1L << Math.min(var0.attempts - 1, 12));
            var0.nextAt = now() + var4 * 1000L;
            save();
            if (var2.code() != 404 && var2.code() != 405) {
               if (var2.code() != 403) {
                  FLPV.LOGGER.warn("[Wallet] op {} of {} will be repeated in {} s: {}", new Object[]{var0.opId, var0.nickname, var4, var0.lastError});
               }
            } else if (var0.attempts <= 1) {
               FLPV.LOGGER
                  .error(
                     "[Wallet] the site has no route POST /api/game/wallet/op (HTTP {}): the operations wait in the queue ({}). Switch it off in wallet.json or update the site.",
                     var2.code(),
                     queued()
                  );
               alert("Сайт не знает маршрут wallet/op (HTTP " + var2.code() + "): операции ждут в очереди");
            }
         } else {
            state.ops.remove(var0);
            var0.lastError = "HTTP " + var2.code() + " " + var2.body();
            state.rejected.add(var0);

            while (state.rejected.size() > 200) {
               state.rejected.remove(0);
            }

            save();
            FLPV.LOGGER
               .error(
                  "[Wallet] the site REFUSED {} coins / {} dollars of {} ({}, op {}): HTTP {} {}",
                  new Object[]{var0.coins, var0.dollars, var0.nickname, var0.reason, var0.opId, var2.code(), var2.body()}
               );
            alert("Сайт отклонил операцию " + var0.nickname + ": " + var0.coins + " FP / " + var0.dollars + " $ (" + var0.reason + ")");
            FLPVSuspicion.report(var0.nickname, "кошелёк", "сайт отклонил операцию", var0.coins + " FP / " + var0.dollars + " $ (" + var0.reason + ")");
            resync(var0.nickname);
         }
      }
   }

   private static boolean accepted(String var0) {
      try {
         JsonObject var1 = JsonParser.parseString(var0).getAsJsonObject();
         return var1.has("success") && var1.get("success").getAsBoolean();
      } catch (Exception var2) {
         return false;
      }
   }

   static void onForbidden(String var0, int var1, String var2) {
      FLPV.LOGGER.error("[Wallet] HTTP {} from {}: {}", new Object[]{var1, var0, var2 == null ? "" : var2.substring(0, Math.min(var2.length(), 300))});
      alert("Сайт ответил 403 на " + var0 + ": деньги ждут в очереди (" + queued() + ")");
   }

   private static void alert(String var0) {
      long var1 = System.currentTimeMillis();
      if (var1 - lastAlert >= 600000L) {
         lastAlert = var1;
         MinecraftServer var3 = server;
         if (var3 != null) {
            var3.execute(() -> {
               for (ServerPlayer var3x : var3.getPlayerList().getPlayers()) {
                  if (var3x.hasPermissions(2)) {
                     var3x.sendSystemMessage(Component.literal("§c[Кошелёк] " + var0));
                  }
               }
            });
         }
      }
   }

   private static void resync(String var0) {
      MinecraftServer var1 = server;
      if (var1 != null) {
         var1.execute(() -> {
            ServerPlayer var2 = var1.getPlayerList().getPlayerByName(var0);
            if (var2 != null) {
               FLPVUserDataManager.refreshCoinsFromProfileApi(var2, true);
            }
         });
      }
   }

   public static synchronized void resetForTests(FLPVWalletOutbox.Transport var0, FLPVWalletOutbox.Config var1) {
      loaded = true;
      state = new FLPVWalletOutbox.State();
      config = var1 == null ? new FLPVWalletOutbox.Config() : var1;
      transport = var0 == null ? FLPVBackendClient::postWalletOp : var0;
      testNow = -1L;
      HELD.clear();
      ACTIVITY.clear();
      lastAlert = System.currentTimeMillis();
   }

   public static synchronized void setNowForTests(long var0) {
      testNow = var0;
   }

   public static synchronized void reloadForTests() {
      FLPVJson.flushForTests();
      FLPVWalletOutbox.State var0 = FLPVJson.read(stateFile(), FLPVWalletOutbox.State.class);
      state = var0 == null ? new FLPVWalletOutbox.State() : var0;
      if (state.ops == null) {
         state.ops = new ArrayList<>();
      }

      if (state.rejected == null) {
         state.rejected = new ArrayList<>();
      }

      if (state.base == null) {
         state.base = new HashMap<>();
      }
   }

   public static final class Config {
      public boolean enabled = false;
      public boolean dollars = false;
      public int coalesceSeconds = 5;
      public int maxBackoffSeconds = 300;
   }

   public static final class Op {
      public String opId;
      public String nickname;
      public long coins;
      public long dollars;
      public String reason = "game";
      public long createdAt;
      public int attempts;
      public long nextAt;
      public String lastError = "";
   }

   public interface Scope extends AutoCloseable {
      @Override
      void close();
   }

   private static final class State {
      List<FLPVWalletOutbox.Op> ops = new ArrayList<>();
      List<FLPVWalletOutbox.Op> rejected = new ArrayList<>();
      Map<String, long[]> base = new HashMap<>();
   }

   public interface Transport {
      FLPVBackendClient.Reply send(String var1, String var2, long var3, long var5, String var7);
   }
}
