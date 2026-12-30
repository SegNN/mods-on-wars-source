package com.flpv.server;

import com.flpv.FLPV;
import com.flpv.data.FLPVTeam;
import com.flpv.network.FLPVLeaderOrderPacket;
import com.flpv.network.FLPVNetwork;
import com.flpv.network.TeamLeaderAssignedPacket;
import com.flpv.network.TeamLeaderSyncPacket;
import java.util.ArrayList;
import java.util.Locale;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.PacketDistributor;

public final class FLPVTeamLeaderManager {
   private static boolean electionActive = false;
   private static long electionEndMillis = 0L;
   private static final Set<UUID> redCandidates = ConcurrentHashMap.newKeySet();
   private static final Set<UUID> blueCandidates = ConcurrentHashMap.newKeySet();
   private static final Set<UUID> pendingCandidates = ConcurrentHashMap.newKeySet();
   private static final Set<UUID> declinedPlayers = ConcurrentHashMap.newKeySet();
   private static boolean redAppointed = false;
   private static boolean blueAppointed = false;
   private static UUID redLeaderUuid = null;
   private static String redLeaderName = "";
   private static long redLeaderDisconnectTime = 0L;
   private static UUID blueLeaderUuid = null;
   private static String blueLeaderName = "";
   private static long blueLeaderDisconnectTime = 0L;
   private static String redLeaderOrderAction = "none";
   private static char redLeaderOrderPoint = 0;
   private static String blueLeaderOrderAction = "none";
   private static char blueLeaderOrderPoint = 0;
   private static final Random RNG = new Random();
   public static final long MIN_PLAYTIME_SECONDS = 7200L;

   private FLPVTeamLeaderManager() {
   }

   public static synchronized void startElection(MinecraftServer var0, long var1) {
      electionActive = true;
      electionEndMillis = System.currentTimeMillis() + var1;
      redCandidates.clear();
      blueCandidates.clear();
      pendingCandidates.clear();
      declinedPlayers.clear();
      if (!redAppointed) {
         redLeaderUuid = null;
         redLeaderName = "";
         redLeaderDisconnectTime = 0L;
      }

      if (!blueAppointed) {
         blueLeaderUuid = null;
         blueLeaderName = "";
         blueLeaderDisconnectTime = 0L;
      }

      redLeaderOrderAction = "none";
      redLeaderOrderPoint = 0;
      blueLeaderOrderAction = "none";
      blueLeaderOrderPoint = 0;
      FLPV.LOGGER.info("[FLPV] Team leader election started for {} ms", var1);
      syncToAll(var0);
   }

   public static synchronized void cancelElection(MinecraftServer var0) {
      electionActive = false;
      electionEndMillis = 0L;
      syncToAll(var0);
   }

   public static synchronized void tick(MinecraftServer var0) {
      if (var0 != null) {
         if (electionActive && System.currentTimeMillis() >= electionEndMillis) {
            finishElection(var0);
         }

         if (!redAppointed && redLeaderUuid != null && redLeaderDisconnectTime > 0L) {
            ServerPlayer var1 = var0.getPlayerList().getPlayer(redLeaderUuid);
            if (var1 != null) {
               redLeaderDisconnectTime = 0L;
            } else if (System.currentTimeMillis() - redLeaderDisconnectTime >= 60000L) {
               FLPV.LOGGER.info("[FLPV] RED team leader disconnected > 60s. Stripping leader and re-electing replacement...");
               redLeaderUuid = null;
               redLeaderName = "";
               redLeaderDisconnectTime = 0L;
               electLeaderForTeam(var0, FLPVTeam.RED);
               syncToAll(var0);
            }
         }

         if (!blueAppointed && blueLeaderUuid != null && blueLeaderDisconnectTime > 0L) {
            ServerPlayer var2 = var0.getPlayerList().getPlayer(blueLeaderUuid);
            if (var2 != null) {
               blueLeaderDisconnectTime = 0L;
            } else if (System.currentTimeMillis() - blueLeaderDisconnectTime >= 60000L) {
               FLPV.LOGGER.info("[FLPV] BLUE team leader disconnected > 60s. Stripping leader and re-electing replacement...");
               blueLeaderUuid = null;
               blueLeaderName = "";
               blueLeaderDisconnectTime = 0L;
               electLeaderForTeam(var0, FLPVTeam.BLUE);
               syncToAll(var0);
            }
         }
      }
   }

   public static synchronized void finishElection(MinecraftServer var0) {
      electionActive = false;
      electLeaderForTeam(var0, FLPVTeam.RED);
      electLeaderForTeam(var0, FLPVTeam.BLUE);
      syncToAll(var0);
   }

   public static boolean eligible(ServerPlayer var0) {
      try {
         FLPVUserDataManager.UserData var1 = FLPVUserDataManager.getUserData(var0.getUUID(), var0.getGameProfile().getName());
         int var2 = FLPVLevels.getRankIndex(FLPVLevels.getLevel(var0.getUUID()));
         return var1 != null && var2 >= 1 && var1.playtimeSeconds >= 7200L;
      } catch (RuntimeException var3) {
         return false;
      }
   }

   private static void electLeaderForTeam(MinecraftServer var0, FLPVTeam var1) {
      if (!isAppointed(var1)) {
         ArrayList<ServerPlayer> var2 = new ArrayList<>();

         for (ServerPlayer var4 : var0.getPlayerList().getPlayers()) {
            if (FLPVTeams.teamOf(var4) == var1 && FLPVAuthStorage.isAuthenticated(var4.getUUID()) && !var4.hasPermissions(2) && eligible(var4)) {
               var2.add(var4);
            }
         }

         if (var2.isEmpty()) {
            if (var1 == FLPVTeam.RED) {
               redLeaderUuid = null;
               redLeaderName = "";
               redLeaderDisconnectTime = 0L;
            } else if (var1 == FLPVTeam.BLUE) {
               blueLeaderUuid = null;
               blueLeaderName = "";
               blueLeaderDisconnectTime = 0L;
            }
         } else {
            Set var7 = var1 == FLPVTeam.RED ? redCandidates : blueCandidates;
            ArrayList<ServerPlayer> var8 = new ArrayList<>();

            for (ServerPlayer var6 : var2) {
               if (var7.contains(var6.getUUID())) {
                  var8.add(var6);
               }
            }

            ServerPlayer var9;
            if (var8.size() == 1) {
               var9 = (ServerPlayer)var8.get(0);
            } else if (var8.size() > 1) {
               var9 = (ServerPlayer)var8.get(RNG.nextInt(var8.size()));
            } else {
               var9 = (ServerPlayer)var2.get(RNG.nextInt(var2.size()));
            }

            if (var9 != null) {
               assignLeader(var0, var1, var9);
            }
         }
      }
   }

   private static void assignLeader(MinecraftServer var0, FLPVTeam var1, ServerPlayer var2) {
      if (var1 == FLPVTeam.RED) {
         redLeaderUuid = var2.getUUID();
         redLeaderName = var2.getGameProfile().getName();
         redLeaderDisconnectTime = 0L;
      } else if (var1 == FLPVTeam.BLUE) {
         blueLeaderUuid = var2.getUUID();
         blueLeaderName = var2.getGameProfile().getName();
         blueLeaderDisconnectTime = 0L;
      }

      String var3 = var1 == FLPVTeam.RED ? "НА П.Ф.К" : "ВС СТДФ";
      String var4 = var2.getGameProfile().getName();
      FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var2), new TeamLeaderAssignedPacket(true, var4, var3));

      for (ServerPlayer var6 : var0.getPlayerList().getPlayers()) {
         if (FLPVTeams.teamOf(var6) == var1) {
            if (var6 != var2) {
               FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var6), new TeamLeaderAssignedPacket(false, var4.toUpperCase(), var3.toUpperCase()));
               var6.sendSystemMessage(Component.literal("§6[FLPV] §aИГРОК §e" + var4.toUpperCase() + " §aНАЗНАЧЕН ЛИДЕРОМ ВАШЕЙ СТОРОНЫ!"));
            } else {
               var6.sendSystemMessage(Component.literal("§6[FLPV] §aВЫ НАЗНАЧЕНЫ ЛИДЕРОМ СТОРОНЫ! КОНТРОЛИРУЙТЕ ИГРУ И ВЕДИТЕ ТАКТИКУ."));
            }
         }
      }
   }

   public static synchronized void handleCandidate(ServerPlayer var0, boolean var1) {
      if (var0 != null && electionActive) {
         if (var0.hasPermissions(2)) {
            var0.sendSystemMessage(Component.literal("§cАдминистраторы не участвуют в выборах лидера стороны."));
         } else {
            UUID var2 = var0.getUUID();
            FLPVTeam var3 = FLPVTeams.teamOf(var0);
            if (var1 && !eligible(var0)) {
               var0.sendSystemMessage(Component.literal("§cЛидером стороны может стать боец со званием выше новобранца и не меньше 2 ч игры."));
            } else {
               if (var1) {
                  declinedPlayers.remove(var2);
                  boolean var4 = false;
                  if (var3 == FLPVTeam.RED) {
                     var4 = redCandidates.add(var2);
                  } else if (var3 == FLPVTeam.BLUE) {
                     var4 = blueCandidates.add(var2);
                  } else {
                     var4 = pendingCandidates.add(var2);
                  }

                  if (var4) {
                     var0.sendSystemMessage(Component.literal("§6[FLPV] §aВЫ ПОДАЛИ ЗАЯВКУ НА УЧАСТИЕ В ВЫБОРАХ ЛИДЕРА СТОРОНЫ!"));
                  }
               } else {
                  pendingCandidates.remove(var2);
                  boolean var6 = declinedPlayers.add(var2);
                  if (var3 == FLPVTeam.RED) {
                     redCandidates.remove(var2);
                  } else if (var3 == FLPVTeam.BLUE) {
                     blueCandidates.remove(var2);
                  }

                  if (var6) {
                     var0.sendSystemMessage(Component.literal("§6[FLPV] §eВЫ ОТКАЗАЛИСЬ ОТ УЧАСТИЯ В ВЫБОРАХ ЛИДЕРА СТОРОНЫ."));
                  }
               }
            }
         }
      }
   }

   public static synchronized void onPlayerTeamAssigned(ServerPlayer var0, FLPVTeam var1) {
      if (var0 != null) {
         FLPVCommandRoles.onTeamAssigned(var0);
      }

      if (var0 != null && electionActive) {
         UUID var2 = var0.getUUID();
         if (pendingCandidates.remove(var2)) {
            if (var1 == FLPVTeam.RED) {
               redCandidates.add(var2);
            } else if (var1 == FLPVTeam.BLUE) {
               blueCandidates.add(var2);
            }
         }
      }
   }

   public static synchronized void handlePlayerDisconnect(ServerPlayer var0) {
      if (var0 != null) {
         UUID var1 = var0.getUUID();
         redCandidates.remove(var1);
         blueCandidates.remove(var1);
         pendingCandidates.remove(var1);
         declinedPlayers.remove(var1);
         if (var0.server != null) {
            if (var1.equals(redLeaderUuid)) {
               if (redAppointed) {
                  return;
               }

               FLPV.LOGGER.info("[FLPV] RED team leader disconnected. 60-second grace period started before re-election.");
               redLeaderDisconnectTime = System.currentTimeMillis();
            } else if (var1.equals(blueLeaderUuid)) {
               if (blueAppointed) {
                  return;
               }

               FLPV.LOGGER.info("[FLPV] BLUE team leader disconnected. 60-second grace period started before re-election.");
               blueLeaderDisconnectTime = System.currentTimeMillis();
            }
         }
      }
   }

   public static synchronized boolean isAppointed(FLPVTeam var0) {
      return var0 == FLPVTeam.RED ? redAppointed : var0 == FLPVTeam.BLUE && blueAppointed;
   }

   public static synchronized void setAppointedLeader(MinecraftServer var0, FLPVTeam var1, UUID var2, String var3, ServerPlayer var4) {
      if (var1.isPlayable() && var2 != null) {
         if (var4 != null && var0 != null) {
            assignLeader(var0, var1, var4);
         } else if (var1 == FLPVTeam.RED) {
            redLeaderUuid = var2;
            redLeaderName = var3 == null ? "" : var3;
            redLeaderDisconnectTime = 0L;
         } else {
            blueLeaderUuid = var2;
            blueLeaderName = var3 == null ? "" : var3;
            blueLeaderDisconnectTime = 0L;
         }

         if (var1 == FLPVTeam.RED) {
            redAppointed = true;
         } else {
            blueAppointed = true;
         }

         electionActiveCancelFor(var1);
         syncToAll(var0);
      }
   }

   public static synchronized UUID clearLeader(MinecraftServer var0, FLPVTeam var1) {
      UUID var2 = getLeaderUuid(var1);
      if (var1 == FLPVTeam.RED) {
         redLeaderUuid = null;
         redLeaderName = "";
         redLeaderDisconnectTime = 0L;
         redAppointed = false;
      } else if (var1 == FLPVTeam.BLUE) {
         blueLeaderUuid = null;
         blueLeaderName = "";
         blueLeaderDisconnectTime = 0L;
         blueAppointed = false;
      }

      syncToAll(var0);
      return var2;
   }

   private static void electionActiveCancelFor(FLPVTeam var0) {
      (var0 == FLPVTeam.RED ? redCandidates : blueCandidates).clear();
   }

   public static boolean isTeamLeader(UUID var0) {
      if (var0 == null) {
         return false;
      } else if (isLeaderItself(var0)) {
         return true;
      } else {
         FLPVTeam var1 = FLPVTeams.teamOf(var0);
         return var1.isPlayable() && FLPVCommandRoles.isDeputy(var0, var1);
      }
   }

   private static synchronized boolean isLeaderItself(UUID var0) {
      if (var0 == null) {
         return false;
      } else {
         FLPVTeam var1 = FLPVTeams.teamOf(var0);
         return var1 == FLPVTeam.RED && var0.equals(redLeaderUuid) || var1 == FLPVTeam.BLUE && var0.equals(blueLeaderUuid);
      }
   }

   public static synchronized UUID getRedLeaderUuid() {
      return redLeaderUuid;
   }

   public static synchronized UUID getBlueLeaderUuid() {
      return blueLeaderUuid;
   }

   public static synchronized UUID getLeaderUuid(FLPVTeam var0) {
      if (var0 == FLPVTeam.RED) {
         return redLeaderUuid;
      } else {
         return var0 == FLPVTeam.BLUE ? blueLeaderUuid : null;
      }
   }

   public static synchronized boolean isElectionActive() {
      return electionActive;
   }

   public static synchronized long getElectionEndMillis() {
      return electionEndMillis;
   }

   public static void syncTo(ServerPlayer var0) {
      if (var0 != null) {
         FLPVNetwork.CHANNEL
            .send(
               PacketDistributor.PLAYER.with(() -> var0),
               new TeamLeaderSyncPacket(electionActive, electionEndMillis, redLeaderUuid, redLeaderName, blueLeaderUuid, blueLeaderName)
            );
         FLPVTeam var1 = FLPVTeams.teamOf(var0);
         if (var1 == FLPVTeam.RED) {
            FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var0), new FLPVLeaderOrderPacket(redLeaderOrderAction, redLeaderOrderPoint, false));
         } else if (var1 == FLPVTeam.BLUE) {
            FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var0), new FLPVLeaderOrderPacket(blueLeaderOrderAction, blueLeaderOrderPoint, false));
         }
      }
   }

   public static synchronized void handleSetLeaderOrder(ServerPlayer var0, String var1, char var2) {
      if (var0 != null) {
         UUID var3 = var0.getUUID();
         FLPVTeam var4 = FLPVTeams.teamOf(var0);
         if (var4 != FLPVTeam.NONE) {
            boolean var5 = FLPVPosts.highPost(var3, var4) || var0.hasPermissions(2);
            if (!var5) {
               var0.sendSystemMessage(Component.literal("§cОбщий приказ стороне отдают лидер стороны, генерал и командиры подразделений."));
            } else {
               String var6 = var1 != null ? var1.toLowerCase(Locale.ROOT) : "none";
               if (!var6.matches("[a-z_]{1,16}")) {
                  var6 = "none";
               }

               char var7 = Character.toUpperCase(var2);
               if (var4 == FLPVTeam.RED) {
                  redLeaderOrderAction = var6;
                  redLeaderOrderPoint = var7;
               } else {
                  blueLeaderOrderAction = var6;
                  blueLeaderOrderPoint = var7;
               }

               FLPVLeaderOrderPacket var8 = new FLPVLeaderOrderPacket(var6, var7, true);
               MinecraftServer var9 = var0.getServer();
               if (var9 != null) {
                  for (ServerPlayer var11 : var9.getPlayerList().getPlayers()) {
                     if (FLPVTeams.teamOf(var11) == var4) {
                        FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var11), var8);
                     }
                  }
               }
            }
         }
      }
   }

   public static void syncToAll(MinecraftServer var0) {
      if (var0 != null) {
         TeamLeaderSyncPacket var1 = new TeamLeaderSyncPacket(electionActive, electionEndMillis, redLeaderUuid, redLeaderName, blueLeaderUuid, blueLeaderName);

         for (ServerPlayer var3 : var0.getPlayerList().getPlayers()) {
            FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var3), var1);
         }
      }
   }
}
