package com.flpv.server;

import com.flpv.FLPV;
import com.flpv.apps.FLPVJson;
import com.flpv.data.FLPVTeam;
import com.flpv.faction.FLPVFactionLog;
import com.flpv.faction.FLPVRoster;
import com.flpv.faction.FLPVServiceRecord;
import com.flpv.org.FLPVOrgs;
import com.flpv.org.FLPVPmcFaction;
import com.flpv.server.admin.FLPVIdentityLog;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.server.ServerLifecycleHooks;

public final class FLPVTeams {
   private static final Map<UUID, FLPVTeam> TEAMS = new LinkedHashMap<>();
   private static final Map<UUID, String> UNIFORMS = new LinkedHashMap<>();
   private static boolean loaded;

   private static Path file() {
      return FLPVJson.dir().resolve("player_sides.json");
   }

   private static void ensureLoaded() {
      if (!loaded) {
         loaded = true;
         boolean var0 = Files.exists(file());
         FLPVTeams.SideState var1 = var0 ? FLPVJson.read(file(), FLPVTeams.SideState.class) : null;
         if (var0 && var1 == null) {
            FLPVIdentityLog.dataFail("player_sides.json", "файл сторон не прочитан, стороны взяты из списка фракций (roster.json)");
         }

         if (var1 != null) {
            if (var1.sides != null) {
               var1.sides.forEach((var1x, var2x) -> {
                  FLPVTeam var3 = FLPVTeam.parse(var2x);
                  if (var3 != FLPVTeam.NONE) {
                     put(var1x, var3, var1.uniforms == null ? null : var1.uniforms.get(var1x));
                  }
               });
            }
         } else {
            Map<UUID, FLPVTeam> var2 = sidesOfRoster();
            var2.forEach((var0x, var1x) -> {
               TEAMS.put(var0x, var1x);
               String var2x = uniformFor(var0x, var1x);
               if (var2x != null) {
                  UNIFORMS.put(var0x, var2x);
               }
            });
            FLPV.LOGGER.info("FLPV sides: no player_sides.json yet, {} sides restored from the roster of the factions", var2.size());
            save();
         }
      }
   }

   public static Map<UUID, FLPVTeam> sidesOfRoster() {
      LinkedHashMap var0 = new LinkedHashMap();

      for (FLPVTeam var4 : new FLPVTeam[]{FLPVTeam.RED, FLPVTeam.BLUE}) {
         for (Entry var6 : FLPVRoster.members(var4)) {
            var0.put((UUID)var6.getKey(), var4);
         }
      }

      return var0;
   }

   public static synchronized void reloadForTests() {
      FLPVJson.flushForTests();
      TEAMS.clear();
      UNIFORMS.clear();
      loaded = false;
   }

   private static void put(String var0, FLPVTeam var1, String var2) {
      try {
         UUID var3 = UUID.fromString(var0);
         TEAMS.put(var3, var1);
         if (var2 != null && !var2.isBlank()) {
            UNIFORMS.put(var3, var2);
         }
      } catch (IllegalArgumentException var4) {
      }
   }

   private static void save() {
      FLPVTeams.SideState var0 = new FLPVTeams.SideState();
      TEAMS.forEach((var1, var2) -> var0.sides.put(var1.toString(), var2.configName()));
      UNIFORMS.forEach((var1, var2) -> var0.uniforms.put(var1.toString(), var2));
      FLPVJson.write(file(), var0, false);
   }

   private FLPVTeams() {
   }

   public static synchronized FLPVTeam teamOf(ServerPlayer var0) {
      return teamOf(var0.getUUID());
   }

   public static synchronized FLPVTeam teamOf(UUID var0) {
      ensureLoaded();
      return TEAMS.getOrDefault(var0, FLPVTeam.NONE);
   }

   public static FLPVTeam scoreSide(ServerPlayer var0) {
      return var0 == null ? FLPVTeam.NONE : scoreSide(var0.getUUID());
   }

   public static FLPVTeam scoreSide(UUID var0) {
      FLPVTeam var1 = teamOf(var0);
      return var1.isPlayable() && FLPVPmcFaction.isMember(var0) ? FLPVTeam.NONE : var1;
   }

   public static synchronized FLPVTeam requireTeam(ServerPlayer var0) {
      return requireTeam(var0.getUUID());
   }

   public static synchronized FLPVTeam requireTeam(UUID var0) {
      FLPVTeam var1 = teamOf(var0);
      if (!var1.isPlayable()) {
         throw new IllegalStateException("FLPV team is not selected for " + var0 + ".");
      } else {
         return var1;
      }
   }

   public static synchronized boolean canChangeTeam(ServerPlayer var0) {
      return canChangeTeam(var0.getUUID());
   }

   public static synchronized boolean canChangeTeam(UUID var0) {
      return !teamOf(var0).isPlayable();
   }

   public static synchronized void setTeam(ServerPlayer var0, FLPVTeam var1) {
      FLPVTeam var2 = teamOf(var0.getUUID());
      setTeam(var0.getUUID(), var1);
      if (var1 != null && var1.isPlayable() && var1 != var2) {
         FLPVRoster.record(var0.getUUID(), var0.getGameProfile().getName(), var1);
         if (!FLPVPmcFaction.isMember(var0.getUUID())) {
            FLPVServiceRecord.add(var0.getUUID(), "Зачислен: " + var1.label(), "Вербовщик");
         }

         FLPVFactionLog.record(var1, FLPVFactionLog.Kind.JOIN, var0.getGameProfile().getName(), var0.getGameProfile().getName(), "вступил в фракцию");
      }

      FLPVTabList.applyTeam(var0, teamOf(var0));
      var0.refreshTabListName();
   }

   public static synchronized void setTeam(UUID var0, FLPVTeam var1) {
      ensureLoaded();
      FLPVIdentityLog.side(var0, TEAMS.getOrDefault(var0, FLPVTeam.NONE), var1 == null ? FLPVTeam.NONE : var1);
      FLPVOrgs.onTeamSet(var0, var1);
      if (var1 != null && var1 != FLPVTeam.NONE) {
         TEAMS.put(var0, var1);
         String var2 = uniformFor(var0, var1);
         if (var2 != null) {
            UNIFORMS.put(var0, var2);
         } else {
            UNIFORMS.remove(var0);
         }

         save();
      } else {
         TEAMS.remove(var0);
         UNIFORMS.remove(var0);
         save();
      }
   }

   private static String uniformFor(UUID var0, FLPVTeam var1) {
      boolean var2 = female(var0);
      if (var1 == FLPVTeam.BLUE) {
         return var2 ? "pendos_5" : "pendos_" + (1 + (int)(Math.random() * 4.0));
      } else if (var1 == FLPVTeam.RED) {
         return var2 ? "igil_5" : "igil_" + (1 + (int)(Math.random() * 4.0));
      } else if (var1 == FLPVTeam.ADM) {
         return var2 ? "adm_w" : "adm_m";
      } else {
         return null;
      }
   }

   private static boolean femaleUniform(String var0) {
      return var0 != null && (var0.endsWith("_5") || var0.endsWith("_w"));
   }

   private static boolean female(UUID var0) {
      try {
         MinecraftServer var1 = ServerLifecycleHooks.getCurrentServer();
         if (var1 != null && var1.getPlayerList().getPlayer(var0) != null) {
            FLPVUserDataManager.UserData var2 = FLPVUserDataManager.getUserData(var0, null);
            return var2 != null && "ЖЕНСКИЙ".equalsIgnoreCase(var2.gender);
         } else {
            return false;
         }
      } catch (Throwable var3) {
         return false;
      }
   }

   public static synchronized boolean refreshUniform(UUID var0) {
      ensureLoaded();
      FLPVTeam var1 = teamOf(var0);
      if (!var1.isPlayable() && var1 != FLPVTeam.ADM) {
         return false;
      } else {
         String var2 = UNIFORMS.get(var0);
         boolean var3 = female(var0);
         if (var2 != null && var3 == femaleUniform(var2)) {
            return false;
         } else {
            String var4 = uniformFor(var0, var1);
            if (var4 == null) {
               return false;
            } else {
               UNIFORMS.put(var0, var4);
               save();
               return true;
            }
         }
      }
   }

   public static synchronized String uniformOf(UUID var0) {
      ensureLoaded();
      String var1 = FLPVPmcFaction.uniformIfMember(var0);
      return var1 != null ? var1 : UNIFORMS.get(var0);
   }

   public static synchronized Map<UUID, String> allUniforms() {
      ensureLoaded();
      LinkedHashMap var0 = new LinkedHashMap<>(UNIFORMS);
      FLPVPmcFaction.overlay(var0);
      return var0;
   }

   public static synchronized void clearTeam(UUID var0) {
      ensureLoaded();
      FLPVIdentityLog.side(var0, TEAMS.getOrDefault(var0, FLPVTeam.NONE), FLPVTeam.NONE);
      TEAMS.remove(var0);
      UNIFORMS.remove(var0);
      save();
   }

   public static synchronized void resetMatch() {
      if (!TEAMS.isEmpty()) {
         FLPVIdentityLog.allSides(TEAMS.size());
      }

      loaded = true;
      TEAMS.clear();
      UNIFORMS.clear();
      save();
   }

   public static synchronized void clearAll() {
      resetMatch();
   }

   private static final class SideState {
      Map<String, String> sides = new LinkedHashMap<>();
      Map<String, String> uniforms = new LinkedHashMap<>();
   }
}
