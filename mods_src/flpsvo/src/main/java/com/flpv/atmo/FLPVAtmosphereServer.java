package com.flpv.atmo;

import com.flpv.FLPV;
import com.flpv.apps.FLPVApps;
import com.flpv.apps.FLPVJson;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.GameRules.BooleanValue;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.server.ServerLifecycleHooks;

public final class FLPVAtmosphereServer {
   public static final String APP = "atm";
   public static final int S_MODE = 1;
   public static final int S_CLOCK = 2;
   public static final int S_MOIST = 3;
   public static final int AUTO = 0;
   public static final int ON = 1;
   public static final int OFF = 2;
   public static final int CLOCK_REAL = 0;
   public static final int CLOCK_VANILLA = 1;
   public static final long MS_PER_TICK = 3600L;
   public static final int STORM_PERCENT = 0;
   public static final long SLOT_TICKS = 3000L;
   public static final long STORM_MIN = 333L;
   public static final long STORM_SPAN = 167L;
   public static final long STORM_RAMP = 100L;
   private static final ZoneId MOSCOW = ZoneId.of("Europe/Moscow");
   private static volatile int mode = 0;
   private static volatile long modeUntil;
   private static volatile int clock = 0;

   private static Path clockFile() {
      return FLPVJson.dir().resolve("atmosphere.json");
   }

   private static void loadClock() {
      try {
         FLPVAtmosphereServer.ClockFile var0 = FLPVJson.read(clockFile(), FLPVAtmosphereServer.ClockFile.class);
         if (var0 == null) {
            var0 = new FLPVAtmosphereServer.ClockFile();
            FLPVJson.write(clockFile(), var0, true);
         }

         if (!var0.round68) {
            var0.clock = "real";
            var0.round68 = true;
            FLPVJson.write(clockFile(), var0, true);
         }

         clock = "real".equalsIgnoreCase(var0.clock) ? 0 : 1;
      } catch (Throwable var1) {
         FLPV.LOGGER.warn("Atmosphere: the clock setting could not be read: {}", var1.toString());
      }
   }

   private static void saveClock() {
      try {
         FLPVAtmosphereServer.ClockFile var0 = new FLPVAtmosphereServer.ClockFile();
         var0.clock = clock == 0 ? "real" : "vanilla";
         var0.round68 = true;
         FLPVJson.write(clockFile(), var0, true);
      } catch (Throwable var1) {
         FLPV.LOGGER.warn("Atmosphere: the clock setting could not be saved: {}", var1.toString());
      }
   }

   @SubscribeEvent
   public static void started(ServerStartedEvent var0) {
      loadClock();
      if (clock == 1) {
         for (ServerLevel var2 : var0.getServer().getAllLevels()) {
            BooleanValue var3 = (BooleanValue)var2.getGameRules().getRule(GameRules.RULE_DAYLIGHT);
            if (!var3.get()) {
               var3.set(true, var0.getServer());
            }
         }
      }
   }

   private FLPVAtmosphereServer() {
   }

   public static long realTick(long var0) {
      long var2 = MOSCOW.getRules().getOffset(Instant.ofEpochMilli(var0)).getTotalSeconds() * 1000L;
      return Math.floorDiv(var0 + var2, 3600L);
   }

   public static long gameTimeOfDay(long var0) {
      return Math.floorMod(realTick(var0) - 6000L, 24000L);
   }

   private static long mix(long var0) {
      var0 += -7046029254386353131L;
      var0 = (var0 ^ var0 >>> 30) * -4658895280553007687L;
      var0 = (var0 ^ var0 >>> 27) * -7723592293110705685L;
      return var0 ^ var0 >>> 31;
   }

   public static float scheduled(long var0) {
      long var2 = Math.floorDiv(var0, 3000L);
      float var4 = 0.0F;

      for (long var5 = var2 - 1L; var5 <= var2; var5++) {
         long var7 = mix(var5 * 31L + 25214903917L);
         if (Math.floorMod(var7 >>> 16, 100L) < 0L) {
            long var9 = var5 * 3000L + Math.floorMod(var7 >>> 24, 3000L);
            long var11 = var9 + 333L + Math.floorMod(var7 >>> 40, 167L);
            if (var0 >= var9 && var0 <= var11) {
               float var13 = Math.min((float)(var0 - var9) / 100.0F, (float)(var11 - var0) / 100.0F);
               var4 = Math.max(var4, Mth.clamp(var13, 0.0F, 1.0F));
            }
         }
      }

      return var4;
   }

   public static int mode() {
      return mode;
   }

   public static int clock() {
      return clock;
   }

   public static void setMode(int var0) {
      modeUntil = 0L;
      applyMode(var0);
   }

   public static void setModeFor(int var0, long var1) {
      modeUntil = System.currentTimeMillis() + Math.max(1L, var1) * 60000L;
      applyMode(var0);
   }

   public static long modeLeftMs() {
      return modeUntil == 0L ? 0L : Math.max(0L, modeUntil - System.currentTimeMillis());
   }

   private static void applyMode(int var0) {
      mode = var0;
      MinecraftServer var1 = ServerLifecycleHooks.getCurrentServer();
      if (var1 != null) {
         for (ServerPlayer var3 : var1.getPlayerList().getPlayers()) {
            send(var3);
         }
      }
   }

   public static void setClock(int var0) {
      clock = var0;
      saveClock();
      MinecraftServer var1 = ServerLifecycleHooks.getCurrentServer();
      if (var1 != null) {
         if (var0 == 1) {
            for (ServerLevel var3 : var1.getAllLevels()) {
               ((BooleanValue)var3.getGameRules().getRule(GameRules.RULE_DAYLIGHT)).set(true, var1);
            }
         }
      }
   }

   static void send(ServerPlayer var0) {
      int var1 = mode;
      long var2 = System.currentTimeMillis();
      FLPVApps.send(var0, "atm", 1, var1x -> var1x.writeByte(var1));
      FLPVApps.send(var0, "atm", 2, var2x -> var2x.writeLong(var2));
   }

   @SubscribeEvent
   public static void login(PlayerLoggedInEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         send(var1);
      }
   }

   @SubscribeEvent
   public static void tick(ServerTickEvent var0) {
      if (var0.phase == Phase.END) {
         MinecraftServer var1 = var0.getServer();
         long var2 = var1.getTickCount();
         if (modeUntil != 0L && var2 % 20L == 0L && System.currentTimeMillis() >= modeUntil) {
            modeUntil = 0L;
            applyMode(0);
            var1.getPlayerList().broadcastSystemMessage(Component.literal("Песчаная буря: время вышло, дальше по расписанию."), false);
         }

         if (var2 % 600L == 5L) {
            long var4 = System.currentTimeMillis();

            for (ServerPlayer var7 : var1.getPlayerList().getPlayers()) {
               FLPVApps.send(var7, "atm", 2, var2x -> var2x.writeLong(var4));
            }
         }

         if (clock == 0 && var2 % 10L == 0L) {
            ServerLevel var9 = var1.getLevel(Level.OVERWORLD);
            if (var9 != null) {
               if (var9.getGameRules().getBoolean(GameRules.RULE_DAYLIGHT)) {
                  ((BooleanValue)var9.getGameRules().getRule(GameRules.RULE_DAYLIGHT)).set(false, var1);
               }

               long var5 = var9.getDayTime();
               long var10 = Math.floorDiv(var5, 24000L) * 24000L + gameTimeOfDay(System.currentTimeMillis());
               if (var10 < var5 - 12000L) {
                  var10 += 24000L;
               } else if (var10 > var5 + 12000L) {
                  var10 -= 24000L;
               }

               if (Math.abs(var10 - var5) >= 1L) {
                  var9.setDayTime(var10);
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void commands(RegisterCommandsEvent var0) {
      var0.getDispatcher()
         .register(
            (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("atmosphere")
                        .requires(var0x -> var0x.hasPermission(2)))
                     .executes(
                        var0x -> {
                           ((CommandSourceStack)var0x.getSource())
                              .sendSuccess(
                                 () -> Component.literal(
                                    "Атмосфера: шторм = "
                                       + name(mode)
                                       + "; время = "
                                       + (clock == 0 ? "реальное (МСК)" : "обычное (игровое)")
                                       + " (/atmosphere storm on|off|auto, /atmosphere clock real|vanilla)"
                                 ),
                                 false
                              );
                           return 1;
                        }
                     ))
                  .then(
                     Commands.literal("clock")
                        .then(
                           Commands.argument("mode", StringArgumentType.word())
                              .suggests((var0x, var1) -> SharedSuggestionProvider.suggest(new String[]{"real", "vanilla"}, var1))
                              .executes(
                                 var0x -> {
                                    String var1 = StringArgumentType.getString(var0x, "mode");
                                    CommandSourceStack var2 = (CommandSourceStack)var0x.getSource();
                                    if (!var1.equals("real") && !var1.equals("vanilla")) {
                                       var2.sendFailure(Component.literal("real или vanilla"));
                                       return 0;
                                    } else {
                                       setClock(var1.equals("real") ? 0 : 1);
                                       var2.sendSuccess(
                                          () -> Component.literal(
                                             "Время мира: "
                                                + (
                                                   var1.equals("real")
                                                      ? "реальное (МСК), день игры идёт по часам Москвы"
                                                      : "обычное: день и ночь идут сами, к реальному времени не привязаны"
                                                )
                                                + ". Выбор сохранён в config/flpv/atmosphere.json."
                                          ),
                                          true
                                       );
                                       return 1;
                                    }
                                 }
                              )
                        )
                  ))
               .then(
                  Commands.literal("storm")
                     .then(
                        Commands.argument("mode", StringArgumentType.word())
                           .suggests((var0x, var1) -> SharedSuggestionProvider.suggest(new String[]{"on", "off", "auto"}, var1))
                           .executes(var0x -> {
                              String var1 = StringArgumentType.getString(var0x, "mode");

                              byte var2 = switch (var1) {
                                 case "on" -> 1;
                                 case "off" -> 2;
                                 case "auto" -> 0;
                                 default -> -1;
                              };
                              CommandSourceStack var3 = (CommandSourceStack)var0x.getSource();
                              if (var2 < 0) {
                                 var3.sendFailure(Component.literal("on, off или auto"));
                                 return 0;
                              } else {
                                 setMode(var2);
                                 var3.sendSuccess(() -> Component.literal("Песчаная буря: " + name(var2)), true);
                                 return 1;
                              }
                           })
                     )
               )
         );
   }

   @SubscribeEvent
   public static void stormCommands(RegisterCommandsEvent var0) {
   }

   private static int stormSet(CommandSourceStack var0, int var1, int var2) {
      if (var2 > 0 && var1 != 0) {
         setModeFor(var1, var2);
      } else {
         setMode(var1);
      }

      String var3 = var1 == 1
         ? (var2 > 0 ? "Песчаная буря началась на " + var2 + " мин., потом по расписанию." : "Песчаная буря началась и идёт, пока её не уберут (/storm stop).")
         : (
            var1 == 2
               ? (var2 > 0 ? "Песчаная буря убрана на " + var2 + " мин., потом по расписанию." : "Песчаная буря убрана, ясно, пока не включат (/storm auto).")
               : "Песчаная буря по расписанию (5 % на каждые полчаса, 20-30 минут)."
         );
      var0.sendSuccess(() -> Component.literal(var3), true);
      return 1;
   }

   private static int stormStatus(CommandSourceStack var0) {
      long var1 = modeLeftMs();
      String var3 = "Песчаная буря: "
         + name(mode)
         + (var1 > 0L ? ", осталось " + var1 / 60000L + " мин. " + var1 / 1000L % 60L + " с" : "")
         + ". /storm start [минут] | stop [минут] | time <минут> | auto";
      var0.sendSuccess(() -> Component.literal(var3), false);
      return 1;
   }

   private static String name(int var0) {
      return var0 == 1 ? "включена" : (var0 == 2 ? "выключена" : "по расписанию (5 % на каждые полчаса, 20-30 минут)");
   }

   public static void testReset() {
      modeUntil = 0L;
      mode = 0;
      clock = 1;
   }

   private static final class ClockFile {
      String clock = "real";
      boolean round68;
   }
}
