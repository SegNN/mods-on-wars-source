package com.flpv.economy;

import com.flpv.FLPV;
import com.flpv.apps.FLPVApps;
import com.flpv.server.admin.FLPVActionLog;
import com.flpv.server.admin.FLPVSuspicion;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVWorkGuard {
   public static final String APP = "bot";
   public static final int OP_CHECK = 1;
   public static final int OP_RESULT = 2;
   public static final int JOBS_MIN = 25;
   public static final int JOBS_MAX = 40;
   public static final int RHYTHM_JOBS = 6;
   public static final long RHYTHM_SPREAD_MS = 120L;
   public static final long RHYTHM_WINDOW_MS = 20000L;
   public static final int TILES = 6;
   public static final long MIN_ANSWER_MS = 450L;
   public static final long ANSWER_MS = 60000L;
   public static final int ATTEMPTS = 2;
   public static final long BLOCK_MS = 600000L;
   public static final long LONG_BLOCK_MS = 3600000L;
   public static final long FAIL_MEMORY_MS = 7200000L;
   private static final Map<UUID, FLPVWorkGuard.State> STATES = new ConcurrentHashMap<>();
   private static final Random RANDOM = new Random();
   private static int nextId = 1;

   private FLPVWorkGuard() {
   }

   private static FLPVWorkGuard.State state(UUID var0) {
      return STATES.computeIfAbsent(var0, var0x -> {
         FLPVWorkGuard.State var1 = new FLPVWorkGuard.State();
         var1.nextAt = threshold();
         return var1;
      });
   }

   private static int threshold() {
      return 25 + RANDOM.nextInt(16);
   }

   private static boolean exempt(ServerPlayer var0) {
      return var0.hasPermissions(2);
   }

   public static synchronized boolean allow(ServerPlayer var0, String var1, long var2) {
      if (exempt(var0)) {
         return true;
      } else {
         FLPVWorkGuard.State var4 = state(var0.getUUID());
         if (var4.blockedUntil > var2) {
            long var9 = (var4.blockedUntil - var2 + 59999L) / 60000L;
            var0.displayClientMessage(
               Component.literal(
                  "§c["
                     + var1
                     + "] Работа заблокирована: "
                     + (var4.blockWhy != null ? var4.blockWhy : "проверка на бота не пройдена")
                     + ". Ещё "
                     + var9
                     + " мин."
               ),
               true
            );
            return false;
         } else {
            if (var4.check == null) {
               if (var4.readyAt > 0L) {
                  long var5 = var2 - var4.readyAt;
                  var4.readyAt = 0L;
                  if (var5 >= 0L && var5 <= 20000L) {
                     var4.gaps.addLast(var5);

                     while (var4.gaps.size() > 6) {
                        var4.gaps.removeFirst();
                     }
                  } else {
                     var4.gaps.clear();
                  }
               }

               boolean var7 = false;
               boolean var6 = var4.forceCheck;
               var4.weakPending = false;
               if (var4.jobs < var4.nextAt && !var7 && !var6) {
                  return true;
               }

               var4.forceCheck = false;
               if (var7) {
                  FLPV.LOGGER.info("[WorkGuard] {}: even starts {} ms after ready -> check", var0.getGameProfile().getName(), var4.gaps);
               }

               if (var6) {
                  FLPV.LOGGER.info("[WorkGuard] {}: a suspicious mining game before -> check", var0.getGameProfile().getName());
               }

               var4.check = newCheck(var1, var2);
            } else if (var2 - var4.check.sentAt > 60000L) {
               int var8 = var4.check.attempt;
               var4.check = newCheck(var1, var2);
               var4.check.attempt = var8;
            }

            send(var0, var4.check, var2);
            var0.displayClientMessage(Component.literal("§e[" + var1 + "] Проверка на бота: ответьте в окне, чтобы продолжить работу."), true);
            return false;
         }
      }
   }

   public static boolean allow(ServerPlayer var0, String var1) {
      return allow(var0, var1, System.currentTimeMillis());
   }

   public static synchronized void paid(ServerPlayer var0) {
      if (!exempt(var0)) {
         state(var0.getUUID()).jobs++;
      }
   }

   public static synchronized void ready(ServerPlayer var0, long var1) {
      if (!exempt(var0)) {
         state(var0.getUUID()).readyAt = var1;
      }
   }

   static long spread(ArrayDeque<Long> var0) {
      long var1 = Long.MAX_VALUE;
      long var3 = Long.MIN_VALUE;

      for (long var6 : var0) {
         var1 = Math.min(var1, var6);
         var3 = Math.max(var3, var6);
      }

      return var3 - var1;
   }

   private static synchronized FLPVWorkGuard.Check newCheck(String var0, long var1) {
      FLPVWorkGuard.Check var3 = new FLPVWorkGuard.Check();
      var3.id = nextId++;
      var3.work = var0;
      var3.sentAt = var1;
      int var4 = 1 + RANDOM.nextInt(9);
      int var5 = 1 + RANDOM.nextInt(9);
      int var6 = var4 + var5;
      var3.prompt = var4 + " + " + var5;
      ArrayList<Integer> var7 = new ArrayList<>();
      var7.add(var6);

      while (var7.size() < 6) {
         int var8 = Math.max(1, var6 + RANDOM.nextInt(19) - 9);
         if (!var7.contains(var8)) {
            var7.add(var8);
         }
      }

      Collections.shuffle(var7, RANDOM);
      var3.tiles = var7.stream().mapToInt(Integer::intValue).toArray();
      var3.answer = var7.indexOf(var6);
      return var3;
   }

   private static void send(ServerPlayer var0, FLPVWorkGuard.Check var1, long var2) {
      long var4 = Math.max(1000L, 60000L - (var2 - var1.sentAt));
      FLPVApps.send(var0, "bot", 1, var3 -> {
         var3.writeVarInt(var1.id);
         var3.writeUtf(var1.prompt, 32);
         var3.writeVarInt(var1.tiles.length);

         for (int var7 : var1.tiles) {
            var3.writeVarInt(var7);
         }

         var3.writeVarInt((int)var4);
         var3.writeVarInt(var1.attempt);
         var3.writeVarInt(2);
      });
   }

   private static void result(ServerPlayer var0, boolean var1, String var2) {
      FLPVApps.send(var0, "bot", 2, var2x -> {
         var2x.writeBoolean(var1);
         var2x.writeUtf(var2, 200);
      });
   }

   public static void handle(ServerPlayer var0, int var1, FriendlyByteBuf var2) {
      if (var1 == 1) {
         int var3 = var2.readVarInt();
         int var4 = var2.readVarInt();
         answer(var0, var3, var4, System.currentTimeMillis());
      }
   }

   public static synchronized int answer(ServerPlayer var0, int var1, int var2, long var3) {
      FLPVWorkGuard.State var5 = STATES.get(var0.getUUID());
      FLPVWorkGuard.Check var6 = var5 == null ? null : var5.check;
      if (var6 != null && var6.id == var1) {
         boolean var7 = var3 - var6.sentAt < 450L;
         if (!var7 && var2 == var6.answer) {
            var5.check = null;
            var5.jobs = 0;
            var5.nextAt = thresholdFor(var5, var3);
            var5.gaps.clear();
            result(var0, true, "Проверка пройдена. Можно работать дальше.");
            return 1;
         } else {
            String var8 = var0.getGameProfile().getName();
            FLPV.LOGGER
               .info("[WorkGuard] {} answered {} (right {}) in {} ms, attempt {}", new Object[]{var8, var2, var6.answer, var3 - var6.sentAt, var6.attempt});
            FLPVWorkGuard.Check var9 = newCheck(var6.work, var3);
            var9.attempt = var6.attempt + 1;
            var5.check = var9;
            send(var0, var9, var3);
            return 0;
         }
      } else {
         return -2;
      }
   }

   private static void prune(ArrayDeque<Long> var0, long var1, long var3) {
      while (!var0.isEmpty() && var1 - var0.peekFirst() > var3) {
         var0.removeFirst();
      }
   }

   private static int thresholdFor(FLPVWorkGuard.State var0, long var1) {
      int var3 = threshold();
      FLPVMiningConfig.AntiBot var4 = FLPVMiningConfig.get().antibot;
      prune(var0.flags, var1, var4.memoryMinutes * 60000L);
      return var0.flags.isEmpty() ? var3 : Math.max(2, var3 / var4.checkDivisor);
   }

   public static synchronized void noteGame(ServerPlayer var0, String var1, int var2, FLPVMiningWatch.Result var3, boolean var4, long var5) {
      if (var3 == null) {
         if (var3 != null && !exempt(var0)) {
            FLPVMiningConfig.AntiBot var7 = FLPVMiningConfig.get().antibot;
            if (var7.enabled) {
               FLPVWorkGuard.State var8 = state(var0.getUUID());
               long var9 = var7.memoryMinutes * 60000L;
               prune(var8.flags, var5, var9);
               prune(var8.weak, var5, var9);
               var8.games.addLast(new double[]{var4 ? 1.0 : 0.0, Double.isNaN(var3.meanMiss()) ? 1.0 : var3.meanMiss()});

               while (var8.games.size() > var7.streakGames) {
                  var8.games.removeFirst();
               }

               boolean var11 = false;
               if (var8.games.size() >= var7.streakGames) {
                  boolean var12 = true;
                  double var13 = 0.0;

                  for (double[] var16 : var8.games) {
                     var12 &= var16[0] > 0.5;
                     var13 += var16[1];
                  }

                  var11 = var12 && var13 / var8.games.size() < var7.streakMean;
               }

               int var17 = var3.count() + (var11 ? 1 : 0);
               String var18 = FLPVMiningWatch.names(var3.signals() | (var11 ? 128 : 0)) + (var3.text().isEmpty() ? "" : " " + var3.text());
               if (var3.count() >= 1 && var17 >= var7.flagSignals) {
                  raise(var0, var8, var1, var2, var18, var5, var7);
               } else if (var3.count() >= 1) {
                  weakMark(var0, var8, var1, var2, var18, var5, var7);
               }
            }
         }
      }
   }

   public static synchronized void noteVoid(ServerPlayer var0, String var1, int var2, long var3) {
      if (var0 == null) {
         if (!exempt(var0)) {
            FLPVMiningConfig.AntiBot var5 = FLPVMiningConfig.get().antibot;
            if (var5.enabled) {
               FLPVWorkGuard.State var6 = state(var0.getUUID());
               prune(var6.weak, var3, var5.memoryMinutes * 60000L);
               weakMark(var0, var6, var1, var2, FLPVMiningWatch.names(256), var3, var5);
            }
         }
      }
   }

   private static void weakMark(ServerPlayer var0, FLPVWorkGuard.State var1, String var2, int var3, String var4, long var5, FLPVMiningConfig.AntiBot var7) {
      var1.weak.addLast(var5);
      FLPV.LOGGER
         .info(
            "[WorkGuard] {}: weak sign in a mining game {}: {} ({}/{})",
            new Object[]{var0.getGameProfile().getName(), FLPVMiningGames.IDS[var3], var4, var1.weak.size(), var7.weakToFlag}
         );
      if (var1.weak.size() >= var7.weakToFlag) {
         var1.weak.clear();
         raise(var0, var1, var2, var3, "WEAK x" + var7.weakToFlag + " " + var4, var5, var7);
      } else {
         var1.weakPending = true;
      }
   }

   private static void raise(ServerPlayer var0, FLPVWorkGuard.State var1, String var2, int var3, String var4, long var5, FLPVMiningConfig.AntiBot var7) {
      var1.flags.addLast(var5);
      var1.forceCheck = true;
      var1.weakPending = false;
      String var8 = var0.getGameProfile().getName();
      int var9 = var1.flags.size();
      FLPV.LOGGER
         .info("[WorkGuard] {}: FLAG {} in a mining game {}: {} -> a check at the next start", new Object[]{var8, var9, FLPVMiningGames.IDS[var3], var4});
      FLPVSuspicion.report(var0, "добыча", "подозрительно ровная игра добычи", FLPVMiningGames.IDS[var3] + ": " + var4);
      if (var9 >= var7.flagsToPause) {
         long var10 = (var9 >= var7.flagsToLongPause ? var7.longPauseMinutes : var7.pauseMinutes) * 60000L;
         var1.blockedUntil = Math.max(var1.blockedUntil, var5 + var10);
         var1.blockWhy = "подозрительно ровные удары";
         long var12 = var10 / 60000L;
         var0.sendSystemMessage(Component.literal("§c[Антибот] Работа на жилах и станках приостановлена на " + var12 + " мин: подозрительно ровные удары."));
         String var14 = "§c[Антибот] §f"
            + var8
            + "§c: "
            + var9
            + "-й флаг за "
            + var7.memoryMinutes
            + " мин ("
            + var2
            + ", игра "
            + FLPVMiningGames.IDS[var3]
            + "): работа закрыта на "
            + var12
            + " мин.";
         MinecraftServer var15 = var0.server;
         if (var15 != null) {
            for (ServerPlayer var17 : var15.getPlayerList().getPlayers()) {
               if (var17.hasPermissions(2)) {
                  var17.sendSystemMessage(Component.literal(var14));
               }
            }
         }

         FLPVActionLog.log(var8, "Антибот", "пауза работы: подозрительная добыча", var9 + " флагов, " + var12 + " мин; " + var4);
      }
   }

   public static synchronized void force(ServerPlayer var0, long var1) {
      FLPVWorkGuard.State var3 = state(var0.getUUID());
      var3.check = newCheck("Работа", var1);
      send(var0, var3.check, var1);
   }

   public static synchronized void unblock(UUID var0) {
      FLPVWorkGuard.State var1 = STATES.get(var0);
      if (var1 != null) {
         var1.blockedUntil = 0L;
         var1.fails.clear();
         var1.check = null;
         var1.flags.clear();
         var1.weak.clear();
         var1.games.clear();
         var1.forceCheck = false;
         var1.weakPending = false;
         var1.blockWhy = null;
      }
   }

   public static synchronized long[] stateForTests(UUID var0) {
      FLPVWorkGuard.State var1 = STATES.get(var0);
      return var1 == null
         ? null
         : new long[]{
            var1.jobs,
            var1.nextAt,
            var1.check == null ? 0L : var1.check.id,
            var1.check == null ? -1L : var1.check.answer,
            var1.blockedUntil,
            var1.flags.size(),
            var1.weak.size(),
            var1.forceCheck ? 1L : 0L
         };
   }

   public static synchronized void resetForTests() {
      STATES.clear();
   }

   @SubscribeEvent
   public static void onLogout(PlayerLoggedOutEvent var0) {
      FLPVWorkGuard.State var1 = STATES.get(var0.getEntity().getUUID());
      if (var1 != null) {
         synchronized (FLPVWorkGuard.class) {
            var1.gaps.clear();
            var1.readyAt = 0L;
         }
      }
   }

   @SubscribeEvent
   public static void onCommands(RegisterCommandsEvent var0) {
      register(var0.getDispatcher());
   }

   public static void register(CommandDispatcher<CommandSourceStack> var0) {
      var0.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("botcheck").requires(var0x -> var0x.hasPermission(2)))
            .then(
               ((RequiredArgumentBuilder)Commands.argument("player", EntityArgument.player())
                     .executes(
                        var0x -> {
                           ServerPlayer var1 = EntityArgument.getPlayer(var0x, "player");
                           force(var1, System.currentTimeMillis());
                           ((CommandSourceStack)var0x.getSource())
                              .sendSuccess(() -> Component.literal("§a[Антибот] Проверка открыта для " + var1.getGameProfile().getName() + "."), true);
                           return 1;
                        }
                     ))
                  .then(
                     Commands.literal("unblock")
                        .executes(
                           var0x -> {
                              ServerPlayer var1 = EntityArgument.getPlayer(var0x, "player");
                              unblock(var1.getUUID());
                              ((CommandSourceStack)var0x.getSource())
                                 .sendSuccess(() -> Component.literal("§a[Антибот] Работа снова открыта для " + var1.getGameProfile().getName() + "."), true);
                              return 1;
                           }
                        )
                  )
            )
      );
   }

   static final class Check {
      int id;
      int answer;
      int[] tiles;
      String prompt;
      long sentAt;
      int attempt = 1;
      String work;
   }

   static final class State {
      int jobs;
      int nextAt;
      long readyAt;
      final ArrayDeque<Long> gaps = new ArrayDeque<>();
      FLPVWorkGuard.Check check;
      long blockedUntil;
      final ArrayDeque<Long> fails = new ArrayDeque<>();
      final ArrayDeque<Long> flags = new ArrayDeque<>();
      final ArrayDeque<Long> weak = new ArrayDeque<>();
      final ArrayDeque<double[]> games = new ArrayDeque<>();
      boolean forceCheck;
      boolean weakPending;
      String blockWhy;
   }
}
