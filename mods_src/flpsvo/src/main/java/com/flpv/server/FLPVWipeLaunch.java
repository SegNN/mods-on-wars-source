package com.flpv.server;

import com.flpv.FLPV;
import com.flpv.apps.FLPVJson;
import com.flpv.data.FLPVTeam;
import com.flpv.kpz.FLPVKpz;
import com.flpv.org.FLPVPmcFaction;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.server.ServerLifecycleHooks;

public final class FLPVWipeLaunch {
   private static final ZoneId MOSCOW = ZoneId.of("Europe/Moscow");
   private static FLPVWipeLaunch.Config cfg;
   private static int ticks;
   private static boolean openWas;
   private static boolean toldBattle10;
   private static boolean toldBattle5;
   private static boolean toldBattle1;
   private static boolean toldBattle0;

   private FLPVWipeLaunch() {
   }

   private static Path file() {
      return FLPVJson.dir().resolve("wipe_launch.json");
   }

   public static synchronized FLPVWipeLaunch.Config config() {
      if (cfg == null) {
         FLPVWipeLaunch.Config var0 = FLPVJson.read(file(), FLPVWipeLaunch.Config.class);
         if (var0 == null) {
            var0 = new FLPVWipeLaunch.Config();
            FLPVWipe.Snapshot var1 = FLPVWipe.snapshot();
            if (FLPVWipe.running() && System.currentTimeMillis() - var1.startMs() > 600000L) {
               var0.launchedFor = var1.startMs();
            }

            FLPVJson.write(file(), var0, true);
         }

         if (var0.waiting == null) {
            var0.waiting = new ArrayList<>();
         }

         cfg = var0;
      }

      return cfg;
   }

   private static synchronized void save() {
      FLPVJson.write(file(), config(), true);
   }

   public static boolean beforeStart() {
      if (!config().enabled) {
         return false;
      } else {
         FLPVWipe.Snapshot var0 = FLPVWipe.snapshot();
         return !var0.active() || System.currentTimeMillis() < var0.startMs();
      }
   }

   public static synchronized boolean waiting(UUID var0) {
      return var0 != null && config().waiting.contains(var0.toString());
   }

   public static boolean open() {
      FLPVWipeLaunch.Config var0 = cfg != null ? cfg : config();
      long var1 = System.currentTimeMillis();
      return var0.enabled && var0.openUntil > 0L && var1 >= var0.launchedAt && var1 < var0.openUntil;
   }

   public static boolean holdAtSpawn(ServerPlayer var0) {
      if (var0 != null && !var0.hasPermissions(2) && beforeStart()) {
         synchronized (FLPVWipeLaunch.class) {
            String var2 = var0.getUUID().toString();
            if (!config().waiting.contains(var2)) {
               config().waiting.add(var2);
               save();
            }
         }

         FLPVTeam var5 = FLPVTeams.teamOf(var0);
         FLPVWipe.Snapshot var6 = FLPVWipe.snapshot();
         String var3 = var6.active() && var6.startMs() > System.currentTimeMillis() ? "старт §e" + time(var6.startMs()) + " МСК" : "старт объявит командование";
         var0.sendSystemMessage(
            Component.literal(
               "§6[Вайп] §fВы записаны: "
                  + (var5.isPlayable() ? var5.label() : "§eЧВК")
                  + "§f. §eОжидайте начала вайпа§f ("
                  + var3
                  + "§f). Как только вайп начнётся, вас перенесёт на базу."
            )
         );
         var0.serverLevel()
            .playSound(null, var0.getX(), var0.getY(), var0.getZ(), (SoundEvent)SoundEvents.NOTE_BLOCK_BELL.get(), SoundSource.PLAYERS, 0.8F, 1.2F);
         return true;
      } else {
         return false;
      }
   }

   private static String time(long var0) {
      return DateTimeFormatter.ofPattern("dd.MM HH:mm", Locale.ROOT).format(Instant.ofEpochMilli(var0).atZone(MOSCOW));
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END && ++ticks % 20 == 0) {
         MinecraftServer var1 = ServerLifecycleHooks.getCurrentServer();
         if (var1 != null) {
            FLPVWipeLaunch.Config var2 = config();
            if (var2.enabled) {
               FLPVWipe.Snapshot var3 = FLPVWipe.snapshot();
               if (FLPVWipe.running() && var2.launchedFor != var3.startMs()) {
                  launch(var1, var3);
               }

               boolean var4 = open();
               if (var4 != openWas) {
                  openWas = var4;

                  for (ServerPlayer var6 : var1.getPlayerList().getPlayers()) {
                     FLPVLicenceGates.syncState(var6, true);
                  }

                  if (!var4 && var2.openUntil > 0L && System.currentTimeMillis() >= var2.openUntil) {
                     broadcast(var1, "§6[Вайп] §fОткрытые часы первого боя закончились: снова нужны лицензии, звания и прокачка.");
                  }
               }

               battleCountdown(var1, var2);
            }
         }
      }
   }

   private static void launch(MinecraftServer var0, FLPVWipe.Snapshot var1) {
      FLPVWipeLaunch.Config var2 = config();
      long var3 = System.currentTimeMillis();
      synchronized (FLPVWipeLaunch.class) {
         var2.launchedFor = var1.startMs();
         var2.launchedAt = Math.min(var3, Math.max(var1.startMs(), var3 - 60000L));
         var2.openUntil = var2.launchedAt + Math.max(0, var2.openHours) * 3600000L;
         var2.battleAt = var3 + Math.max(0, var2.battleDelayMinutes) * 60000L;
         save();
      }

      toldBattle0 = false;
      toldBattle1 = false;
      toldBattle5 = false;
      toldBattle10 = false;
      int var10 = 0;

      for (ServerPlayer var7 : List.copyOf(var0.getPlayerList().getPlayers())) {
         if (sendIfFighter(var7)) {
            var10++;
         }
      }

      String var11 = setBattleWindow(var2);
      FLPV.LOGGER.info("[FLPV] wipe launch: {} fighters to the bases, open until {}, {}", new Object[]{var10, time(var2.openUntil), var11});
      broadcast(
         var0, "§6§l[ВАЙП НАЧАЛСЯ] §fВсе бойцы на базах. §e" + var2.openHours + " ч§f без лицензий, званий и прокачки: берите любое оружие и технику. " + var11
      );

      for (ServerPlayer var8 : var0.getPlayerList().getPlayers()) {
         var8.serverLevel()
            .playSound(null, var8.getX(), var8.getY(), var8.getZ(), (SoundEvent)SoundEvents.RAID_HORN.get(), SoundSource.MASTER, 0.6F, 1.0F);
      }
   }

   private static boolean sendIfFighter(ServerPlayer var0) {
      if (!var0.hasPermissions(2) && var0.connection != null && var0.isAlive()) {
         boolean var1 = FLPVPmcFaction.isMember(var0.getUUID());
         if (!FLPVTeams.teamOf(var0).isPlayable() && !var1) {
            return false;
         } else if (!FLPVOnboarding.isPending(var0.getUUID()) && !FLPVKpz.isCuffed(var0.getUUID())) {
            synchronized (FLPVWipeLaunch.class) {
               config().waiting.remove(var0.getUUID().toString());
               save();
            }

            FLPVOnboarding.sendToBase(var0);
            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private static String setBattleWindow(FLPVWipeLaunch.Config var0) {
      ZonedDateTime var1 = Instant.ofEpochMilli(var0.battleAt).atZone(MOSCOW);
      if (!var1.toLocalDate().equals(Instant.ofEpochMilli(System.currentTimeMillis()).atZone(MOSCOW).toLocalDate())) {
         return "Бой за квадрат сегодня не назначен: время переходит через полночь.";
      } else {
         int var2 = var1.getHour() * 60 + var1.getMinute();
         int var3 = Math.min(1440, var2 + Math.max(10, var0.battleMinutes));
         if (var3 - var2 < 10) {
            return "Бой за квадрат сегодня не назначен: слишком поздно.";
         } else {
            String var4 = FLPVCapture.setTodayWindow(String.format(Locale.ROOT, "%02d:%02d %02d:%02d", var2 / 60, var2 % 60, var3 / 60, var3 % 60));
            if (var4 != null) {
               return "Окно боя не поставлено: " + var4;
            } else {
               FLPVCapture.Active var5 = FLPVCapture.active();
               if (var5 != null) {
                  FLPVCapture.start(var5.cell, var1.toLocalDate());
               }

               String var6 = String.format(Locale.ROOT, "%02d:%02d-%02d:%02d МСК", var2 / 60, var2 % 60, var3 / 60 % 24, var3 % 60);
               return var5 != null
                  ? "Бой за квадрат §e" + var5.cell + "§f в " + var6 + " (через " + var0.battleDelayMinutes + " мин), по секторам."
                  : "Бой за квадрат в " + var6 + " (через " + var0.battleDelayMinutes + " мин), как только командование выберет квадрат.";
            }
         }
      }
   }

   private static void battleCountdown(MinecraftServer var0, FLPVWipeLaunch.Config var1) {
      if (var1.battleAt > 0L) {
         long var2 = var1.battleAt - System.currentTimeMillis();
         if (var2 >= -60000L && var2 <= 660000L) {
            FLPVCapture.Active var4 = FLPVCapture.active();
            if (var4 != null) {
               if (var2 <= 0L && !toldBattle0) {
                  toldBattle10 = true;
                  toldBattle5 = true;
                  toldBattle1 = true;
                  toldBattle0 = true;
                  broadcast(var0, "§c§l[БОЙ] §fБой за квадрат §e" + var4.cell + "§f начался: держите сектора 30 с, чтобы перекрасить их!");
               } else if (var2 <= 60000L && !toldBattle1) {
                  toldBattle10 = true;
                  toldBattle5 = true;
                  toldBattle1 = true;
                  broadcast(var0, "§6[Бой] §fДо боя за квадрат §e" + var4.cell + "§f одна минута.");
               } else if (var2 <= 300000L && !toldBattle5) {
                  toldBattle10 = true;
                  toldBattle5 = true;
                  broadcast(var0, "§6[Бой] §fДо боя за квадрат §e" + var4.cell + "§f 5 минут.");
               } else if (var2 <= 600000L && !toldBattle10) {
                  toldBattle10 = true;
                  broadcast(var0, "§6[Бой] §fДо боя за квадрат §e" + var4.cell + "§f 10 минут.");
               }
            }
         }
      }
   }

   private static void broadcast(MinecraftServer var0, String var1) {
      var0.getPlayerList().broadcastSystemMessage(Component.literal(var1), false);
   }

   @SubscribeEvent
   public static void onLogin(PlayerLoggedInEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1 && waiting(var1.getUUID()) && !beforeStart() && var1.getServer() != null) {
         var1.getServer().tell(new TickTask(var1.getServer().getTickCount() + 60, () -> {
            if (!var1.hasDisconnected() && waiting(var1.getUUID())) {
               sendIfFighter(var1);
            }
         }));
      }
   }

   public static void attach(LiteralArgumentBuilder<CommandSourceStack> var0) {
      var0.then(
         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("launch")
                  .executes(
                     var0x -> {
                        FLPVWipeLaunch.Config var1 = config();
                        long var2 = System.currentTimeMillis();
                        String var4 = "§6[Вайп] Старт: "
                           + (beforeStart() ? "§eещё не начался§6, ждут начала: §e" + var1.waiting.size() : "§aидёт")
                           + "\n§6Открытые часы (без лицензий и званий): "
                           + (open() ? "§aидут до " + time(var1.openUntil) : (var1.openUntil > var2 ? "§eс " + time(var1.launchedAt) : "§7нет"))
                           + "\n§6Бой дня старта: "
                           + (var1.battleAt > 0L ? "§e" + time(var1.battleAt) + " на " + var1.battleMinutes + " мин" : "§7не назначен")
                           + "\n§7Числа: config/flpv/wipe_launch.json (openHours "
                           + var1.openHours
                           + ", battleDelayMinutes "
                           + var1.battleDelayMinutes
                           + ", battleMinutes "
                           + var1.battleMinutes
                           + ")";
                        ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal(var4), false);
                        return 1;
                     }
                  ))
               .then(Commands.literal("reload").executes(var0x -> {
                  synchronized (FLPVWipeLaunch.class) {
                     cfg = null;
                     config();
                  }

                  ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal("§a[Вайп] wipe_launch.json перечитан."), true);
                  return 1;
               })))
            .then(
               Commands.literal("again")
                  .executes(
                     var0x -> {
                        synchronized (FLPVWipeLaunch.class) {
                           config().launchedFor = -1L;
                           save();
                        }

                        ((CommandSourceStack)var0x.getSource())
                           .sendSuccess(() -> Component.literal("§a[Вайп] Старт будет проведён заново в течение секунды (если вайп идёт)."), true);
                        return 1;
                     }
                  )
            )
      );
   }

   public static final class Config {
      public int version = 1;
      public boolean enabled = true;
      public int openHours = 3;
      public int battleDelayMinutes = 40;
      public int battleMinutes = 90;
      public long launchedFor;
      public long launchedAt;
      public long openUntil;
      public long battleAt;
      public List<String> waiting = new ArrayList<>();
   }
}
