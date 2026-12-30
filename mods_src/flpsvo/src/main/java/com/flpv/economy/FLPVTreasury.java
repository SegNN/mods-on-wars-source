package com.flpv.economy;

import com.flpv.FLPV;
import com.flpv.apps.FLPVJson;
import com.flpv.data.FLPVTeam;
import com.flpv.network.FLPVNetwork;
import com.flpv.network.FLPVTreasurySyncS2CPacket;
import com.flpv.server.FLPVTeams;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.BufferedReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.network.PacketDistributor;

public final class FLPVTreasury {
   public static final long DOLLARS_CAP = 2000000000L;
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static final Map<FLPVTeam, Long> DOLLARS = new EnumMap<>(FLPVTeam.class);
   private static boolean loaded = false;
   private static boolean dirty = false;

   private FLPVTreasury() {
   }

   private static Path file() {
      return FMLPaths.CONFIGDIR.get().resolve("flpv").resolve("treasury.json");
   }

   private static synchronized void ensureLoaded() {
      if (!loaded) {
         loaded = true;

         try {
            Path var0 = file();
            Files.createDirectories(var0.getParent());
            if (!Files.exists(var0)) {
               return;
            }

            try (BufferedReader var1 = Files.newBufferedReader(var0, StandardCharsets.UTF_8)) {
               FLPVTreasury.FileState var2 = (FLPVTreasury.FileState)GSON.fromJson(var1, FLPVTreasury.FileState.class);
               if (var2 != null) {
                  DOLLARS.put(FLPVTeam.RED, Math.max(0L, Math.min(2000000000L, var2.red)));
                  DOLLARS.put(FLPVTeam.BLUE, Math.max(0L, Math.min(2000000000L, var2.blue)));
               }
            }
         } catch (Exception var6) {
            FLPV.LOGGER.error("Failed to load treasury.json", var6);
         }
      }
   }

   private static synchronized void save() {
      try {
         Path var0 = file();
         FLPVTreasury.FileState var1 = new FLPVTreasury.FileState();
         var1.red = DOLLARS.getOrDefault(FLPVTeam.RED, 0L);
         var1.blue = DOLLARS.getOrDefault(FLPVTeam.BLUE, 0L);
         FLPVJson.writeText(var0, GSON.toJson(var1));
         dirty = false;
      } catch (Exception var2) {
         FLPV.LOGGER.error("Failed to save treasury.json", var2);
      }
   }

   public static synchronized long dollars(FLPVTeam var0) {
      ensureLoaded();
      return var0 == null ? 0L : DOLLARS.getOrDefault(var0, 0L);
   }

   public static synchronized long addDollars(FLPVTeam var0, long var1) {
      ensureLoaded();
      if (var0 != null && var0.isPlayable() && var1 > 0L) {
         long var3 = DOLLARS.getOrDefault(var0, 0L);
         long var5 = Math.min(var1, 2000000000L - var3);
         if (var5 <= 0L) {
            return 0L;
         } else {
            DOLLARS.put(var0, var3 + var5);
            save();
            return var5;
         }
      } else {
         return 0L;
      }
   }

   public static synchronized boolean takeDollars(FLPVTeam var0, long var1) {
      ensureLoaded();
      if (var0 != null && var0.isPlayable() && var1 >= 0L) {
         long var3 = DOLLARS.getOrDefault(var0, 0L);
         if (var3 < var1) {
            return false;
         } else {
            DOLLARS.put(var0, var3 - var1);
            save();
            return true;
         }
      } else {
         return false;
      }
   }

   public static synchronized void setDollars(FLPVTeam var0, long var1) {
      ensureLoaded();
      if (var0 != null && var0.isPlayable()) {
         DOLLARS.put(var0, Math.max(0L, Math.min(2000000000L, var1)));
         save();
      }
   }

   public static void sync(ServerPlayer var0) {
      if (var0 != null) {
         FLPVTeam var1 = FLPVTeams.teamOf(var0);
         long var2 = var1.isPlayable() ? dollars(var1) : 0L;
         FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var0), new FLPVTreasurySyncS2CPacket(var2));
      }
   }

   public static void syncTeam(MinecraftServer var0, FLPVTeam var1) {
      if (var0 != null) {
         for (ServerPlayer var3 : var0.getPlayerList().getPlayers()) {
            if (FLPVTeams.teamOf(var3) == var1) {
               sync(var3);
            }
         }
      }
   }

   @SubscribeEvent
   public static void onServerStopping(ServerStoppingEvent var0) {
      synchronized (FLPVTreasury.class) {
         if (loaded) {
            save();
         }
      }
   }

   private static final class FileState {
      long red;
      long blue;
   }
}
