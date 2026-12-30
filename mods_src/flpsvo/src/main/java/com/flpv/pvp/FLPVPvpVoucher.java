package com.flpv.pvp;

import com.flpv.FLPV;
import com.flpv.apps.FLPVJson;
import com.flpv.server.FLPVAuthStorage;
import com.flpv.server.admin.FLPVActionLog;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.Util;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVPvpVoucher {
   private static FLPVPvpVoucher.Config config;
   private static FLPVPvpVoucher.State state;
   private static boolean dirty;
   private static long testNow = -1L;
   private static int tickCounter;

   private FLPVPvpVoucher() {
   }

   private static Path configFile() {
      return FLPVJson.dir().resolve("pvp_voucher.json");
   }

   private static Path stateFile() {
      return FLPVJson.dir().resolve("pvp_voucher_state.json");
   }

   public static long now() {
      return testNow >= 0L ? testNow : System.currentTimeMillis();
   }

   public static void setNowForTests(long var0) {
      testNow = var0;
   }

   public static synchronized FLPVPvpVoucher.Config config() {
      if (config == null) {
         FLPVPvpVoucher.Config var0 = FLPVJson.read(configFile(), FLPVPvpVoucher.Config.class);
         if (var0 == null) {
            var0 = new FLPVPvpVoucher.Config();
            FLPVJson.write(configFile(), var0, true);
         }

         if (var0.amount != 150L) {
            var0.amount = 150L;
            FLPVJson.write(configFile(), var0, true);
         }

         var0.playHours = Math.max(0, Math.min(240, var0.playHours));
         var0.realHours = Math.max(0, Math.min(720, var0.realHours));
         var0.afkMinutes = Math.max(0, var0.afkMinutes);
         config = var0;
      }

      return config;
   }

   private static FLPVPvpVoucher.State state() {
      if (state == null) {
         FLPVPvpVoucher.State var0 = FLPVJson.read(stateFile(), FLPVPvpVoucher.State.class);
         if (var0 == null) {
            var0 = new FLPVPvpVoucher.State();
         }

         if (var0.players == null) {
            var0.players = new HashMap<>();
         }

         state = var0;
      }

      return state;
   }

   private static FLPVPvpVoucher.Rec rec(UUID var0) {
      return state().players.computeIfAbsent(var0.toString(), var0x -> new FLPVPvpVoucher.Rec());
   }

   public static synchronized void resetForTests() {
      config = new FLPVPvpVoucher.Config();
      state = new FLPVPvpVoucher.State();
      testNow = -1L;
      dirty = true;
      save();
   }

   public static synchronized void setConfigForTests(FLPVPvpVoucher.Config var0) {
      config = var0 == null ? new FLPVPvpVoucher.Config() : var0;
   }

   private static void save() {
      if (state != null && dirty) {
         FLPVJson.write(stateFile(), state, false);
         dirty = false;
      }
   }

   private static long playNeeded(FLPVPvpVoucher.Config var0) {
      return var0.playHours * 3600L;
   }

   private static long realNeeded(FLPVPvpVoucher.Config var0) {
      return var0.realHours * 3600000L;
   }

   public static boolean ready(long var0, long var2, long var4, int var6, int var7) {
      boolean var8 = var0 >= var6 * 3600L;
      boolean var9 = var2 <= 0L || var4 - var2 >= var7 * 3600000L;
      return var8 && var9;
   }

   public static synchronized FLPVPvpVoucher.Status status(UUID var0) {
      FLPVPvpVoucher.Config var1 = config();
      FLPVPvpVoucher.Rec var2 = rec(var0);
      long var3 = now();
      long var5 = Math.max(0L, playNeeded(var1) - var2.playSeconds);
      long var7 = var2.lastAt <= 0L ? 0L : Math.max(0L, var2.lastAt + realNeeded(var1) - var3);
      boolean var9 = var1.enabled && ready(var2.playSeconds, var2.lastAt, var3, var1.playHours, var1.realHours);
      return new FLPVPvpVoucher.Status(var9, var5, var7, var1.amount, FLPVPvp.bonusOf(var0), var2.used);
   }

   public static synchronized void addActiveSeconds(UUID var0, long var1) {
      if (var1 > 0L) {
         FLPVPvpVoucher.Rec var3 = rec(var0);
         long var4 = playNeeded(config());
         if (var3.playSeconds < var4) {
            var3.playSeconds = Math.min(var4, var3.playSeconds + var1);
            dirty = true;
         }
      }
   }

   public static String apply(ServerPlayer var0) {
      FLPVPvpVoucher.Config var1 = config();
      if (!var1.enabled) {
         return "Ваучеры PvP Battle сейчас выключены.";
      } else {
         return !FLPVPvp.allowed(var0) ? "Нельзя заходить в PVP battle: повысьтесь до рядового." : apply(var0.getUUID(), var0.getGameProfile().getName());
      }
   }

   public static String apply(UUID var0, String var1) {
      long var2;
      synchronized (FLPVPvpVoucher.class) {
         FLPVPvpVoucher.Config var5 = config();
         FLPVPvpVoucher.Rec var6 = rec(var0);
         long var7 = now();
         if (!ready(var6.playSeconds, var6.lastAt, var7, var5.playHours, var5.realHours)) {
            FLPVPvpVoucher.Status var9 = status(var0);
            return "Ваучер ещё не готов: " + waitText(var9) + ".";
         }

         var6.playSeconds = 0L;
         var6.lastAt = var7;
         var6.used++;
         var6.told = false;
         dirty = true;
         save();
         var2 = var5.amount;
      }

      FLPVPvp.addBonus(var0, var1, var2);
      FLPVActionLog.log(var1, var1, "PvP: ваучер", "+" + var2 + " $ на бонусный баланс");
      return null;
   }

   public static String waitText(FLPVPvpVoucher.Status var0) {
      StringBuilder var1 = new StringBuilder();
      if (var0.playLeftSeconds() > 0L) {
         var1.append("ещё ").append(span(var0.playLeftSeconds() * 1000L)).append(" игры");
      }

      if (var0.realLeftMs() > 0L) {
         var1.append(var1.length() > 0 ? ", " : "").append("откроется через ").append(span(var0.realLeftMs()));
      }

      return var1.length() == 0 ? "готов" : var1.toString();
   }

   public static String span(long var0) {
      long var2 = Math.max(1L, (var0 + 59999L) / 60000L);
      long var4 = var2 / 60L;
      long var6 = var2 % 60L;
      return var4 > 0L ? var4 + " ч " + var6 + " мин" : var6 + " мин";
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END && ++tickCounter % 20 == 0) {
         try {
            FLPVPvpVoucher.Config var1 = config();
            if (!var1.enabled) {
               return;
            }

            MinecraftServer var2 = var0.getServer();
            long var3 = var1.afkMinutes * 60000L;

            for (ServerPlayer var6 : var2.getPlayerList().getPlayers()) {
               if (FLPVAuthStorage.isAuthenticated(var6.getUUID()) && (var3 <= 0L || Util.getMillis() - var6.getLastActionTime() <= var3)) {
                  addActiveSeconds(var6.getUUID(), 1L);
                  tellWhenReady(var6);
               }
            }

            synchronized (FLPVPvpVoucher.class) {
               if (tickCounter % 1200 == 0) {
                  save();
               }
            }
         } catch (Throwable var9) {
            FLPV.LOGGER.warn("PvP voucher tick failed: {}", var9.toString());
         }
      }
   }

   private static void tellWhenReady(ServerPlayer var0) {
      FLPVPvpVoucher.Status var1;
      synchronized (FLPVPvpVoucher.class) {
         FLPVPvpVoucher.Rec var3 = rec(var0.getUUID());
         if (var3.told) {
            return;
         }

         var1 = status(var0.getUUID());
         if (!var1.ready()) {
            return;
         }

         var3.told = true;
         dirty = true;
      }

      var0.sendSystemMessage(Component.literal("§6[PvP Battle] §fДоступен ваучер на §a" + var1.amount() + " $§f: планшет › «Статистика» › «ВАУЧЕР PVP BATTLE»."));
   }

   @SubscribeEvent
   public static void onServerStopping(ServerStoppingEvent var0) {
      synchronized (FLPVPvpVoucher.class) {
         save();
      }
   }

   public static final class Config {
      public boolean enabled = true;
      public long amount = 150L;
      public int playHours = 4;
      public int realHours = 12;
      public int afkMinutes = 5;
   }

   public static final class Rec {
      public long playSeconds;
      public long lastAt;
      public int used;
      public boolean told;
   }

   private static final class State {
      Map<String, FLPVPvpVoucher.Rec> players = new HashMap<>();
   }

   public record Status(boolean ready, long playLeftSeconds, long realLeftMs, long amount, long bonus, int used) {
   }
}
