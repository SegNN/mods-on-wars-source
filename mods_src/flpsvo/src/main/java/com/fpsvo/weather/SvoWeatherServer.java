package com.fpsvo.weather;

import com.fpsvo.FPSVO;
import com.fpsvo.SvoConfig;
import com.fpsvo.net.SvoNet;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.tree.LiteralCommandNode;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent.LevelTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class SvoWeatherServer {
   private static WinterState state = WinterState.CLEAR;
   private static float strength;
   private static long changeAt = -1L;
   private static long manualUntil;
   private static float windYaw = 200.0F;
   private static float windTarget = 200.0F;
   private static boolean snapNext;
   private static boolean setRain;
   private static boolean setThunder;
   private static boolean vanillaKnown;
   private static long stormStart;
   private static long stormEnd;
   private static int manualStorm = -1;
   private static int stage;
   private static long manualStormUntil;
   private static boolean stormAuto = true;
   private static final String[] STAGE = new String[]{"нет", "позёмка", "метель", "буран"};

   private SvoWeatherServer() {
   }

   public static WinterState state() {
      return state;
   }

   public static float strength() {
      return strength;
   }

   public static float windYaw() {
      return windYaw;
   }

   @SubscribeEvent
   public static void onStarted(ServerStartedEvent var0) {
      changeAt = -1L;
      manualUntil = 0L;
      vanillaKnown = false;
      stormEnd = 0L;
      stormStart = 0L;
      manualStorm = -1;
      stage = 0;
      strength = state.strength;
   }

   @SubscribeEvent
   public static void onLevelTick(LevelTickEvent var0) {
      if (var0.phase == Phase.END && var0.level instanceof ServerLevel var1 && var1.dimension() == Level.OVERWORLD) {
         SvoConfig.Data var11 = SvoConfig.C;
         if (var11.winter) {
            long var3 = var1.getGameTime();
            RandomSource var5 = var1.random;
            boolean var6 = var1.getLevelData().isRaining();
            boolean var7 = var1.getLevelData().isThundering();
            if (vanillaKnown && (var6 != setRain || var7 != setThunder)) {
               WinterState var8 = var7 ? WinterState.BLIZZARD : (var6 ? WinterState.SNOW : WinterState.CLEAR);
               FPSVO.LOGGER.info("fpsvo: vanilla /weather -> {}", var8);
               state = var8;
               manualUntil = var3 + 24000L;
               changeAt = manualUntil;
               snapNext = true;
               applyVanilla(var1);
            }

            if (changeAt < 0L) {
               changeAt = var3 + duration(var5, var11);
            }

            if (var3 >= changeAt && var3 >= manualUntil) {
               if (var11.autoWeather) {
                  WinterState var12 = pick(var5, var11, state);
                  if (var12 != state) {
                     FPSVO.LOGGER.info("fpsvo: weather {} -> {}", state, var12);
                  }

                  state = var12;
                  windTarget = windTarget + (var5.nextFloat() - 0.5F) * 120.0F;
                  if (stormAuto && stormEnd <= var3 && manualStorm < 0 && var5.nextFloat() * 100.0F < var11.stormChance) {
                     startStorm(var3, var11.stormMinMinutes + var5.nextInt(var11.stormMaxMinutes - var11.stormMinMinutes + 1));
                  }
               }

               changeAt = var3 + duration(var5, var11);
               broadcast(var1, false);
            }

            int var13 = stageAt(var3);
            if (var13 != stage) {
               announce(var1, stage, var13);
               FPSVO.LOGGER.info("fpsvo: snow storm stage {} -> {}", stage, var13);
               stage = var13;
               applyVanilla(var1);
               broadcast(var1, false);
            }

            float var9 = target();
            float var10 = stage > 0 ? 0.0025F : 0.0016666667F;
            strength = Math.abs(var9 - strength) < var10 ? var9 : strength + Math.signum(var9 - strength) * var10;
            windYaw = windYaw + Mth.wrapDegrees(windTarget - windYaw) * 5.0E-4F;
            if (var3 % 200L == 0L || !vanillaKnown) {
               applyVanilla(var1);
            }

            SnowCover.tick(var1, strength);
            if (var3 % 2L == 0L) {
               SvoCold.tick(var1, strength);
            }

            if (var3 % 100L == 0L || snapNext) {
               broadcast(var1, snapNext);
            }
         }
      }
   }

   @SubscribeEvent
   public static void onLogin(PlayerLoggedInEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         SvoNet.send(var1, packet(true));
         if (var1.getAbilities().getWalkingSpeed() != 0.1F || var1.getAbilities().getFlyingSpeed() != 0.05F) {
            var1.getAbilities().setWalkingSpeed(0.1F);
            var1.getAbilities().setFlyingSpeed(0.05F);
            var1.onUpdateAbilities();
         }

         AttributeInstance var3 = var1.getAttribute(Attributes.MOVEMENT_SPEED);
         if (var3 != null && var3.getBaseValue() > 0.1001) {
            var3.setBaseValue(0.1);
         }
      }
   }

   private static SvoNet.Weather packet(boolean var0) {
      return new SvoNet.Weather(state.ordinal(), target(), windYaw, var0, stage);
   }

   public static float stageStrength(int var0) {
      return var0 <= 0 ? 0.0F : (var0 == 1 ? 0.45F : (var0 == 2 ? 0.85F : 1.0F));
   }

   private static float target() {
      return Math.max(state.strength, stageStrength(stage));
   }

   public static int stage() {
      return stage;
   }

   private static int stageAt(long var0) {
      if (manualStorm >= 0) {
         if (manualStormUntil == 0L || var0 < manualStormUntil) {
            return manualStorm;
         }

         manualStorm = -1;
      }

      if (var0 >= stormStart && var0 < stormEnd) {
         float var2 = (float)(var0 - stormStart) / (float)(stormEnd - stormStart);
         return var2 < 0.12F ? 1 : (var2 < 0.3F ? 2 : (var2 < 0.72F ? 3 : (var2 < 0.88F ? 2 : 1)));
      } else {
         return 0;
      }
   }

   private static void startStorm(long var0, int var2) {
      manualStorm = -1;
      stormStart = var0;
      stormEnd = var0 + 1200L * Math.max(1, var2);
   }

   private static void applyVanilla(ServerLevel var0) {
      boolean var1 = state.vanillaSnow() || stage >= 2;
      var0.setWeatherParameters(var1 ? 0 : 12000, var1 ? 12000 : 0, var1, false);
      setRain = var1;
      setThunder = false;
      vanillaKnown = true;
   }

   private static void announce(ServerLevel var0, int var1, int var2) {
      if (SvoConfig.C.stormAnnounce) {
         String var3 = var1 == 0 && var2 > 0
            ? "Поднимается метель: ветер усиливается, снег метёт по земле."
            : (var2 == 3 ? "Буран! Видимость почти нулевая, укройтесь у огня или в укрытии." : (var2 == 0 ? "Метель стихла." : null));
         if (var3 != null) {
            MutableComponent var4 = Component.literal(var3).withStyle(ChatFormatting.AQUA);

            for (ServerPlayer var6 : var0.players()) {
               var6.sendSystemMessage(var4);
            }
         }
      }
   }

   private static void broadcast(ServerLevel var0, boolean var1) {
      snapNext = false;
      SvoNet.Weather var2 = packet(var1);

      for (ServerPlayer var4 : var0.getServer().getPlayerList().getPlayers()) {
         SvoNet.send(var4, var2);
      }
   }

   private static int duration(RandomSource var0, SvoConfig.Data var1) {
      return 1200 * (var1.minMinutes + var0.nextInt(var1.maxMinutes - var1.minMinutes + 1));
   }

   private static WinterState pick(RandomSource var0, SvoConfig.Data var1, WinterState var2) {
      float[] var3 = new float[]{var1.weightClear, var1.weightFlurry, var1.weightSnow, var1.weightBlizzard};

      for (int var4 = 0; var4 < 4; var4++) {
         if (Math.abs(var4 - var2.ordinal()) > 2 || var2 == WinterState.CLEAR && var4 == 3 || var2 == WinterState.BLIZZARD && var4 == 0) {
            var3[var4] = 0.0F;
         }
      }

      float var9 = 0.0F;

      for (float var8 : var3) {
         var9 += Math.max(0.0F, var8);
      }

      if (var9 <= 0.0F) {
         return var2;
      } else {
         float var10 = var0.nextFloat() * var9;

         for (int var11 = 0; var11 < 4; var11++) {
            var10 -= Math.max(0.0F, var3[var11]);
            if (var10 <= 0.0F) {
               return WinterState.of(var11);
            }
         }

         return WinterState.CLEAR;
      }
   }

   public static void force(ServerLevel var0, WinterState var1, int var2, boolean var3) {
      state = var1;
      manualUntil = var0.getGameTime() + 1200L * var2;
      changeAt = manualUntil;
      if (var3) {
         strength = target();
      }

      applyVanilla(var0);
      if (var3) {
         var0.setRainLevel(setRain ? 1.0F : 0.0F);
      }

      snapNext = true;
   }

   private static int stormCmd(CommandContext<CommandSourceStack> var0, int var1, int var2, boolean var3) {
      ServerLevel var4 = ((CommandSourceStack)var0.getSource()).getServer().overworld();
      long var5 = var4.getGameTime();
      String var7;
      if (var3) {
         stormAuto = true;
         startStorm(var5, var2);
         var7 = "Метель на " + var2 + " мин: позёмка -> метель -> буран -> стихает";
      } else {
         manualStorm = var1;
         manualStormUntil = var2 > 0 ? var5 + 1200L * var2 : 0L;
         if (var1 == 0) {
            stormEnd = 0L;
         }

         var7 = "Метель: стадия " + var1 + " (" + STAGE[var1] + ")" + (var2 > 0 ? " на " + var2 + " мин" : ", пока не сменят");
      }

      ((CommandSourceStack)var0.getSource()).sendSuccess(() -> Component.literal(var7), true);
      return 1;
   }

   private static int speedCmd(CommandContext<CommandSourceStack> var0, int var1) throws CommandSyntaxException {
      ServerPlayer var2 = ((CommandSourceStack)var0.getSource()).getPlayerOrException();
      var2.getAbilities().setWalkingSpeed(0.1F * var1);
      var2.getAbilities().setFlyingSpeed(0.05F * var1);
      var2.onUpdateAbilities();
      ((CommandSourceStack)var0.getSource())
         .sendSuccess(() -> Component.literal("Скорость: " + var1 + (var1 == 1 ? " (обычная)" : " (ходьба x" + var1 + ", полёт x" + var1 + ")")), false);
      return 1;
   }

   private static int stormStatus(CommandContext<CommandSourceStack> var0) {
      ServerLevel var1 = ((CommandSourceStack)var0.getSource()).getServer().overworld();
      long var2 = var1.getGameTime();
      String var4 = manualStorm >= 0
         ? "задана командой"
         : (
            var2 < stormEnd
               ? "идёт, ещё " + (stormEnd - var2) / 20L / 60L + " мин"
               : (stormAuto ? "случайная, шанс " + SvoConfig.C.stormChance + " % при смене погоды" : "случайные выключены")
         );
      String var5 = "Метель: стадия " + stage + " (" + STAGE[stage] + "), " + var4 + ". /flpv storm <0-3> [мин] | start [мин] | stop | auto | off";
      ((CommandSourceStack)var0.getSource()).sendSuccess(() -> Component.literal(var5), false);
      return 1;
   }

   @SubscribeEvent
   public static void onCommands(RegisterCommandsEvent var0) {
      LiteralArgumentBuilder var1 = (LiteralArgumentBuilder)Commands.literal("weather").executes(SvoWeatherServer::status);

      for (WinterState var5 : WinterState.values()) {
         String var6 = var5.name().toLowerCase(Locale.ROOT);
         var1.then(
            ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(var6).executes(var1x -> setCmd(var1x, var5, 20, false)))
                  .then(Commands.literal("now").executes(var1x -> setCmd(var1x, var5, 20, true))))
               .then(
                  Commands.argument("minutes", IntegerArgumentType.integer(1, 1440))
                     .executes(var1x -> setCmd(var1x, var5, IntegerArgumentType.getInteger(var1x, "minutes"), false))
               )
         );
      }

      var1.then(Commands.literal("auto").executes(var0x -> {
         manualUntil = 0L;
         changeAt = 0L;
         ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal("Погода: снова автоматическая"), true);
         return 1;
      }));
      var0.getDispatcher()
         .register(
            (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("svo").requires(var0x -> var0x.hasPermission(2))).then(var1))
               .then(
                  ((LiteralArgumentBuilder)Commands.literal("snow")
                        .then(
                           Commands.literal("grow")
                              .then(
                                 Commands.argument("passes", IntegerArgumentType.integer(1, 200))
                                    .executes(
                                       var0x -> {
                                          ServerPlayer var1x = ((CommandSourceStack)var0x.getSource()).getPlayerOrException();
                                          int var2 = SnowCover.grow(
                                             var1x.serverLevel(),
                                             var1x.blockPosition(),
                                             4,
                                             IntegerArgumentType.getInteger(var0x, "passes"),
                                             Math.max(0.65F, state.strength)
                                          );
                                          ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal("Снег: изменено блоков " + var2), true);
                                          return 1;
                                       }
                                    )
                              )
                        ))
                     .then(Commands.literal("clear").then(Commands.argument("radius", IntegerArgumentType.integer(1, 96)).executes(var0x -> {
                        ServerPlayer var1x = ((CommandSourceStack)var0x.getSource()).getPlayerOrException();
                        int var2 = SnowCover.clear(var1x.serverLevel(), var1x.blockPosition(), IntegerArgumentType.getInteger(var0x, "radius"));
                        ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal("Снег убран: " + var2 + " блоков"), true);
                        return 1;
                     })))
               )
         );
      LiteralArgumentBuilder var7 = (LiteralArgumentBuilder)Commands.literal("storm").executes(SvoWeatherServer::stormStatus);
      var7.then(
         ((RequiredArgumentBuilder)Commands.argument("stage", IntegerArgumentType.integer(0, 3))
               .executes(var0x -> stormCmd(var0x, IntegerArgumentType.getInteger(var0x, "stage"), 0, false)))
            .then(
               Commands.argument("minutes", IntegerArgumentType.integer(1, 1440))
                  .executes(var0x -> stormCmd(var0x, IntegerArgumentType.getInteger(var0x, "stage"), IntegerArgumentType.getInteger(var0x, "minutes"), false))
            )
      );
      var7.then(
         ((LiteralArgumentBuilder)Commands.literal("start").executes(var0x -> stormCmd(var0x, 0, 8, true)))
            .then(
               Commands.argument("minutes", IntegerArgumentType.integer(1, 1440))
                  .executes(var0x -> stormCmd(var0x, 0, IntegerArgumentType.getInteger(var0x, "minutes"), true))
            )
      );
      var7.then(Commands.literal("stop").executes(var0x -> stormCmd(var0x, 0, 0, false)));
      var7.then(
         Commands.literal("auto")
            .executes(
               var0x -> {
                  manualStorm = -1;
                  stormAuto = true;
                  ((CommandSourceStack)var0x.getSource())
                     .sendSuccess(() -> Component.literal("Метель: снова случайная (шанс " + SvoConfig.C.stormChance + " % при смене погоды)"), true);
                  return 1;
               }
            )
      );
      var7.then(Commands.literal("off").executes(var0x -> {
         manualStorm = -1;
         stormAuto = false;
         stormEnd = 0L;
         ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal("Метель: случайные выключены до /flpv storm auto"), true);
         return 1;
      }));
      var0.getDispatcher()
         .register(
            (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("speed").requires(var0x -> var0x.hasPermission(2)))
                  .executes(var0x -> speedCmd(var0x, 1)))
               .then(
                  Commands.argument("level", IntegerArgumentType.integer(1, 10))
                     .executes(var0x -> speedCmd(var0x, IntegerArgumentType.getInteger(var0x, "level")))
               )
         );
      LiteralCommandNode var8 = var0.getDispatcher()
         .register((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("flpv").requires(var0x -> var0x.hasPermission(2))).then(var7));
      var0.getDispatcher()
         .register(
            (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("storm").requires(var0x -> var0x.hasPermission(2)))
                  .executes(SvoWeatherServer::stormStatus))
               .redirect(var8.getChild("storm"))
         );
   }

   private static int status(CommandContext<CommandSourceStack> var0) {
      ServerLevel var1 = ((CommandSourceStack)var0.getSource()).getServer().overworld();
      long var2 = Math.max(0L, Math.max(changeAt, manualUntil) - var1.getGameTime()) / 20L;
      String var4 = String.format(
         Locale.ROOT,
         "Погода: %s, сила %.2f, ветер %.0f°, %s, до смены %d:%02d",
         state.ru,
         strength,
         Mth.wrapDegrees(windYaw),
         manualUntil > var1.getGameTime() ? "задана вручную" : "авто",
         var2 / 60L,
         var2 % 60L
      );
      ((CommandSourceStack)var0.getSource()).sendSuccess(() -> Component.literal(var4), false);
      return 1;
   }

   private static int setCmd(CommandContext<CommandSourceStack> var0, WinterState var1, int var2, boolean var3) {
      force(((CommandSourceStack)var0.getSource()).getServer().overworld(), var1, var2, var3);
      ((CommandSourceStack)var0.getSource()).sendSuccess(() -> Component.literal("Погода: " + var1.ru + " на " + var2 + " мин"), true);
      return 1;
   }
}
