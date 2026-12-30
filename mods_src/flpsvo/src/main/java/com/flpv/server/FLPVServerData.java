package com.flpv.server;

import com.flpv.FLPV;
import com.flpv.config.FLPVConfig;
import com.flpv.data.FLPVSettings;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.Arrays;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraftforge.fml.loading.FMLPaths;

public final class FLPVServerData {
   private static FLPVSettings settings = defaultSettings();
   private static byte[] mapBytes = new byte[0];
   private static String mapHash = "";
   private static int redScore = 0;
   private static int blueScore = 0;
   public static final int START_MS = 500;
   public static final int START_TICKETS = 1500;
   public static final int WIN_SCORE = 3000;

   public static synchronized int getRedScore() {
      return redScore;
   }

   public static synchronized int getBlueScore() {
      return blueScore;
   }

   public static synchronized void addRedScore(int var0) {
      redScore += var0;
   }

   public static synchronized void addBlueScore(int var0) {
      blueScore += var0;
   }

   public static synchronized int getRedMS() {
      return 0;
   }

   public static synchronized int getBlueMS() {
      return 0;
   }

   public static synchronized int getRedTickets() {
      return 0;
   }

   public static synchronized int getBlueTickets() {
      return 0;
   }

   public static synchronized void addRedMS(int var0) {
   }

   public static synchronized void addBlueMS(int var0) {
   }

   public static synchronized void addRedTickets(int var0) {
   }

   public static synchronized void addBlueTickets(int var0) {
   }

   public static synchronized void resetEconomy() {
   }

   public static synchronized void zeroEconomy() {
   }

   public static synchronized void resetScores() {
      redScore = 0;
      blueScore = 0;
      resetEconomy();
   }

   public static synchronized void zeroScores() {
      redScore = 0;
      blueScore = 0;
      zeroEconomy();
   }

   private FLPVServerData() {
   }

   public static synchronized boolean reload(MinecraftServer var0) {
      FLPVSpawns.load();
      Path var1 = FMLPaths.CONFIGDIR.get().resolve("flpv");
      Path var2 = FMLPaths.GAMEDIR.get().resolve("flpv");
      Path var3 = null;
      if (var0 != null) {
         try {
            var3 = var0.getWorldPath(LevelResource.ROOT).resolve("flpv");
         } catch (Throwable var9) {
         }
      }

      try {
         Files.createDirectories(var1);
         if (var3 != null) {
            Files.createDirectories(var3);
         }
      } catch (IOException var8) {
         FLPV.LOGGER.warn("Failed to create FLPV directory", var8);
      }

      settings = fromConfig();
      Path var4 = resolveMapPath(var3, var1, var2, settings.mapFile());
      if (var4 != null && var4.getFileName() != null && var4.getFileName().toString().equals("map.png")) {
         Path var5 = var4.resolveSibling("client_map.png");

         try {
            if (Files.isRegularFile(var5) && Files.size(var5) > 0L && Files.getLastModifiedTime(var5).compareTo(Files.getLastModifiedTime(var4)) >= 0) {
               var4 = var5;
            }
         } catch (IOException var7) {
         }
      }

      byte[] var11 = mapBytes;

      try {
         mapBytes = var4 != null && Files.exists(var4) ? Files.readAllBytes(var4) : new byte[0];
         if (mapBytes.length == 0) {
            FLPV.LOGGER.warn("FLPV map PNG not found or empty");
         } else {
            FLPV.LOGGER.info("Loaded FLPV map {} ({} bytes)", var4.toAbsolutePath(), mapBytes.length);
         }
      } catch (IOException var10) {
         mapBytes = new byte[0];
         FLPV.LOGGER.warn("Failed to load FLPV map", var10);
      }

      mapHash = computeHash(mapBytes);
      return !Arrays.equals(var11, mapBytes);
   }

   public static synchronized String mapHash() {
      return mapHash;
   }

   private static String computeHash(byte[] var0) {
      if (var0 != null && var0.length != 0) {
         try {
            MessageDigest var1 = MessageDigest.getInstance("MD5");
            byte[] var2 = var1.digest(var0);
            StringBuilder var3 = new StringBuilder();

            for (byte var7 : var2) {
               String var8 = Integer.toHexString(255 & var7);
               if (var8.length() == 1) {
                  var3.append('0');
               }

               var3.append(var8);
            }

            return var3.toString();
         } catch (Exception var9) {
            return String.valueOf(var0.length);
         }
      } else {
         return "";
      }
   }

   public static synchronized FLPVSettings settings() {
      return settings;
   }

   public static synchronized byte[] mapBytes() {
      return (byte[])mapBytes.clone();
   }

   public static synchronized int mapSize() {
      return mapBytes.length;
   }

   private static FLPVSettings fromConfig() {
      double var0 = (Double)FLPVConfig.MAP_MIN_X.get();
      double var2 = (Double)FLPVConfig.MAP_MIN_Z.get();
      double var4 = (Double)FLPVConfig.MAP_MAX_X.get();
      double var6 = (Double)FLPVConfig.MAP_MAX_Z.get();
      double var8 = Math.min(var0, var4);
      double var10 = Math.max(var0, var4);
      double var12 = Math.min(var2, var6);
      double var14 = Math.max(var2, var6);
      return new FLPVSettings(
         var8, var12, var10, var14, (Integer)FLPVConfig.GRID_SIZE.get(), (Boolean)FLPVConfig.SHOW_PLAYER_ROTATION.get(), (String)FLPVConfig.MAP_FILE.get()
      );
   }

   private static FLPVSettings defaultSettings() {
      return new FLPVSettings(0.0, 0.0, 2000.0, 2000.0, 100, true, "map.png");
   }

   private static Path resolveMapPath(Path var0, Path var1, Path var2, String var3) {
      Path var4 = Path.of(var3);
      if (var4.isAbsolute()) {
         return var4.normalize();
      } else {
         if (var0 != null) {
            Path var5 = var0.resolve(var4).normalize();
            if (Files.exists(var5) && var5.toFile().length() > 0L) {
               return var5;
            }
         }

         Path var7 = var1.resolve(var4).normalize();
         if (Files.exists(var7) && var7.toFile().length() > 0L) {
            return var7;
         } else {
            Path var6 = var2.resolve(var4).normalize();
            return Files.exists(var6) && var6.toFile().length() > 0L ? var6 : var7;
         }
      }
   }
}
