package com.flpv.server;

import com.flpv.FLPV;
import com.flpv.data.FLPVRanks;
import com.flpv.data.FLPVSquadMember;
import com.flpv.data.FLPVSquadSnapshot;
import com.flpv.data.FLPVSquadSummary;
import com.flpv.data.FLPVTeam;
import com.flpv.network.LeaderInfo;
import com.flpv.org.FLPVOrgs;
import com.flpv.server.combat.FLPVFriendlyFire;
import com.flpv.server.network.ServerPacketHandler;
import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.fml.loading.FMLPaths;

public final class FLPVSquads {
   public static int MAX_MEMBERS = 9;
   private static final Map<UUID, FLPVSquads.Squad> SQUADS = new LinkedHashMap<>();
   private static final Map<UUID, UUID> PLAYER_TO_LEADER = new LinkedHashMap<>();
   private static final Set<UUID> RENAME_PERMISSIONS = ConcurrentHashMap.newKeySet();
   private static boolean permissionsDirty = false;
   private static long lastPermissionChangeTime = 0L;

   private FLPVSquads() {
   }

   public static synchronized boolean create(ServerPlayer var0) {
      return create(var0, null);
   }

   public static synchronized boolean create(ServerPlayer var0, String var1) {
      UUID var2 = var0.getUUID();
      if (PLAYER_TO_LEADER.containsKey(var2)) {
         return false;
      } else {
         FLPVTeam var3 = FLPVTeams.teamOf(var0);
         if (!var3.isPlayable()) {
            return false;
         } else {
            FLPVSquads.Squad var4 = new FLPVSquads.Squad(var2, var3);
            var4.members.add(var2);
            var4.names.put(var2, var0.getGameProfile().getName());
            if (var1 != null && !var1.trim().isEmpty()) {
               String var5 = FLPVOrgs.cleanName(var1);
               if (var5.length() > 24) {
                  var5 = var5.substring(0, 24);
               }

               if (!var5.isEmpty()) {
                  var4.customName = var5;
               }
            }

            SQUADS.put(var2, var4);
            PLAYER_TO_LEADER.put(var2, var2);
            return true;
         }
      }
   }

   public static synchronized boolean join(ServerPlayer var0, String var1) {
      UUID var2 = var0.getUUID();
      if (!PLAYER_TO_LEADER.containsKey(var2) && var1 != null && !var1.isBlank()) {
         FLPVTeam var3 = FLPVTeams.teamOf(var0);
         if (!var3.isPlayable()) {
            return false;
         } else {
            FLPVSquads.Squad var4 = findByLeaderName(var0.getServer(), var1);
            if (var4 != null && var4.team == var3 && !var4.closed && var4.members.size() < MAX_MEMBERS) {
               var4.members.add(var2);
               var4.names.put(var2, var0.getGameProfile().getName());
               PLAYER_TO_LEADER.put(var2, var4.leaderId);
               return true;
            } else {
               return false;
            }
         }
      } else {
         return false;
      }
   }

   public static synchronized String askCheck(ServerPlayer var0, ServerPlayer var1) {
      FLPVTeam var2 = FLPVTeams.teamOf(var0);
      if (var2.isPlayable() && FLPVFriendlyFire.sameFaction(var0, var1)) {
         if (PLAYER_TO_LEADER.containsKey(var0.getUUID())) {
            return "Вы уже в отряде.";
         } else {
            UUID var3 = PLAYER_TO_LEADER.get(var1.getUUID());
            FLPVSquads.Squad var4 = var3 == null ? null : SQUADS.get(var3);
            return var4 == null || !var4.closed && var4.members.size() < MAX_MEMBERS ? null : "Отряд этого бойца закрыт или полон.";
         }
      } else {
         return "Проситься в отряд можно только к бойцу своей стороны.";
      }
   }

   public static synchronized String joinSquadOf(ServerPlayer var0, ServerPlayer var1) {
      String var2 = askCheck(var0, var1);
      if (var2 != null) {
         return var2;
      } else if (!PLAYER_TO_LEADER.containsKey(var1.getUUID()) && !create(var1)) {
         return "Не получилось создать отряд.";
      } else {
         FLPVSquads.Squad var3 = SQUADS.get(PLAYER_TO_LEADER.get(var1.getUUID()));
         if (var3 == null) {
            return "Отряд не найден.";
         } else {
            var3.members.add(var0.getUUID());
            var3.names.put(var0.getUUID(), var0.getGameProfile().getName());
            PLAYER_TO_LEADER.put(var0.getUUID(), var3.leaderId);
            return null;
         }
      }
   }

   public static synchronized boolean leave(ServerPlayer var0) {
      UUID var1 = var0.getUUID();
      UUID var2 = PLAYER_TO_LEADER.get(var1);
      if (var2 == null) {
         return false;
      } else if (var2.equals(var1)) {
         disband(var1);
         return true;
      } else {
         FLPVSquads.Squad var3 = SQUADS.get(var2);
         if (var3 != null) {
            var3.members.remove(var1);
            var3.names.remove(var1);
         }

         PLAYER_TO_LEADER.remove(var1);
         return true;
      }
   }

   public static synchronized boolean close(ServerPlayer var0) {
      UUID var1 = var0.getUUID();
      FLPVSquads.Squad var2 = SQUADS.get(var1);
      if (var2 == null) {
         return false;
      } else {
         var2.closed = !var2.closed;
         return true;
      }
   }

   public static synchronized boolean kick(ServerPlayer var0, String var1) {
      FLPVSquads.Squad var2 = SQUADS.get(var0.getUUID());
      if (var2 != null && var1 != null && !var1.isBlank()) {
         UUID var3 = null;

         for (UUID var5 : var2.members) {
            if (!var5.equals(var2.leaderId) && var1.equals(var2.names.get(var5))) {
               var3 = var5;
               break;
            }
         }

         if (var3 == null) {
            return false;
         } else {
            var2.members.remove(var3);
            var2.names.remove(var3);
            PLAYER_TO_LEADER.remove(var3);
            return true;
         }
      } else {
         return false;
      }
   }

   public static synchronized void disconnect(ServerPlayer var0) {
      leave(var0);
   }

   public static synchronized void resetMatch() {
      SQUADS.clear();
      PLAYER_TO_LEADER.clear();
   }

   public static synchronized List<LeaderInfo> getLeadersInfo(MinecraftServer var0) {
      ArrayList var1 = new ArrayList();
      if (var0 == null) {
         return var1;
      } else {
         for (FLPVSquads.Squad var3 : SQUADS.values()) {
            ServerPlayer var4 = var0.getPlayerList().getPlayer(var3.leaderId);
            if (var4 != null) {
               String var5 = var3.names.getOrDefault(var3.leaderId, var4.getGameProfile().getName());
               boolean var6 = FLPVKits.isInMenu(var4.getUUID());
               byte var7 = 0;
               boolean var8 = ServerPacketHandler.isVehicleFull(var4);
               boolean var9 = var4.isAlive() && !var4.isSpectator();
               String var10 = "";

               try {
                  FLPVRanks.Subdivision var11 = FLPVUnits.getUnit(var4.getUUID());
                  var10 = var11 == FLPVRanks.Subdivision.NONE ? "" : var11.getTag();
               } catch (Throwable var12) {
               }

               if (var10 == null) {
                  var10 = "";
               }

               var1.add(new LeaderInfo(var3.leaderId, var5, var4.getX(), var4.getZ(), var3.team, var6, var7, var8, var9, var10));
            }
         }

         return var1;
      }
   }

   public static synchronized FLPVSquadSnapshot snapshotFor(ServerPlayer var0) {
      UUID var1 = PLAYER_TO_LEADER.get(var0.getUUID());
      List var2 = availableSquadsFor(var0);
      if (var1 == null) {
         return new FLPVSquadSnapshot(List.of(), MAX_MEMBERS, false, var2, "");
      } else {
         FLPVSquads.Squad var3 = SQUADS.get(var1);
         if (var3 == null) {
            PLAYER_TO_LEADER.remove(var0.getUUID());
            return new FLPVSquadSnapshot(List.of(), MAX_MEMBERS, false, var2, "");
         } else {
            refreshNames(var0.getServer(), var3);
            ArrayList var4 = new ArrayList();

            for (UUID var6 : var3.members) {
               String var7 = var3.names.getOrDefault(var6, var6.toString().substring(0, 8));
               var4.add(new FLPVSquadMember(var7, var6.equals(var3.leaderId), var6.equals(var0.getUUID())));
            }

            return new FLPVSquadSnapshot(var4, MAX_MEMBERS, var3.closed, var2, var3.customName == null ? "" : var3.customName);
         }
      }
   }

   public static synchronized int getSquadNumber(UUID var0) {
      UUID var1 = PLAYER_TO_LEADER.get(var0);
      if (var1 == null) {
         return 0;
      } else {
         FLPVSquads.Squad var2 = SQUADS.get(var1);
         if (var2 == null) {
            return 0;
         } else {
            int var3 = 1;

            for (FLPVSquads.Squad var5 : SQUADS.values()) {
               if (var5.team == var2.team) {
                  if (var5.leaderId.equals(var1)) {
                     return var3;
                  }

                  var3++;
               }
            }

            return 0;
         }
      }
   }

   private static List<FLPVSquadSummary> availableSquadsFor(ServerPlayer var0) {
      FLPVTeam var1 = FLPVTeams.teamOf(var0);
      if (!var1.isPlayable()) {
         return List.of();
      } else {
         UUID var2 = PLAYER_TO_LEADER.get(var0.getUUID());
         ArrayList var3 = new ArrayList();

         for (FLPVSquads.Squad var5 : SQUADS.values()) {
            if (var5.team == var1) {
               refreshNames(var0.getServer(), var5);
               var3.add(
                  new FLPVSquadSummary(
                     var5.names.getOrDefault(var5.leaderId, var5.leaderId.toString().substring(0, 8)),
                     var5.members.size(),
                     MAX_MEMBERS,
                     var5.closed,
                     var5.customName == null ? "" : var5.customName
                  )
               );
            }
         }

         return var3;
      }
   }

   private static void disband(UUID var0) {
      FLPVSquads.Squad var1 = SQUADS.remove(var0);
      if (var1 != null) {
         for (UUID var3 : var1.members) {
            PLAYER_TO_LEADER.remove(var3);
         }
      }
   }

   private static FLPVSquads.Squad findByLeaderName(MinecraftServer var0, String var1) {
      for (FLPVSquads.Squad var3 : SQUADS.values()) {
         refreshNames(var0, var3);
         if (var1.equals(var3.names.get(var3.leaderId))) {
            return var3;
         }
      }

      return null;
   }

   private static void refreshNames(MinecraftServer var0, FLPVSquads.Squad var1) {
      if (var0 != null) {
         for (UUID var3 : var1.members) {
            ServerPlayer var4 = var0.getPlayerList().getPlayer(var3);
            if (var4 != null) {
               var1.names.put(var3, var4.getGameProfile().getName());
            }
         }
      }
   }

   public static synchronized UUID getLeaderUuid(UUID var0) {
      return PLAYER_TO_LEADER.get(var0);
   }

   public static synchronized boolean isLeader(UUID var0) {
      UUID var1 = PLAYER_TO_LEADER.get(var0);
      return var1 != null && var1.equals(var0);
   }

   public static synchronized Set<UUID> getSquadMemberUuids(UUID var0) {
      UUID var1 = PLAYER_TO_LEADER.get(var0);
      if (var1 == null) {
         return Set.of();
      } else {
         FLPVSquads.Squad var2 = SQUADS.get(var1);
         return (Set<UUID>)(var2 != null ? new HashSet<>(var2.members) : Set.of());
      }
   }

   public static synchronized int getSquadSize(UUID var0) {
      UUID var1 = PLAYER_TO_LEADER.get(var0);
      if (var1 == null) {
         return 0;
      } else {
         FLPVSquads.Squad var2 = SQUADS.get(var1);
         return var2 != null ? var2.members.size() : 0;
      }
   }

   public static synchronized boolean hasRenamePermission(UUID var0) {
      return RENAME_PERMISSIONS.contains(var0);
   }

   public static synchronized void setRenamePermission(UUID var0, boolean var1) {
      boolean var2;
      if (var1) {
         var2 = RENAME_PERMISSIONS.add(var0);
      } else {
         var2 = RENAME_PERMISSIONS.remove(var0);
      }

      if (var2) {
         permissionsDirty = true;
         lastPermissionChangeTime = System.currentTimeMillis();
      }
   }

   public static synchronized boolean isPermissionsDirty() {
      return permissionsDirty;
   }

   public static synchronized long getLastPermissionChangeTime() {
      return lastPermissionChangeTime;
   }

   public static void loadRenamePermissions() {
      try {
         File var0 = new File(FMLPaths.CONFIGDIR.get().toFile(), "flpv/squad_rename_permissions.txt");
         if (var0.exists()) {
            List<String> var1 = Files.readAllLines(var0.toPath());
            synchronized (FLPVSquads.class) {
               RENAME_PERMISSIONS.clear();

               for (String var4 : var1) {
                  var4 = var4.trim();
                  if (!var4.isEmpty()) {
                     try {
                        RENAME_PERMISSIONS.add(UUID.fromString(var4));
                     } catch (IllegalArgumentException var7) {
                     }
                  }
               }
            }

            FLPV.LOGGER.info("[FLPV] Loaded " + RENAME_PERMISSIONS.size() + " squad rename permissions.");
         }
      } catch (Exception var9) {
         FLPV.LOGGER.error("[FLPV] Failed to load squad rename permissions", var9);
      }
   }

   public static void saveRenamePermissions() {
      try {
         File var0 = new File(FMLPaths.CONFIGDIR.get().toFile(), "flpv");
         if (!var0.exists()) {
            var0.mkdirs();
         }

         File var1 = new File(var0, "squad_rename_permissions.txt");
         ArrayList var2 = new ArrayList();
         synchronized (FLPVSquads.class) {
            for (UUID var5 : RENAME_PERMISSIONS) {
               var2.add(var5.toString());
            }

            permissionsDirty = false;
         }

         Files.write(var1.toPath(), var2);
         FLPV.LOGGER.info("[FLPV] Saved " + var2.size() + " squad rename permissions.");
      } catch (Exception var8) {
         FLPV.LOGGER.error("[FLPV] Failed to save squad rename permissions", var8);
      }
   }

   public static synchronized int renameSquad(MinecraftServer var0, UUID var1, String var2) {
      FLPVSquads.Squad var3 = SQUADS.get(var1);
      if (var3 == null) {
         return 0;
      } else {
         for (FLPVSquads.Squad var5 : SQUADS.values()) {
            if (var5 != var3) {
               refreshNames(var0, var5);
               String var6 = var5.customName != null ? var5.customName : var5.names.get(var5.leaderId);
               if (var2.equalsIgnoreCase(var6)) {
                  return -1;
               }
            }
         }

         String var7 = FLPVOrgs.cleanName(var2);
         if (var7.length() > 7) {
            var7 = var7.substring(0, 7);
         }

         if (var7.isEmpty()) {
            return 0;
         } else {
            var3.customName = var7;
            return 1;
         }
      }
   }

   public static synchronized boolean rename(ServerPlayer var0, String var1) {
      return var0 != null && var1 != null && !var1.isBlank() ? renameSquad(var0.server, var0.getUUID(), var1.trim()) == 1 : false;
   }

   public static synchronized boolean isInSquad(UUID var0) {
      return PLAYER_TO_LEADER.containsKey(var0);
   }

   public static synchronized boolean adminMakeLeader(ServerPlayer var0, String var1) {
      UUID var2 = var0.getUUID();
      if (!FLPVTeams.teamOf(var0).isPlayable()) {
         return false;
      } else {
         FLPVSquads.Squad var3 = SQUADS.get(var2);
         if (var3 != null) {
            if (var1 != null && !var1.isBlank()) {
               String var4 = var1.trim();
               var3.customName = var4.length() > 24 ? var4.substring(0, 24) : var4;
            }

            return true;
         } else {
            if (PLAYER_TO_LEADER.containsKey(var2)) {
               leave(var0);
            }

            return create(var0, var1);
         }
      }
   }

   public static synchronized boolean adminRemoveLeader(UUID var0) {
      FLPVSquads.Squad var1 = SQUADS.get(var0);
      if (var1 == null) {
         return false;
      } else {
         UUID var2 = null;

         for (UUID var4 : var1.members) {
            if (!var4.equals(var0)) {
               var2 = var4;
               break;
            }
         }

         if (var2 == null) {
            disband(var0);
            return true;
         } else {
            FLPVSquads.Squad var6 = new FLPVSquads.Squad(var2, var1.team);
            var6.members.addAll(var1.members);
            var6.names.putAll(var1.names);
            var6.closed = var1.closed;
            var6.customName = var1.customName;
            SQUADS.remove(var0);
            SQUADS.put(var2, var6);

            for (UUID var5 : var6.members) {
               PLAYER_TO_LEADER.put(var5, var2);
            }

            return true;
         }
      }
   }

   public static synchronized boolean transferLeadership(ServerPlayer var0, String var1) {
      UUID var2 = var0.getUUID();
      FLPVSquads.Squad var3 = SQUADS.get(var2);
      if (var3 != null && var1 != null && !var1.isBlank()) {
         UUID var4 = null;

         for (UUID var6 : var3.members) {
            if (!var6.equals(var2) && var1.equals(var3.names.get(var6))) {
               var4 = var6;
               break;
            }
         }

         if (var4 == null) {
            return false;
         } else {
            FLPVSquads.Squad var8 = new FLPVSquads.Squad(var4, var3.team);
            var8.members.addAll(var3.members);
            var8.names.putAll(var3.names);
            var8.closed = var3.closed;
            var8.customName = var3.customName;
            SQUADS.remove(var2);
            SQUADS.put(var4, var8);

            for (UUID var7 : var8.members) {
               PLAYER_TO_LEADER.put(var7, var4);
            }

            return true;
         }
      } else {
         return false;
      }
   }

   static {
      new ConcurrentHashMap();
   }

   private static final class Squad {
      final UUID leaderId;
      final FLPVTeam team;
      final Set<UUID> members = new LinkedHashSet<>();
      final Map<UUID, String> names = new LinkedHashMap<>();
      boolean closed;
      String customName;

      Squad(UUID var1, FLPVTeam var2) {
         this.leaderId = var1;
         this.team = var2;
      }
   }
}
