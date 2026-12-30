package com.flpv.atmo;

import com.flpv.FLPV;
import com.flpv.apps.FLPVApps;
import com.flpv.apps.FLPVJson;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.nio.file.Path;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ServerLevelData;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVRain {
   private static FLPVRain.Config config;
   private static final RandomSource RANDOM = RandomSource.create();
   private static float moisture;
   private static float sent = -1.0F;
   private static long sentAt;

   private FLPVRain() {
   }

   private static synchronized FLPVRain.Config config() {
      if (config == null) {
         Path var0 = FLPVJson.dir().resolve("weather.json");
         FLPVRain.Config var1 = FLPVJson.read(var0, FLPVRain.Config.class);
         if (var1 == null) {
            var1 = new FLPVRain.Config();
            FLPVJson.write(var0, var1, true);
         }

         var1.minGapMinutes = Mth.clamp(var1.minGapMinutes, 1, 100000);
         var1.maxGapMinutes = Math.max(var1.minGapMinutes, Math.min(var1.maxGapMinutes, 200000));
         var1.fogLeadSeconds = Mth.clamp(var1.fogLeadSeconds, 10, 3600);
         var1.fogLingerSeconds = Mth.clamp(var1.fogLingerSeconds, 10, 3600);
         config = var1;
      }

      return config;
   }

   public static synchronized long enforce(ServerLevelData var0, long var1, long var3, RandomSource var5, int var6, int var7) {
      if (!var0.isRaining() && var0.getClearWeatherTime() <= 0) {
         int var8 = var0.getRainTime();
         long var9 = var6 * 1200L;
         if (var8 >= var9) {
            return Long.MIN_VALUE;
         } else if (var3 != Long.MIN_VALUE && Math.abs(var8 - (var3 - var1)) <= 40L) {
            return Long.MIN_VALUE;
         } else {
            long var11 = Math.max(0L, (var7 - var6) * 1200L);
            long var13 = Math.min(var9 + (var11 == 0L ? 0L : (long)(var5.nextDouble() * var11)), 2147483646L);
            var0.setRainTime((int)var13);
            return var1 + var13;
         }
      } else {
         return Long.MIN_VALUE;
      }
   }

   public static float target(boolean var0, int var1, int var2, int var3) {
      if (var0) {
         return 1.0F;
      } else {
         return var1 <= 0 && var2 > 0 && var2 <= var3 ? 1.0F - (float)var2 / var3 : 0.0F;
      }
   }

   public static float follow(float var0, float var1, int var2, int var3) {
      return var1 > var0 ? Math.min(var1, var0 + 1.0F / Math.max(10, Math.min(var2, 30))) : Math.max(var1, var0 - 1.0F / var3);
   }

   @SubscribeEvent
   public static void tick(ServerTickEvent var0) {
      if (var0.phase == Phase.END) {
         ServerLevel var1 = var0.getServer().getLevel(Level.OVERWORLD);
         if (var1 != null) {
            FLPVRain.Config var2 = config();
            ServerLevelData var3 = var0.getServer().getWorldData().overworldData();
            if (var2.rare) {
               long var4 = enforce(var3, var1.getGameTime(), var2.rainDueGameTime, RANDOM, var2.minGapMinutes, var2.maxGapMinutes);
               if (var4 != Long.MIN_VALUE) {
                  var2.rainDueGameTime = var4;
                  FLPVJson.write(FLPVJson.dir().resolve("weather.json"), var2, true);
                  FLPV.LOGGER.info("Weather: the next rain is in {} minutes", var3.getRainTime() / 1200);
               }
            }

            if (var0.getServer().getTickCount() % 20 == 0) {
               float var9 = target(var3.isRaining(), var3.getClearWeatherTime(), var3.getRainTime(), var2.fogLeadSeconds * 20);
               moisture = follow(moisture, var9, var2.fogLeadSeconds, var2.fogLingerSeconds);
               long var5 = System.currentTimeMillis();
               if (Math.abs(moisture - sent) >= 0.01F || var5 - sentAt > 30000L) {
                  sent = moisture;
                  sentAt = var5;

                  for (ServerPlayer var8 : var0.getServer().getPlayerList().getPlayers()) {
                     send(var8);
                  }
               }
            }
         }
      }
   }

   private static void send(ServerPlayer var0) {
      float var1 = moisture;
      FLPVApps.send(var0, "atm", 3, var1x -> var1x.writeFloat(var1));
   }

   @SubscribeEvent
   public static void login(PlayerLoggedInEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         send(var1);
      }
   }

   public static float moisture() {
      return moisture;
   }

   public static synchronized void resetForTests() {
      moisture = 0.0F;
      sent = -1.0F;
      config = null;
   }

   public static String describe(ServerLevelData var0) {
      return var0.isRaining()
         ? "дождь идёт, осталось ~" + var0.getRainTime() / 1200 + " мин."
         : "следующий дождь через ~"
            + var0.getRainTime() / 1200
            + " мин. (пауза между дождями "
            + config().minGapMinutes / 60
            + "–"
            + config().maxGapMinutes / 60
            + " ч, config/flpv/weather.json)";
   }

   public static void register(CommandDispatcher<CommandSourceStack> var0) {
      var0.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("rain").requires(var0x -> var0x.hasPermission(2)))
            .executes(
               var0x -> {
                  ServerLevelData var1 = ((CommandSourceStack)var0x.getSource()).getServer().getWorldData().overworldData();
                  ((CommandSourceStack)var0x.getSource())
                     .sendSuccess(() -> Component.literal("[Погода] " + describe(var1) + " Туман влаги: " + Math.round(moisture * 100.0F) + " %."), false);
                  return 1;
               }
            )
      );
   }

   private static final class Config {
      boolean rare = true;
      int minGapMinutes = 360;
      int maxGapMinutes = 960;
      int fogLeadSeconds = 150;
      int fogLingerSeconds = 240;
      long rainDueGameTime = Long.MIN_VALUE;
   }
}
