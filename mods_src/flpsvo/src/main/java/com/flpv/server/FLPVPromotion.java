package com.flpv.server;

import com.flpv.FLPV;
import com.flpv.apps.FLPVJson;
import com.flpv.contracts.FLPVDailyContracts;
import com.flpv.contracts.FLPVJobUnits;
import com.flpv.data.FLPVRanks;
import com.flpv.data.FLPVSignatureData;
import com.flpv.data.FLPVSoldierCard;
import com.flpv.data.FLPVTeam;
import com.flpv.data.PromotionData;
import com.flpv.data.Zone;
import com.flpv.data.ZoneType;
import com.flpv.faction.FLPVDossier;
import com.flpv.faction.FLPVFactionLog;
import com.flpv.faction.FLPVServiceRecord;
import com.flpv.kpz.FLPVKpz;
import com.flpv.leaderboard.FLPVDailyTop;
import com.flpv.org.FLPVOrgs;
import com.flpv.server.admin.FLPVActionLog;
import com.flpv.server.moderation.FLPVAfk;
import com.flpv.server.network.ServerNetworkHelper;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import java.io.BufferedReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.server.ServerLifecycleHooks;

public final class FLPVPromotion {
   private static final int[][] NORMS = new int[][]{
      null,
      {30, 10, 8, 0, 0, 1, 0, 0, 0},
      {45, 10, 0, 10, 0, 2, 1, 0, 0},
      {60, 20, 10, 10, 10, 2, 1, 0, 0},
      {75, 20, 15, 15, 10, 3, 0, 10, 0},
      {90, 30, 20, 15, 15, 4, 1, 0, 0},
      {105, 30, 20, 25, 20, 5, 2, 0, 0},
      {120, 40, 25, 30, 20, 6, 2, 0, 0},
      {135, 40, 25, 30, 25, 7, 0, 0, 1},
      {150, 50, 30, 30, 30, 8, 0, 0, 1},
      {165, 50, 30, 40, 30, 9, 0, 0, 1},
      {180, 60, 35, 40, 35, 10, 0, 0, 2},
      {195, 60, 40, 45, 40, 12, 0, 0, 2},
      {210, 70, 40, 50, 45, 14, 0, 0, 3}
   };
   private static final String[] OLD_BOOK = new String[]{
      null,
      "kpp:1800,money:500,captures:1",
      "tour_conduct:5",
      "captures:3,money:1250,kills:3,weapon_issue_conduct:5",
      "captures:5,kills:5,tour_conduct:5,training_help:3",
      "captures:5,kills:10,kpp:1800,instruction_conduct:5,driving_exam_conduct:3",
      "captures:5,kills:15,hold_time:3600,driving_exam_conduct:5",
      "captures:5,kills:25,hold_time:7200,training_help:5,driving_exam_conduct:3,weapon_issue_conduct:3",
      "captures:6,kills:35,hold_time:10800,general_confirm:10",
      "captures:8,kills:50,hold_time:14400,general_confirm:15",
      "captures:10,kills:150,hold_time:18000,general_confirm:20",
      "captures:20,kills:200,hold_time:24000,general_confirm:25",
      "captures:40,kills:300,hold_time:30000,general_confirm:25",
      "captures:50,kills:500,hold_time:36000,general_confirm:30"
   };
   static final int BOOK = 2;
   private static final Map<UUID, FLPVPromotion.Prog> PROGRESS = new ConcurrentHashMap<>();
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static Path file;
   private static volatile boolean dirty = false;
   private static volatile boolean dirtyClock = false;
   private static long lastTickMs = 0L;
   private static long lastSaveMs = 0L;
   public static final int EARLY_HOURS = 12;
   public static final int EARLY_KPP_SECONDS = 900;
   public static long testNow;
   public static final int PARTICIPATION_SECONDS = 180;
   public static final int PARTICIPATION_KILLS = 1;
   public static final int PARTICIPATION_SQUARE_SECONDS = 600;
   private static final Map<UUID, FLPVPromotion.FightRec> FIGHTS = new ConcurrentHashMap<>();
   public static final int AUTO_PROMOTE_MAX_LEVEL = 13;
   public static final int AUTO_PROMOTE_EVERY_SECONDS = 10;
   public static volatile boolean autoPromoteEnabled = true;
   private static int autoSeconds;
   public static final int TASK_DOLLARS = 40;
   public static final int TASK_PAID_BELOW = 3;
   private static long lastFailLogMs;
   public static final int STAFF_SIGN_SECONDS = 600;
   public static final int STAFF_EXAM_SECONDS = 2700;
   public static final String STAFF = "Штаб";
   private static final String STAFF_CLOCK = "staff_clock";
   public static final long STAMP_COOLDOWN_MS = 180000L;
   private static final Map<UUID, Long> LAST_STAMP = new ConcurrentHashMap<>();

   private FLPVPromotion() {
   }

   public static List<FLPVPromotion.TaskDef> getTasks(int var0) {
      ArrayList var1 = new ArrayList();
      if (var0 >= 0 && var0 < 14) {
         String var2 = "r" + var0 + "_";
         switch (var0) {
            case 0:
               var1.add(
                  FLPVPromotion.TaskDef.signatures(
                     var2 + "obstacle",
                     "Полоса препятствий",
                     "Пройти тренировочную полосу препятствий на полигоне части. Засчитывает инструктор подписью или пробегите её сами по меткам (старт — зелёный круг).",
                     1,
                     3,
                     "Инструктор (Специалист+)"
                  )
               );
               var1.add(
                  FLPVPromotion.TaskDef.signatures(
                     var2 + "tour", "Экскурсия по базе", "Пройти ознакомительную экскурсию по расположению гарнизона.", 1, 1, "Рядовой+"
                  )
               );
               var1.add(
                  FLPVPromotion.TaskDef.signatures(
                     var2 + "instruction",
                     "Базовый инструктаж",
                     "Получить вводный инструктаж по уставу и правилам гарнизона.",
                     1,
                     3,
                     "Инструктор (Специалист+)"
                  )
               );
               var1.add(
                  FLPVPromotion.TaskDef.timer(
                     var2 + "base_time", "Служба на базе (35 мин)", "Провести суммарно 35 минут активной службы на территории базы.", ZoneType.BASE, 2100
                  )
               );
               break;
            default:
               norms(var1, var2, var0);
         }

         return var1;
      } else {
         return var1;
      }
   }

   private static void norms(List<FLPVPromotion.TaskDef> var0, String var1, int var2) {
      int[] var3 = NORMS[var2];
      if (var2 == 1) {
         var0.add(
            FLPVPromotion.TaskDef.signatures(var1 + "range", "Экзамен на оружие", "Сдать экзамен на оружие у лицензиара.", 1, 3, "Инструктор (Специалист+)")
         );
      }

      if (var2 == 2) {
         var0.add(
            FLPVPromotion.TaskDef.signatures(var1 + "driving_exam", "Экзамен по вождению", "Сдать экзамен на вождение у лицензиара.", 1, 5, "Мл. Сержант+")
         );
         var0.add(
            FLPVPromotion.TaskDef.counter(
               var1 + "unit_join", "Вступить в подразделение", "Вступить в любое подразделение. Попросите командира пригласить вас.", 1
            )
         );
      }

      var0.add(
         FLPVPromotion.TaskDef.counter(
            var1 + "shifts", "Завод: " + var3[1] + " смен", "Отработать " + var3[1] + " смен на станках завода. Засчитывается нормами по 10 смен.", var3[1]
         )
      );
      if (var3[2] > 0) {
         var0.add(FLPVPromotion.TaskDef.counter(var1 + "ore", "Шахта: " + var3[2] + " руды", "Добыть " + var3[2] + " руды в жилах шахты.", var3[2]));
      }

      if (var3[3] > 0) {
         var0.add(
            FLPVPromotion.TaskDef.counter(
               var1 + "side",
               "Подработка: " + var3[3] + " очков",
               "Любая подработка на выбор. Рейс дальнобоя или угон 15 очков, смена лесоруба 10, ящик снабжения 5, закладка или смена рамщика 3, пачка фанеры 2, три ящика на складе 1.",
               var3[3]
            )
         );
      }

      if (var3[7] > 0) {
         var0.add(
            FLPVPromotion.TaskDef.timer(
               var1 + "kpp", "Пост на КПП: " + var3[7] + " мин", "Отстоять " + var3[7] + " минут на посту КПП.", ZoneType.CHECKPOINT, var3[7] * 60
            )
         );
      }

      if (var3[4] > 0) {
         var0.add(
            FLPVPromotion.TaskDef.timer(
               var1 + "fight",
               "Бой за квадрат: " + var3[4] + " мин",
               "Провести " + var3[4] + " минут в квадрате, за который идёт бой.",
               ZoneType.CAPTURE_POINT,
               var3[4] * 60
            )
         );
      }

      var0.add(
         FLPVPromotion.TaskDef.counter(
            var1 + "kills",
            "Убить противников: " + var3[5],
            "Убить врагов где угодно, не только на захвате. Мародёры и охрана вражеского конвоя тоже считаются.",
            var3[5]
         )
      );
      if (var3[8] > 0) {
         var0.add(
            FLPVPromotion.TaskDef.counter(
               var1 + "hunt", "Охота на технику: " + var3[8], "Подбить технику врага или сдать ящик конвоя. Нейтральная поставка тоже подходит.", var3[8]
            )
         );
      }

      if (var3[6] > 0) {
         var0.add(
            FLPVPromotion.TaskDef.counter(
               var1 + "daily", "Задания дня: " + var3[6], "Выполнить задания дня: планшет, «Батлпасс». Сделанные сегодня уже засчитаны.", var3[6]
            )
         );
      }

      var0.add(
         FLPVPromotion.TaskDef.timer(
            var1 + "service", "Служба: " + var3[0] + " мин", "Отслужить " + var3[0] + " минут в этом звании. Время АФК не считается.", null, var3[0] * 60
         )
      );
   }

   public static void onJob(ServerPlayer var0, FLPVJobUnits.Job var1, int var2) {
      switch (var1) {
         case SHIFT:
            addCounter(var0, "shifts", var2);
            break;
         case VEIN:
            addCounter(var0, "ore", var2);
            break;
         case TRUCK:
         case UGON:
            addSide(var0, 1500 * var2);
            break;
         case CRATE:
            addSide(var0, 500 * var2);
            break;
         case WEED:
            addSide(var0, 300 * var2);
            break;
         case NEUTRAL:
            addSide(var0, 1500 * var2);
            addCounter(var0, "hunt", var2);
            break;
         case VEHICLE:
            addCounter(var0, "hunt", var2);
      }
   }

   public static void addSide(ServerPlayer var0, int var1) {
      if (var0 != null && var1 > 0) {
         int var2 = FLPVLevels.getRankLevel(var0.getUUID());
         if (findTask(var2, "r" + var2 + "_side") != null) {
            FLPVPromotion.Prog var3 = prog(var0.getUUID(), var2);
            int var4 = var3.seconds.getOrDefault("side_part", 0) + var1;
            var3.seconds.put("side_part", var4 % 100);
            dirty = true;
            addCounter(var0, "side", var4 / 100);
         }
      }
   }

   private static void carryOver(FLPVPromotion.Prog var0, int var1) {
      if (var1 >= 1 && var1 < OLD_BOOK.length) {
         String var2 = "r" + var1 + "_";
         String[] var3 = OLD_BOOK[var1].split(",");
         double var4 = 0.0;

         for (String var9 : var3) {
            String var10 = var2 + var9.substring(0, var9.indexOf(58));
            List var11 = var0.sigs.get(var10);
            int var12 = Math.max(var11 == null ? 0 : var11.size(), Math.max(var0.counters.getOrDefault(var10, 0), var0.seconds.getOrDefault(var10, 0)));
            var4 += Math.min(1.0, (double)var12 / Integer.parseInt(var9.substring(var9.indexOf(58) + 1))) / var3.length;
         }

         var0.seconds.remove(var2 + "kpp");

         for (FLPVPromotion.TaskDef var14 : getTasks(var1)) {
            if (var14.type != PromotionData.TaskType.SIGNATURES && !var14.id.endsWith("_unit_join") && !var14.id.endsWith("_daily")) {
               (var14.type == PromotionData.TaskType.COUNTER ? var0.counters : var0.seconds)
                  .merge(var14.id, (int)(var4 * var14.requiredCount + 1.0E-6), (var1x, var2x) -> Math.min(var14.requiredCount, Math.max(var1x, var2x)));
            }
         }
      }
   }

   static FLPVLicenses.License licence(FLPVPromotion.TaskDef var0) {
      if (var0.type != PromotionData.TaskType.SIGNATURES) {
         return null;
      } else if (var0.id.endsWith("_driving_exam")) {
         return FLPVLicenses.License.GROUND;
      } else {
         return !var0.id.endsWith("_range") && !var0.id.endsWith("_weapon_issue") ? null : FLPVLicenses.License.WEAPON;
      }
   }

   public static FLPVPromotion.TaskDef findTask(int var0, String var1) {
      for (FLPVPromotion.TaskDef var3 : getTasks(var0)) {
         if (var3.id.equals(var1)) {
            return var3;
         }
      }

      return null;
   }

   public static void flush() {
      if (dirty || dirtyClock) {
         save();
      }
   }

   public static synchronized void init() {
      try {
         Path var0 = FMLPaths.CONFIGDIR.get().resolve("flpv");
         if (!Files.exists(var0)) {
            Files.createDirectories(var0);
         }

         file = var0.resolve("promotion.json");
         load();
      } catch (Exception var1) {
         FLPV.LOGGER.error("Failed to init FLPVPromotion", var1);
      }
   }

   private static void load() {
      PROGRESS.clear();
      if (file != null && Files.exists(file)) {
         try (BufferedReader var0 = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            Map<String, FLPVPromotion.Prog> var1 = (Map<String, FLPVPromotion.Prog>)GSON.fromJson(var0, (new TypeToken<Map<String, FLPVPromotion.Prog>>() {}).getType());
            if (var1 != null) {
               for (Entry var3 : var1.entrySet()) {
                  try {
                     FLPVPromotion.Prog var4 = var3.getValue() == null ? new FLPVPromotion.Prog() : (FLPVPromotion.Prog)var3.getValue();
                     if (var4.counters == null) {
                        var4.counters = new HashMap<>();
                     }

                     if (var4.seconds == null) {
                        var4.seconds = new HashMap<>();
                     }

                     if (var4.sigs == null) {
                        var4.sigs = new HashMap<>();
                     }

                     if (var4.paid == null) {
                        var4.paid = new HashSet<>();
                     }

                     PROGRESS.put(UUID.fromString((String)var3.getKey()), var4);
                  } catch (Exception var6) {
                  }
               }
            }
         } catch (Exception var8) {
            FLPV.LOGGER.error("Failed to load promotion.json", var8);
         }
      }
   }

   public static synchronized void save() {
      if (file != null) {
         try {
            HashMap var0 = new HashMap();

            for (Entry var2 : PROGRESS.entrySet()) {
               var0.put(((UUID)var2.getKey()).toString(), (FLPVPromotion.Prog)var2.getValue());
            }

            FLPVJson.writeText(file, GSON.toJson(var0));
            dirtyClock = false;
            dirty = false;
         } catch (Exception var3) {
            FLPV.LOGGER.error("Failed to save promotion.json", var3);
         }
      }
   }

   private static FLPVPromotion.Prog prog(UUID var0, int var1) {
      FLPVPromotion.Prog var2 = PROGRESS.computeIfAbsent(var0, var1x -> {
         FLPVPromotion.Prog var2x = new FLPVPromotion.Prog();
         var2x.rankLevelAtProg = var1;
         var2x.book = 2;
         return var2x;
      });
      if (var2.rankLevelAtProg != var1) {
         var2.rankLevelAtProg = var1;
         var2.counters.clear();
         var2.seconds.clear();
         var2.sigs.clear();
         dirty = true;
      }

      if (var2.book < 2) {
         var2.book = 2;
         carryOver(var2, var1);
         dirty = true;
      }

      return var2;
   }

   private static int getVal(UUID var0, int var1, FLPVPromotion.TaskDef var2) {
      FLPVPromotion.Prog var3 = prog(var0, var1);
      if (var2.type == PromotionData.TaskType.TIMER_IN_ZONE) {
         return var3.seconds.getOrDefault(var2.id, 0);
      } else if (var2.type == PromotionData.TaskType.COUNTER) {
         if (!var2.id.endsWith("_unit_join")) {
            return var2.id.endsWith("_daily")
               ? Math.max(var3.counters.getOrDefault(var2.id, 0), FLPVDailyContracts.doneToday(var0))
               : var3.counters.getOrDefault(var2.id, 0);
         } else {
            FLPVRanks.Subdivision var7 = FLPVUnits.getUnit(var0);
            return var7 != null && var7 != FLPVRanks.Subdivision.NONE ? 1 : Math.min(1, var3.counters.getOrDefault(var2.id, 0));
         }
      } else {
         List var4 = var3.sigs.get(var2.id);
         int var5 = var4 == null ? 0 : var4.size();
         if (var2.id.endsWith("_obstacle") && var3.counters.getOrDefault(var2.id, 0) > 0) {
            var5 = Math.max(var5, var2.requiredCount);
         }

         FLPVLicenses.License var6 = licence(var2);
         if (var6 != null && var5 < var2.requiredCount && FLPVLicenses.has(var0, var6)) {
            var5 = var2.requiredCount;
         }

         return var5;
      }
   }

   public static synchronized int[] bookStatus(UUID var0, int var1) {
      List<FLPVPromotion.TaskDef> var2 = getTasks(var1);
      int var3 = 0;
      int var4 = -1;
      int var5 = 0;
      int var6 = 0;

      for (int var7 = 0; var7 < var2.size(); var7++) {
         FLPVPromotion.TaskDef var8 = (FLPVPromotion.TaskDef)var2.get(var7);
         int var9 = getVal(var0, var1, var8);
         int var10 = required(var8);
         if (var9 >= var10) {
            var3++;
         } else if (var4 < 0) {
            var4 = var7;
            var5 = var9;
            var6 = var10;
         }
      }

      return new int[]{var3, var2.size(), var4, var5, var6};
   }

   public static synchronized int[] taskValue(UUID var0, int var1, int var2) {
      List var3 = getTasks(var1);
      if (var2 >= 0 && var2 < var3.size()) {
         FLPVPromotion.TaskDef var4 = (FLPVPromotion.TaskDef)var3.get(var2);
         return new int[]{getVal(var0, var1, var4), required(var4)};
      } else {
         return null;
      }
   }

   public static synchronized int fights(UUID var0) {
      FLPVPromotion.Prog var1 = var0 == null ? null : PROGRESS.get(var0);
      return var1 != null && var1.fights != null ? var1.fights.size() : 0;
   }

   public static String bookDescription(FLPVPromotion.TaskDef var0) {
      return early(var0, var0.description == null ? "" : var0.description);
   }

   public static String bookTitle(FLPVPromotion.TaskDef var0) {
      return early(var0, var0.title);
   }

   public static boolean isTaskComplete(UUID var0, FLPVPromotion.TaskDef var1, int var2) {
      return getVal(var0, var2, var1) >= required(var1);
   }

   static boolean shortKpp(FLPVPromotion.TaskDef var0) {
      return var0.type == PromotionData.TaskType.TIMER_IN_ZONE
         && var0.zoneType == ZoneType.CHECKPOINT
         && var0.requiredCount > 900
         && FLPVWipe.firstHours(12, testNow > 0L ? testNow : System.currentTimeMillis());
   }

   public static int required(FLPVPromotion.TaskDef var0) {
      return shortKpp(var0) ? 900 : var0.requiredCount;
   }

   private static String early(FLPVPromotion.TaskDef var0, String var1) {
      return !shortKpp(var0) ? var1 : var1.replace(var0.requiredCount / 60 + " мин", "15 мин");
   }

   public static void addCounter(ServerPlayer var0, String var1, int var2) {
      if (var0 != null && var2 > 0) {
         UUID var3 = var0.getUUID();
         int var4 = FLPVLevels.getRankLevel(var3);
         String var5 = "r" + var4 + "_" + var1;
         FLPVPromotion.TaskDef var6 = findTask(var4, var5);
         if (var6 != null) {
            FLPVPromotion.Prog var7 = prog(var3, var4);
            int var8 = var7.counters.getOrDefault(var5, 0);
            int var9 = Math.min(var6.requiredCount, var8 + var2);
            var7.counters.put(var5, var9);
            dirty = true;
            if (var9 >= var6.requiredCount && var8 < var6.requiredCount) {
               var0.sendSystemMessage(Component.literal("§a[Отчётная книга] Норматив выполнен: §f" + var6.title));
            }

            ServerNetworkHelper.updateReportBook(var0, buildView(var0));
         }
      }
   }

   public static void addCounter(UUID var0, String var1, int var2) {
      if (var0 != null && var2 > 0) {
         MinecraftServer var3 = ServerLifecycleHooks.getCurrentServer();
         ServerPlayer var4 = var3 == null ? null : var3.getPlayerList().getPlayer(var0);
         if (var4 != null) {
            addCounter(var4, var1, var2);
         } else {
            int var5 = FLPVLevels.getRankLevel(var0);
            String var6 = "r" + var5 + "_" + var1;
            FLPVPromotion.TaskDef var7 = findTask(var5, var6);
            if (var7 != null) {
               FLPVPromotion.Prog var8 = prog(var0, var5);
               var8.counters.put(var6, Math.min(var7.requiredCount, var8.counters.getOrDefault(var6, 0) + var2));
               dirty = true;
            }
         }
      }
   }

   public static void addEarnings(UUID var0, long var1) {
      if (var1 > 0L) {
         FLPVDailyTop.earned(var0, var1);
         addCounter(var0, "money", (int)Math.min(2147483647L, var1));
         FLPVNewbies.onEarned(var0, var1);
         FLPVOrgs.onEarned(var0, var1);
      }
   }

   public static void captureParticipation(ServerPlayer var0, String var1) {
      if (var0 != null && var1 != null) {
         FLPVPromotion.Prog var2 = prog(var0.getUUID(), FLPVLevels.getRankLevel(var0.getUUID()));
         if (var2.fights.add(var1)) {
            dirty = true;
            addCounter(var0, "captures", 1);
         }
      }
   }

   private static FLPVPromotion.FightRec fightRec(ServerPlayer var0, String var1) {
      FLPVPromotion.FightRec var2 = FIGHTS.computeIfAbsent(var0.getUUID(), var0x -> new FLPVPromotion.FightRec());
      if (!var1.equals(var2.fight)) {
         var2.fight = var1;
         var2.seconds = 0;
         var2.kills = 0;
         var2.points = 0;
         var2.square = 0;
      }

      return var2;
   }

   private static void checkParticipation(ServerPlayer var0, FLPVPromotion.FightRec var1) {
      if (var1.seconds >= 180 || var1.square >= 600 || var1.kills >= 1 && var1.points >= 1) {
         captureParticipation(var0, var1.fight);
      }
   }

   public static void captureSecond(ServerPlayer var0, String var1) {
      if (var0 != null && var1 != null) {
         FLPVPromotion.FightRec var2 = fightRec(var0, var1);
         var2.seconds++;
         checkParticipation(var0, var2);
         fightTime(var0, var2);
      }
   }

   private static void fightTime(ServerPlayer var0, FLPVPromotion.FightRec var1) {
      long var2 = System.currentTimeMillis();
      long var4 = var2 - var1.fightAt;
      if (var4 >= 200L) {
         var1.fightAt = var2;
         if (var4 > 5000L) {
            var4 = 1000L;
         }

         if ((var1.taskPart += var4) >= 60000L) {
            var1.taskPart -= 60000L;
            FLPVJobUnits.task(var0, FLPVJobUnits.Job.FIGHT, 1);
         }

         int var6 = FLPVLevels.getRankLevel(var0.getUUID());
         FLPVPromotion.TaskDef var7 = findTask(var6, "r" + var6 + "_fight");
         if (var7 != null) {
            var1.fightPart += var4;
            int var8 = (int)(var1.fightPart / 1000L);
            var1.fightPart %= 1000L;
            if (var8 > 0) {
               addSeconds(var0, var6, var7, var8);
            }
         }
      }
   }

   public static void squareSecond(ServerPlayer var0, String var1) {
      if (var0 != null && var1 != null) {
         FLPVPromotion.FightRec var2 = fightRec(var0, var1);
         var2.seenMs = System.currentTimeMillis();
         var2.square++;
         checkParticipation(var0, var2);
         fightTime(var0, var2);
      }
   }

   public static void captureKill(ServerPlayer var0, String var1) {
      if (var0 != null && var1 != null) {
         FLPVPromotion.FightRec var2 = fightRec(var0, var1);
         var2.kills++;
         checkParticipation(var0, var2);
      }
   }

   public static void capturePoint(ServerPlayer var0, String var1) {
      if (var0 != null && var1 != null) {
         FLPVPromotion.FightRec var2 = fightRec(var0, var1);
         var2.points++;
         checkParticipation(var0, var2);
      }
   }

   public static void addHoldSeconds(ServerPlayer var0, int var1) {
      if (var0 != null && var1 > 0) {
         int var2 = FLPVLevels.getRankLevel(var0.getUUID());
         String var3 = "r" + var2 + "_hold_time";
         FLPVPromotion.TaskDef var4 = findTask(var2, var3);
         if (var4 != null) {
            addSeconds(var0, var2, var4, var1);
         }
      }
   }

   private static void addSeconds(ServerPlayer var0, int var1, FLPVPromotion.TaskDef var2, int var3) {
      String var4 = var2.id;
      FLPVPromotion.Prog var5 = prog(var0.getUUID(), var1);
      int var6 = var5.seconds.getOrDefault(var4, 0);
      if (var6 < var2.requiredCount) {
         int var7 = Math.min(var2.requiredCount, var6 + var3);
         var5.seconds.put(var4, var7);
         dirty = true;
         if (var7 >= var2.requiredCount) {
            var0.sendSystemMessage(Component.literal("§a[Отчётная книга] Норматив выполнен: §f" + var2.title));
         }

         if (var7 >= var2.requiredCount || var7 / 10 != var6 / 10) {
            ServerNetworkHelper.updateReportBook(var0, buildView(var0));
         }
      }
   }

   static boolean inTimerZone(ServerPlayer var0, ZoneType var1) {
      String var2 = var0.level().dimension().location().toString();
      double var3 = var0.getX();
      double var5 = var0.getY();
      double var7 = var0.getZ();

      for (Zone var10 : FLPVZones.all()) {
         if (var10.type == var1
            && (var10.dimension == null || var10.dimension.equals(var2))
            && !(var3 < var10.minX)
            && !(var3 > var10.maxX)
            && !(var7 < var10.minZ)
            && !(var7 > var10.maxZ)
            && var5 >= var10.minY - 3.0
            && var5 <= Math.max(var10.maxY, var10.minY + 8.0)) {
            return true;
         }
      }

      return false;
   }

   public static void setSecondsForTests(UUID var0, String var1, int var2) {
      prog(var0, FLPVLevels.getRankLevel(var0)).seconds.put(var1, var2);
      dirty = true;
   }

   public static void addObstacleCompletion(ServerPlayer var0) {
      addCounter(var0, "obstacle", 1);
   }

   public static void addShootingRangeCompletion(ServerPlayer var0) {
      addCounter(var0, "range", 1);
   }

   public static void addCaptureParticipation(ServerPlayer var0) {
      addCounter(var0, "captures", 1);
   }

   public static void addWarTokens(ServerPlayer var0, int var1) {
      addCounter(var0, "tokens", var1);
   }

   public static void onEnemyKill(ServerPlayer var0) {
      addCounter(var0, "kills", 1);
   }

   public static void serverTick(MinecraftServer var0) {
      if (var0 != null) {
         long var1 = System.currentTimeMillis();
         long var3 = var1 - lastTickMs;
         if (var3 >= 1000L) {
            int var5 = (int)Math.min(5L, var3 / 1000L);
            lastTickMs = var3 > 5000L ? var1 : lastTickMs + var5 * 1000L;
            autoSeconds += var5;
            boolean var6 = autoSeconds >= 10;
            if (var6) {
               autoSeconds = 0;
            }

            for (ServerPlayer var8 : var0.getPlayerList().getPlayers()) {
               try {
                  tickPlayer(var8, var5);
                  if (var6 || autoSeconds % 2 == 0) {
                     payTasks(var8);
                  }

                  if (var6) {
                     autoPromote(var8);
                  }
               } catch (Throwable var10) {
                  tickFailed(var10);
               }
            }

            if (dirty && var1 - lastSaveMs > 10000L || dirtyClock && var1 - lastSaveMs > 60000L) {
               save();
               lastSaveMs = var1;
            }
         }
      }
   }

   public static void payTasks(ServerPlayer var0) {
      UUID var1 = var0.getUUID();
      int var2 = FLPVLevels.getRankLevel(var1);
      if (var2 >= 0 && var2 < 3 && FLPVTeams.teamOf(var0).isPlayable() && !FLPVOrgs.noRank(var1)) {
         FLPVPromotion.Prog var3 = prog(var1, var2);

         for (FLPVPromotion.TaskDef var5 : getTasks(var2)) {
            if (!var3.paid.contains(var5.id) && isTaskComplete(var1, var5, var2)) {
               if (!FLPVRecruitPath.credit(var0, 40L, "Задание: " + var5.title)) {
                  return;
               }

               var3.paid.add(var5.id);
               dirty = true;
               var0.sendSystemMessage(Component.literal("§a[Отчётная книга] §fЗа задание «" + var5.title + "» §a+40 $"));
            }
         }
      }
   }

   public static boolean autoPromote(ServerPlayer var0) {
      if (autoPromoteEnabled && var0 != null) {
         UUID var1 = var0.getUUID();
         int var2 = FLPVLevels.getRankLevel(var1);
         if (var2 < 0 || var2 >= 13) {
            return false;
         } else if (!FLPVTeams.teamOf(var0).isPlayable() || FLPVOrgs.noRank(var1)) {
            return false;
         } else if (!isReadyForPromotion(var1)) {
            return false;
         } else {
            FLPVFactionLog.asActor("Автоповышение", () -> FLPVLevels.setRankLevel(var1, var2 + 1));
            return true;
         }
      } else {
         return false;
      }
   }

   public static void tickFailed(Throwable var0) {
      long var1 = System.currentTimeMillis();
      if (var1 - lastFailLogMs >= 60000L) {
         lastFailLogMs = var1;
         FLPV.LOGGER.error("Report book timers (КПП / база / точки) failed", var0);
      }
   }

   private static String clock(int var0) {
      return var0 / 60 + ":" + (var0 % 60 < 10 ? "0" : "") + var0 % 60;
   }

   private static void staffSigns(ServerPlayer var0, FLPVPromotion.Prog var1, int var2, List<FLPVPromotion.TaskDef> var3, int var4) {
      if (!var0.isSpectator()
         && var0.isAlive()
         && FLPVTeams.teamOf(var0).isPlayable()
         && !FLPVOrgs.noRank(var0.getUUID())
         && !FLPVAfk.isAfk(var0.getUUID())
         && !FLPVKpz.isJailed(var0.getUUID())) {
         FLPVPromotion.TaskDef var5 = null;

         for (FLPVPromotion.TaskDef var7 : var3) {
            if (var7.type == PromotionData.TaskType.SIGNATURES
               && getVal(var0.getUUID(), var2, var7) < var7.requiredCount
               && (var5 == null || licence(var5) != null && licence(var7) == null)) {
               var5 = var7;
            }
         }

         if (var5 != null) {
            FLPVPromotion.FightRec var11 = FIGHTS.get(var0.getUUID());
            int var12 = var1.seconds.getOrDefault("staff_clock", 0);
            int var8 = var12 + (var11 != null && System.currentTimeMillis() - var11.seenMs < 3000L ? var4 * 2 : var4);
            if (var8 / 60 != var12 / 60) {
               dirtyClock = true;
            }

            int var9 = licence(var5) == null ? 600 : 2700;
            if (var8 < var9) {
               var1.seconds.put("staff_clock", var8);
            } else {
               var1.seconds.put("staff_clock", var8 - var9);
               ArrayList var10 = new ArrayList<>(var1.sigs.getOrDefault(var5.id, List.of()));
               var10.add(new PromotionData.Signature("staff:" + var10.size(), "Штаб", 14, System.currentTimeMillis()));
               var1.sigs.put(var5.id, var10);
               var0.sendSystemMessage(
                  Component.literal(
                     "§a[Отчётная книга] Штаб поставил подпись за службу: §f" + var5.title + " §7(" + var10.size() + " из " + var5.requiredCount + ")"
                  )
               );
               ServerNetworkHelper.updateReportBook(var0, buildView(var0));
            }
         }
      }
   }

   private static void tickPlayer(ServerPlayer var0, int var1) {
      int var2 = FLPVLevels.getRankLevel(var0.getUUID());
      List<FLPVPromotion.TaskDef> var3 = getTasks(var2);
      if (!var3.isEmpty()) {
         FLPVPromotion.Prog var4 = prog(var0.getUUID(), var2);
         staffSigns(var0, var4, var2, var3, var1);

         for (FLPVPromotion.TaskDef var6 : var3) {
            if (var6.type == PromotionData.TaskType.TIMER_IN_ZONE && var6.zoneType != ZoneType.CAPTURE_POINT) {
               int var7 = var4.seconds.getOrDefault(var6.id, 0);
               int var8 = required(var6);
               if (var7 >= var8) {
                  if (var7 < var6.requiredCount) {
                     var4.seconds.put(var6.id, var6.requiredCount);
                     dirty = true;
                  }
               } else {
                  boolean var9 = false;
                  if (var6.zoneType == null) {
                     var9 = !var0.isSpectator()
                        && var0.isAlive()
                        && !FLPVOrgs.noRank(var0.getUUID())
                        && FLPVTeams.teamOf(var0).isPlayable()
                        && !FLPVAfk.isAfk(var0.getUUID())
                        && !FLPVKpz.isJailed(var0.getUUID());
                  } else if (var6.zoneType == ZoneType.CHECKPOINT) {
                     var9 = inTimerZone(var0, ZoneType.CHECKPOINT) || FLPVAreas.inOwnCheckpoint(var0);
                  } else if (var6.zoneType == ZoneType.BASE) {
                     var9 = inTimerZone(var0, ZoneType.BASE) || FLPVBases.isPlayerInAnyBase(var0);
                  }

                  if (var9) {
                     int var10 = Math.min(var8, var7 + var1);
                     boolean var11 = var10 >= var8;
                     var4.seconds.put(var6.id, var11 ? var6.requiredCount : var10);
                     if (!var11 && var6.zoneType == null) {
                        dirtyClock = true;
                     } else {
                        dirty = true;
                     }

                     if (var11) {
                        var0.sendSystemMessage(Component.literal("§a[Отчётная книга] Норматив выполнен: §f" + var6.title));
                     }

                     int var12 = var6.zoneType == null ? 30 : 10;
                     if (var11 || var10 / var12 != var7 / var12) {
                        ServerNetworkHelper.updateReportBook(var0, buildView(var0));
                     }

                     if (var6.zoneType == ZoneType.CHECKPOINT) {
                        var0.displayClientMessage(Component.literal(var11 ? "§a§lПОСТ НА КПП ОТСТОЯН" : "§e§lПОСТ НА КПП §f" + clock(var10) + " / " + clock(var8)), true);
                     }
                  }
               }
            }
         }
      }
   }

   public static String diagnose(ServerPlayer var0) {
      int var1 = FLPVLevels.getRankLevel(var0.getUUID());
      long var2 = testNow > 0L ? testNow : System.currentTimeMillis();
      StringBuilder var4 = new StringBuilder(
         "§6[КПП] §f"
            + var0.getGameProfile().getName()
            + ": звание "
            + FLPVLevels.getRank(var0.getUUID()).getDisplayName()
            + " (ур. "
            + var1
            + "), сторона "
            + FLPVTeams.teamOf(var0).label()
            + ", первые 12 ч вайпа: "
            + (FLPVWipe.firstHours(12, var2) ? "§aда" : "§cнет (/wipe info)")
      );
      if (FLPVOrgs.of(var0.getUUID()) != null) {
         var4.append("\n§cВ ЧВК/ССО: отчётная книга без заданий званий.");
      }

      FLPVPromotion.Prog var5 = prog(var0.getUUID(), var1);

      for (FLPVPromotion.TaskDef var7 : getTasks(var1)) {
         if (var7.type == PromotionData.TaskType.TIMER_IN_ZONE) {
            var4.append("\n§e")
               .append(early(var7, var7.title))
               .append("§f: ")
               .append(var5.seconds.getOrDefault(var7.id, 0))
               .append(" / ")
               .append(required(var7))
               .append(" с");
         }
      }

      boolean var12 = FLPVZones.isPlayerInZoneType(var0, ZoneType.CHECKPOINT);
      boolean var13 = inTimerZone(var0, ZoneType.CHECKPOINT);
      boolean var8 = FLPVAreas.inOwnCheckpoint(var0);
      var4.append("\n§fСейчас на КПП: ")
         .append(!var13 && !var8 ? "§cнет" : "§aда")
         .append(" §7(/fp zone: ")
         .append(var12 ? "внутри" : (var13 ? "над зоной, засчитывается" : "нет"))
         .append(", /fp area kpp своей стороны: ")
         .append(var8 ? "да" : "нет")
         .append(")");
      String var9 = var0.level().dimension().location().toString();

      for (Zone var11 : FLPVZones.all()) {
         if (var11.type == ZoneType.CHECKPOINT) {
            var4.append("\n§7  зона ")
               .append(var11.id)
               .append(" ")
               .append(var11.dimension.equals(var9) ? "" : "(другое измерение) ")
               .append("x ")
               .append((int)var11.minX)
               .append("..")
               .append((int)var11.maxX)
               .append(", y ")
               .append((int)var11.minY)
               .append("..")
               .append((int)var11.maxY)
               .append(", z ")
               .append((int)var11.minZ)
               .append("..")
               .append((int)var11.maxZ)
               .append(" | игрок ")
               .append((int)Math.floor(var0.getX()))
               .append(" ")
               .append((int)Math.floor(var0.getY()))
               .append(" ")
               .append((int)Math.floor(var0.getZ()));
         }
      }

      return var4.toString();
   }

   public static String describeTasks(ServerPlayer var0) {
      int var1 = FLPVLevels.getRankLevel(var0.getUUID());
      List<FLPVPromotion.TaskDef> var2 = getTasks(var1);
      StringBuilder var3 = new StringBuilder(
         "§6[Отчётная книга] §f" + var0.getGameProfile().getName() + " — " + FLPVLevels.getRank(var0.getUUID()).getDisplayName() + " (ур. " + var1 + ")"
      );
      if (var2.isEmpty()) {
         return var3.append("\n§7Заданий нет (высшее звание).").toString();
      } else {
         for (int var4 = 0; var4 < var2.size(); var4++) {
            FLPVPromotion.TaskDef var5 = (FLPVPromotion.TaskDef)var2.get(var4);
            int var6 = getVal(var0.getUUID(), var1, var5);
            int var7 = required(var5);
            var3.append("\n§e")
               .append(var4 + 1)
               .append(". ")
               .append(var6 >= var7 ? "§a✔ " : "§7")
               .append(early(var5, var5.title))
               .append(" §f")
               .append(Math.min(var6, var7))
               .append("/")
               .append(var7);
         }

         return var3.append("\n§7Подтвердить: /fp task done ").append(var0.getGameProfile().getName()).append(" <номер|all>").toString();
      }
   }

   public static synchronized List<String> confirm(ServerPlayer var0, int var1, String var2) {
      UUID var3 = var0.getUUID();
      int var4 = FLPVLevels.getRankLevel(var3);
      List var5 = getTasks(var4);
      if (var1 >= 0 && var1 <= var5.size() && !var5.isEmpty()) {
         FLPVPromotion.Prog var6 = prog(var3, var4);
         ArrayList var7 = new ArrayList();

         for (int var8 = 0; var8 < var5.size(); var8++) {
            if (var1 == 0 || var8 == var1 - 1) {
               FLPVPromotion.TaskDef var9 = (FLPVPromotion.TaskDef)var5.get(var8);
               switch (var9.type) {
                  case TIMER_IN_ZONE:
                     var6.seconds.put(var9.id, var9.requiredCount);
                     break;
                  case COUNTER:
                     var6.counters.put(var9.id, var9.requiredCount);
                     break;
                  default:
                     ArrayList var10 = new ArrayList<>(var6.sigs.getOrDefault(var9.id, new ArrayList<>()));

                     while (var10.size() < var9.requiredCount) {
                        var10.add(new PromotionData.Signature("operator:" + var10.size(), var2, 99, System.currentTimeMillis()));
                     }

                     var6.sigs.put(var9.id, var10);
               }

               var7.add(var9.title);
            }
         }

         dirty = true;
         save();
         ServerNetworkHelper.updateReportBook(var0, buildView(var0));
         return var7;
      } else {
         return null;
      }
   }

   public static void attach(LiteralArgumentBuilder<CommandSourceStack> var0) {
      var0.then(
         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("task").requires(var0x -> var0x.hasPermission(2)))
               .then(Commands.literal("list").then(Commands.argument("player", EntityArgument.player()).executes(var0x -> {
                  String var1 = describeTasks(EntityArgument.getPlayer(var0x, "player"));
                  ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal(var1), false);
                  return 1;
               }))))
            .then(
               Commands.literal("done")
                  .then(
                     ((RequiredArgumentBuilder)Commands.argument("player", EntityArgument.player())
                           .then(
                              Commands.literal("all")
                                 .executes(var0x -> confirmCommand((CommandSourceStack)var0x.getSource(), EntityArgument.getPlayer(var0x, "player"), 0))
                           ))
                        .then(
                           Commands.argument("number", IntegerArgumentType.integer(1, 20))
                              .executes(
                                 var0x -> confirmCommand(
                                    (CommandSourceStack)var0x.getSource(),
                                    EntityArgument.getPlayer(var0x, "player"),
                                    IntegerArgumentType.getInteger(var0x, "number")
                                 )
                              )
                        )
                  )
            )
      );
      var0.then(((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("kppcheck").requires(var0x -> var0x.hasPermission(2))).executes(var0x -> {
         String var1 = diagnose(((CommandSourceStack)var0x.getSource()).getPlayerOrException());
         ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal(var1), false);
         return 1;
      })).then(Commands.argument("player", EntityArgument.player()).executes(var0x -> {
         String var1 = diagnose(EntityArgument.getPlayer(var0x, "player"));
         ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal(var1), false);
         return 1;
      })));
   }

   private static int confirmCommand(CommandSourceStack var0, ServerPlayer var1, int var2) {
      List var3 = confirm(var1, var2, var0.getTextName());
      if (var3 == null) {
         var0.sendFailure(
            Component.literal(
               "§c[Отчётная книга] Нет задания №" + var2 + " у " + var1.getGameProfile().getName() + ". Список: /fp task list " + var1.getGameProfile().getName()
            )
         );
         return 0;
      } else {
         String var4 = String.join(", ", var3);
         boolean var5 = isReadyForPromotion(var1.getUUID());
         var0.sendSuccess(
            () -> Component.literal(
               "§a[Отчётная книга] " + var1.getGameProfile().getName() + ": подтверждено — " + var4 + (var5 ? ". §eВсе задания выполнены: можно повышать." : "")
            ),
            true
         );
         var1.sendSystemMessage(Component.literal("§a[Отчётная книга] Командование подтвердило: §f" + var4));
         FLPVActionLog.log(var0.getTextName(), var1.getGameProfile().getName(), "подтвердил задания отчётной книги", var4);
         return 1;
      }
   }

   public static long stampWaitSeconds(UUID var0) {
      Long var1 = LAST_STAMP.get(var0);
      long var2 = var1 == null ? 0L : var1 + 180000L - System.currentTimeMillis();
      return var2 <= 0L ? 0L : (var2 + 999L) / 1000L;
   }

   public static void resetStampsForTests() {
      LAST_STAMP.clear();
   }

   public static synchronized FLPVPromotion.SignResult sign(ServerPlayer var0, ServerPlayer var1, String var2) {
      if (var0 != null && var1 != null) {
         if (var0.getUUID().equals(var1.getUUID())) {
            return FLPVPromotion.SignResult.SELF_SIGN;
         } else {
            int var3 = FLPVLevels.getRankLevel(var1.getUUID());
            FLPVPromotion.TaskDef var4 = findTask(var3, var2);
            if (var4 == null) {
               return FLPVPromotion.SignResult.NO_TASK;
            } else if (var4.type != PromotionData.TaskType.SIGNATURES) {
               return FLPVPromotion.SignResult.WRONG_TYPE;
            } else {
               FLPVTeam var5 = FLPVTeams.teamOf(var0);
               FLPVTeam var6 = FLPVTeams.teamOf(var1);
               if (var5.isPlayable() && var5 == var6) {
                  if (!(var0.distanceToSqr(var1) > 256.0) || FLPVBases.isPlayerInAnyBase(var0) && FLPVBases.isPlayerInAnyBase(var1)) {
                     int var7 = FLPVLevels.getRankLevel(var0.getUUID());
                     if (var4.minSignerRankLevel == -1) {
                        if (var7 >= var3) {
                           return FLPVPromotion.SignResult.JUNIOR_REQUIRED;
                        }
                     } else if (var4.minSignerRankLevel > 0 && var7 < var4.minSignerRankLevel) {
                        return FLPVPromotion.SignResult.LOW_RANK;
                     }

                     FLPVPromotion.Prog var8 = prog(var1.getUUID(), var3);
                     ArrayList<PromotionData.Signature> var9 = new ArrayList<>(var8.sigs.getOrDefault(var4.id, List.of()));
                     if (var9.size() >= var4.requiredCount) {
                        return FLPVPromotion.SignResult.ALREADY_COMPLETE;
                     } else {
                        long var10 = System.currentTimeMillis();

                        for (PromotionData.Signature var13 : var9) {
                           if (var13.signerUuid().equals(var0.getUUID().toString())) {
                              return FLPVPromotion.SignResult.ALREADY_SIGNED;
                           }
                        }

                        if (stampWaitSeconds(var1.getUUID()) > 0L) {
                           return FLPVPromotion.SignResult.COOLDOWN;
                        } else {
                           LAST_STAMP.put(var1.getUUID(), var10);
                           var9.add(new PromotionData.Signature(var0.getUUID().toString(), var0.getGameProfile().getName(), var7, var10));
                           var8.sigs.put(var4.id, var9);
                           dirty = true;
                           save();
                           ServerNetworkHelper.updateReportBook(var1, buildView(var1));
                           return FLPVPromotion.SignResult.OK;
                        }
                     }
                  } else {
                     return FLPVPromotion.SignResult.TOO_FAR;
                  }
               } else {
                  return FLPVPromotion.SignResult.FACTION_MISMATCH;
               }
            }
         }
      } else {
         return FLPVPromotion.SignResult.NO_TASK;
      }
   }

   public static boolean isReadyForPromotion(UUID var0) {
      int var1 = FLPVLevels.getRankLevel(var0);
      List<FLPVPromotion.TaskDef> var2 = getTasks(var1);
      if (var2.isEmpty()) {
         return false;
      } else {
         for (FLPVPromotion.TaskDef var4 : var2) {
            if (!isTaskComplete(var0, var4, var1)) {
               return false;
            }
         }

         return true;
      }
   }

   public static synchronized void clear(UUID var0) {
      PROGRESS.remove(var0);
      dirty = true;
      save();
   }

   public static PromotionData.PromotionView buildView(ServerPlayer var0) {
      PromotionData.PromotionView var1 = view(var0);
      UUID var2 = var0.getUUID();
      int var3 = FLPVLevels.getRankLevel(var2);
      ArrayList var4 = new ArrayList();
      FLPVPromotion.Prog var5 = prog(var2, var3);

      for (PromotionData.TaskView var7 : var1.tasks()) {
         ArrayList var8 = new ArrayList();
         List<PromotionData.Signature> var9 = var5.sigs.getOrDefault(var7.id(), List.of());

         for (PromotionData.Signature var11 : var9.subList(Math.max(0, var9.size() - 8), var9.size())) {
            FLPVUserDataManager.UserData var12 = var11.signerUuid().indexOf(58) >= 0
               ? null
               : FLPVUserDataManager.getUserData(UUID.fromString(var11.signerUuid()), var11.signerName());
            var8.add(
               new FLPVSoldierCard.Signer(var11.signerName(), var11.timestamp(), var12 == null ? new byte[0] : FLPVSignatureData.fromBase64(var12.signature))
            );
         }

         var4.add(var8);
      }

      ArrayList var13 = new ArrayList();

      for (FLPVDossier.Reprimand var15 : FLPVDossier.of(var2)) {
         var13.add(new FLPVSoldierCard.Reprimand(var15.ts, var15.by, var15.reason));
      }

      return var1.with(new FLPVSoldierCard.Book(FLPVServiceRecord.card(var2, var0.getGameProfile().getName(), false), var4, var13));
   }

   private static String selfWay(FLPVPromotion.TaskDef var0) {
      FLPVLicenses.License var1 = licence(var0);
      if (var1 != null) {
         return " Засчитывается сам, как только есть лицензия. Не получается: штаб засчитает его за 45 мин службы.";
      } else {
         String var2 = var0.id.endsWith("_obstacle") ? " Засчитывается и сам: пройдите полосу у лицензиара." : "";
         return var2 + " Без людей: штаб ставит подпись за каждые 10 мин службы, в бою за квадрат вдвое быстрее.";
      }
   }

   private static PromotionData.PromotionView view(ServerPlayer var0) {
      UUID var1 = var0.getUUID();
      FLPVRanks.Rank var2 = FLPVLevels.getRank(var1);
      FLPVTeam var3 = FLPVTeams.teamOf(var0);
      FLPVRanks.Subdivision var4 = FLPVUnits.getUnit(var1);
      int var5 = var2.level();
      boolean var6 = var5 >= 14;
      FLPVRanks.Rank var7 = var6 ? var2 : FLPVRanks.Rank.byLevel(var5 + 1);
      ArrayList var8 = new ArrayList();

      for (FLPVPromotion.TaskDef var10 : getTasks(var5)) {
         int var11 = getVal(var1, var5, var10);
         int var12 = required(var10);
         boolean var13 = var11 >= var12;
         var8.add(
            new PromotionData.TaskView(
               var10.id,
               early(var10, var10.title),
               early(var10, var10.description)
                  + (var10.type == PromotionData.TaskType.SIGNATURES && !var13 ? selfWay(var10) : "")
                  + (var5 < 3 ? " Награда: 40 $." : ""),
               var10.type.name(),
               var12,
               Math.min(var11, var12),
               var13,
               var10.minSignerRankLevel,
               var10.requiredSignerLabel
            )
         );
      }

      FLPVBaseRegistry.Base var14 = FLPVBaseRegistry.getAssignedBase(var1);
      String var15 = var14 == null ? "" : var14.name;
      FLPVOrgs.Org var16 = FLPVOrgs.of(var1);
      if (var16 != null && var16.isPmc()) {
         return new PromotionData.PromotionView(
            var0.getGameProfile().getName(),
            "ЧВК «" + var16.name + "»",
            0,
            "ЧВК",
            "ЧВК",
            var4.getTag(),
            var4.getFullName(),
            var15,
            true,
            0,
            "",
            "",
            false,
            new ArrayList<>()
         );
      } else {
         return var16 != null
            ? new PromotionData.PromotionView(
               var0.getGameProfile().getName(),
               var3.label(),
               var5,
               var2.getDisplayName() + " [ССО]",
               var2.getShortTag(),
               var4.getTag(),
               var4.getFullName(),
               var15,
               var6,
               var7.level(),
               var7.getDisplayName(),
               var7.getShortTag(),
               isReadyForPromotion(var1),
               var8
            )
            : new PromotionData.PromotionView(
               var0.getGameProfile().getName(),
               var3.label(),
               var5,
               var2.getDisplayName(),
               var2.getShortTag(),
               var4.getTag(),
               var4.getFullName(),
               var15,
               var6,
               var7.level(),
               var7.getDisplayName(),
               var7.getShortTag(),
               isReadyForPromotion(var1),
               var8
            );
      }
   }

   private static final class FightRec {
      String fight = "";
      int seconds;
      int kills;
      int points;
      int square;
      long fightAt;
      long fightPart;
      long taskPart;
      long seenMs;
   }

   static final class Prog {
      int rankLevelAtProg = 0;
      Map<String, Integer> counters = new HashMap<>();
      Map<String, Integer> seconds = new HashMap<>();
      Map<String, List<PromotionData.Signature>> sigs = new HashMap<>();
      Set<String> fights = new HashSet<>();
      int book;
      Set<String> paid = new HashSet<>();
   }

   public static enum SignResult {
      OK,
      NO_TASK,
      WRONG_TYPE,
      ALREADY_COMPLETE,
      LOW_RANK,
      ALREADY_SIGNED,
      SELF_SIGN,
      FACTION_MISMATCH,
      TOO_FAR,
      JUNIOR_REQUIRED,
      COOLDOWN;
   }

   public static final class TaskDef {
      public final String id;
      public final String title;
      public final String description;
      public final PromotionData.TaskType type;
      public final ZoneType zoneType;
      public final int requiredCount;
      public final int minSignerRankLevel;
      public final String requiredSignerLabel;

      public TaskDef(String var1, String var2, String var3, PromotionData.TaskType var4, ZoneType var5, int var6, int var7, String var8) {
         this.id = var1;
         this.title = var2;
         this.description = var3;
         this.type = var4;
         this.zoneType = var5;
         this.requiredCount = var6;
         this.minSignerRankLevel = var7;
         this.requiredSignerLabel = var8;
      }

      public static FLPVPromotion.TaskDef timer(String var0, String var1, String var2, ZoneType var3, int var4) {
         return new FLPVPromotion.TaskDef(var0, var1, var2, PromotionData.TaskType.TIMER_IN_ZONE, var3, var4, 0, "Автоматически");
      }

      public static FLPVPromotion.TaskDef counter(String var0, String var1, String var2, int var3) {
         return new FLPVPromotion.TaskDef(var0, var1, var2, PromotionData.TaskType.COUNTER, null, var3, 0, "Автоматически");
      }

      public static FLPVPromotion.TaskDef signatures(String var0, String var1, String var2, int var3, int var4, String var5) {
         return new FLPVPromotion.TaskDef(var0, var1, var2, PromotionData.TaskType.SIGNATURES, null, var3, var4, var5);
      }

      public int required() {
         return FLPVPromotion.required(this);
      }
   }
}
