package com.flpv.contracts;

import com.flpv.FLPV;
import com.flpv.apps.FLPVApps;
import com.flpv.apps.FLPVJson;
import com.flpv.economy.FLPVJobIncome;
import com.flpv.gunskin.CaseSkins;
import com.flpv.gunskin.FLPVSkinMarket;
import com.flpv.kpz.FLPVKpz;
import com.flpv.leaderboard.FLPVDailyTop;
import com.flpv.org.FLPVContracts;
import com.flpv.org.FLPVOrgs;
import com.flpv.pass.FLPVBattlePass;
import com.flpv.pvd.CrateYard;
import com.flpv.pvd.PvdOwner;
import com.flpv.server.FLPVLevels;
import com.flpv.server.FLPVPromotion;
import com.flpv.server.FLPVRecruitPath;
import com.flpv.server.admin.FLPVActionLog;
import com.flpv.weed.WeedConfig;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVDailyContracts {
   public static final String APP = "ctr";
   public static final int C_STATE = 1;
   public static final int C_CLAIM = 2;
   public static final int C_REROLL = 3;
   public static final int S_STATE = 1;
   public static final int VERSION = 6;
   private static FLPVDailyContracts.Config config;
   private static FLPVDailyContracts.State state;
   private static boolean dirty;
   private static int ticks;
   private static final Map<UUID, Long> LAST_CLAIM = new HashMap<>();

   static List<FLPVDailyContracts.Template> defaults() {
      ArrayList var0 = new ArrayList();
      add(var0, 0, 150, FLPVJobUnits.Job.SHIFT, "Отработать %d смен на станках завода", 10, 20, 150);
      add(var0, 0, 150, FLPVJobUnits.Job.VEIN, "Добыть %d руды в жилах шахты", 15, 25, 150);
      add(var0, 0, 150, FLPVJobUnits.Job.KILL, "Убить бойцов противника: %d", 2, 3, 150);
      add(var0, 0, 150, FLPVJobUnits.Job.ONLINE, "Провести на сервере %d ч без АФК", 3600, 3600, 100);
      add(var0, 0, 150, FLPVJobUnits.Job.CRATE, "Сдать на завод ящиков: %d", 2, 4, 150);
      add(var0, 0, 150, FLPVJobUnits.Job.WEED, "Разложить закладок: %d", 5, 8, 150);
      add(var0, 1, 250, FLPVJobUnits.Job.TRUCK, "Выполнить рейсов дальнобойщиком: %d", 2, 3, 300);
      add(var0, 1, 250, FLPVJobUnits.Job.KILL, "Убить бойцов противника: %d", 5, 7, 300);
      add(var0, 1, 250, FLPVJobUnits.Job.SHIFT, "Отработать %d смен на станках завода", 40, 60, 300);
      add(var0, 1, 250, FLPVJobUnits.Job.VEIN, "Добыть %d руды в жилах шахты", 40, 60, 300);
      add(var0, 1, 250, FLPVJobUnits.Job.HOLD, "Удержать сектор активного квадрата, раз: %d", 2, 3, 0);
      add(var0, 1, 250, FLPVJobUnits.Job.UGON, "Сдать угнанных машин: %d", 2, 3, 300);
      add(var0, 2, 450, FLPVJobUnits.Job.VEHICLE, "Уничтожить единицу вражеской техники", 1, 1, 700);
      add(var0, 2, 450, FLPVJobUnits.Job.NEUTRAL, "Сдать ящик конвоя, нейтральной поставки или сбитого Ми-8", 1, 1, 700);
      add(var0, 2, 450, FLPVJobUnits.Job.TRUCK, "Выполнить рейсов дальнобойщиком: %d", 5, 7, 700);
      add(var0, 2, 450, FLPVJobUnits.Job.KILL, "Убить бойцов противника: %d", 10, 14, 700);
      add(var0, 0, 150, FLPVJobUnits.Job.REVIVE, "Поднять раненых союзников бинтом или аптечкой: %d", 1, 2, 150);
      add(var0, 0, 150, FLPVJobUnits.Job.BOT, "Убить мародёров или охрану конвоя: %d", 2, 4, 150);
      add(var0, 0, 150, FLPVJobUnits.Job.LUMBER, "Отработать смен на лесопилке: %d", 1, 2, 150);
      add(var0, 0, 150, FLPVJobUnits.Job.LOADER, "Перенести ящиков на складе грузчиков: %d", 10, 20, 150);
      add(var0, 0, 150, FLPVJobUnits.Job.FIGHT, "Провести минут в квадрате, за который идёт бой: %d", 10, 15, 150);
      add(var0, 0, 150, FLPVJobUnits.Job.BASE, "Сдать на склад ящиков снабжения или боеприпасов: %d", 1, 2, 150);
      add(var0, 0, 150, FLPVJobUnits.Job.SNOW, "Расчистить лопатой блоков снега: %d", 40, 60, 100);
      add(var0, 1, 250, FLPVJobUnits.Job.REVIVE, "Поднять раненых союзников бинтом или аптечкой: %d", 3, 5, 300);
      add(var0, 1, 250, FLPVJobUnits.Job.BOT, "Убить мародёров или охрану конвоя: %d", 6, 8, 300);
      add(var0, 1, 250, FLPVJobUnits.Job.LUMBER, "Отработать смен на лесопилке: %d", 3, 4, 300);
      add(var0, 1, 250, FLPVJobUnits.Job.LOADER, "Перенести ящиков на складе грузчиков: %d", 40, 60, 300);
      add(var0, 1, 250, FLPVJobUnits.Job.FIGHT, "Провести минут в квадрате, за который идёт бой: %d", 25, 35, 300);
      add(var0, 1, 250, FLPVJobUnits.Job.BASE, "Сдать на склад ящиков снабжения или боеприпасов: %d", 3, 4, 300);
      add(var0, 1, 250, FLPVJobUnits.Job.FAR, "Убить бойцов противника с расстояния от 100 м: %d", 1, 2, 300);
      add(var0, 1, 250, FLPVJobUnits.Job.TROPHY, "Сдать трофейного снаряжения, штук: %d", 3, 5, 300);
      add(var0, 2, 450, FLPVJobUnits.Job.FAR, "Убить бойцов противника с расстояния от 100 м: %d", 4, 6, 700);
      add(var0, 2, 450, FLPVJobUnits.Job.FIGHT, "Провести минут в квадрате, за который идёт бой: %d", 60, 70, 700);
      add(var0, 2, 450, FLPVJobUnits.Job.CAPTIVE, "Взять в плен бойца противника: надеть наручники", 1, 1, 700);
      return var0;
   }

   private static void add(List<FLPVDailyContracts.Template> var0, int var1, int var2, FLPVJobUnits.Job var3, String var4, int var5, int var6, int var7) {
      FLPVDailyContracts.Template var8 = new FLPVDailyContracts.Template(var3, var4, var5, var6, var7);
      var8.tier = var1;
      var8.xp = var2;
      if (var3 == FLPVJobUnits.Job.KILL
         || var3 == FLPVJobUnits.Job.HOLD
         || var3 == FLPVJobUnits.Job.VEHICLE
         || var3 == FLPVJobUnits.Job.NEUTRAL
         || var3 == FLPVJobUnits.Job.FIGHT
         || var3 == FLPVJobUnits.Job.BOT
         || var3 == FLPVJobUnits.Job.FAR) {
         var8.weight = 2;
      }

      var0.add(var8);
   }

   private FLPVDailyContracts() {
   }

   private static Path configFile() {
      return FLPVJson.dir().resolve("contracts.json");
   }

   private static Path stateFile() {
      return FLPVJson.dir().resolve("contracts_state.json");
   }

   public static synchronized FLPVDailyContracts.Config config() {
      if (config == null) {
         FLPVContracts.all();
         FLPVDailyContracts.Config var0 = FLPVJson.read(configFile(), FLPVDailyContracts.Config.class);
         if (var0 == null) {
            var0 = new FLPVDailyContracts.Config();
         }

         if (var0.version < 2) {
            var0.templates = defaults();
            var0.caseDropChance = 0.001;
            var0.caseDropsPerDay = 1;
         }

         if (var0.version < 5) {
            var0.templates = defaults();
            var0.perPlayer = 5;
         }

         if (var0.version == 5 && var0.templates != null) {
            for (FLPVDailyContracts.Template var2 : defaults()) {
               if (FLPVJobUnits.Job.valueOf(var2.job).ordinal() >= FLPVJobUnits.Job.REVIVE.ordinal()) {
                  var0.templates.add(var2);
               }
            }
         }

         if (var0.tiers == null || var0.tiers.length != 3) {
            var0.tiers = new int[]{2, 2, 1};
         }

         if (var0.templates == null || var0.templates.isEmpty()) {
            var0.templates = defaults();
         }

         var0.templates.removeIf(var0x -> var0x == null || FLPVJobUnits.Job.byName(var0x.job) == null);

         for (FLPVDailyContracts.Template var4 : var0.templates) {
            if (var4.title == null || var4.title.isBlank()) {
               var4.title = var4.job;
            }

            var4.target = Math.max(1, Math.min(1000000, var4.target));
            var4.targetMax = Math.max(var4.target, Math.min(1000000, var4.targetMax));
            var4.reward = Math.max(0, Math.min(100000, var4.reward));
            var4.weight = Math.max(0, Math.min(100, var4.weight));
            var4.tier = Math.max(0, Math.min(2, var4.tier));
            var4.xp = Math.max(0, Math.min(100000, var4.xp));
         }

         var0.perPlayer = Math.max(1, Math.min(6, var0.perPlayer));
         if (!(var0.caseDropChance >= 0.0) || var0.caseDropChance > 1.0) {
            var0.caseDropChance = 0.005;
         }

         var0.caseDropsPerDay = Math.max(0, Math.min(100, var0.caseDropsPerDay));
         var0.caseDropGapMinutes = Math.max(0, Math.min(1440, var0.caseDropGapMinutes));
         var0.version = 6;
         config = var0;
         FLPVJson.write(configFile(), var0, true);
      }

      return config;
   }

   static synchronized FLPVDailyContracts.State state() {
      if (state == null) {
         FLPVDailyContracts.State var0 = FLPVJson.read(stateFile(), FLPVDailyContracts.State.class);
         if (var0 == null) {
            var0 = new FLPVDailyContracts.State();
         }

         if (var0.day == null) {
            var0.day = "";
         }

         if (var0.players == null) {
            var0.players = new HashMap<>();
         }

         if (var0.owed == null) {
            var0.owed = new HashMap<>();
         }

         if (var0.drops == null) {
            var0.drops = new HashMap<>();
         }

         if (var0.lastDrop == null) {
            var0.lastDrop = new HashMap<>();
         }

         if (var0.streak == null) {
            var0.streak = new HashMap<>();
         }

         if (var0.lastFull == null) {
            var0.lastFull = new HashMap<>();
         }

         var0.players.values().removeIf(var0x -> var0x == null || var0x.list == null);
         state = var0;
      }

      rollDay();
      return state;
   }

   private static void rollDay() {
      String var0 = FLPVDailyClock.today();
      if (!var0.equals(state.day)) {
         state.day = var0;
         state.players.clear();
         state.drops.clear();
         dirty = true;
      }
   }

   static synchronized void markDirty() {
      dirty = true;
   }

   public static synchronized void flush() {
      if (dirty && state != null) {
         dirty = false;
         FLPVJson.write(stateFile(), state, false);
      }
   }

   private static FLPVDailyContracts.PlayerDay dayOf(ServerPlayer var0) {
      String var1 = var0.getUUID().toString();
      FLPVDailyContracts.PlayerDay var2 = state().players.get(var1);
      if (var2 != null) {
         return var2;
      } else {
         var2 = new FLPVDailyContracts.PlayerDay();
         var2.name = var0.getGameProfile().getName();
         var2.list = draw(var0);
         state().players.put(var1, var2);
         dirty = true;
         return var2;
      }
   }

   private static List<FLPVDailyContracts.Entry> draw(ServerPlayer var0) {
      ArrayList var1 = new ArrayList();
      int[] var2 = config().tiers;

      for (int var3 = 0; var3 < 3; var3++) {
         for (int var4 = 0; var4 < var2[var3] && var1.size() < config().perPlayer; var4++) {
            FLPVDailyContracts.Entry var5 = drawOne(var0, var3, var1);
            if (var5 != null) {
               var1.add(var5);
            }
         }
      }

      return var1;
   }

   private static FLPVDailyContracts.Entry drawOne(ServerPlayer var0, int var1, List<FLPVDailyContracts.Entry> var2) {
      ArrayList var3 = new ArrayList();
      int var4 = 0;

      for (FLPVDailyContracts.Template var6 : config().templates) {
         FLPVJobUnits.Job var7 = FLPVJobUnits.Job.byName(var6.job);
         if (var6.weight > 0 && var6.tier == var1 && (var7 != FLPVJobUnits.Job.WEED || mayWeed(var0)) && can(var0, var7)) {
            boolean var8 = false;

            for (FLPVDailyContracts.Entry var10 : var2) {
               var8 |= var10.job.equals(var7.name());
            }

            if (!var8) {
               var3.add(var6);
               var4 += var6.weight;
            }
         }
      }

      if (var3.isEmpty()) {
         return null;
      } else {
         ThreadLocalRandom var11 = ThreadLocalRandom.current();
         int var12 = var11.nextInt(var4);
         FLPVDailyContracts.Template var13 = (FLPVDailyContracts.Template)var3.get(var3.size() - 1);

         for (FLPVDailyContracts.Template var16 : (List<FLPVDailyContracts.Template>)var3) {
            var12 -= var16.weight;
            if (var12 < 0) {
               var13 = var16;
               break;
            }
         }

         FLPVDailyContracts.Entry var15 = new FLPVDailyContracts.Entry();
         FLPVJobUnits.Job var17 = FLPVJobUnits.Job.byName(var13.job);
         var15.job = var17.name();
         var15.target = var13.target + (var13.targetMax > var13.target ? var11.nextInt(var13.targetMax - var13.target + 1) : 0);
         if (var17 == FLPVJobUnits.Job.ONLINE) {
            var15.target = Math.max(3600, var15.target / 3600 * 3600);
         }

         var15.reward = (int)Math.round((double)var13.reward * var15.target / var13.target * FLPVJobIncome.earnMoney());
         var15.tier = var13.tier;
         var15.xp = var13.xp;
         var15.title = var13.title.replace("%d", Integer.toString(var17 == FLPVJobUnits.Job.ONLINE ? var15.target / 3600 : var15.target));
         return var15;
      }
   }

   private static synchronized String reroll(ServerPlayer var0, int var1) {
      FLPVDailyContracts.PlayerDay var2 = dayOf(var0);
      if (var1 < 0 || var1 >= var2.list.size()) {
         return "Такого задания нет.";
      } else if (var2.rerolls >= 1) {
         return "Сегодня вы уже меняли задание.";
      } else {
         FLPVDailyContracts.Entry var3 = var2.list.get(var1);
         if (var3.paid) {
            return "Это задание уже выполнено.";
         } else {
            FLPVDailyContracts.Entry var4 = drawOne(var0, var3.tier, var2.list);
            if (var4 == null) {
               return "Другого задания этой сложности нет.";
            } else {
               var2.list.set(var1, var4);
               var2.rerolls++;
               dirty = true;
               return null;
            }
         }
      }
   }

   public static synchronized int doneToday(UUID var0) {
      FLPVDailyContracts.PlayerDay var1 = var0 == null ? null : state().players.get(var0.toString());
      int var2 = 0;
      if (var1 != null) {
         for (FLPVDailyContracts.Entry var4 : var1.list) {
            if (var4.paid) {
               var2++;
            }
         }
      }

      return var2;
   }

   public static synchronized int[] doneOf(ServerPlayer var0) {
      if (!config().enabled) {
         return new int[]{0, 0};
      } else {
         int var1 = 0;
         List<FLPVDailyContracts.Entry> var2 = dayOf(var0).list;

         for (FLPVDailyContracts.Entry var4 : var2) {
            if (var4.paid) {
               var1++;
            }
         }

         return new int[]{var1, var2.size()};
      }
   }

   private static boolean can(ServerPlayer var0, FLPVJobUnits.Job var1) {
      try {
         return switch (var1) {
            case BASE -> CrateYard.at(PvdOwner.of(var0)) != null;
            case CAPTIVE -> FLPVKpz.canArrest(var0);
            default -> true;
         };
      } catch (Throwable var3) {
         return false;
      }
   }

   private static boolean mayWeed(ServerPlayer var0) {
      try {
         return var0.hasPermissions(2) || FLPVOrgs.noRank(var0.getUUID()) || FLPVLevels.getRankLevel(var0.getUUID()) >= WeedConfig.get().minRankLevel;
      } catch (Throwable var2) {
         return false;
      }
   }

   public static void progress(ServerPlayer var0, FLPVJobUnits.Job var1, int var2) {
      try {
         FLPVBattlePass.onUnit(var0, var1, var2);
      } catch (Throwable var11) {
         FLPV.LOGGER.warn("Battle pass: XP of {} failed: {}", var1, var11.toString());
      }

      if (config().enabled) {
         boolean var3 = false;
         int var4 = 0;
         ArrayList var5 = new ArrayList();
         synchronized (FLPVDailyContracts.class) {
            for (FLPVDailyContracts.Entry var8 : dayOf(var0).list) {
               if (var8.job.equals(var1.name()) && var8.progress < var8.target) {
                  var8.progress = (int)Math.min((long)var8.target, (long)var8.progress + var2);
                  dirty = true;
                  if (var8.progress >= var8.target && !var8.paid) {
                     var8.paid = true;
                     var5.add(var8);
                  }
               }
            }

            if (!var5.isEmpty()) {
               FLPVDailyContracts.PlayerDay var14 = dayOf(var0);
               if (!var14.full && var14.list.stream().allMatch(var0x -> var0x.paid)) {
                  var3 = var14.full = true;
                  String var16 = var0.getUUID().toString();
                  String var9 = LocalDate.parse(FLPVDailyClock.today()).minusDays(1L).toString();
                  var4 = var9.equals(state().lastFull.get(var16)) ? state().streak.getOrDefault(var16, 0) + 1 : 1;
                  state().streak.put(var16, var4);
                  state().lastFull.put(var16, FLPVDailyClock.today());
               }

               flush();
            }
         }

         for (FLPVDailyContracts.Entry var15 : (List<FLPVDailyContracts.Entry>)var5) {
            pay(var0, var15);
         }

         if (var3) {
            allDone(var0, var4);
         }
      }
   }

   private static void allDone(ServerPlayer var0, int var1) {
      int var2 = FLPVBattlePass.scaled(config().allXp);
      FLPVBattlePass.addXp(var0, var2);
      String var3 = "";
      if (config().streakDays > 0 && var1 % config().streakDays == 0) {
         List var4 = CaseSkins.cases();
         CaseSkins.Case var5 = (CaseSkins.Case)var4.get(ThreadLocalRandom.current().nextInt(var4.size()));
         if (FLPVSkinMarket.grantFreeCase(var0.getUUID(), var5.gunId())) {
            var3 = " За " + var1 + " дней подряд вам кейс «" + var5.gunName() + "»: МАРКЕТ > КЕЙСЫ.";
         }
      }

      var0.sendSystemMessage(Component.literal("§6[Задания] §aВсе задания дня выполнены: §e+" + var2 + " XP§a, дней подряд: §e" + var1 + "§a." + var3));
      var0.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.MASTER, 0.7F, 1.1F);
   }

   private static void pay(ServerPlayer var0, FLPVDailyContracts.Entry var1) {
      int var2 = FLPVBattlePass.scaled(var1.xp);
      FLPVBattlePass.addXp(var0, var2);
      FLPVPromotion.addCounter(var0, "daily", 1);
      boolean var3 = var1.reward <= 0 || credit(var0, var1.reward, var1.title);
      if (!var3) {
         synchronized (FLPVDailyContracts.class) {
            state().owed.merge(var0.getUUID().toString(), (long)var1.reward, Long::sum);
            dirty = true;
            flush();
         }
      }

      var0.sendSystemMessage(
         Component.literal(
            "§6[Задания] §aЗадание выполнено: §f«"
               + var1.title
               + "»§a, §e+"
               + var2
               + " XP§a. "
               + (
                  var1.reward <= 0
                     ? ""
                     : (var3 ? "Награда: §e+" + var1.reward + " $" : "§eНаграда " + var1.reward + " $ ждёт: приложение БАТЛПАСС > ЗАДАНИЯ ДНЯ")
               )
         )
      );
      var0.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.MASTER, 0.6F, 1.3F);
      FLPVActionLog.log(
         var0.getGameProfile().getName(),
         "Контракты",
         "задание дня выполнено",
         var1.title + (var1.reward > 0 ? ", +" + var1.reward + " $" + (var3 ? "" : " (ждёт)") : "")
      );
   }

   private static boolean credit(ServerPlayer var0, long var1, String var3) {
      if (!FLPVRecruitPath.credit(var0, var1, "Задание дня: " + var3)) {
         return false;
      } else {
         FLPVDailyTop.earned(var0, var1);
         FLPVOrgs.onEarned(var0.getUUID(), var1);
         return true;
      }
   }

   private static void payOwed(ServerPlayer var0) {
      long var1;
      synchronized (FLPVDailyContracts.class) {
         Long var4 = state().owed.remove(var0.getUUID().toString());
         if (var4 == null || var4 <= 0L) {
            return;
         }

         var1 = var4;
         dirty = true;
         flush();
      }

      if (!credit(var0, var1, "награда за задания")) {
         synchronized (FLPVDailyContracts.class) {
            state().owed.merge(var0.getUUID().toString(), var1, Long::sum);
            dirty = true;
            flush();
         }
      } else {
         var0.sendSystemMessage(Component.literal("§6[Задания] §aНаграда за задания зачислена: §e+" + var1 + " $"));
      }
   }

   public static void handle(ServerPlayer var0, int var1, FriendlyByteBuf var2) {
      if (var1 == 2) {
         synchronized (FLPVDailyContracts.class) {
            long var4 = System.currentTimeMillis();
            Long var6 = LAST_CLAIM.get(var0.getUUID());
            if (var6 != null && var4 - var6 < 2000L) {
               return;
            }

            LAST_CLAIM.put(var0.getUUID(), var4);
         }

         payOwed(var0);
      } else if (var1 == 3) {
         String var9 = reroll(var0, var2.readVarInt());
         if (var9 != null) {
            var0.displayClientMessage(Component.literal("§e" + var9), true);
         }
      }

      send(var0);
   }

   public static void send(ServerPlayer var0) {
      ArrayList var1 = new ArrayList();
      long var2;
      String var4;
      int var5;
      int var6;
      synchronized (FLPVDailyContracts.class) {
         for (FLPVDailyContracts.Entry var9 : dayOf(var0).list) {
            FLPVDailyContracts.Entry var10 = new FLPVDailyContracts.Entry();
            var10.job = var9.job;
            var10.title = var9.title;
            var10.target = var9.target;
            var10.progress = var9.progress;
            var10.reward = var9.reward;
            var10.paid = var9.paid;
            var10.tier = var9.tier;
            var10.xp = FLPVBattlePass.scaled(var9.xp);
            var1.add(var10);
         }

         var2 = state().owed.getOrDefault(var0.getUUID().toString(), 0L);
         var4 = state().day;
         var5 = dayOf(var0).rerolls;
         String var14 = state().lastFull.get(var0.getUUID().toString());
         LocalDate var15 = LocalDate.parse(FLPVDailyClock.today());
         var6 = var14 == null || !var14.equals(var15.toString()) && !var14.equals(var15.minusDays(1L).toString())
            ? 0
            : state().streak.getOrDefault(var0.getUUID().toString(), 0);
      }

      int var13 = FLPVSkinMarket.foundCount(var0.getUUID());
      FLPVApps.send(var0, "ctr", 1, var7 -> {
         var7.writeUtf(var4, 16);
         var7.writeLong(FLPVDailyClock.msToNextDay());
         var7.writeVarInt(var1.size());

         for (FLPVDailyContracts.Entry var9x : (List<FLPVDailyContracts.Entry>)var1) {
            var7.writeUtf(var9x.title, 120);
            var7.writeUtf(var9x.job, 16);
            var7.writeVarInt(var9x.target);
            var7.writeVarInt(var9x.progress);
            var7.writeVarInt(var9x.reward);
            var7.writeBoolean(var9x.paid);
         }

         var7.writeLong(var2);
         var7.writeVarInt(var13);

         for (FLPVDailyContracts.Entry var11 : (List<FLPVDailyContracts.Entry>)var1) {
            var7.writeByte(var11.tier);
            var7.writeVarInt(var11.xp);
         }

         var7.writeVarInt(FLPVBattlePass.scaled(config().allXp));
         var7.writeVarInt(Math.max(0, 1 - var5));
         var7.writeVarInt(var6);
         var7.writeVarInt(config().streakDays);
      });
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END && ++ticks % 20 == 0) {
         try {
            synchronized (FLPVDailyContracts.class) {
               state();
            }

            if (ticks % 400 == 0) {
               HashMap<String, Long> var9;
               synchronized (FLPVDailyContracts.class) {
                  var9 = state().owed.isEmpty() ? null : new HashMap<>(state().owed);
               }

               if (var9 != null) {
                  MinecraftServer var10 = var0.getServer();

                  for (String var4 : var9.keySet()) {
                     ServerPlayer var5 = var10.getPlayerList().getPlayer(UUID.fromString(var4));
                     if (var5 != null) {
                        payOwed(var5);
                     }
                  }
               }
            }

            if (ticks % 600 == 0) {
               flush();
            }
         } catch (Throwable var8) {
            FLPV.LOGGER.warn("Contracts: tick failed: {}", var8.toString());
         }
      }
   }

   @SubscribeEvent
   public static void onServerStopping(ServerStoppingEvent var0) {
      flush();
   }

   public static synchronized void testReset() {
      config = new FLPVDailyContracts.Config();
      state = new FLPVDailyContracts.State();
      state.day = FLPVDailyClock.today();
      dirty = false;
      LAST_CLAIM.clear();
   }

   public static synchronized void testSet(ServerPlayer var0, FLPVJobUnits.Job var1, int var2, int var3) {
      FLPVDailyContracts.PlayerDay var4 = new FLPVDailyContracts.PlayerDay();
      var4.name = var0.getGameProfile().getName();
      FLPVDailyContracts.Entry var5 = new FLPVDailyContracts.Entry();
      var5.job = var1.name();
      var5.title = "Тест " + var1.name();
      var5.target = var2;
      var5.reward = var3;
      var4.list.add(var5);
      state().players.put(var0.getUUID().toString(), var4);
   }

   public static synchronized int[] testProgress(ServerPlayer var0, FLPVJobUnits.Job var1) {
      for (FLPVDailyContracts.Entry var3 : dayOf(var0).list) {
         if (var3.job.equals(var1.name())) {
            return new int[]{var3.progress, var3.target, var3.paid ? 1 : 0};
         }
      }

      return null;
   }

   public static synchronized int testCount(ServerPlayer var0) {
      return dayOf(var0).list.size();
   }

   public static final class Config {
      public int version = 6;
      public boolean enabled = true;
      public int perPlayer = 5;
      public int[] tiers = new int[]{2, 2, 1};
      public int allXp = 300;
      public int streakDays = 7;
      public List<FLPVDailyContracts.Template> templates = FLPVDailyContracts.defaults();
      public double caseDropChance = 0.001;
      public int caseDropsPerDay = 1;
      public int caseDropGapMinutes = 20;
   }

   static final class Entry {
      String job = "";
      String title = "";
      int target;
      int progress;
      int reward;
      boolean paid;
      int tier;
      int xp;
   }

   static final class PlayerDay {
      String name = "";
      List<FLPVDailyContracts.Entry> list = new ArrayList<>();
      int rerolls;
      boolean full;
   }

   static final class State {
      int version = 1;
      String day = "";
      Map<String, FLPVDailyContracts.PlayerDay> players = new HashMap<>();
      Map<String, Long> owed = new HashMap<>();
      Map<String, Integer> drops = new HashMap<>();
      Map<String, Long> lastDrop = new HashMap<>();
      Map<String, Integer> streak = new HashMap<>();
      Map<String, String> lastFull = new HashMap<>();
   }

   public static final class Template {
      public String job = "";
      public String title = "";
      public int target = 1;
      public int targetMax = 1;
      public int reward = 1;
      public int weight = 1;
      public int tier;
      public int xp;

      Template() {
      }

      Template(FLPVJobUnits.Job var1, String var2, int var3, int var4, int var5) {
         this.job = var1.name();
         this.title = var2;
         this.target = var3;
         this.targetMax = var4;
         this.reward = var5;
      }
   }
}
