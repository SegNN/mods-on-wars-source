package com.flpv.server.moderation;

import com.flpv.FLPV;
import com.flpv.apps.FLPVApps;
import com.flpv.apps.FLPVJson;
import com.flpv.network.FLPVNetwork;
import com.flpv.network.FLPVServerTimerS2CPacket;
import com.flpv.server.FLPVBroadcast;
import com.flpv.server.admin.FLPVActionLog;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Locale;
import java.util.function.LongSupplier;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.server.ServerLifecycleHooks;

public final class FLPVRestart {
   public static final int[] MARKS = new int[]{3600, 1800, 600, 300, 60, 10, 9, 8, 7, 6, 5, 4, 3, 2, 1};
   public static final String KIND_RESTART = "ПЕРЕЗАПУСК";
   public static final String KIND_SHUTDOWN = "ОТКЛЮЧЕНИЕ";
   public static LongSupplier clock = System::currentTimeMillis;
   private static FLPVRestart.Config config;
   private static FLPVRestart.SavedState saved;
   private static FLPVRestart.Plan plan;
   private static long startedAt;
   private static boolean lastSentShown;
   private static final SimpleCommandExceptionType BAD_TIME = new SimpleCommandExceptionType(Component.literal("Время — ЧЧ:ММ по Москве, например 23:30"));

   private FLPVRestart() {
   }

   public static long nextDaily(long var0, int var2, int var3, long var4, int var6, String var7, String var8) {
      long var9 = Math.max(var0, var4 + Math.max(0, var6) * 60000L);
      ZonedDateTime var11 = Instant.ofEpochMilli(var9).atZone(FLPVModeration.MOSCOW);
      ZonedDateTime var12 = var11.toLocalDate().atTime(clamp(var2, 0, 23), clamp(var3, 0, 59)).atZone(FLPVModeration.MOSCOW);
      if (!var12.isAfter(var11)) {
         var12 = var12.plusDays(1L);
      }

      for (int var13 = 0; var13 < 3; var13++) {
         String var14 = var12.toLocalDate().toString();
         if (!var14.equals(var7) && !var14.equals(var8)) {
            break;
         }

         var12 = var12.plusDays(1L);
      }

      return var12.toInstant().toEpochMilli();
   }

   public static String moscowTime(long var0) {
      ZonedDateTime var2 = Instant.ofEpochMilli(var0).atZone(FLPVModeration.MOSCOW);
      return String.format("%02d:%02d", var2.getHour(), var2.getMinute());
   }

   public static long nextAt(long var0, int var2, int var3) {
      return nextDaily(var0, var2, var3, var0, 0, "", "");
   }

   public static int[] parseTime(String var0) {
      if (var0 == null) {
         return null;
      } else {
         String[] var1 = var0.trim().split("[:.-]");
         if (var1.length != 2) {
            return null;
         } else {
            try {
               int var2 = Integer.parseInt(var1[0]);
               int var3 = Integer.parseInt(var1[1]);
               return var2 >= 0 && var2 <= 23 && var3 >= 0 && var3 <= 59 ? new int[]{var2, var3} : null;
            } catch (NumberFormatException var4) {
               return null;
            }
         }
      }
   }

   public static String moscowDate(long var0) {
      return Instant.ofEpochMilli(var0).atZone(FLPVModeration.MOSCOW).toLocalDate().toString();
   }

   private static int clamp(int var0, int var1, int var2) {
      return Math.max(var1, Math.min(var2, var0));
   }

   public static String markText(int var0) {
      if (var0 >= 3600 && var0 % 3600 == 0) {
         return var0 == 3600 ? "1 час" : var0 / 3600 + " ч.";
      } else if (var0 >= 60) {
         int var1 = var0 / 60;
         return var1
            + " "
            + (var1 % 10 == 1 && var1 % 100 != 11 ? "минуту" : (var1 % 10 < 2 || var1 % 10 > 4 || var1 % 100 >= 10 && var1 % 100 < 20 ? "минут" : "минуты"));
      } else {
         return var0 + " " + (var0 % 10 == 1 && var0 != 11 ? "секунду" : (var0 % 10 < 2 || var0 % 10 > 4 || var0 >= 10 && var0 < 20 ? "секунд" : "секунды"));
      }
   }

   public static synchronized FLPVRestart.Config config() {
      if (config == null) {
         config = FLPVJson.read(configFile(), FLPVRestart.Config.class);
         if (config == null) {
            config = new FLPVRestart.Config();
         }

         config.hour = clamp(config.hour, 0, 23);
         config.minute = clamp(config.minute, 0, 59);
         config.hudMinutes = clamp(config.hudMinutes, 0, 1440);
         FLPVJson.write(configFile(), config, true);
      }

      return config;
   }

   private static Path configFile() {
      return FLPVJson.dir().resolve("restart.json");
   }

   private static Path stateFile() {
      return FLPVJson.dir().resolve("restart_state.json");
   }

   private static synchronized FLPVRestart.SavedState saved() {
      if (saved == null) {
         saved = FLPVJson.read(stateFile(), FLPVRestart.SavedState.class);
         if (saved == null) {
            saved = new FLPVRestart.SavedState();
         }

         if (saved.lastFired == null) {
            saved.lastFired = "";
         }

         if (saved.skip == null) {
            saved.skip = "";
         }
      }

      return saved;
   }

   private static void reschedule() {
      FLPVRestart.Config var0 = config();
      long var1 = clock.getAsLong();
      if (!var0.enabled) {
         if (plan != null && !plan.manual) {
            plan = null;
         }
      } else {
         FLPVRestart.SavedState var3 = saved();
         plan = new FLPVRestart.Plan(nextDaily(var1, var0.hour, var0.minute, startedAt, var0.minUptimeMinutes, var3.lastFired, var3.skip), var1, false);
         syncAll();
      }
   }

   public static boolean shown(FLPVRestart.Plan var0, long var1) {
      if (var0 != null && !var0.fired) {
         long var3 = var0.target - var1;
         return var3 > 0L && (var0.manual || var3 <= config().hudMinutes * 60000L);
      } else {
         return false;
      }
   }

   private static FLPVServerTimerS2CPacket packet() {
      long var0 = clock.getAsLong();
      FLPVRestart.Plan var2 = plan;
      return !shown(var2, var0)
         ? new FLPVServerTimerS2CPacket(false, "ПЕРЕЗАПУСК", 0L, "", "")
         : new FLPVServerTimerS2CPacket(true, var2.kind, var2.target - var0, var2.at(), var2.reason);
   }

   static void syncAll() {
      MinecraftServer var0 = ServerLifecycleHooks.getCurrentServer();
      if (var0 != null) {
         FLPVServerTimerS2CPacket var1 = packet();
         if (var1.active() || lastSentShown) {
            lastSentShown = var1.active();

            try {
               FLPVNetwork.CHANNEL.send(PacketDistributor.ALL.noArg(), var1);
            } catch (RuntimeException var3) {
               FLPV.LOGGER.debug("Server timer sync failed: {}", var3.toString());
            }
         }
      }
   }

   @SubscribeEvent
   public static void onLogin(PlayerLoggedInEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         FLPVServerTimerS2CPacket var5 = packet();
         if (var5.active()) {
            try {
               FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var1), var5);
            } catch (RuntimeException var4) {
            }
         }
      }
   }

   public static FLPVRestart.Plan plan() {
      return plan;
   }

   @SubscribeEvent
   public static void onStarted(ServerStartedEvent var0) {
      startedAt = clock.getAsLong();
      config = null;
      saved = null;
      plan = null;
      reschedule();
      if (plan != null) {
         FLPV.LOGGER.info("Daily restart: next at {} MSK", FLPVModeration.moscow(plan.target));
      }
   }

   @SubscribeEvent
   public static void onTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END && plan != null) {
         MinecraftServer var1 = var0.getServer();
         long var2 = clock.getAsLong();
         boolean var4 = shown(plan, var2);
         if (var1 != null && (var1.getTickCount() % 400 == 0 || var4 != lastSentShown)) {
            syncAll();
         }

         int var5 = plan.advance(var2);
         if (var5 > 0) {
            warn(var1, var5);
         } else if (var5 < 0) {
            fire(var1);
         }
      }
   }

   private static void warn(MinecraftServer var0, int var1) {
      if (var0 != null) {
         String var2 = " §7(" + plan.at() + " МСК)";
         String var3 = plan.shutdown() ? "отключение сервера" : "перезапуск сервера";
         String var4 = plan.reason.isEmpty() ? "" : " §7Причина: §f" + plan.reason + "§f.";

         for (ServerPlayer var6 : var0.getPlayerList().getPlayers()) {
            if (var1 <= 10) {
               FLPVModeration.title(var6, "§c§l" + var1, "§f" + var3, 0, 25, 5);
               FLPVModeration.sound(var6, (SoundEvent)SoundEvents.NOTE_BLOCK_HAT.value(), var1 <= 3 ? 1.6F : 1.2F);
            } else {
               FLPVModeration.title(var6, "§6§l" + plan.kind + " СЕРВЕРА", "§fчерез §e" + markText(var1) + var2, 10, 80, 20);
               FLPVModeration.sound(var6, (SoundEvent)SoundEvents.NOTE_BLOCK_BELL.value(), 0.8F);
            }
         }

         if (var1 >= 10) {
            var0.getPlayerList()
               .broadcastSystemMessage(
                  FLPVBroadcast.card(
                     "alert",
                     plan.kind + " СЕРВЕРА",
                     "§f"
                        + (plan.shutdown() ? "Отключение" : "Перезапуск")
                        + " сервера через §e"
                        + markText(var1)
                        + var2
                        + "§f. Завершите бой и сделки — прогресс сохранится."
                        + var4
                  ),
                  false
               );
         }
      }
   }

   private static void fire(MinecraftServer var0) {
      FLPVRestart.Config var1 = config();
      boolean var2 = !plan.manual;
      boolean var3 = plan.shutdown();
      String var4 = plan.reason;
      if (var2) {
         saved().lastFired = moscowDate(plan.target);
         FLPVJson.write(stateFile(), saved(), true);
      }

      plan = null;
      syncAll();
      if (var0 != null) {
         boolean var5 = (var1.stopServer || var3) && var0.isDedicatedServer();
         FLPV.LOGGER
            .info("Restart time ({}): {}", var2 ? "daily" : "manual", var5 ? "saving and stopping the server" : "warnings only, the server keeps running");
         var0.getPlayerList().broadcastSystemMessage(FLPVBroadcast.card("alert", var3 ? "ОТКЛЮЧЕНИЕ СЕРВЕРА" : "ПЕРЕЗАПУСК СЕРВЕРА", "Сохраняем мир и игроков…"), false);
         if (!var5) {
            reschedule();
         } else {
            try {
               var0.getPlayerList().saveAll();
               FLPVApps.flush();
            } catch (RuntimeException var9) {
               FLPV.LOGGER.error("Restart: saving before the stop failed (the normal stop saves again)", var9);
            }

            MutableComponent var6 = var3
               ? Component.literal(
                  "§c§lОТКЛЮЧЕНИЕ СЕРВЕРА\n\n§f"
                     + (var4.isEmpty() ? "Сервер отключён администрацией." : var4)
                     + "\n§7Прогресс сохранён. Следите за новостями сервера."
               )
               : Component.literal(
                  "§6§lПЕРЕЗАПУСК СЕРВЕРА\n\n§f"
                     + (
                        var2
                           ? "Ежедневный перезапуск в " + String.format("%02d:%02d", var1.hour, var1.minute) + " МСК."
                           : "Перезапуск по команде администрации." + (var4.isEmpty() ? "" : " " + var4)
                     )
                     + "\n§7Прогресс сохранён. Сервер вернётся через 1–2 минуты."
               );

            for (ServerPlayer var8 : new ArrayList<>(var0.getPlayerList().getPlayers())) {
               if (var8.connection != null) {
                  var8.connection.disconnect(var6);
               }
            }

            var0.halt(false);
         }
      }
   }

   private static int status(CommandSourceStack var0) {
      FLPVRestart.Config var1 = config();
      long var2 = clock.getAsLong();
      ArrayList var4 = new ArrayList();
      var4.add(
         "§6[Перезапуск] §fЕжедневный: "
            + (var1.enabled ? "§aвключён" : "§cвыключен")
            + "§f, в §e"
            + String.format("%02d:%02d", var1.hour, var1.minute)
            + " МСК§f"
            + (var1.stopServer ? "" : " §7(только предупреждения, сервер не останавливается)")
      );
      if (plan != null) {
         var4.add(
            "§fСледующий: §e"
               + FLPVModeration.moscow(plan.target)
               + "§f (через "
               + FLPVModeration.duration(Math.max(1000L, plan.target - var2))
               + ")"
               + (plan.manual ? " §c— " + plan.kind.toLowerCase(Locale.ROOT) + " по команде" : "")
               + (plan.reason.isEmpty() ? "" : " §7(" + plan.reason + ")")
               + (plan.nextMark() > 0 ? "§7, ближайшее предупреждение за " + markText(plan.nextMark()) : "")
         );
      } else {
         var4.add("§fСледующий: §7нет");
      }

      FLPVRestart.SavedState var5 = saved();
      var4.add(
         "§7Последний ежедневный: "
            + (var5.lastFired.isEmpty() ? "—" : var5.lastFired)
            + (var5.skip.isEmpty() ? "" : ", отменён на " + var5.skip)
            + "; сервер запущен "
            + FLPVModeration.moscow(startedAt)
            + "; config/flpv/restart.json"
      );
      var0.sendSuccess(() -> Component.literal(String.join("\n", var4)), false);
      return 1;
   }

   public static void restartIn(MinecraftServer var0, int var1) {
      schedule(var0, clock.getAsLong() + var1 * 1000L, "ПЕРЕЗАПУСК", "");
   }

   public static void schedule(MinecraftServer var0, long var1, String var3, String var4) {
      long var5 = clock.getAsLong();
      plan = new FLPVRestart.Plan(var1, var5, true, var3, var4);
      syncAll();
      if (var0 != null) {
         String var7 = "ОТКЛЮЧЕНИЕ".equals(var3) ? "отключает" : "перезапускает";
         String var8 = FLPVModeration.duration(Math.max(1000L, var1 - var5));
         String var9 = plan.reason.isEmpty() ? "" : " §7Причина: §f" + plan.reason + "§f.";
         var0.getPlayerList()
            .broadcastSystemMessage(
               FLPVBroadcast.card(
                  "alert", plan.kind + " СЕРВЕРА", "§fАдминистрация " + var7 + " сервер в §e" + plan.at() + " МСК§f (через §e" + var8 + "§f)." + var9
               ),
               false
            );

         for (ServerPlayer var11 : var0.getPlayerList().getPlayers()) {
            FLPVModeration.title(var11, "§6§l" + plan.kind + " СЕРВЕРА", "§fв §e" + plan.at() + " МСК §7(через " + var8 + ")", 10, 80, 20);
         }
      }
   }

   public static String cancelToday(MinecraftServer var0) {
      if (plan == null) {
         return null;
      } else {
         String var1;
         if (plan.manual) {
            var1 = (plan.shutdown() ? "отключение" : "перезапуск") + " по команде отменён";
         } else {
            saved().skip = moscowDate(plan.target);
            FLPVJson.write(stateFile(), saved(), true);
            var1 = "ежедневный перезапуск " + saved().skip + " отменён";
         }

         boolean var2 = plan.shutdown();
         plan = null;
         reschedule();
         syncAll();
         if (var0 != null) {
            var0.getPlayerList().broadcastSystemMessage(FLPVBroadcast.card("info", "СЕРВЕР", "§a" + (var2 ? "Отключение" : "Перезапуск") + " отменено."), false);
         }

         return var1;
      }
   }

   public static void setEnabled(boolean var0) {
      config().enabled = var0;
      FLPVJson.write(configFile(), config(), true);
      reschedule();
   }

   @SubscribeEvent(
      priority = EventPriority.LOW
   )
   public static void commands(RegisterCommandsEvent var0) {
      var0.getDispatcher()
         .register(
            (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("fp").requires(var0x -> var0x.hasPermission(2)))
                  .then(
                     ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                                "restart"
                                             )
                                             .executes(var0x -> status((CommandSourceStack)var0x.getSource())))
                                          .then(Commands.literal("status").executes(var0x -> status((CommandSourceStack)var0x.getSource()))))
                                       .then(
                                          Commands.literal("now")
                                             .then(
                                                Commands.argument("seconds", IntegerArgumentType.integer(5, 86400))
                                                   .executes(
                                                      var0x -> {
                                                         int var1 = IntegerArgumentType.getInteger(var0x, "seconds");
                                                         restartIn(((CommandSourceStack)var0x.getSource()).getServer(), var1);
                                                         FLPVActionLog.log(
                                                            ((CommandSourceStack)var0x.getSource()).getTextName(),
                                                            "",
                                                            "Перезапуск сервера",
                                                            "через " + var1 + " с"
                                                         );
                                                         ((CommandSourceStack)var0x.getSource())
                                                            .sendSuccess(
                                                               () -> Component.literal("§6[Перезапуск] §fСервер перезапустится через " + markText(var1) + "."),
                                                               true
                                                            );
                                                         return 1;
                                                      }
                                                   )
                                             )
                                       ))
                                    .then(Commands.literal("cancel").then(Commands.literal("today").executes(var0x -> {
                                       String var1 = cancelToday(((CommandSourceStack)var0x.getSource()).getServer());
                                       if (var1 == null) {
                                          ((CommandSourceStack)var0x.getSource()).sendFailure(Component.literal("Перезапуск не запланирован."));
                                          return 0;
                                       } else {
                                          FLPVActionLog.log(((CommandSourceStack)var0x.getSource()).getTextName(), "", "Отмена перезапуска", var1);
                                          ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal("§6[Перезапуск] §f" + var1 + "."), true);
                                          return status((CommandSourceStack)var0x.getSource());
                                       }
                                    }))))
                                 .then(Commands.literal("on").executes(var0x -> {
                                    setEnabled(true);
                                    return status((CommandSourceStack)var0x.getSource());
                                 })))
                              .then(Commands.literal("off").executes(var0x -> {
                                 setEnabled(false);
                                 return status((CommandSourceStack)var0x.getSource());
                              })))
                           .then(inArg("ПЕРЕЗАПУСК")))
                        .then(atArg("ПЕРЕЗАПУСК"))
                  ))
               .then(
                  ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("shutdown")
                              .executes(var0x -> status((CommandSourceStack)var0x.getSource())))
                           .then(Commands.literal("cancel").executes(var0x -> {
                              if (plan != null && plan.manual) {
                                 String var1 = cancelToday(((CommandSourceStack)var0x.getSource()).getServer());
                                 FLPVActionLog.log(((CommandSourceStack)var0x.getSource()).getTextName(), "", "Отмена отключения", var1);
                                 ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal("§6[Отключение] §f" + var1 + "."), true);
                                 return 1;
                              } else {
                                 ((CommandSourceStack)var0x.getSource()).sendFailure(Component.literal("Отключение не запланировано."));
                                 return 0;
                              }
                           })))
                        .then(inArg("ОТКЛЮЧЕНИЕ")))
                     .then(atArg("ОТКЛЮЧЕНИЕ"))
               )
         );
   }

   private static LiteralArgumentBuilder<CommandSourceStack> inArg(String var0) {
      return (LiteralArgumentBuilder<CommandSourceStack>)Commands.literal("in")
         .then(
            ((RequiredArgumentBuilder)Commands.argument("minutes", IntegerArgumentType.integer(1, 10080))
                  .executes(
                     var1 -> scheduleCommand(
                        (CommandSourceStack)var1.getSource(), clock.getAsLong() + IntegerArgumentType.getInteger(var1, "minutes") * 60000L, var0, ""
                     )
                  ))
               .then(
                  Commands.argument("reason", StringArgumentType.greedyString())
                     .executes(
                        var1 -> scheduleCommand(
                           (CommandSourceStack)var1.getSource(),
                           clock.getAsLong() + IntegerArgumentType.getInteger(var1, "minutes") * 60000L,
                           var0,
                           StringArgumentType.getString(var1, "reason")
                        )
                     )
               )
         );
   }

   private static LiteralArgumentBuilder<CommandSourceStack> atArg(String var0) {
      return (LiteralArgumentBuilder<CommandSourceStack>)Commands.literal("at")
         .then(
            ((RequiredArgumentBuilder)Commands.argument("time", StringArgumentType.string())
                  .executes(var1 -> scheduleCommand((CommandSourceStack)var1.getSource(), timeArg(StringArgumentType.getString(var1, "time")), var0, "")))
               .then(
                  Commands.argument("reason", StringArgumentType.greedyString())
                     .executes(
                        var1 -> scheduleCommand(
                           (CommandSourceStack)var1.getSource(),
                           timeArg(StringArgumentType.getString(var1, "time")),
                           var0,
                           StringArgumentType.getString(var1, "reason")
                        )
                     )
               )
         );
   }

   private static long timeArg(String var0) throws CommandSyntaxException {
      int[] var1 = parseTime(var0);
      if (var1 == null) {
         throw BAD_TIME.create();
      } else {
         return nextAt(clock.getAsLong(), var1[0], var1[1]);
      }
   }

   private static int scheduleCommand(CommandSourceStack var0, long var1, String var3, String var4) {
      String var5 = var4 == null ? "" : var4.trim();
      if (var5.length() > 120) {
         var5 = var5.substring(0, 120);
      }

      schedule(var0.getServer(), var1, var3, var5);
      String var6 = "ОТКЛЮЧЕНИЕ".equals(var3) ? "Отключение" : "Перезапуск";
      FLPVActionLog.log(var0.getTextName(), "", var6 + " сервера", "в " + moscowTime(var1) + " МСК" + (var5.isEmpty() ? "" : ": " + var5));
      var0.sendSuccess(
         () -> Component.literal(
            "§6["
               + var6
               + "] §fв §e"
               + moscowTime(var1)
               + " МСК§f (через "
               + FLPVModeration.duration(Math.max(1000L, var1 - clock.getAsLong()))
               + "). Отмена: /fp "
               + ("ОТКЛЮЧЕНИЕ".equals(var3) ? "shutdown cancel" : "restart cancel today")
         ),
         true
      );
      return 1;
   }

   public static void startForTests(long var0) {
      startedAt = var0;
      config = null;
      saved = null;
      plan = null;
      reschedule();
   }

   public static void clearForTests() {
      plan = null;
   }

   public static final class Config {
      public boolean enabled = true;
      public int hour = 6;
      public int minute = 0;
      public int minUptimeMinutes = 10;
      public boolean stopServer = true;
      public int hudMinutes = 30;
   }

   public static final class Plan {
      public final long target;
      public final boolean manual;
      public final String kind;
      public final String reason;
      private int next;
      private boolean fired;

      public Plan(long var1, long var3, boolean var5) {
         this(var1, var3, var5, "ПЕРЕЗАПУСК", "");
      }

      public Plan(long var1, long var3, boolean var5, String var6, String var7) {
         this.target = var1;
         this.manual = var5;
         this.kind = var6 == null ? "ПЕРЕЗАПУСК" : var6;
         this.reason = var7 == null ? "" : var7;
         long var8 = this.secondsLeft(var3);

         while (this.next < FLPVRestart.MARKS.length && var8 < FLPVRestart.MARKS[this.next]) {
            this.next++;
         }
      }

      public long secondsLeft(long var1) {
         return (this.target - var1 + 999L) / 1000L;
      }

      public int advance(long var1) {
         if (this.fired) {
            return 0;
         } else {
            long var3 = this.secondsLeft(var1);
            if (var3 <= 0L) {
               this.fired = true;
               return -1;
            } else {
               int var5 = 0;

               while (this.next < FLPVRestart.MARKS.length && var3 <= FLPVRestart.MARKS[this.next]) {
                  var5 = FLPVRestart.MARKS[this.next++];
               }

               return var5;
            }
         }
      }

      public int nextMark() {
         return this.next < FLPVRestart.MARKS.length ? FLPVRestart.MARKS[this.next] : 0;
      }

      public boolean shutdown() {
         return "ОТКЛЮЧЕНИЕ".equals(this.kind);
      }

      public String at() {
         return FLPVRestart.moscowTime(this.target);
      }
   }

   public static final class SavedState {
      public String lastFired = "";
      public String skip = "";
   }
}
