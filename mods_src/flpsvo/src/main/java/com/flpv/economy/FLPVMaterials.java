package com.flpv.economy;

import com.flpv.FLPV;
import com.flpv.apps.FLPVJson;
import com.flpv.data.FLPVTeam;
import com.flpv.network.FLPVMaterialsSyncS2CPacket;
import com.flpv.network.FLPVNetwork;
import com.flpv.server.FLPVTeams;
import com.flpv.server.FLPVUserDataManager;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import java.io.BufferedReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.network.PacketDistributor;

public final class FLPVMaterials {
   public static final int PLAYER_CAP = 10000;
   public static final int FACTION_CAP = 350000;
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static final Map<FLPVTeam, Integer> FACTION = new EnumMap<>(FLPVTeam.class);
   private static Path file;
   private static boolean loaded = false;

   private FLPVMaterials() {
   }

   public static int get(ServerPlayer var0) {
      FLPVUserDataManager.UserData var1 = data(var0);
      return var1 == null ? 0 : Math.max(0, var1.materials);
   }

   public static synchronized int add(ServerPlayer var0, int var1) {
      FLPVUserDataManager.UserData var2 = data(var0);
      if (var2 != null && var1 > 0) {
         int var3 = Math.max(0, var2.materials);
         int var4 = Math.min(var1, 10000 - var3);
         if (var4 <= 0) {
            return 0;
         } else {
            var2.materials = var3 + var4;
            FLPVUserDataManager.saveUserData(var0.getUUID(), var2);
            sync(var0);
            return var4;
         }
      } else {
         return 0;
      }
   }

   public static synchronized boolean take(ServerPlayer var0, int var1) {
      FLPVUserDataManager.UserData var2 = data(var0);
      if (var2 != null && var1 >= 0 && var2.materials >= var1) {
         var2.materials -= var1;
         FLPVUserDataManager.saveUserData(var0.getUUID(), var2);
         sync(var0);
         return true;
      } else {
         return false;
      }
   }

   public static synchronized void set(ServerPlayer var0, int var1) {
      FLPVUserDataManager.UserData var2 = data(var0);
      if (var2 != null) {
         var2.materials = Math.max(0, Math.min(10000, var1));
         FLPVUserDataManager.saveUserData(var0.getUUID(), var2);
         sync(var0);
      }
   }

   private static FLPVUserDataManager.UserData data(ServerPlayer var0) {
      return var0 == null ? null : FLPVUserDataManager.getUserData(var0.getUUID(), var0.getGameProfile().getName());
   }

   public static synchronized int faction(FLPVTeam var0) {
      ensureLoaded();
      return var0 == null ? 0 : FACTION.getOrDefault(var0, 0);
   }

   public static synchronized int addFaction(FLPVTeam var0, int var1) {
      ensureLoaded();
      if (var0 != null && var0.isPlayable() && var1 > 0) {
         int var2 = FACTION.getOrDefault(var0, 0);
         int var3 = Math.min(var1, 350000 - var2);
         if (var3 <= 0) {
            return 0;
         } else {
            FACTION.put(var0, var2 + var3);
            save();
            return var3;
         }
      } else {
         return 0;
      }
   }

   public static synchronized boolean takeFaction(FLPVTeam var0, int var1) {
      ensureLoaded();
      if (var0 != null && var0.isPlayable() && var1 >= 0) {
         int var2 = FACTION.getOrDefault(var0, 0);
         if (var2 < var1) {
            return false;
         } else {
            FACTION.put(var0, var2 - var1);
            save();
            return true;
         }
      } else {
         return false;
      }
   }

   public static synchronized void setFaction(FLPVTeam var0, int var1) {
      ensureLoaded();
      if (var0 != null && var0.isPlayable()) {
         FACTION.put(var0, Math.max(0, Math.min(350000, var1)));
         save();
      }
   }

   public static void sync(ServerPlayer var0) {
      if (var0 != null) {
         FLPVTeam var1 = FLPVTeams.teamOf(var0);
         FLPVNetwork.CHANNEL
            .send(PacketDistributor.PLAYER.with(() -> var0), new FLPVMaterialsSyncS2CPacket(get(var0), var1.isPlayable() ? faction(var1) : 0, 350000));
         FLPVTreasury.sync(var0);
      }
   }

   private static void ensureLoaded() {
      if (!loaded) {
         loaded = true;

         try {
            Path var0 = FMLPaths.CONFIGDIR.get().resolve("flpv");
            Files.createDirectories(var0);
            file = var0.resolve("faction_materials.json");
            if (Files.exists(file)) {
               try (BufferedReader var1 = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                  Map var2 = (Map)GSON.fromJson(var1, (new TypeToken<Map<String, Integer>>() {}).getType());
                  if (var2 != null) {
                     for (FLPVTeam var6 : new FLPVTeam[]{FLPVTeam.BLUE, FLPVTeam.RED}) {
                        Integer var7 = (Integer)var2.get(var6.name());
                        if (var7 != null) {
                           FACTION.put(var6, Math.max(0, Math.min(350000, var7)));
                        }
                     }
                  }
               }
            }
         } catch (Exception var10) {
            FLPV.LOGGER.error("Failed to load faction materials", var10);
         }
      }
   }

   private static void save() {
      if (file != null) {
         try {
            LinkedHashMap var0 = new LinkedHashMap();
            var0.put(FLPVTeam.BLUE.name(), FACTION.getOrDefault(FLPVTeam.BLUE, 0));
            var0.put(FLPVTeam.RED.name(), FACTION.getOrDefault(FLPVTeam.RED, 0));
            FLPVJson.writeText(file, GSON.toJson(var0));
         } catch (Exception var1) {
            FLPV.LOGGER.error("Failed to save faction materials", var1);
         }
      }
   }
}
