package com.flpv.server;

import com.flpv.FLPV;
import com.flpv.data.FLPVRanks;
import com.flpv.data.FLPVTeam;
import com.flpv.faction.FLPVFactionApp;
import com.flpv.faction.FLPVFactionLog;
import com.flpv.faction.FLPVRoster;
import com.flpv.faction.FLPVServiceRecord;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraftforge.fml.loading.FMLPaths;

public final class FLPVUnits {
   public static final FLPVRanks.Rank MIN_COMMANDER_RANK = FLPVRanks.Rank.JUNIOR_LIEUTENANT;
   private static final Map<UUID, FLPVRanks.Subdivision> playerUnit = new ConcurrentHashMap<>();
   private static final Map<String, UUID> commanders = new ConcurrentHashMap<>();
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static Path unitsFile;
   private static Path commandersFile;
   private static boolean loaded = false;
   private static final char VICE = '~';
   public static final FLPVRanks.Rank DEPUTY_RANK = FLPVRanks.Rank.LIEUTENANT;

   private FLPVUnits() {
   }

   public static synchronized void init() {
      try {
         Path var0 = FMLPaths.CONFIGDIR.get().resolve("flpv");
         if (!Files.exists(var0)) {
            Files.createDirectories(var0);
         }

         unitsFile = var0.resolve("player_units.json");
         commandersFile = var0.resolve("unit_commanders.json");
         load();
         loaded = true;
      } catch (Exception var1) {
         FLPV.LOGGER.error("Failed to init FLPVUnits", var1);
         loaded = false;
      }
   }

   private static void load() {
      playerUnit.clear();
      commanders.clear();
      if (unitsFile != null && Files.exists(unitsFile)) {
         try (BufferedReader var0 = Files.newBufferedReader(unitsFile, StandardCharsets.UTF_8)) {
            Map<String, Double> var1 = (Map<String, Double>)GSON.fromJson(var0, (new TypeToken<Map<String, Double>>() {}).getType());
            if (var1 != null) {
               for (Entry var3 : var1.entrySet()) {
                  try {
                     playerUnit.put(UUID.fromString((String)var3.getKey()), FLPVRanks.Subdivision.byId(((Double)var3.getValue()).intValue()));
                  } catch (Exception var8) {
                  }
               }
            }
         } catch (Exception var12) {
            FLPV.LOGGER.error("Failed to load player_units.json", var12);
         }
      }

      if (commandersFile != null && Files.exists(commandersFile)) {
         try (BufferedReader var13 = Files.newBufferedReader(commandersFile, StandardCharsets.UTF_8)) {
            Map<String, String> var14 = (Map<String, String>)GSON.fromJson(var13, (new TypeToken<Map<String, String>>() {}).getType());
            if (var14 != null) {
               for (Entry var16 : var14.entrySet()) {
                  try {
                     commanders.put((String)var16.getKey(), UUID.fromString((String)var16.getValue()));
                  } catch (Exception var6) {
                  }
               }
            }
         } catch (Exception var10) {
            FLPV.LOGGER.error("Failed to load unit_commanders.json", var10);
         }
      }
   }

   public static synchronized void save() {
      writeJson(unitsFile, () -> {
         HashMap var0 = new HashMap();

         for (Entry var2 : playerUnit.entrySet()) {
            var0.put(((UUID)var2.getKey()).toString(), ((FLPVRanks.Subdivision)var2.getValue()).getId());
         }

         return var0;
      });
      writeJson(commandersFile, () -> {
         HashMap var0 = new HashMap();

         for (Entry var2 : commanders.entrySet()) {
            var0.put((String)var2.getKey(), ((UUID)var2.getValue()).toString());
         }

         return var0;
      });
   }

   private static void writeJson(Path var0, FLPVUnits.Supplier<?> var1) {
      if (var0 != null) {
         Path var2 = var0.getParent().resolve(var0.getFileName().toString() + ".tmp");

         try {
            try (BufferedWriter var3 = Files.newBufferedWriter(var2, StandardCharsets.UTF_8)) {
               GSON.toJson(var1.get(), var3);
            }

            Files.move(var2, var0, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
         } catch (Exception var9) {
            FLPV.LOGGER.error("Failed to save " + var0, var9);

            try {
               Files.deleteIfExists(var2);
            } catch (Exception var6) {
            }
         }
      }
   }

   private static void logUnit(UUID var0, String var1) {
      try {
         FLPVTeam var2 = FLPVTeams.teamOf(var0);
         if (!var2.isPlayable()) {
            FLPVRoster.Member var3 = FLPVRoster.get(var0);
            if (var3 != null) {
               var2 = FLPVTeam.parse(var3.team);
            }
         }

         FLPVFactionLog.record(var2, FLPVFactionLog.Kind.UNIT, FLPVFactionLog.actor(), FLPVFactionApp.nameOfPlayer(var0), var1);
      } catch (RuntimeException var4) {
      }
   }

   public static synchronized FLPVRanks.Subdivision getUnit(UUID var0) {
      return var0 == null ? FLPVRanks.Subdivision.NONE : playerUnit.getOrDefault(var0, FLPVRanks.Subdivision.NONE);
   }

   public static synchronized void setUnit(UUID var0, FLPVRanks.Subdivision var1) {
      if (var0 != null) {
         if (var1 != null && var1 != FLPVRanks.Subdivision.NONE) {
            FLPVRanks.Subdivision var2 = playerUnit.put(var0, var1);
            if (var2 != null && var2 != var1) {
               commanders.entrySet().removeIf(var1x -> var0.equals(var1x.getValue()));
            }

            save();
            if (var2 != var1) {
               FLPVServiceRecord.add(var0, (var2 != null && var2 != FLPVRanks.Subdivision.NONE ? "Переведён: " : "Принят: ") + FLPVServiceRecord.unit(var1));
            }

            if (var2 != var1) {
               logUnit(var0, "переведён: " + (var2 == null ? FLPVRanks.Subdivision.NONE : var2).getTag() + " -> " + var1.getTag());
            }
         } else {
            removeUnit(var0);
         }
      }
   }

   public static synchronized void removeUnit(UUID var0) {
      if (var0 != null) {
         FLPVRanks.Subdivision var1 = playerUnit.remove(var0);
         if (var1 != null) {
            commanders.entrySet().removeIf(var1x -> var0.equals(var1x.getValue()));
         }

         save();
         if (var1 != null && var1 != FLPVRanks.Subdivision.NONE) {
            FLPVServiceRecord.add(var0, "Выбыл: " + FLPVServiceRecord.unit(var1));
         }

         if (var1 != null && var1 != FLPVRanks.Subdivision.NONE) {
            logUnit(var0, "исключён из подразделения " + var1.getTag());
         }
      }
   }

   public static synchronized Map<UUID, FLPVRanks.Subdivision> getAllUnits() {
      return new HashMap<>(playerUnit);
   }

   private static String key(FLPVTeam var0, FLPVRanks.Subdivision var1) {
      return var0.configName() + ":" + var1.name();
   }

   public static synchronized UUID getCommander(FLPVTeam var0, FLPVRanks.Subdivision var1) {
      return var0 != null && var1 != null && var1 != FLPVRanks.Subdivision.NONE ? commanders.get(key(var0, var1)) : null;
   }

   public static synchronized boolean isCommander(UUID var0) {
      return var0 != null && commanders.containsValue(var0);
   }

   private static boolean isViceKey(String var0) {
      return var0.indexOf(126) >= 0;
   }

   private static String unitKey(String var0) {
      int var1 = var0.indexOf(126);
      return var1 < 0 ? var0 : var0.substring(0, var1);
   }

   public static synchronized FLPVRanks.Subdivision appointVice(FLPVTeam var0, UUID var1) {
      if (var0 != null && var0.isPlayable() && var1 != null) {
         FLPVRanks.Subdivision var2 = playerUnit.getOrDefault(var1, FLPVRanks.Subdivision.NONE);
         if (var2 == FLPVRanks.Subdivision.NONE) {
            return FLPVRanks.Subdivision.NONE;
         } else if (var1.equals(getCommander(var0, var2))) {
            return FLPVRanks.Subdivision.NONE;
         } else {
            commanders.entrySet().removeIf(var1x -> var1.equals(var1x.getValue()));
            commanders.put(key(var0, var2) + "~" + var1, var1);
            save();
            logUnit(var1, "назначен заместителем командира: " + var2.getTag());
            raiseToCommanderRank(var1);
            return var2;
         }
      } else {
         return FLPVRanks.Subdivision.NONE;
      }
   }

   public static synchronized boolean dropVice(UUID var0) {
      if (var0 == null) {
         return false;
      } else {
         boolean var1 = commanders.entrySet().removeIf(var1x -> isViceKey(var1x.getKey()) && var0.equals(var1x.getValue()));
         if (var1) {
            save();
            logUnit(var0, "снят с поста заместителя командира");
         }

         return var1;
      }
   }

   public static synchronized boolean isVice(UUID var0) {
      if (var0 == null) {
         return false;
      } else {
         for (Entry var2 : commanders.entrySet()) {
            if (isViceKey((String)var2.getKey()) && var0.equals(var2.getValue())) {
               return true;
            }
         }

         return false;
      }
   }

   public static synchronized Map<String, UUID> getAllVices() {
      HashMap var0 = new HashMap();

      for (Entry var2 : commanders.entrySet()) {
         if (isViceKey((String)var2.getKey())) {
            var0.put(unitKey((String)var2.getKey()), (UUID)var2.getValue());
         }
      }

      return var0;
   }

   public static synchronized FLPVRanks.Subdivision commandedUnit(UUID var0, FLPVTeam var1) {
      if (var0 != null && var1 != null && var1.isPlayable()) {
         for (FLPVRanks.Subdivision var5 : FLPVRanks.Subdivision.values()) {
            if (var5 != FLPVRanks.Subdivision.NONE && var0.equals(commanders.get(key(var1, var5)))) {
               return var5;
            }
         }

         for (Entry var10 : commanders.entrySet()) {
            if (isViceKey((String)var10.getKey()) && var0.equals(var10.getValue())) {
               String var11 = unitKey((String)var10.getKey());

               for (FLPVRanks.Subdivision var8 : FLPVRanks.Subdivision.values()) {
                  if (var8 != FLPVRanks.Subdivision.NONE && var11.equals(key(var1, var8))) {
                     return var8;
                  }
               }
            }
         }

         return FLPVRanks.Subdivision.NONE;
      } else {
         return FLPVRanks.Subdivision.NONE;
      }
   }

   public static FLPVRanks.Subdivision deputyUnit(UUID var0, FLPVTeam var1) {
      if (var0 != null && var1 != null && var1.isPlayable()) {
         FLPVRanks.Subdivision var2 = getUnit(var0);
         if (var2 == FLPVRanks.Subdivision.NONE) {
            return FLPVRanks.Subdivision.NONE;
         } else if (var0.equals(getCommander(var1, var2))) {
            return var2;
         } else {
            return FLPVLevels.getRankLevel(var0) >= DEPUTY_RANK.level() ? var2 : FLPVRanks.Subdivision.NONE;
         }
      } else {
         return FLPVRanks.Subdivision.NONE;
      }
   }

   public static boolean isDeputyOrHigher(UUID var0, FLPVTeam var1) {
      return deputyUnit(var0, var1) != FLPVRanks.Subdivision.NONE;
   }

   public static synchronized FLPVRanks.Subdivision commanderUnit(UUID var0) {
      if (var0 == null) {
         return FLPVRanks.Subdivision.NONE;
      } else {
         for (Entry var2 : commanders.entrySet()) {
            if (var0.equals(var2.getValue())) {
               String var3 = unitKey((String)var2.getKey());
               var3 = var3.substring(var3.indexOf(58) + 1);

               for (FLPVRanks.Subdivision var7 : FLPVRanks.Subdivision.values()) {
                  if (var7.name().equals(var3)) {
                     return var7;
                  }
               }
            }
         }

         return FLPVRanks.Subdivision.NONE;
      }
   }

   public static synchronized UUID appointCommander(FLPVTeam var0, FLPVRanks.Subdivision var1, UUID var2) {
      if (var0 != null && var0.isPlayable() && var1 != null && var1 != FLPVRanks.Subdivision.NONE && var2 != null) {
         String var3 = key(var0, var1);
         UUID var4 = commanders.get(var3);
         commanders.entrySet().removeIf(var1x -> var2.equals(var1x.getValue()));
         playerUnit.put(var2, var1);
         commanders.put(var3, var2);
         save();
         logUnit(var2, "назначен командиром: " + var1.getTag());
         raiseToCommanderRank(var2);
         return var4;
      } else {
         return null;
      }
   }

   public static synchronized FLPVUnits.CommanderResult setCommander(FLPVTeam var0, FLPVRanks.Subdivision var1, UUID var2, FLPVRanks.Rank var3, boolean var4) {
      if (var1 == null || var1 == FLPVRanks.Subdivision.NONE) {
         return FLPVUnits.CommanderResult.NO_UNIT;
      } else if (var0 != null && var0.isPlayable()) {
         if (var3 == null || var3.level() < MIN_COMMANDER_RANK.level()) {
            return FLPVUnits.CommanderResult.LOW_RANK;
         } else if (getUnit(var2) != var1) {
            return FLPVUnits.CommanderResult.NOT_IN_UNIT;
         } else {
            String var5 = key(var0, var1);
            UUID var6 = commanders.get(var5);
            if (var6 != null && !var6.equals(var2) && !var4) {
               return FLPVUnits.CommanderResult.ALREADY_TAKEN;
            } else {
               commanders.put(var5, var2);
               save();
               if (!var2.equals(var6)) {
                  FLPVServiceRecord.add(var2, "Назначен командиром: " + FLPVServiceRecord.unit(var1));
               }

               raiseToCommanderRank(var2);
               return FLPVUnits.CommanderResult.OK;
            }
         }
      } else {
         return FLPVUnits.CommanderResult.BAD_FACTION;
      }
   }

   private static void raiseToCommanderRank(UUID var0) {
      FLPVRanks.Rank var1 = FLPVCommandRoles.COMMANDER_RANK;
      if (FLPVLevels.getRankLevel(var0) < var1.level()) {
         FLPVLevels.setRank(var0, var1);
      }
   }

   public static synchronized void dropCommander(UUID var0) {
      if (var0 != null) {
         if (commanders.entrySet().removeIf(var1 -> var0.equals(var1.getValue()))) {
            save();
         }
      }
   }

   public static synchronized void clearCommander(FLPVTeam var0, FLPVRanks.Subdivision var1) {
      if (var0 != null && var1 != null) {
         commanders.remove(key(var0, var1));
         save();
      }
   }

   public static synchronized Map<String, UUID> getAllCommanders() {
      HashMap var0 = new HashMap();

      for (Entry var2 : commanders.entrySet()) {
         if (!isViceKey((String)var2.getKey())) {
            var0.put((String)var2.getKey(), (UUID)var2.getValue());
         }
      }

      return var0;
   }

   public static enum CommanderResult {
      OK,
      NO_UNIT,
      BAD_FACTION,
      LOW_RANK,
      NOT_IN_UNIT,
      ALREADY_TAKEN;
   }

   private interface Supplier<T> {
      T get();
   }
}
