package com.flpv.economy;

import com.flpv.FLPV;
import com.flpv.apps.FLPVJson;
import java.nio.file.Path;

public final class FLPVMiningConfig {
   public static final int VERSION = 1;
   private static FLPVMiningConfig.Data data;
   public static volatile FLPVMiningConfig.Data testData;

   private FLPVMiningConfig() {
   }

   private static Path file() {
      return FLPVJson.dir().resolve("mining.json");
   }

   public static synchronized FLPVMiningConfig.Data get() {
      FLPVMiningConfig.Data var0 = testData;
      if (var0 != null) {
         return var0;
      } else {
         if (data == null) {
            load();
         }

         return data;
      }
   }

   public static synchronized void reload() {
      data = null;
      load();
   }

   static void migrate(FLPVMiningConfig.Data var0) {
   }

   private static void load() {
      FLPVMiningConfig.Data var0 = null;

      try {
         var0 = FLPVJson.read(file(), FLPVMiningConfig.Data.class);
      } catch (Throwable var2) {
         FLPV.LOGGER.warn("mining.json could not be read, the defaults are used: {}", var2.toString());
      }

      boolean var1 = var0 == null || var0.version < 1;
      if (var0 == null) {
         var0 = new FLPVMiningConfig.Data();
      } else if (var0.version < 1) {
         migrate(var0);
      }

      sane(var0);
      var0.version = 1;
      data = var0;
      if (var1) {
         FLPVJson.write(file(), var0, true);
      }
   }

   static void sane(FLPVMiningConfig.Data var0) {
      if (var0.bonus == null) {
         var0.bonus = new FLPVMiningConfig.Bonus();
      }

      if (var0.games == null) {
         var0.games = new FLPVMiningConfig.Games();
      }

      if (var0.antibot == null) {
         var0.antibot = new FLPVMiningConfig.AntiBot();
      }

      FLPVMiningConfig.Bonus var1 = var0.bonus;
      var1.multiplier = Math.max(1, Math.min(8, var1.multiplier));
      var1.maxMisses = Math.max(0, Math.min(20, var1.maxMisses));
      FLPVMiningConfig.Games var2 = var0.games;
      var2.gauge = Math.max(0, var2.gauge);
      var2.spot = Math.max(0, var2.spot);
      var2.contour = Math.max(0, var2.contour);
      var2.rhythm = Math.max(0, var2.rhythm);
      if (var2.gauge + var2.spot + var2.contour + var2.rhythm <= 0) {
         var2.gauge = 1;
      }

      var2.spotHits = Math.max(1, Math.min(20, var2.spotHits));
      var2.rhythmHits = Math.max(1, Math.min(30, var2.rhythmHits));
      FLPVMiningConfig.AntiBot var3 = var0.antibot;
      var3.minHits = Math.max(3, Math.min(30, var3.minHits));
      var3.aimMean = Math.max(0.0, Math.min(1.0, var3.aimMean));
      var3.aimMax = Math.max(0.0, Math.min(1.0, var3.aimMax));
      var3.jitterMs = Math.max(0.0, Math.min(200.0, var3.jitterMs));
      var3.intervalCv = Math.max(0.0, Math.min(1.0, var3.intervalCv));
      var3.teleportCount = Math.max(1, Math.min(50, var3.teleportCount));
      var3.teleportJump = Math.max(0.1, Math.min(1.0, var3.teleportJump));
      var3.teleportDwell = Math.max(0.0, Math.min(0.1, var3.teleportDwell));
      var3.minSamples = Math.max(10, Math.min(1000, var3.minSamples));
      var3.pathStd = Math.max(0.0, Math.min(0.05, var3.pathStd));
      var3.speedCv = Math.max(0.0, Math.min(1.0, var3.speedCv));
      var3.streakGames = Math.max(2, Math.min(20, var3.streakGames));
      var3.streakMean = Math.max(0.0, Math.min(1.0, var3.streakMean));
      var3.flagSignals = Math.max(1, Math.min(8, var3.flagSignals));
      var3.weakToFlag = Math.max(1, Math.min(20, var3.weakToFlag));
      var3.flagsToPause = Math.max(1, Math.min(50, var3.flagsToPause));
      var3.flagsToLongPause = Math.max(var3.flagsToPause, Math.min(100, var3.flagsToLongPause));
      var3.pauseMinutes = Math.max(1, Math.min(1440, var3.pauseMinutes));
      var3.longPauseMinutes = Math.max(var3.pauseMinutes, Math.min(10080, var3.longPauseMinutes));
      var3.memoryMinutes = Math.max(10, Math.min(10080, var3.memoryMinutes));
      var3.checkDivisor = Math.max(1, Math.min(20, var3.checkDivisor));
      var3.weakCheckChance = Math.max(0.0, Math.min(1.0, var3.weakCheckChance));
   }

   public static boolean flawless(int var0) {
      FLPVMiningConfig.Bonus var1 = get().bonus;
      return var1.enabled && var1.multiplier > 1 && var0 <= var1.maxMisses;
   }

   public static int oreFor(int var0) {
      return flawless(var0) ? get().bonus.multiplier : 1;
   }

   public static synchronized void resetForTests() {
      data = null;
      testData = null;
   }

   public static final class AntiBot {
      public boolean enabled = true;
      public int minHits = 6;
      public double aimMean = 0.1;
      public double aimMax = 0.3;
      public double jitterMs = 4.0;
      public double intervalCv = 0.02;
      public int teleportCount = 3;
      public double teleportJump = 0.35;
      public double teleportDwell = 0.012;
      public int minSamples = 30;
      public double pathStd = 0.0015;
      public double speedCv = 0.1;
      public int streakGames = 5;
      public double streakMean = 0.18;
      public int flagSignals = 2;
      public int weakToFlag = 3;
      public int flagsToPause = 3;
      public int flagsToLongPause = 5;
      public int pauseMinutes = 10;
      public int longPauseMinutes = 60;
      public int memoryMinutes = 120;
      public int checkDivisor = 3;
      public double weakCheckChance = 0.25;
   }

   public static final class Bonus {
      public boolean enabled = true;
      public int multiplier = 2;
      public int maxMisses = 0;
      public boolean skillCountsBonus = false;
   }

   public static final class Data {
      public int version = 1;
      public FLPVMiningConfig.Bonus bonus = new FLPVMiningConfig.Bonus();
      public FLPVMiningConfig.Games games = new FLPVMiningConfig.Games();
      public FLPVMiningConfig.AntiBot antibot = new FLPVMiningConfig.AntiBot();
   }

   public static final class Games {
      public int gauge = 30;
      public int spot = 25;
      public int contour = 20;
      public int rhythm = 25;
      public boolean noRepeat = true;
      public int spotHits = 6;
      public int rhythmHits = 10;
   }
}
