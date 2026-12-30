package com.flpv.pvp;

import com.flpv.FLPV;
import com.flpv.apps.FLPVBank;
import com.flpv.apps.FLPVJson;
import com.flpv.kpz.FLPVKpz;
import com.flpv.org.FLPVOrgs;
import com.flpv.server.FLPVBackendClient;
import com.flpv.server.FLPVLevels;
import com.flpv.server.FLPVUserDataManager;
import com.flpv.server.FLPVWalletOutbox;
import com.flpv.server.admin.FLPVActionLog;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.random.RandomGenerator;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVPvp {
   public static final String WAITING = "WAITING";
   public static final String COUNTDOWN = "COUNTDOWN";
   public static final String SPIN = "SPIN";
   public static final String RESULT = "RESULT";
   private static final int HISTORY_CAP = 40;
   private static FLPVPvp.Config config = new FLPVPvp.Config();
   private static FLPVPvp.Data data = new FLPVPvp.Data();
   private static boolean loaded;
   private static boolean dirty;
   private static long lastSave;
   private static long testNow = -1L;
   private static RandomGenerator random = new SecureRandom();
   private static int tickCounter;
   private static final Map<UUID, Long> LAST_OP = new HashMap<>();
   private static final long OP_PAUSE_MS = 400L;
   public static final String DENIED = "Нельзя заходить в PVP battle: повысьтесь до рядового.";
   private static final Map<String, String> WHY = new HashMap<>();
   private static final Map<UUID, ArrayDeque<Long>> RECENT = new HashMap<>();

   private FLPVPvp() {
   }

   private static Path configFile() {
      return FLPVJson.dir().resolve("pvp.json");
   }

   private static Path dataFile() {
      return FLPVJson.dir().resolve("pvp_data.json");
   }

   public static long now() {
      return testNow >= 0L ? testNow : System.currentTimeMillis();
   }

   public static void setNowForTests(long var0) {
      testNow = var0;
   }

   public static void setRandomForTests(RandomGenerator var0) {
      random = (RandomGenerator)(var0 == null ? new SecureRandom() : var0);
   }

   public static synchronized FLPVPvp.Config config() {
      ensureLoaded();
      return config;
   }

   private static synchronized void ensureLoaded() {
      if (!loaded) {
         loaded = true;
         FLPVPvp.Config var0 = FLPVJson.read(configFile(), FLPVPvp.Config.class);
         if (var0 != null) {
            config = var0;
         } else {
            FLPVJson.write(configFile(), config, true);
         }

         normalizeConfig();
         FLPVPvp.Data var1 = FLPVJson.read(dataFile(), FLPVPvp.Data.class);
         if (var1 != null) {
            data = var1;
            if (data.accounts == null) {
               data.accounts = new HashMap<>();
            }

            if (data.dollars == null) {
               data.dollars = new FLPVPvp.Table();
            }

            if (data.coins == null) {
               data.coins = new FLPVPvp.Table();
            }

            if (data.history == null) {
               data.history = new ArrayList<>();
            }

            data.dollars.fp = false;
            data.coins.fp = true;
            loadHeld();

            for (FLPVPvp.Table var5 : new FLPVPvp.Table[]{data.dollars, data.coins}) {
               recover(var5);
            }

            dirty = true;
            flush();
         }

         data.dollars.fp = false;
         data.coins.fp = true;
      }
   }

   private static void normalizeConfig() {
      config.minStake = Math.max(1L, config.minStake);
      config.maxStake = Math.max(config.minStake, config.maxStake);
      config.minStakeFp = Math.max(1L, config.minStakeFp);
      config.maxStakeFp = Math.max(config.minStakeFp, config.maxStakeFp);
      config.rakePercent = Math.max(0, Math.min(50, config.rakePercent));
      config.rakePercentFp = Math.max(0, Math.min(50, config.rakePercentFp));
      config.countdownSeconds = Math.max(5, config.countdownSeconds);
      config.spinSeconds = Math.max(3, config.spinSeconds);
      config.resultSeconds = Math.max(2, config.resultSeconds);
      config.refundMinutes = Math.max(1, config.refundMinutes);
      config.maxPlayers = Math.max(2, Math.min(60, config.maxPlayers));
      config.lockSeconds = Math.max(0, Math.min(config.countdownSeconds - 1, config.lockSeconds));
      config.botIntervalMinutes = Math.max(1, Math.min(1440, config.botIntervalMinutes));
      config.botMin = Math.max(2, Math.min(8, config.botMin));
      config.botMax = Math.max(config.botMin, Math.min(8, config.botMax));
      config.botStakeMin = Math.max(config.minStake, config.botStakeMin);
      config.botStakeMax = Math.max(config.botStakeMin, Math.min(config.maxStake, config.botStakeMax));
      if (config.balanceCap < 1000000L) {
         config.balanceCap = 4000000000000L;
      }
   }

   private static void recover(FLPVPvp.Table var0) {
      if (!"SPIN".equals(var0.state) && !"RESULT".equals(var0.state)) {
         refundAll(var0, "перезапуск сервера");
      } else if (var0.winner >= 0 && var0.winner < var0.entries.size() && !var0.entries.isEmpty()) {
         if ("SPIN".equals(var0.state)) {
            settle(var0);
         }

         reset(var0);
      } else {
         refundAll(var0, "перезапуск сервера");
      }
   }

   public static synchronized void flush() {
      if (dirty) {
         dirty = false;
         lastSave = now();
         FLPVJson.write(dataFile(), data, false);
         mirrorHeld();
      }
   }

   private static void mirrorHeld() {
      if (data != null && data.accounts != null) {
         for (FLPVPvp.Account var1 : data.accounts.values()) {
            if (var1.name != null && !var1.name.isEmpty()) {
               long[] var2 = FLPVWalletOutbox.held(var1.name);
               if (var2[0] != var1.balanceFp || var2[1] != var1.balance) {
                  FLPVWalletOutbox.setHeld(var1.name, var1.balanceFp, var1.balance);
                  FLPVUserDataManager.UserData var3 = FLPVUserDataManager.cachedUserData(var1.name);
                  if (var3 != null) {
                     try (FLPVWalletOutbox.Scope var4 = FLPVWalletOutbox.reason("pvp")) {
                        FLPVWalletOutbox.note(var1.name, var3);
                     }
                  }
               }
            }
         }
      }
   }

   private static void loadHeld() {
      if (data != null && data.accounts != null) {
         for (FLPVPvp.Account var1 : data.accounts.values()) {
            if (var1.name != null && !var1.name.isEmpty()) {
               FLPVWalletOutbox.setHeld(var1.name, var1.balanceFp, var1.balance);
            }
         }
      }
   }

   private static void touch() {
      dirty = true;
   }

   public static synchronized void testRecoverNow() {
      ensureLoaded();

      for (FLPVPvp.Table var3 : new FLPVPvp.Table[]{data.dollars, data.coins}) {
         recover(var3);
      }

      touch();
      flush();
   }

   public static synchronized void resetForTests() {
      loaded = true;
      config = new FLPVPvp.Config();
      data = new FLPVPvp.Data();
      data.dollars.fp = false;
      data.coins.fp = true;
      LAST_OP.clear();
      testNow = -1L;
      random = new SecureRandom();
      dirty = true;
      flush();
   }

   private static FLPVPvp.Account account(UUID var0, String var1) {
      FLPVPvp.Account var2 = data.accounts.computeIfAbsent(var0.toString(), var0x -> new FLPVPvp.Account());
      if (var1 != null && !var1.isBlank()) {
         var2.name = var1;
      }

      return var2;
   }

   public static synchronized FLPVPvp.Account accountOf(UUID var0) {
      ensureLoaded();
      return data.accounts.get(var0.toString());
   }

   public static synchronized FLPVPvp.Table table(boolean var0) {
      ensureLoaded();
      return var0 ? data.coins : data.dollars;
   }

   public static synchronized long houseDollars() {
      ensureLoaded();
      return data.houseDollars;
   }

   public static synchronized long houseFp() {
      ensureLoaded();
      return data.houseFp;
   }

   public static synchronized List<FLPVPvp.Result> history(boolean var0, int var1) {
      ensureLoaded();
      ArrayList var2 = new ArrayList();

      for (int var3 = data.history.size() - 1; var3 >= 0 && var2.size() < var1; var3--) {
         if (data.history.get(var3).fp == var0) {
            var2.add(data.history.get(var3));
         }
      }

      return var2;
   }

   public static synchronized FLPVPvp.Result top(boolean var0) {
      ensureLoaded();
      return var0 ? data.topFp : data.top;
   }

   public static synchronized long[] totals() {
      ensureLoaded();
      long var0 = data.houseDollars;
      long var2 = data.houseFp;

      for (FLPVPvp.Account var5 : data.accounts.values()) {
         var0 += var5.balance + var5.bonus;
         var2 += var5.balanceFp;
      }

      if (!"RESULT".equals(data.dollars.state)) {
         for (FLPVPvp.Entry var8 : data.dollars.entries) {
            if (!var8.bot) {
               var0 += var8.amount;
            }
         }
      }

      if (!"RESULT".equals(data.coins.state)) {
         for (FLPVPvp.Entry var9 : data.coins.entries) {
            if (!var9.bot) {
               var2 += var9.amount;
            }
         }
      }

      return new long[]{var0, var2};
   }

   private static String guard(ServerPlayer var0) {
      long var1 = now();
      Long var3 = LAST_OP.get(var0.getUUID());
      if (var3 != null && var1 - var3 < 400L) {
         return "Не так быстро.";
      } else {
         LAST_OP.put(var0.getUUID(), var1);
         return FLPVUserDataManager.isProfileSyncPending(var0.getGameProfile().getName()) ? "Профиль ещё загружается, подождите несколько секунд." : null;
      }
   }

   private static void syncWallet(ServerPlayer var0, FLPVUserDataManager.UserData var1) {
      FLPVUserDataManager.saveUserData(var0.getGameProfile().getName(), var1);
      FLPVUserDataManager.triggerSync(var0);

      try {
         FLPVBackendClient.syncUserDataAsync(var0.getGameProfile().getName(), var1);
      } catch (Throwable var3) {
         FLPV.LOGGER.warn("PvP: backend sync failed: {}", var3.toString());
      }
   }

   public static boolean allowed(ServerPlayer var0) {
      return var0.hasPermissions(2) || FLPVOrgs.noRank(var0.getUUID()) || FLPVLevels.getRankLevel(var0.getUUID()) >= 1;
   }

   private static void payOut(MinecraftServer var0) {
      for (ServerPlayer var2 : var0.getPlayerList().getPlayers()) {
         synchronized (FLPVPvp.class) {
            FLPVPvp.Account var4 = data.accounts.get(var2.getUUID().toString());
            if (var4 != null && (var4.balance > 0L || var4.balanceFp > 0L)) {
               String var5 = var2.getGameProfile().getName();
               if (!FLPVUserDataManager.isProfileSyncPending(var5)) {
                  FLPVUserDataManager.UserData var6 = FLPVUserDataManager.getUserData(var2.getUUID(), var5);
                  if (var6 != null) {
                     long var7 = Math.max(0L, Math.min(var4.balance, 2147483647L - var6.dollars));
                     long var9 = Math.max(0L, Math.min(var4.balanceFp, 2147483647L - var6.coins));
                     if (var7 != 0L || var9 != 0L) {
                        String var11 = WHY.remove(var4.name);
                        if (var11 == null) {
                           var11 = "PvP: деньги с баланса приложения";
                        }

                        var4.balance -= var7;
                        var4.balanceFp -= var9;
                        if (var7 > 0L) {
                           FLPVBank.note(var5, var11);
                        }

                        var6.dollars += (int)var7;
                        var6.coins += (int)var9;
                        FLPVWalletOutbox.setHeld(var5, var4.balanceFp, var4.balance);
                        touch();
                        syncWallet(var2, var6);
                        flush();
                        FLPVActionLog.log(
                           var5, var5, var11, (var7 > 0L ? var7 + " $" : "") + (var7 > 0L && var9 > 0L ? ", " : "") + (var9 > 0L ? var9 + " FP" : "")
                        );
                     }
                  }
               }
            }
         }
      }
   }

   public static synchronized long addBonus(UUID var0, String var1, long var2) {
      ensureLoaded();
      FLPVPvp.Account var4 = account(var0, var1);
      if (var2 > 0L) {
         var4.bonus = Math.min(config.balanceCap, var4.bonus + var2);
      }

      touch();
      flush();
      return var4.bonus;
   }

   public static synchronized long bonusOf(UUID var0) {
      ensureLoaded();
      FLPVPvp.Account var1 = data.accounts.get(var0.toString());
      return var1 == null ? 0L : var1.bonus;
   }

   private static int distinct(FLPVPvp.Table var0) {
      return var0.entries.size();
   }

   private static long potOf(FLPVPvp.Table var0) {
      long var1 = 0L;

      for (FLPVPvp.Entry var4 : var0.entries) {
         var1 += var4.amount;
      }

      return var1;
   }

   public static String stake(ServerPlayer var0, boolean var1, long var2) {
      return stake(var0, var1, var2, -1L, 0L);
   }

   public static String stake(ServerPlayer var0, boolean var1, long var2, long var4, long var6) {
      ensureLoaded();
      if (!allowed(var0)) {
         return "Нельзя заходить в PVP battle: повысьтесь до рядового.";
      } else if (!FLPVKpz.isCuffed(var0.getUUID()) && !FLPVKpz.isJailed(var0.getUUID())) {
         synchronized (FLPVPvp.class) {
            if (var4 >= 0L && var4 != table(var1).id) {
               return "Раунд уже изменился: смотрите на текущее колесо и поставьте снова.";
            }

            if (var6 != 0L) {
               ArrayDeque var9 = RECENT.computeIfAbsent(var0.getUUID(), var0x -> new ArrayDeque<>());
               if (var9.contains(var6)) {
                  return "Этот запрос уже обработан.";
               }

               var9.addLast(var6);

               while (var9.size() > 32) {
                  var9.removeFirst();
               }
            }
         }

         String var38 = guard(var0);
         if (var38 != null) {
            return var38;
         } else {
            String var39 = var0.getGameProfile().getName();
            synchronized (FLPVPvp.class) {
               FLPVPvp.Table var11 = table(var1);
               long var12 = var1 ? config.minStakeFp : config.minStake;
               long var14 = var1 ? config.maxStakeFp : config.maxStake;
               if (var2 < var12) {
                  return "Минимальная ставка: " + var12 + (var1 ? " FP." : " $.");
               }

               if (var2 > var14) {
                  return "Максимальная ставка: " + var14 + (var1 ? " FP." : " $.");
               }

               long var16 = now();
               if (!"WAITING".equals(var11.state) && !"COUNTDOWN".equals(var11.state)) {
                  return "Ставки закрыты: колесо уже крутится.";
               }

               if ("COUNTDOWN".equals(var11.state) && var16 >= var11.stateSince + (config.countdownSeconds - config.lockSeconds) * 1000L) {
                  return "Ставки закрыты: колесо сейчас закрутится.";
               }

               FLPVPvp.Account var18 = account(var0.getUUID(), var39);
               FLPVUserDataManager.UserData var19 = FLPVUserDataManager.getUserData(var0.getUUID(), var39);
               if (var19 == null) {
                  return "Ошибка профиля, попробуйте позже.";
               }

               long var20 = var1 ? var18.balanceFp : var18.balance;
               long var22 = var1 ? 0L : Math.max(0L, var18.bonus);
               long var24 = (var1 ? var19.coins : var19.dollars) + var20 + var22;
               if (var24 < var2) {
                  return "Не хватает денег: на счету " + var24 + (var1 ? " FP." : " $.");
               }

               long var26 = Math.min(var22, var2);
               long var28 = Math.min(var20, var2 - var26);
               long var30 = var2 - var26 - var28;
               if (var1 && var30 > 0L) {
                  String var32 = FLPVUserDataManager.coinSpendRefusal(var0, var19);
                  if (var32 != null) {
                     return var32;
                  }
               }

               FLPVPvp.Entry var40 = null;

               for (FLPVPvp.Entry var34 : var11.entries) {
                  if (var34.uuid.equals(var0.getUUID().toString())) {
                     var40 = var34;
                  }
               }

               if (var40 == null && var11.entries.size() >= config.maxPlayers) {
                  return "За колесом нет мест.";
               }

               if ((var40 == null ? 0L : var40.amount) + var2 > var14) {
                  return "Больше " + var14 + (var1 ? " FP" : " $") + " на колесо поставить нельзя.";
               }

               if (var40 == null) {
                  var40 = new FLPVPvp.Entry();
                  var40.uuid = var0.getUUID().toString();
                  var40.name = var39;
                  var11.entries.add(var40);
               }

               var40.name = var39;
               var40.amount += var2;
               if (var1) {
                  var18.balanceFp -= var28;
                  var19.coins -= (int)var30;
               } else {
                  var18.bonus -= var26;
                  var40.bonus += var26;
                  var18.balance -= var28;
                  if (var30 > 0L) {
                     FLPVBank.note(var39, "PvP: ставка");
                  }

                  var19.dollars -= (int)var30;
               }

               if (var11.firstStakeAt == 0L) {
                  var11.firstStakeAt = var16;
               }

               if ("WAITING".equals(var11.state) && distinct(var11) >= 2) {
                  var11.state = "COUNTDOWN";
                  var11.stateSince = var16;
               }

               touch();
               if (var30 > 0L) {
                  FLPVWalletOutbox.setHeld(var39, var18.balanceFp, var18.balance);
                  syncWallet(var0, var19);
               }

               flush();
            }

            FLPVActionLog.log(var39, var39, "PvP: ставка", var2 + (var1 ? " FP" : " $"));
            return null;
         }
      } else {
         return "Задержанный (в наручниках или в КПЗ) не распоряжается деньгами.";
      }
   }

   public static synchronized boolean botStake(String var0, long var1) {
      ensureLoaded();
      if (config.botsEnabled && var0 != null && !var0.isBlank() && var1 >= config.minStake && var1 <= config.maxStake) {
         FLPVPvp.Table var3 = data.dollars;
         long var4 = now();
         if (!"WAITING".equals(var3.state) && !"COUNTDOWN".equals(var3.state)) {
            return false;
         } else if ("COUNTDOWN".equals(var3.state) && var4 >= var3.stateSince + (config.countdownSeconds - config.lockSeconds) * 1000L) {
            return false;
         } else if (var3.entries.size() >= config.maxPlayers) {
            return false;
         } else {
            for (FLPVPvp.Entry var7 : var3.entries) {
               if (!var7.bot || var7.name.equalsIgnoreCase(var0)) {
                  return false;
               }
            }

            FLPVPvp.Entry var8 = new FLPVPvp.Entry();
            var8.uuid = UUID.nameUUIDFromBytes(("pvp-bot:" + var0.toLowerCase(Locale.ROOT)).getBytes(StandardCharsets.UTF_8)).toString();
            var8.name = var0;
            var8.amount = var1;
            var8.bot = true;
            var3.entries.add(var8);
            if (var3.firstStakeAt == 0L) {
               var3.firstStakeAt = var4;
            }

            if ("WAITING".equals(var3.state) && distinct(var3) >= 2) {
               var3.state = "COUNTDOWN";
               var3.stateSince = var4;
            }

            touch();
            flush();
            return true;
         }
      } else {
         return false;
      }
   }

   public static synchronized boolean dollarWheelIdle() {
      ensureLoaded();
      return "WAITING".equals(data.dollars.state) && data.dollars.entries.isEmpty();
   }

   public static int pick(List<FLPVPvp.Entry> var0, long var1) {
      long var3 = 0L;

      for (int var5 = 0; var5 < var0.size(); var5++) {
         var3 += ((FLPVPvp.Entry)var0.get(var5)).amount;
         if (var1 < var3) {
            return var5;
         }
      }

      return var0.size() - 1;
   }

   public static long drawTicket(RandomGenerator var0, long var1) {
      if (var1 < 1L) {
         throw new IllegalArgumentException("the pot is empty");
      } else {
         return var0.nextLong(var1);
      }
   }

   public static double wheelPosition(long var0, long var2, double var4) {
      double var6 = 0.001 + 0.998 * var4;
      return (var0 + var6) / Math.max(1L, var2);
   }

   private static void startSpin(FLPVPvp.Table var0, long var1) {
      long var3 = potOf(var0);
      long var5 = drawTicket(random, var3);
      var0.pot = var3;
      var0.winner = pick(var0.entries, var5);
      var0.roll = wheelPosition(var5, var3, random.nextDouble());
      StringBuilder var7 = new StringBuilder();
      long var8 = 0L;

      for (FLPVPvp.Entry var11 : var0.entries) {
         var7.append(var11.name).append(" [").append(var8).append(", ").append(var8 + var11.amount).append(") ");
         var8 += var11.amount;
      }

      FLPV.LOGGER
         .info(
            "PvP round #{} ({}): ticket {} of {} -> winner {} | {}",
            new Object[]{var0.id, var0.fp ? "FP" : "$", var5, var3, var0.entries.get(var0.winner).name, var7.toString().trim()}
         );
      int var12 = var0.fp ? config.rakePercentFp : config.rakePercent;
      var0.rake = var3 * var12 / 100L;
      var0.payout = var3 - var0.rake;
      var0.state = "SPIN";
      var0.stateSince = var1;
      touch();
   }

   private static void settle(FLPVPvp.Table var0) {
      if (var0.winner >= 0 && var0.winner < var0.entries.size()) {
         FLPVPvp.Entry var1 = var0.entries.get(var0.winner);

         for (FLPVPvp.Entry var3 : var0.entries) {
            if (!var3.bot) {
               FLPVPvp.Account var4 = account(UUID.fromString(var3.uuid), var3.name);
               if (var0.fp) {
                  var4.gamesFp++;
                  var4.wageredFp = var4.wageredFp + var3.amount;
               } else {
                  var4.games++;
                  var4.wagered = var4.wagered + var3.amount;
               }
            }
         }

         long var12 = var0.payout - var1.amount;
         long var13 = 0L;
         long var6 = 0L;

         for (FLPVPvp.Entry var9 : var0.entries) {
            if (var9.bot) {
               var6 += var9.amount;
            } else {
               var13 += var9.amount;
            }
         }

         if (var1.bot) {
            data.houseDollars += var13;
            data.rounds++;
         } else if (var0.fp) {
            FLPVPvp.Account var14 = account(UUID.fromString(var1.uuid), var1.name);
            var14.balanceFp = var14.balanceFp + var0.payout;
            WHY.put(var14.name, "PvP: выигрыш");
            var14.bestWinFp = Math.max(var14.bestWinFp, var12);
            data.houseFp = data.houseFp + var0.rake;
            data.roundsFp++;
         } else {
            FLPVPvp.Account var15 = account(UUID.fromString(var1.uuid), var1.name);
            var15.balance = var15.balance + var0.payout;
            WHY.put(var15.name, "PvP: выигрыш");
            var15.bestWin = Math.max(var15.bestWin, var12);
            data.houseDollars = data.houseDollars + (var0.rake - var6);
            data.rounds++;
         }

         FLPVPvp.Result var16 = new FLPVPvp.Result();
         var16.id = var0.id;
         var16.fp = var0.fp;
         var16.uuid = var1.uuid;
         var16.name = var1.name;
         var16.pot = var0.pot;
         var16.payout = var0.payout;
         var16.stake = var1.amount;
         var16.net = var12;
         var16.chanceBp = (int)Math.round(10000.0 * var1.amount / Math.max(1L, var0.pot));
         var16.at = now();
         var16.bets = new ArrayList<>();

         for (FLPVPvp.Entry var10 : var0.entries) {
            FLPVPvp.Bet var11 = new FLPVPvp.Bet();
            var11.uuid = var10.uuid;
            var11.name = var10.name;
            var11.amount = var10.amount;
            var16.bets.add(var11);
         }

         data.history.add(var16);

         while (data.history.size() > 40) {
            data.history.remove(0);
         }

         FLPVPvp.Result var18 = var0.fp ? data.topFp : data.top;
         if (!var1.bot && (var18 == null || var16.net > var18.net)) {
            if (var0.fp) {
               data.topFp = var16;
            } else {
               data.top = var16;
            }
         }

         touch();
      }
   }

   private static void reset(FLPVPvp.Table var0) {
      var0.id++;
      var0.state = "WAITING";
      var0.stateSince = now();
      var0.firstStakeAt = 0L;
      var0.entries = new ArrayList<>();
      var0.pot = 0L;
      var0.roll = 0.0;
      var0.winner = -1;
      var0.payout = 0L;
      var0.rake = 0L;
      touch();
   }

   public static synchronized long[] wipeDollars() {
      ensureLoaded();
      refundAll(data.dollars, "economy reset");
      long var0 = 0L;
      long var2 = 0L;

      for (FLPVPvp.Account var5 : data.accounts.values()) {
         var0 += Math.max(0L, var5.balance);
         var2 += Math.max(0L, var5.bonus);
         var5.balance = 0L;
         var5.bonus = 0L;
         var5.games = 0;
         var5.gamesFp = 0;
         var5.bestWin = 0L;
         var5.bestWinFp = 0L;
         var5.wagered = 0L;
         var5.wageredFp = 0L;
      }

      data.history = new ArrayList<>();
      data.top = null;
      data.topFp = null;
      data.rounds = 0L;
      data.roundsFp = 0L;
      data.houseDollars = 0L;
      touch();
      flush();
      return new long[]{var0, var2};
   }

   private static void refundAll(FLPVPvp.Table var0, String var1) {
      for (FLPVPvp.Entry var3 : var0.entries) {
         if (!var3.bot) {
            FLPVPvp.Account var4 = account(UUID.fromString(var3.uuid), var3.name);
            WHY.put(var4.name, "PvP: ставка вернулась");
            if (var0.fp) {
               var4.balanceFp = var4.balanceFp + var3.amount;
            } else {
               long var5 = Math.max(0L, Math.min(var3.bonus, var3.amount));
               var4.bonus += var5;
               var4.balance = var4.balance + (var3.amount - var5);
            }
         }
      }

      if (!var0.entries.isEmpty()) {
         FLPV.LOGGER.info("PvP: stakes of the {} wheel #{} are returned ({})", new Object[]{var0.fp ? "FP" : "dollar", var0.id, var1});
      }

      var0.entries = new ArrayList<>();
      var0.state = "WAITING";
      var0.stateSince = now();
      var0.firstStakeAt = 0L;
      var0.pot = 0L;
      var0.winner = -1;
      var0.roll = 0.0;
      var0.payout = 0L;
      var0.rake = 0L;
      touch();
   }

   public static synchronized List<UUID> tick(long var0) {
      ensureLoaded();
      ArrayList var2 = new ArrayList();

      for (FLPVPvp.Table var6 : new FLPVPvp.Table[]{data.dollars, data.coins}) {
         String var7 = var6.state;
         switch (var7) {
            case "WAITING":
               if (distinct(var6) >= 2) {
                  var6.state = "COUNTDOWN";
                  var6.stateSince = var0;
                  touch();
               } else {
                  if (var6.entries.isEmpty() || var6.firstStakeAt <= 0L || var0 - var6.firstStakeAt < config.refundMinutes * 60000L) {
                     continue;
                  }

                  for (FLPVPvp.Entry var12 : var6.entries) {
                     var2.add(UUID.fromString(var12.uuid));
                  }

                  refundAll(var6, "никто не принял ставку");
               }
               break;
            case "COUNTDOWN":
               if (distinct(var6) < 2) {
                  var6.state = "WAITING";
                  var6.stateSince = var0;
                  touch();
               } else if (var0 >= var6.stateSince + config.countdownSeconds * 1000L) {
                  startSpin(var6, var0);
               }
               break;
            case "SPIN":
               if (var0 < var6.stateSince + config.spinSeconds * 1000L) {
                  break;
               }

               settle(var6);

               for (FLPVPvp.Entry var10 : var6.entries) {
                  var2.add(UUID.fromString(var10.uuid));
               }

               var6.state = "RESULT";
               var6.stateSince = var0;
               touch();
               break;
            case "RESULT":
               if (var0 >= var6.stateSince + config.resultSeconds * 1000L) {
                  reset(var6);
               }
         }
      }

      if (dirty && var0 - lastSave > 5000L) {
         flush();
      }

      return var2;
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END && ++tickCounter % 10 == 0) {
         try {
            MinecraftServer var1 = var0.getServer();
            FLPVPvpBots.tick(var1, now());
            List<UUID> var2 = tick(now());
            payOut(var1);

            for (UUID var4 : var2) {
               ServerPlayer var5 = var1.getPlayerList().getPlayer(var4);
               if (var5 != null) {
                  FLPVPvpApp.notifyRoundEnd(var5);
               }
            }
         } catch (Throwable var6) {
            FLPV.LOGGER.error("PvP tick failed", var6);
         }
      }
   }

   @SubscribeEvent
   public static void onServerStarted(ServerStartedEvent var0) {
      ensureLoaded();
   }

   @SubscribeEvent
   public static void onServerStopping(ServerStoppingEvent var0) {
      synchronized (FLPVPvp.class) {
         if (loaded) {
            for (FLPVPvp.Table var5 : new FLPVPvp.Table[]{data.dollars, data.coins}) {
               if ("SPIN".equals(var5.state) && var5.winner >= 0) {
                  settle(var5);
                  reset(var5);
               } else if ("RESULT".equals(var5.state)) {
                  reset(var5);
               } else {
                  refundAll(var5, "остановка сервера");
               }
            }

            touch();
            flush();
         }
      }
   }

   public static void attach(LiteralArgumentBuilder<CommandSourceStack> var0) {
      var0.then(
         ((LiteralArgumentBuilder)Commands.literal("pvp").then(Commands.literal("info").executes(var0x -> info((CommandSourceStack)var0x.getSource()))))
            .then(
               Commands.literal("refund")
                  .then(
                     Commands.argument("wheel", StringArgumentType.word())
                        .suggests((var0x, var1) -> SharedSuggestionProvider.suggest(new String[]{"dollars", "fp"}, var1))
                        .executes(var0x -> refundCmd((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "wheel")))
                  )
            )
      );
   }

   private static int info(CommandSourceStack var0) {
      ensureLoaded();
      synchronized (FLPVPvp.class) {
         var0.sendSuccess(
            () -> Component.literal(
               String.format(
                  Locale.ROOT,
                  "§e[PvP] §fприложение заработало: %d $ и %d FP (рейк); раундов %d / %d",
                  data.houseDollars,
                  data.houseFp,
                  data.rounds,
                  data.roundsFp
               )
            ),
            false
         );

         for (FLPVPvp.Table var5 : new FLPVPvp.Table[]{data.dollars, data.coins}) {
            var0.sendSuccess(
               () -> Component.literal(
                  String.format(
                     Locale.ROOT,
                     "§7 колесо %s: игра #%d, %s, игроков %d, банк %d",
                     var5.fp ? "FP" : "$",
                     var5.id,
                     var5.state,
                     var5.entries.size(),
                     potOf(var5)
                  )
               ),
               false
            );
         }

         var0.sendSuccess(
            () -> Component.literal(
               String.format(
                  Locale.ROOT,
                  "§7 рейк %d%% / %d%%, возврат одиночной ставки через %d мин., настройки: config/flpv/pvp.json",
                  config.rakePercent,
                  config.rakePercentFp,
                  config.refundMinutes
               )
            ),
            false
         );
         return 1;
      }
   }

   private static int refundCmd(CommandSourceStack var0, String var1) {
      ensureLoaded();
      synchronized (FLPVPvp.class) {
         FLPVPvp.Table var3 = "fp".equalsIgnoreCase(var1) ? data.coins : data.dollars;
         if (!"SPIN".equals(var3.state) && !"RESULT".equals(var3.state)) {
            int var4 = var3.entries.size();
            refundAll(var3, "администратор");
            flush();
            var0.sendSuccess(() -> Component.literal("§a[PvP] Ставки возвращены: " + var4), true);
            return 1;
         } else {
            var0.sendFailure(Component.literal("Колесо сейчас крутится, подождите конец игры."));
            return 0;
         }
      }
   }

   public static final class Account {
      public String name = "";
      public long balance;
      public long balanceFp;
      public int games;
      public int gamesFp;
      public long bestWin;
      public long bestWinFp;
      public long wagered;
      public long wageredFp;
      public long bonus;
   }

   public static final class Bet {
      public String uuid = "";
      public String name = "";
      public long amount;
   }

   public static final class Config {
      public long minStake = 10L;
      public long maxStake = 1000000L;
      public long minStakeFp = 10L;
      public long maxStakeFp = 1000L;
      public int rakePercent = 5;
      public int rakePercentFp = 5;
      public int countdownSeconds = 30;
      public int spinSeconds = 9;
      public int resultSeconds = 7;
      public int refundMinutes = 10;
      public int maxPlayers = 24;
      public int lockSeconds = 3;
      public long balanceCap = 4000000000000L;
      public boolean botsEnabled = true;
      public int botIntervalMinutes = 10;
      public int botMin = 2;
      public int botMax = 4;
      public long botStakeMin = 10L;
      public long botStakeMax = 100L;
   }

   private static final class Data {
      Map<String, FLPVPvp.Account> accounts = new HashMap<>();
      FLPVPvp.Table dollars = new FLPVPvp.Table();
      FLPVPvp.Table coins = new FLPVPvp.Table();
      long houseDollars;
      long houseFp;
      long rounds;
      long roundsFp;
      List<FLPVPvp.Result> history = new ArrayList<>();
      FLPVPvp.Result top;
      FLPVPvp.Result topFp;
   }

   public static final class Entry {
      public String uuid = "";
      public String name = "";
      public long amount;
      public long bonus;
      public boolean bot;
   }

   public static final class Result {
      public long id;
      public boolean fp;
      public String uuid = "";
      public String name = "";
      public long pot;
      public long payout;
      public long stake;
      public long net;
      public int chanceBp;
      public long at;
      public List<FLPVPvp.Bet> bets;
   }

   public static final class Table {
      public boolean fp;
      public long id = 1L;
      public String state = "WAITING";
      public long stateSince;
      public long firstStakeAt;
      public List<FLPVPvp.Entry> entries = new ArrayList<>();
      public long pot;
      public double roll;
      public int winner = -1;
      public long payout;
      public long rake;
   }
}
