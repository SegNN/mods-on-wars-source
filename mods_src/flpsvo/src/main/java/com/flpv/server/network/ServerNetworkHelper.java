package com.flpv.server.network;

import com.flpv.config.WalkieTalkieFrequencyManager;
import com.flpv.data.FLPVRanks;
import com.flpv.data.FLPVTeam;
import com.flpv.data.PromotionData;
import com.flpv.network.FLPVChunkPacket;
import com.flpv.network.FLPVNetwork;
import com.flpv.network.FLPVPlayerLevelsSyncPacket;
import com.flpv.network.FLPVPointsPacket;
import com.flpv.network.FLPVRankXpNotificationPacket;
import com.flpv.network.FLPVRanksSyncPacket;
import com.flpv.network.FLPVSupplyPointsPacket;
import com.flpv.network.FLPVSyncFrequenciesPacket;
import com.flpv.network.FLPVSyncStartPacket;
import com.flpv.network.FLPVSyncStatsPacket;
import com.flpv.network.FLPVUnitsSyncPacket;
import com.flpv.network.GameStateSyncPacket;
import com.flpv.network.MarkersSyncPacket;
import com.flpv.network.MatchScoreSyncPacket;
import com.flpv.network.PromotionSyncS2CPacket;
import com.flpv.network.SquadSyncPacket;
import com.flpv.network.TeamSyncPacket;
import com.flpv.network.UniformSyncPacket;
import com.flpv.server.FLPVCommandRoles;
import com.flpv.server.FLPVLevels;
import com.flpv.server.FLPVMapPlan;
import com.flpv.server.FLPVMarkers;
import com.flpv.server.FLPVServerData;
import com.flpv.server.FLPVServerEvents;
import com.flpv.server.FLPVServerPoints;
import com.flpv.server.FLPVServerSupplyPoints;
import com.flpv.server.FLPVSquads;
import com.flpv.server.FLPVStats;
import com.flpv.server.FLPVTeamLeaderManager;
import com.flpv.server.FLPVTeams;
import com.flpv.server.FLPVUnits;
import com.flpv.server.FLPVUserDataManager;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.PacketDistributor;

public final class ServerNetworkHelper {
   private static final int CHUNK_SIZE = 32768;
   private static final Map<UUID, ServerNetworkHelper.MapJob> mapJobs = new ConcurrentHashMap<>();
   private static final int CHUNKS_PER_TICK = 6;
   static final int MAX_UNIFORMS = 15000;
   static final int MAX_SYNC_ENTRIES = 15000;

   private ServerNetworkHelper() {
   }

   public static void openReportBook(ServerPlayer var0, PromotionData.PromotionView var1) {
      if (var0 != null && var1 != null) {
         FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var0), new PromotionSyncS2CPacket(true, var1));
      }
   }

   public static void updateReportBook(ServerPlayer var0, PromotionData.PromotionView var1) {
      if (var0 != null && var1 != null) {
         FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var0), new PromotionSyncS2CPacket(false, var1));
      }
   }

   public static void tickQueue(MinecraftServer var0) {
      if (!mapJobs.isEmpty()) {
         Iterator var1 = mapJobs.entrySet().iterator();

         while (var1.hasNext()) {
            Entry var2 = (Entry)var1.next();
            ServerPlayer var3 = var0.getPlayerList().getPlayer((UUID)var2.getKey());
            ServerNetworkHelper.MapJob var4 = (ServerNetworkHelper.MapJob)var2.getValue();
            if (var3 != null && var3.connection != null) {
               for (int var5 = 0; var5 < 6 && var4.next < var4.total; var4.next++) {
                  int var6 = var4.next * 32768;
                  int var7 = Math.min(var4.bytes.length, var6 + 32768);
                  FLPVNetwork.CHANNEL
                     .send(PacketDistributor.PLAYER.with(() -> var3), new FLPVChunkPacket(var4.next, var4.total, Arrays.copyOfRange(var4.bytes, var6, var7)));
                  var5++;
               }

               if (var4.next >= var4.total) {
                  var1.remove();
               }
            } else {
               var1.remove();
            }
         }
      }
   }

   public static void removeFromQueue(ServerPlayer var0) {
      if (var0 != null) {
         mapJobs.remove(var0.getUUID());
      }
   }

   public static void sendMapTo(ServerPlayer var0) {
      if (var0 != null) {
         int var1 = FLPVServerData.mapSize();
         int var2 = var1 == 0 ? 0 : (int)Math.ceil(var1 / 32768.0);
         String var3 = FLPVServerData.mapHash();
         FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var0), new FLPVSyncStartPacket(FLPVServerData.settings(), var1, var2, var3));
      }
   }

   public static void enqueueMapSend(ServerPlayer var0) {
      if (var0 != null) {
         byte[] var1 = FLPVServerData.mapBytes();
         if (var1.length != 0) {
            ServerNetworkHelper.MapJob var2 = new ServerNetworkHelper.MapJob();
            var2.bytes = var1;
            var2.total = (int)Math.ceil(var1.length / 32768.0);
            mapJobs.putIfAbsent(var0.getUUID(), var2);
         }
      }
   }

   public static void sendMapChunks(ServerPlayer var0) {
      enqueueMapSend(var0);
   }

   private static void sendMapToDirect(ServerPlayer var0) {
      if (var0 != null) {
         sendMapTo(var0);
         sendPointsTo(var0);
         sendScoresTo(var0);
         sendEconomyTo(var0);
      }
   }

   public static void sendMapToAll(MinecraftServer var0) {
      for (ServerPlayer var2 : var0.getPlayerList().getPlayers()) {
         sendMapTo(var2);
      }
   }

   public static void sendSupplyPointsTo(ServerPlayer var0) {
      if (var0 != null) {
         FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var0), new FLPVSupplyPointsPacket(FLPVServerSupplyPoints.all()));
      }
   }

   public static void sendPointsTo(ServerPlayer var0) {
      if (var0 != null) {
         FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var0), new FLPVPointsPacket(FLPVServerPoints.all()));
         sendSupplyPointsTo(var0);
      }
   }

   public static void sendSupplyPointsToAll(MinecraftServer var0) {
      if (var0 != null) {
         FLPVNetwork.CHANNEL.send(PacketDistributor.ALL.noArg(), new FLPVSupplyPointsPacket(FLPVServerSupplyPoints.all()));
      }
   }

   public static void sendPointsToAll(MinecraftServer var0) {
      if (var0 != null) {
         FLPVPointsPacket var1 = new FLPVPointsPacket(FLPVServerPoints.all());

         for (ServerPlayer var3 : var0.getPlayerList().getPlayers()) {
            FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var3), var1);
         }

         sendSupplyPointsToAll(var0);
      }
   }

   public static void sendTeamTo(ServerPlayer var0) {
      FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var0), new TeamSyncPacket(FLPVTeams.teamOf(var0)));
   }

   public static void sendTeamsToAll(MinecraftServer var0) {
      for (ServerPlayer var2 : var0.getPlayerList().getPlayers()) {
         sendTeamTo(var2);
      }
   }

   public static void sendSquadTo(ServerPlayer var0) {
      FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var0), new SquadSyncPacket(FLPVSquads.snapshotFor(var0)));
   }

   public static void sendSquadsToAll(MinecraftServer var0) {
      for (ServerPlayer var2 : var0.getPlayerList().getPlayers()) {
         sendSquadTo(var2);
      }
   }

   public static void sendFrequenciesTo(ServerPlayer var0) {
      FLPVNetwork.CHANNEL
         .send(
            PacketDistributor.PLAYER.with(() -> var0),
            new FLPVSyncFrequenciesPacket(WalkieTalkieFrequencyManager.redBase, WalkieTalkieFrequencyManager.blueBase)
         );
   }

   public static void sendFrequenciesToAll(MinecraftServer var0) {
      for (ServerPlayer var2 : var0.getPlayerList().getPlayers()) {
         sendFrequenciesTo(var2);
      }
   }

   public static void sendScoresTo(ServerPlayer var0) {
      FLPVNetwork.CHANNEL
         .send(PacketDistributor.PLAYER.with(() -> var0), new MatchScoreSyncPacket(FLPVServerData.getRedScore(), FLPVServerData.getBlueScore()));
   }

   public static void sendScoresToAll(MinecraftServer var0) {
      MatchScoreSyncPacket var1 = new MatchScoreSyncPacket(FLPVServerData.getRedScore(), FLPVServerData.getBlueScore());

      for (ServerPlayer var3 : var0.getPlayerList().getPlayers()) {
         FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var3), var1);
      }
   }

   public static void sendEconomyTo(ServerPlayer var0) {
   }

   public static void sendEconomyToAll(MinecraftServer var0) {
   }

   public static void sendGameStateTo(ServerPlayer var0) {
      FLPVNetwork.CHANNEL
         .send(
            PacketDistributor.PLAYER.with(() -> var0), new GameStateSyncPacket(FLPVServerEvents.getGameState().ordinal(), FLPVServerEvents.getTimerEndMillis())
         );
   }

   public static void sendGameStateToAll(MinecraftServer var0) {
      GameStateSyncPacket var1 = new GameStateSyncPacket(FLPVServerEvents.getGameState().ordinal(), FLPVServerEvents.getTimerEndMillis());

      for (ServerPlayer var3 : var0.getPlayerList().getPlayers()) {
         FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var3), var1);
      }
   }

   static <V> Map<UUID, V> onlineFirst(MinecraftServer var0, Map<UUID, V> var1, int var2) {
      if (var1.size() <= var2) {
         return var1;
      } else {
         LinkedHashMap var3 = new LinkedHashMap();
         if (var0 != null) {
            for (ServerPlayer var5 : var0.getPlayerList().getPlayers()) {
               Object var6 = var1.get(var5.getUUID());
               if (var6 != null) {
                  var3.put(var5.getUUID(), var6);
               }
            }
         }

         for (Entry var8 : var1.entrySet()) {
            if (var3.size() >= var2) {
               break;
            }

            var3.putIfAbsent((UUID)var8.getKey(), var8.getValue());
         }

         return var3;
      }
   }

   static Map<UUID, String> uniformsForSync(MinecraftServer var0) {
      return onlineFirst(var0, FLPVTeams.allUniforms(), 15000);
   }

   public static void sendUniformsTo(ServerPlayer var0) {
      FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var0), new UniformSyncPacket(uniformsForSync(var0.server)));
   }

   public static void sendUniformsToAll(MinecraftServer var0) {
      UniformSyncPacket var1 = new UniformSyncPacket(uniformsForSync(var0));

      for (ServerPlayer var3 : var0.getPlayerList().getPlayers()) {
         FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var3), var1);
      }
   }

   public static void sendMarkersAndLinesTo(ServerPlayer var0) {
      if (var0 != null) {
         if (FLPVMarkers.isBanned(var0.getGameProfile().getName())) {
            FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var0), new MarkersSyncPacket(List.of(), List.of()));
         } else {
            FLPVTeam var1 = FLPVTeams.teamOf(var0);
            if (!var1.isPlayable()) {
               FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var0), new MarkersSyncPacket(List.of(), List.of()));
            } else {
               int var2 = FLPVSquads.getSquadNumber(var0.getUUID());
               boolean var3 = FLPVTeamLeaderManager.isTeamLeader(var0.getUUID()) || var0.hasPermissions(2);
               List var4 = FLPVMarkers.markers()
                  .stream()
                  .filter(
                     var4x -> FLPVMarkers.isMarkerVisibleTo(var4x, var1, var2, var3, var0.getUUID())
                        && FLPVMarkers.visibleToFaction(var4x.id(), var0)
                        && FLPVMapPlan.scopeOk(var4x.id(), var0)
                  )
                  .toList();
               List var5 = FLPVMarkers.lines()
                  .stream()
                  .filter(var2x -> var2x.team() == var1 && FLPVMarkers.visibleToFaction(var2x.id(), var0) && FLPVMapPlan.scopeOk(var2x.id(), var0))
                  .toList();
               FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var0), new MarkersSyncPacket(var4, var5));
            }
         }
      }
   }

   public static void sendStatsTo(ServerPlayer var0) {
      if (var0 != null) {
         UUID var1 = var0.getUUID();
         FLPVStats.PlayerStats var2 = FLPVStats.allStats().get(var1);
         int var3 = var2 != null ? var2.kills : 0;
         int var4 = var2 != null ? var2.deaths : 0;
         FLPVUserDataManager.UserData var5 = FLPVUserDataManager.getUserData(var1, var0.getGameProfile().getName());
         if (var5 != null) {
            var3 = Math.max(var3, var5.kills);
            var4 = Math.max(var4, var5.deaths);
         }

         int var6 = 0;
         FLPVTeam var7 = FLPVTeams.teamOf(var0);
         if (var7 == FLPVTeam.RED) {
            var6 = FLPVServerData.getRedScore();
         } else if (var7 == FLPVTeam.BLUE) {
            var6 = FLPVServerData.getBlueScore();
         }

         int var8 = FLPVServerEvents.PLAYTIME_TICKS.getOrDefault(var1, 0);
         int var9 = var8 / 20;
         int var10 = FLPVLevels.getPersistentLevelXp(var1);
         FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var0), new FLPVSyncStatsPacket(var3, var4, var6, var9, var10));
      }
   }

   public static void sendStatsToAll(MinecraftServer var0) {
      if (var0 != null) {
         for (ServerPlayer var2 : var0.getPlayerList().getPlayers()) {
            sendStatsTo(var2);
         }
      }
   }

   public static void sendXpNotification(ServerPlayer var0, int var1, String var2) {
      if (var0 != null) {
         FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var0), new FLPVRankXpNotificationPacket(var1, var2));
      }
   }

   public static void sendRanksTo(ServerPlayer var0) {
      if (var0 != null) {
         Map var1 = onlineFirst(var0.server, FLPVLevels.getAllRanks(), 15000);
         FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var0), new FLPVRanksSyncPacket(var1));
      }
   }

   public static void sendRanksToAll(MinecraftServer var0) {
      if (var0 != null) {
         Map var1 = onlineFirst(var0, FLPVLevels.getAllRanks(), 15000);
         FLPVNetwork.CHANNEL.send(PacketDistributor.ALL.noArg(), new FLPVRanksSyncPacket(var1));
      }
   }

   public static void sendPlayerLevelsToAll(MinecraftServer var0) {
      if (var0 != null) {
         Map var1 = FLPVLevels.getAllPersistentLevels();
         FLPVNetwork.CHANNEL.send(PacketDistributor.ALL.noArg(), new FLPVPlayerLevelsSyncPacket(var1));
      }
   }

   private static Map<UUID, Integer> unitCodes() {
      Map<UUID, FLPVRanks.Subdivision> var0 = FLPVUnits.getAllUnits();
      HashMap<UUID, Integer> var1 = new HashMap<>();

      for (Entry var3 : var0.entrySet()) {
         FLPVRanks.Subdivision var4 = (FLPVRanks.Subdivision)var3.getValue();
         if (var4 != null) {
            int var5 = var4.getId();
            if (var4 != FLPVRanks.Subdivision.NONE && FLPVUnits.commanderUnit((UUID)var3.getKey()) == var4) {
               var5 |= 16;
            }

            var1.put((UUID)var3.getKey(), var5);
         }
      }

      for (FLPVTeam var12 : new FLPVTeam[]{FLPVTeam.RED, FLPVTeam.BLUE}) {
         UUID var6 = FLPVCommandRoles.generalUuid(var12);
         if (var6 != null) {
            var1.merge(var6, 32, (var0x, var1x) -> var0x | var1x);
         }

         for (UUID var8 : FLPVCommandRoles.deputyUuids(var12)) {
            var1.merge(var8, 64, (var0x, var1x) -> var0x | var1x);
         }
      }

      return var1;
   }

   public static void sendUnitsTo(ServerPlayer var0) {
      if (var0 != null) {
         FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var0), new FLPVUnitsSyncPacket(onlineFirst(var0.server, unitCodes(), 15000)));
      }
   }

   public static void sendUnitsToAll(MinecraftServer var0) {
      if (var0 != null) {
         FLPVNetwork.CHANNEL.send(PacketDistributor.ALL.noArg(), new FLPVUnitsSyncPacket(onlineFirst(var0, unitCodes(), 15000)));
      }
   }

   private static final class MapJob {
      byte[] bytes;
      int total;
      int next;
   }
}
