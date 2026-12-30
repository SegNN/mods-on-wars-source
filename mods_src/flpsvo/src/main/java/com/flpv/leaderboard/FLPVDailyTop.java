package com.flpv.leaderboard;

import com.flpv.FLPV;
import com.flpv.apps.FLPVApps;
import com.flpv.apps.FLPVJson;
import com.flpv.contracts.FLPVDailyClock;
import com.flpv.contracts.FLPVDailyContracts;
import com.flpv.contracts.FLPVJobUnits;
import com.flpv.server.FLPVAuthStorage;
import com.flpv.server.FLPVBackendClient;
import com.flpv.server.FLPVUserDataManager;
import com.flpv.server.admin.FLPVActionLog;
import com.flpv.server.admin.FLPVLogTypes;
import com.flpv.server.combat.FLPVFriendlyFire;
import com.flpv.server.moderation.FLPVAfk;
import com.mojang.authlib.GameProfile;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.server.ServerLifecycleHooks;

public final class FLPVDailyTop {
   public static final int BOARDS = 3;
   public static final int B_ONLINE = 0;
   public static final int B_EARNED = 1;
   public static final int B_KILLS = 2;
   public static final int S_DAILY = 4;
   private static final int ONLINE_STEP_TICKS = 400;
   private static FLPVDailyTop.Config config;
   private static FLPVDailyTop.State state;
   private static boolean dirty;
   private static int ticks;

   private FLPVDailyTop() {
   }

   private static Path configFile() {
      return FLPVJson.dir().resolve("daily_top.json");
   }

   private static Path stateFile() {
      return FLPVJson.dir().resolve("daily_top_state.json");
   }

   public static synchronized FLPVDailyTop.Config config() {
      if (config == null) {
         FLPVDailyTop.Config var0 = FLPVJson.read(configFile(), FLPVDailyTop.Config.class);
         if (var0 == null) {
            var0 = new FLPVDailyTop.Config();
         }

         if (var0.version < 2) {
            if (var0.prizeCoins == 40) {
               var0.prizeCoins = 25;
            }

            var0.version = 2;
         }

         var0.prizeCoins = Math.max(0, Math.min(100000, var0.prizeCoins));
         var0.killsPerVictim = Math.max(1, Math.min(1000, var0.killsPerVictim));
         var0.shown = Math.max(1, Math.min(25, var0.shown));
         config = var0;
         FLPVJson.write(configFile(), var0, true);
      }

      return config;
   }

   private static synchronized FLPVDailyTop.State state() {
      if (state == null) {
         FLPVDailyTop.State var0 = FLPVJson.read(stateFile(), FLPVDailyTop.State.class);
         if (var0 == null) {
            var0 = new FLPVDailyTop.State();
         }

         if (var0.day == null || var0.day.isEmpty()) {
            var0.day = FLPVDailyClock.today();
         }

         if (var0.players == null) {
            var0.players = new HashMap<>();
         }

         if (var0.payouts == null) {
            var0.payouts = new HashMap<>();
         }

         if (var0.yesterday == null) {
            var0.yesterday = new ArrayList<>();
         }

         var0.players.values().removeIf(var0x -> var0x == null);

         for (FLPVDailyTop.Row var2 : var0.players.values()) {
            if (var2.victims == null) {
               var2.victims = new HashMap<>();
            }
         }

         state = var0;
      }

      return state;
   }

   private static FLPVDailyTop.Row row(UUID var0, String var1) {
      FLPVDailyTop.Row var2 = state().players.computeIfAbsent(var0.toString(), var0x -> new FLPVDailyTop.Row());
      if (var1 != null && !var1.isEmpty()) {
         var2.name = var1;
      }

      dirty = true;
      return var2;
   }

   private static boolean excluded(ServerPlayer var0) {
      return var0 == null || var0.hasPermissions(2);
   }

   public static void earned(UUID var0, long var1) {
      if (var0 != null && var1 > 0L && config().enabled) {
         MinecraftServer var3 = ServerLifecycleHooks.getCurrentServer();
         ServerPlayer var4 = var3 == null ? null : var3.getPlayerList().getPlayer(var0);
         if (var4 == null || !excluded(var4)) {
            synchronized (FLPVDailyTop.class) {
               FLPVDailyTop.Row var6 = row(var0, var4 == null ? null : var4.getGameProfile().getName());
               var6.earned = Math.min(2305843009213693951L, var6.earned + var1);
            }
         }
      }
   }

   public static void earned(ServerPlayer var0, long var1) {
      if (var0 != null && var1 > 0L && !excluded(var0) && config().enabled) {
         synchronized (FLPVDailyTop.class) {
            FLPVDailyTop.Row var4 = row(var0.getUUID(), var0.getGameProfile().getName());
            var4.earned = Math.min(2305843009213693951L, var4.earned + var1);
         }
      }
   }

   public static void onKill(ServerPlayer var0, ServerPlayer var1) {
      if (var0 != null && var1 != null && var0 != var1 && !var0.getUUID().equals(var1.getUUID()) && !excluded(var0) && config().enabled) {
         if (FLPVFriendlyFire.hostile(var0.getUUID(), var1.getUUID())) {
            synchronized (FLPVDailyTop.class) {
               FLPVDailyTop.Row var3 = row(var0.getUUID(), var0.getGameProfile().getName());
               int var4 = var3.victims.getOrDefault(var1.getUUID().toString(), 0);
               if (var4 >= config().killsPerVictim) {
                  return;
               }

               var3.victims.put(var1.getUUID().toString(), var4 + 1);
               var3.kills++;
            }

            FLPVDailyContracts.progress(var0, FLPVJobUnits.Job.KILL, 1);
            if (var0.level() == var1.level() && var0.distanceToSqr(var1) >= 10000.0) {
               FLPVJobUnits.task(var0, FLPVJobUnits.Job.FAR, 1);
            }
         }
      }
   }

   public static void countOnline(MinecraftServer var0, long var1) {
      if (config().enabled) {
         for (ServerPlayer var4 : var0.getPlayerList().getPlayers()) {
            if (excluded(var4)) {
               synchronized (FLPVDailyTop.class) {
                  FLPVDailyTop.Row var6 = state().players.get(var4.getUUID().toString());
                  if (var6 != null) {
                     var6.op = true;
                  }
               }
            } else if (FLPVAuthStorage.isAuthenticated(var4.getUUID()) && !FLPVAfk.isAfk(var4.getUUID())) {
               synchronized (FLPVDailyTop.class) {
                  row(var4.getUUID(), var4.getGameProfile().getName()).online += var1;
               }

               FLPVDailyContracts.progress(var4, FLPVJobUnits.Job.ONLINE, (int)var1);
            }
         }
      }
   }

   private static long valueOf(FLPVDailyTop.Row var0, int var1) {
      return switch (var1) {
         case 0 -> var0.online;
         case 1 -> var0.earned;
         default -> var0.kills;
      };
   }

   private static List<String> ranking(int var0) {
      ArrayList var1 = new ArrayList();
      MinecraftServer var2 = ServerLifecycleHooks.getCurrentServer();

      for (Entry var4 : state().players.entrySet()) {
         if (!((FLPVDailyTop.Row)var4.getValue()).op
            && valueOf((FLPVDailyTop.Row)var4.getValue(), var0) > 0L
            && !isOp(var2, (String)var4.getKey(), (FLPVDailyTop.Row)var4.getValue())) {
            var1.add((String)var4.getKey());
         }
      }

      var1.sort((var1x, var2x) -> {
         int var3 = Long.compare(valueOf(state().players.get(var2x), var0), valueOf(state().players.get(var1x), var0));
         return var3 != 0 ? var3 : state().players.get(var1x).name.compareToIgnoreCase(state().players.get(var2x).name);
      });
      return var1;
   }

   private static boolean isOp(MinecraftServer var0, String var1, FLPVDailyTop.Row var2) {
      if (var0 == null) {
         return false;
      } else {
         try {
            if (var0.getPlayerList().isOp(new GameProfile(UUID.fromString(var1), var2.name))) {
               var2.op = true;
               return true;
            }
         } catch (IllegalArgumentException var4) {
         }

         return false;
      }
   }

   public static void send(ServerPlayer var0) {
      MinecraftServer var1 = var0.server;
      int var2 = config().shown;
      int var3 = config().prizeCoins;
      ArrayList<List<Object[]>> var4 = new ArrayList<>();
      int[] var5 = new int[3];
      long[] var6 = new long[3];
      ArrayList<FLPVDailyTop.Winner> var7;
      synchronized (FLPVDailyTop.class) {
         rollDay(var1);
         String var9 = var0.getUUID().toString();

         for (int var10 = 0; var10 < 3; var10++) {
            List<String> var11 = ranking(var10);
            ArrayList<Object[]> var12 = new ArrayList<>();

            for (int var13 = 0; var13 < var11.size() && var13 < var2; var13++) {
               FLPVDailyTop.Row var14 = state().players.get(var11.get(var13));
               boolean var15 = var1.getPlayerList().getPlayer(UUID.fromString(var11.get(var13))) != null;
               var12.add(new Object[]{var14.name, var15, valueOf(var14, var10)});
            }

            var4.add(var12);
            var5[var10] = var11.indexOf(var9) + 1;
            FLPVDailyTop.Row var18 = state().players.get(var9);
            var6[var10] = var18 == null ? 0L : valueOf(var18, var10);
         }

         var7 = new ArrayList<>(state().yesterday);
      }

      FLPVApps.send(var0, "stat", 4, var6x -> {
         var6x.writeVarInt(3);

         for (int var7x = 0; var7x < 3; var7x++) {
            List<Object[]> var8 = var4.get(var7x);
            var6x.writeVarInt(var8.size());

            for (Object[] var10x : var8) {
               var6x.writeUtf((String)var10x[0], 32);
               var6x.writeBoolean((Boolean)var10x[1]);
               var6x.writeLong((Long)var10x[2]);
            }

            var6x.writeVarInt(var5[var7x]);
            var6x.writeLong(var6[var7x]);
         }

         var6x.writeLong(FLPVDailyClock.msToNextDay());
         var6x.writeVarInt(var3);
         var6x.writeVarInt(var7.size());

         for (FLPVDailyTop.Winner var12x : var7) {
            var6x.writeByte(var12x.board);
            var6x.writeUtf(var12x.name, 32);
            var6x.writeLong(var12x.value);
         }

         var6x.writeBoolean(excluded(var0));
      });
   }

   private static boolean rollDay(MinecraftServer var0) {
      String var1 = FLPVDailyClock.today();
      if (var1.equals(state().day)) {
         return false;
      } else {
         ArrayList<FLPVDailyTop.Winner> var2 = new ArrayList<>();

         for (int var3 = 0; var3 < 3; var3++) {
            List<String> var4 = ranking(var3);
            if (!var4.isEmpty()) {
               FLPVDailyTop.Row var5 = state().players.get(var4.get(0));
               FLPVDailyTop.Winner var6 = new FLPVDailyTop.Winner();
               var6.board = var3;
               var6.id = var4.get(0);
               var6.name = var5.name;
               var6.value = valueOf(var5, var3);
               var2.add(var6);
            }
         }

         state().day = var1;
         state().players.clear();
         state().yesterday = var2;
         int var8 = config().prizeCoins;
         if (var8 > 0) {
            for (FLPVDailyTop.Winner var11 : var2) {
               state().payouts.merge(var11.id, (long)var8, Long::sum);
            }
         }

         dirty = true;
         flush();
         if (var0 != null) {
            String[] var10 = new String[]{"онлайн", "заработок", "убийства"};
            StringBuilder var12 = new StringBuilder("§6[Топ дня] §fИтоги дня:");

            for (FLPVDailyTop.Winner var7 : var2) {
               var12.append(" §e").append(var10[var7.board]).append(" — §f").append(var7.name).append(';');
            }

            if (var2.isEmpty()) {
               var12.append(" §7никто не отличился.");
            } else if (var8 > 0) {
               var12.append(" §7первые места получают по §6").append(var8).append(" FP§7.");
            }

            String var14 = var12.toString();
            var0.tell(new TickTask(var0.getTickCount() + 1, () -> {
               for (ServerPlayer var3x : var0.getPlayerList().getPlayers()) {
                  var3x.sendSystemMessage(Component.literal(var14));
               }

               for (ServerPlayer var5x : var0.getPlayerList().getPlayers()) {
                  payOut(var5x);
               }
            }));
         }

         FLPVActionLog.log("сервер", "Топ дня", "итоги дня", var2.size() + " победителей, приз " + var8 + " FP");
         return true;
      }
   }

   private static void payOut(ServerPlayer var0) {
      if (!FLPVUserDataManager.isProfileSyncPending(var0.getGameProfile().getName())) {
         Long var1;
         synchronized (FLPVDailyTop.class) {
            var1 = state().payouts.remove(var0.getUUID().toString());
            if (var1 != null) {
               dirty = true;
               flush();
            }
         }

         if (var1 != null && var1 > 0L) {
            String var12 = var0.getGameProfile().getName();
            boolean var3 = false;
            synchronized (FLPVUserDataManager.class) {
               FLPVUserDataManager.UserData var5 = FLPVUserDataManager.getUserData(var0.getUUID(), var12);
               if (var5 != null) {
                  int var6 = var5.coins;
                  var5.coins = (int)Math.min(2147483647L, var5.coins + var1);
                  if (FLPVUserDataManager.saveUserDataChecked(var12, var5)) {
                     FLPVBackendClient.syncUserDataAsync(var12, var5);
                     var3 = true;
                  } else {
                     var5.coins = var6;
                  }
               }
            }

            if (!var3) {
               synchronized (FLPVDailyTop.class) {
                  state().payouts.merge(var0.getUUID().toString(), var1, Long::sum);
                  dirty = true;
               }
            } else {
               FLPVUserDataManager.triggerSync(var0);
               var0.sendSystemMessage(Component.literal("§6[Топ дня] §fВы заняли первое место дня: §6+" + var1 + " FP§f."));
               var0.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.MASTER, 0.8F, 1.0F);
               FLPVActionLog.log(FLPVLogTypes.Type.DONATE_BUY, var12, "Топ дня", var12 + " получил приз первого места дня: +" + var1 + " FP.", var1, "FP");
            }
         }
      }
   }

   public static synchronized void flush() {
      FLPVGifts.flush();
      if (dirty && state != null) {
         dirty = false;
         FLPVJson.write(stateFile(), state, false);
      }
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END) {
         ticks++;

         try {
            MinecraftServer var1 = var0.getServer();
            if (ticks % 20 == 0) {
               synchronized (FLPVDailyTop.class) {
                  rollDay(var1);
               }
            }

            if (ticks % 400 == 0) {
               countOnline(var1, 20L);
               boolean var8;
               synchronized (FLPVDailyTop.class) {
                  var8 = !state().payouts.isEmpty();
               }

               if (var8) {
                  for (ServerPlayer var4 : var1.getPlayerList().getPlayers()) {
                     payOut(var4);
                  }
               }
            }

            if (ticks % 1200 == 0) {
               flush();
            }
         } catch (Throwable var7) {
            FLPV.LOGGER.warn("Daily top: tick failed: {}", var7.toString());
         }
      }
   }

   @SubscribeEvent
   public static void onLogin(PlayerLoggedInEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         try {
            payOut(var1);
         } catch (Throwable var3) {
            FLPV.LOGGER.warn("Daily top: payout to {} failed: {}", var1.getGameProfile().getName(), var3.toString());
         }
      }
   }

   @SubscribeEvent
   public static void onServerStopping(ServerStoppingEvent var0) {
      flush();
   }

   public static synchronized void testReset() {
      config = new FLPVDailyTop.Config();
      state = new FLPVDailyTop.State();
      state.day = FLPVDailyClock.today();
      dirty = false;
   }

   public static synchronized long[] testValues(UUID var0) {
      FLPVDailyTop.Row var1 = state().players.get(var0.toString());
      return var1 == null ? new long[]{0L, 0L, 0L} : new long[]{var1.online, var1.earned, var1.kills};
   }

   public static void testRollAndPay(MinecraftServer var0) {
      synchronized (FLPVDailyTop.class) {
         rollDay(null);
      }

      for (ServerPlayer var2 : var0.getPlayerList().getPlayers()) {
         payOut(var2);
      }
   }

   public static synchronized long testPayout(UUID var0) {
      return state().payouts.getOrDefault(var0.toString(), 0L);
   }

   public static final class Config {
      public int version = 2;
      public boolean enabled = true;
      public int prizeCoins = 25;
      public int killsPerVictim = 3;
      public int shown = 5;
   }

   static final class Row {
      String name = "";
      long online;
      long earned;
      int kills;
      boolean op;
      Map<String, Integer> victims = new HashMap<>();
   }

   static final class State {
      int version = 1;
      String day = "";
      Map<String, FLPVDailyTop.Row> players = new HashMap<>();
      Map<String, Long> payouts = new HashMap<>();
      List<FLPVDailyTop.Winner> yesterday = new ArrayList<>();
   }

   static final class Winner {
      int board;
      String id = "";
      String name = "";
      long value;
   }
}
