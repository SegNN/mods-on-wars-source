package com.flpv.client;

import com.flpv.FLPV;
import com.flpv.client.gui.FLPVVehicleResupplyScreen;
import com.flpv.client.kpk.KpkBridge;
import com.flpv.client.org.OrgTags;
import com.flpv.client.render.FLPVMissileTrailEngine;
import com.flpv.compat.FLPVVehicleResupplyCompat;
import com.flpv.data.AirstrikeTrack;
import com.flpv.data.CapturePoint;
import com.flpv.data.FLPVRanks;
import com.flpv.data.FLPVSettings;
import com.flpv.data.FLPVSquadMember;
import com.flpv.data.FLPVSquadSnapshot;
import com.flpv.data.FLPVStructures;
import com.flpv.data.FLPVTeam;
import com.flpv.data.MapBase;
import com.flpv.data.MapLine;
import com.flpv.data.MapMarker;
import com.flpv.data.StructureCollisionWorld;
import com.flpv.data.SupplyPoint;
import com.flpv.entity.AirstrikeMissileEntity;
import com.flpv.knock.FLPVKnockState;
import com.flpv.network.FLPVMapSyncStatusPacket;
import com.flpv.network.FLPVMatchSummaryPacket;
import com.flpv.network.FLPVNetwork;
import com.flpv.network.FLPVVehicleResupplyResultPacket;
import com.flpv.network.LeaderInfo;
import com.flpv.tech.FLPVWeaponTechRegistry;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import minecrafttransportsimulator.entities.instances.EntityVehicleF_Physics;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fml.loading.FMLPaths;

public final class FLPVClientData {
   public static volatile int baseTrespassSecondsLeft = 0;
   public static volatile long baseTrespassLastUpdateMs = 0L;
   public static final double MAX_MAP_ZOOM = 8.0;
   private static FLPVSettings settings = new FLPVSettings(0.0, 0.0, 2000.0, 2000.0, 100, true, "map.png");
   private static String currentLoadedHash = "";
   private static String syncingHash = "";
   private static byte[][] chunkBuffer;
   private static int expectedBytes;
   private static int expectedChunks;
   private static int chunksReceivedCount;
   private static FLPVTeam team = FLPVTeam.NONE;
   private static FLPVSquadSnapshot squad = FLPVSquadSnapshot.empty();
   private static boolean teamSynced;
   private static boolean teamSelectionRequired;
   public static boolean authenticated = false;
   public static volatile boolean media = false;
   public static boolean faqAcknowledgedSession = false;
   public static boolean showAutobalanceNotice = false;
   public static int coins = 0;
   public static int dollars = 0;
   public static int materials = 0;
   public static int factionMaterials = 0;
   public static volatile long factionDollars = 0L;
   public static int factionMaterialsCap = 350000;
   private static volatile long lastProfileFetchAttempt = 0L;
   private static final HttpClient PROFILE_HTTP_CLIENT = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(4L)).build();
   public static Set<String> unlockedWeaponNodes = new HashSet<>();
   public static boolean hasElite = false;
   public static int activeChatTab = 0;
   public static boolean teamLeaderElectionActive = false;
   public static long teamLeaderElectionEndMillis = 0L;
   public static UUID redTeamLeaderUuid = null;
   public static String redTeamLeaderName = "";
   public static UUID blueTeamLeaderUuid = null;
   public static String blueTeamLeaderName = "";
   public static boolean localPlayerIsTeamLeader = false;
   public static long leaderAssignedCelebrationUntil = 0L;
   public static boolean hasLocalPlayerDeclinedLeader = false;
   public static boolean hasLocalPlayerAcceptedLeader = false;
   public static boolean leaderDismissedThisIntermission = false;
   public static String equippedPatch = "";
   public static String equippedKnife = "";
   public static String activeLeaderOrderAction = "none";
   public static long orderSetTimeMs = 0L;
   public static char activeLeaderOrderPoint = 0;
   public static int orderNotificationTimer = 0;
   public static int clientKills = 0;
   public static int clientDeaths = 0;
   public static int clientWins = 0;
   public static int clientPlaytimeSeconds = 0;
   public static int clientLevel = 0;
   public static int clientRankXp = 0;
   public static int lastXpGainAmount = 0;
   public static String lastXpGainReason = "";
   public static int xpReasonTimer = 0;
   public static final List<FLPVTitleScreen.InventoryItem> cachedInventory = Collections.synchronizedList(new ArrayList<>());
   public static boolean inventorySynced = false;
   public static int truckSupply = 0;
   public static final List<Integer> pendingPurchases = Collections.synchronizedList(new ArrayList<>());
   public static boolean awaitingDeployAfterDeath = false;
   private static boolean mainMenuOpenPending;
   private static boolean spawnPending;
   private static List<CapturePoint> points = Collections.emptyList();
   private static final List<MapBase> BASES = new ArrayList<>();
   private static final Map<UUID, MapMarker> MARKERS = new LinkedHashMap<>();
   private static final Map<UUID, MapLine> LINES = new LinkedHashMap<>();
   private static int gameState = 0;
   private static long timerEndMillis = 0L;
   private static long transitionStartedMillis = 0L;
   private static List<LeaderInfo> squadLeaders = Collections.emptyList();
   private static List<LeaderInfo> teammates = Collections.emptyList();
   private static final Set<String> SLIM_UNIFORMS = Set.of("igil_5", "adm_w", "love_1", "chvk_w");
   private static int redScore = 0;
   private static int blueScore = 0;
   private static final Map<UUID, Integer> ALL_PLAYER_LEVELS = new ConcurrentHashMap<>();
   private static final Map<UUID, Integer> ALL_PLAYER_RANKS = new ConcurrentHashMap<>();
   private static final Map<UUID, String> UNIFORMS = new ConcurrentHashMap<>();
   public static final int[] LEVEL_XP_THRESHOLDS = new int[]{
      0, 0, 3, 13, 27, 47, 70, 98, 129, 164, 203, 245, 290, 339, 391, 446, 504, 566, 630, 698, 768, 842, 918, 997, 1079, 1164, 1252, 1342, 1435, 1531, 1800
   };
   private static final Map<UUID, FLPVRanks.Subdivision> ALL_PLAYER_UNITS = new ConcurrentHashMap<>();
   private static final Set<UUID> UNIT_COMMANDERS = ConcurrentHashMap.newKeySet();
   private static final Set<UUID> GENERALS = ConcurrentHashMap.newKeySet();
   private static final Set<UUID> DEPUTIES = ConcurrentHashMap.newKeySet();
   private static int winnerTeamOrdinal = 0;
   private static List<FLPVMatchSummaryPacket.PlayerSummary> topPlayers = Collections.emptyList();
   private static long cooldownEndMs = 0L;
   private static double serverTps = 20.0;
   private static double serverMspt = 0.0;
   public static String revivingPlayerName = "";
   public static UUID draggedPlayerUuid = null;
   private static String serverMapHash;
   private static List<SupplyPoint> supplyPoints = Collections.emptyList();
   private static int redMS = 0;
   private static int blueMS = 0;
   private static int redTickets = 0;
   private static int blueTickets = 0;
   private static final Map<String, int[]> supplyPools = new ConcurrentHashMap<>();
   private static final Map<Long, FLPVClientData.PlacedStructure> PLACED_STRUCTURES = new LinkedHashMap<>();
   private static final List<AirstrikeTrack> AIRSTRIKES = new ArrayList<>();
   private static final List<AirstrikeTrack> OPTIMISTIC_AIRSTRIKES = new ArrayList<>();
   private static final List<Long> OPTIMISTIC_CREATED = new ArrayList<>();
   public static long baseOpenedAtMillis = 0L;
   private static long cooldownTotalMs = 0L;
   private static final Map<UUID, Double> SENDER_DISTANCES = new ConcurrentHashMap<>();
   private static final Map<UUID, Boolean> KNOCKED_PLAYERS = new ConcurrentHashMap<>();
   private static final Map<UUID, Long> BLEEDOUT_END_TIMES = new ConcurrentHashMap<>();
   private static final List<FLPVClientData.Ping> activePings = new CopyOnWriteArrayList<>();

   public static void refreshClientProfileAsync(String var0) {
      if (var0 != null && !var0.isBlank() && !"PLAYER_NAME".equalsIgnoreCase(var0)) {
         long var1 = System.currentTimeMillis();
         if (var1 - lastProfileFetchAttempt >= 5000L) {
            lastProfileFetchAttempt = var1;
            CompletableFuture.runAsync(() -> {
               try {
                  String var1x = URLEncoder.encode(var0.trim(), StandardCharsets.UTF_8);
                  URI var2 = URI.create("https://frontpole.ru/api/user/profile/" + var1x);
                  HttpRequest var3 = HttpRequest.newBuilder(var2).timeout(Duration.ofSeconds(4L)).header("Accept", "application/json").GET().build();
                  HttpResponse var4 = PROFILE_HTTP_CLIENT.send(var3, BodyHandlers.ofString());
                  if (var4.statusCode() == 200) {
                     JsonObject var5 = JsonParser.parseString((String)var4.body()).getAsJsonObject();
                     if (var5.has("success") && var5.get("success").getAsBoolean()) {
                        JsonObject var6 = null;
                        if (var5.has("user") && var5.get("user").isJsonObject()) {
                           var6 = var5.getAsJsonObject("user");
                        } else if (var5.has("profile") && var5.get("profile").isJsonObject()) {
                           var6 = var5.getAsJsonObject("profile");
                        }

                        if (var6 != null) {
                           if (var6.has("coins")) {
                              coins = var6.get("coins").getAsInt();
                           }

                           if (var6.has("dollars")) {
                              dollars = var6.get("dollars").getAsInt();
                           }

                           if (var6.has("level")) {
                              clientLevel = var6.get("level").getAsInt();
                           }

                           if (var6.has("kills")) {
                              clientKills = var6.get("kills").getAsInt();
                           }

                           if (var6.has("deaths")) {
                              clientDeaths = var6.get("deaths").getAsInt();
                           }

                           if (var6.has("wins")) {
                              clientWins = var6.get("wins").getAsInt();
                           }
                        }
                     }
                  }
               } catch (Throwable var7) {
               }
            });
         }
      }
   }

   public static boolean isNodeUnlocked(String var0) {
      if (!"start".equals(var0) && !"center_hub".equals(var0)) {
         return FLPVWeaponTechRegistry.getDefaultUnlockedNodeIds().contains(var0) ? true : unlockedWeaponNodes.contains(var0);
      } else {
         return true;
      }
   }

   public static void syncTeamLeaders(boolean var0, long var1, UUID var3, String var4, UUID var5, String var6) {
      if (var0 && !teamLeaderElectionActive) {
         leaderDismissedThisIntermission = false;
         hasLocalPlayerAcceptedLeader = false;
         hasLocalPlayerDeclinedLeader = false;
      }

      teamLeaderElectionActive = var0;
      teamLeaderElectionEndMillis = var1;
      redTeamLeaderUuid = var3;
      redTeamLeaderName = var4 != null ? var4 : "";
      blueTeamLeaderUuid = var5;
      blueTeamLeaderName = var6 != null ? var6 : "";
      Minecraft var7 = Minecraft.getInstance();
      if (var7.player != null) {
         UUID var8 = var7.player.getUUID();
         localPlayerIsTeamLeader = var8.equals(redTeamLeaderUuid) || var8.equals(blueTeamLeaderUuid);
      }
   }

   public static void onTeamLeaderAssigned(boolean var0, String var1, String var2) {
      if (var0) {
         localPlayerIsTeamLeader = true;
         leaderAssignedCelebrationUntil = System.currentTimeMillis() + 8000L;
         Minecraft var3 = Minecraft.getInstance();
         if (var3.player != null) {
            var3.player.playSound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0F, 1.0F);
         }

         FLPVClientForgeEvents.startLeaderSalute();
      }
   }

   public static void handleVehicleResupplyResult(FLPVVehicleResupplyResultPacket var0) {
      Minecraft var1 = Minecraft.getInstance();
      if (var1.screen instanceof FLPVVehicleResupplyScreen var2) {
         var2.handleResultPacket(var0);
      }

      if (var0.success() && !var0.started() && var1.player != null) {
         EntityVehicleF_Physics var4 = FLPVVehicleResupplyCompat.getPlayerVehicle(var1.player);
         if (var4 != null) {
            FLPVVehicleResupplyCompat.clientSyncVehicleGuns(var4.uniqueUUID, var0.mainPct(), var0.specPct());
         }
      }

      if (!(var1.screen instanceof FLPVVehicleResupplyScreen) && var1.player != null && var0.message() != null && !var0.message().isBlank()) {
         var1.player.displayClientMessage(Component.literal((var0.success() ? "§a" : "§c") + var0.message()), true);
      }
   }

   public static boolean isTeamLeader(UUID var0) {
      return var0 == null ? false : var0.equals(redTeamLeaderUuid) || var0.equals(blueTeamLeaderUuid);
   }

   public static boolean isTeamLeaderByName(String var0) {
      return var0 != null && !var0.isEmpty() ? var0.equalsIgnoreCase(redTeamLeaderName) || var0.equalsIgnoreCase(blueTeamLeaderName) : false;
   }

   public static boolean isLocalPlayerLeader() {
      Minecraft var0 = Minecraft.getInstance();
      if (var0.player == null) {
         return false;
      } else if (var0.player.hasPermissions(2)) {
         return true;
      } else if (localPlayerIsTeamLeader) {
         return true;
      } else if (!var0.player.getUUID().equals(redTeamLeaderUuid) && !var0.player.getUUID().equals(blueTeamLeaderUuid)) {
         if (squad != null && squad.localLeader()) {
            return true;
         } else {
            for (LeaderInfo var2 : squadLeaders) {
               if (var2.uuid() != null && var2.uuid().equals(var0.player.getUUID())) {
                  return true;
               }

               if (var2.name().equalsIgnoreCase(var0.player.getGameProfile().getName())) {
                  return true;
               }
            }

            return false;
         }
      } else {
         return true;
      }
   }

   public static FLPVClientData.TargetOrder getEffectiveOrder() {
      return !activeLeaderOrderAction.equalsIgnoreCase("none") && activeLeaderOrderPoint != 0
         ? new FLPVClientData.TargetOrder(activeLeaderOrderAction, activeLeaderOrderPoint)
         : getAasOrderForTeam(team, points());
   }

   public static FLPVClientData.TargetOrder getAasOrderForTeam(FLPVTeam var0, List<CapturePoint> var1) {
      if (var0 != null && var0.isPlayable() && var1 != null && !var1.isEmpty()) {
         ArrayList<CapturePoint> var2 = new ArrayList<>(var1);
         var2.sort((var0x, var1x) -> Character.compare(Character.toUpperCase(var0x.letter()), Character.toUpperCase(var1x.letter())));
         if (var0 == FLPVTeam.BLUE) {
            for (CapturePoint var9 : var2) {
               if (var9.owner() == CapturePoint.Owner.BLUE && var9.capturing() && var9.capturingTeam() == CapturePoint.Owner.RED) {
                  return new FLPVClientData.TargetOrder("defend", var9.letter());
               }
            }

            for (CapturePoint var10 : var2) {
               if (var10.owner() != CapturePoint.Owner.BLUE) {
                  return new FLPVClientData.TargetOrder("attack", var10.letter());
               }
            }

            return new FLPVClientData.TargetOrder("defend", ((CapturePoint)var2.get(var2.size() - 1)).letter());
         } else if (var0 == FLPVTeam.RED) {
            for (int var3 = var2.size() - 1; var3 >= 0; var3--) {
               CapturePoint var4 = (CapturePoint)var2.get(var3);
               if (var4.owner() == CapturePoint.Owner.RED && var4.capturing() && var4.capturingTeam() == CapturePoint.Owner.BLUE) {
                  return new FLPVClientData.TargetOrder("defend", var4.letter());
               }
            }

            for (int var5 = var2.size() - 1; var5 >= 0; var5--) {
               CapturePoint var8 = (CapturePoint)var2.get(var5);
               if (var8.owner() != CapturePoint.Owner.RED) {
                  return new FLPVClientData.TargetOrder("attack", var8.letter());
               }
            }

            return new FLPVClientData.TargetOrder("defend", ((CapturePoint)var2.get(0)).letter());
         } else {
            return new FLPVClientData.TargetOrder("none", '\u0000');
         }
      } else {
         return new FLPVClientData.TargetOrder("none", '\u0000');
      }
   }

   public static void handleLeaderOrder(String var0, char var1, boolean var2) {
      activeLeaderOrderAction = var0 != null ? var0 : "none";
      orderSetTimeMs = System.currentTimeMillis();
      activeLeaderOrderPoint = Character.toUpperCase(var1);
      if (var2 && !activeLeaderOrderAction.equalsIgnoreCase("none")) {
         orderNotificationTimer = 120;

         try {
            Minecraft var3 = Minecraft.getInstance();
            if (var3.player != null && var3.level != null) {
               var3.level
                  .playLocalSound(
                     var3.player.getX(), var3.player.getY(), var3.player.getZ(), SoundEvents.UI_TOAST_IN, SoundSource.PLAYERS, 1.0F, 1.0F, false
                  );
            }
         } catch (Throwable var4) {
         }
      }
   }

   public static FLPVTeam teamOfPlayer(Player var0) {
      return var0 == null ? FLPVTeam.NONE : sideOfUniform(getUniform(var0.getUUID()));
   }

   public static FLPVTeam sideOfUniform(String var0) {
      if (var0 == null) {
         return FLPVTeam.NONE;
      } else if (var0.startsWith("pendos")) {
         return FLPVTeam.BLUE;
      } else {
         return var0.startsWith("igil") ? FLPVTeam.RED : FLPVTeam.NONE;
      }
   }

   public static boolean slimUniform(String var0) {
      return var0 != null && SLIM_UNIFORMS.contains(var0);
   }

   public static int relationOf(Player var0) {
      Minecraft var1 = Minecraft.getInstance();
      if (var0 == null || var1.player == null) {
         return 0;
      } else if (var0 == var1.player) {
         return 1;
      } else {
         OrgTags.Tag var2 = OrgTags.of(var1.player.getUUID());
         OrgTags.Tag var3 = OrgTags.of(var0.getUUID());
         boolean var4 = var2 != null && var2.pmc();
         boolean var5 = var3 != null && var3.pmc();
         if (var4 && var5 && var2.id().equals(var3.id())) {
            return 1;
         } else {
            FLPVTeam var6 = localTeam();
            FLPVTeam var7 = teamOfPlayer(var0);
            if (var6.isPlayable() && var7.isPlayable()) {
               return var6 == var7 ? (!var4 && !var5 ? 1 : 0) : -1;
            } else {
               return !var0.isAlliedTo(var1.player) && !isTeammate(var0.getUUID()) ? 0 : 1;
            }
         }
      }
   }

   public static boolean isTeammate(UUID var0) {
      if (var0 == null) {
         return false;
      } else {
         for (LeaderInfo var2 : teammates) {
            if (var0.equals(var2.uuid())) {
               return true;
            }
         }

         for (LeaderInfo var4 : squadLeaders) {
            if (var0.equals(var4.uuid())) {
               return true;
            }
         }

         return false;
      }
   }

   public static void syncAllPlayerLevels(Map<UUID, Integer> var0) {
      if (var0 != null) {
         ALL_PLAYER_LEVELS.putAll(var0);
      }
   }

   public static void syncAllPlayerRanks(Map<UUID, Integer> var0) {
      if (var0 != null) {
         ALL_PLAYER_RANKS.putAll(var0);
         Minecraft var1 = Minecraft.getInstance();
         if (var1.player != null && var0.containsKey(var1.player.getUUID())) {
            clientRankXp = (Integer)var0.get(var1.player.getUUID());
         }
      }
   }

   public static int getPlayerLevel(UUID var0) {
      if (var0 == null) {
         return 0;
      } else {
         Integer var1 = ALL_PLAYER_LEVELS.get(var0);
         if (var1 != null) {
            return var1;
         } else {
            Minecraft var2 = Minecraft.getInstance();
            return var2.player != null && var0.equals(var2.player.getUUID()) ? clientLevel : 0;
         }
      }
   }

   public static int getLevelForXp(int var0) {
      if (var0 <= 0) {
         return 1;
      } else {
         for (int var1 = 30; var1 >= 1; var1--) {
            if (var0 >= LEVEL_XP_THRESHOLDS[var1]) {
               return var1;
            }
         }

         return 1;
      }
   }

   public static int getPlayerLevelNumber(UUID var0) {
      if (var0 == null) {
         return 1;
      } else {
         int var1 = getPlayerLevel(var0);
         return getLevelForXp(var1);
      }
   }

   public static int getPlayerRankXp(UUID var0) {
      if (var0 == null) {
         return 0;
      } else {
         Integer var1 = ALL_PLAYER_RANKS.get(var0);
         if (var1 != null) {
            return var1;
         } else {
            Minecraft var2 = Minecraft.getInstance();
            return var2.player != null && var0.equals(var2.player.getUUID()) ? clientRankXp : 0;
         }
      }
   }

   public static int knownPlayerRankLevel(UUID var0) {
      if (var0 == null) {
         return -1;
      } else {
         Integer var1 = ALL_PLAYER_RANKS.get(var0);
         if (var1 != null) {
            return var1;
         } else {
            Minecraft var2 = Minecraft.getInstance();
            return var2.player != null && var0.equals(var2.player.getUUID()) ? clientRankXp : -1;
         }
      }
   }

   public static void syncAllPlayerUnits(Map<UUID, Integer> var0) {
      if (var0 != null) {
         ALL_PLAYER_UNITS.clear();
         UNIT_COMMANDERS.clear();
         GENERALS.clear();
         DEPUTIES.clear();

         for (Entry var2 : var0.entrySet()) {
            int var3 = (Integer)var2.getValue();
            if ((var3 & 32) != 0) {
               GENERALS.add((UUID)var2.getKey());
            }

            if ((var3 & 64) != 0) {
               DEPUTIES.add((UUID)var2.getKey());
            }

            ALL_PLAYER_UNITS.put((UUID)var2.getKey(), FLPVRanks.Subdivision.byId(var3 & 15));
            if ((var3 & 16) != 0) {
               UNIT_COMMANDERS.add((UUID)var2.getKey());
            }
         }
      }
   }

   public static boolean isDeputyGeneral(UUID var0) {
      return var0 != null && DEPUTIES.contains(var0);
   }

   public static boolean isGeneral(UUID var0) {
      return var0 != null && GENERALS.contains(var0);
   }

   public static boolean knowsUnits() {
      return !ALL_PLAYER_UNITS.isEmpty();
   }

   public static boolean isUnitCommander(UUID var0) {
      return var0 != null && UNIT_COMMANDERS.contains(var0);
   }

   public static String commanderLabel(UUID var0) {
      if (!isUnitCommander(var0)) {
         return null;
      } else {
         FLPVRanks.Subdivision var1 = getPlayerUnit(var0);
         return var1 == FLPVRanks.Subdivision.NONE ? null : "Кмд." + var1.getTag();
      }
   }

   public static FLPVRanks.Subdivision getPlayerUnit(UUID var0) {
      return var0 == null ? FLPVRanks.Subdivision.NONE : ALL_PLAYER_UNITS.getOrDefault(var0, FLPVRanks.Subdivision.NONE);
   }

   private FLPVClientData() {
   }

   public static void beginSync(FLPVSettings var0, int var1, int var2, String var3) {
      settings = var0;
      serverMapHash = var1 != 0 && var2 != 0 && var3 != null ? var3 : "";
      expectedBytes = var1;
      expectedChunks = var2;
      if (var1 == 0 || var2 == 0) {
         currentLoadedHash = "";
         syncingHash = "";
         chunkBuffer = null;
         chunksReceivedCount = 0;
      } else if (var3 != null && !var3.isEmpty() && var3.equalsIgnoreCase(currentLoadedHash)) {
         FLPVNetwork.CHANNEL.sendToServer(new FLPVMapSyncStatusPacket(true));
      } else {
         Path var4 = FMLPaths.CONFIGDIR.get().resolve("flpv").resolve("client_map.png");
         String var5 = serverMapHash;
         Util.ioPool().execute(() -> {
            String var5x = "";

            try {
               if (Files.exists(var4)) {
                  var5x = computeMD5(Files.readAllBytes(var4));
               }
            } catch (IOException var7) {
               FLPV.LOGGER.warn("Failed to read local client map cache", var7);
            }

            String var6 = var5x;
            Minecraft.getInstance().execute(() -> {
               if (var5.equals(serverMapHash) && var2 == expectedChunks) {
                  localMapChecked(var3, var1, var2, var6);
               }
            });
         });
      }
   }

   private static void localMapChecked(String var0, int var1, int var2, String var3) {
      if (!var3.isEmpty() && var3.equalsIgnoreCase(var0)) {
         currentLoadedHash = var0;
         syncingHash = "";
         chunkBuffer = null;
         chunksReceivedCount = 0;
         FLPVNetwork.CHANNEL.sendToServer(new FLPVMapSyncStatusPacket(true));
      } else if (var0 != null && var0.equalsIgnoreCase(syncingHash) && chunkBuffer != null && chunkBuffer.length == var2) {
         if (chunksReceivedCount == 0) {
            FLPVNetwork.CHANNEL.sendToServer(new FLPVMapSyncStatusPacket(false));
         }
      } else {
         syncingHash = var0 != null ? var0 : "";
         chunkBuffer = new byte[var2][];
         chunksReceivedCount = 0;
         FLPV.LOGGER.info("FLPV map sync: the server sends {} chunks ({} KB)", var2, var1 / 1024);
         FLPVNetwork.CHANNEL.sendToServer(new FLPVMapSyncStatusPacket(false));
      }
   }

   public static int serverMapState() {
      String var0 = serverMapHash;
      return var0 == null ? 0 : (var0.isEmpty() ? -1 : (var0.equalsIgnoreCase(currentLoadedHash) ? 1 : 0));
   }

   public static String serverMapHash() {
      return serverMapHash == null ? "" : serverMapHash;
   }

   public static void forgetServerMap() {
      serverMapHash = null;
   }

   public static int mapSyncPercent() {
      byte[][] var0 = chunkBuffer;
      int var1 = expectedChunks;
      return var0 != null && var1 > 0 ? Math.min(99, chunksReceivedCount * 100 / var1) : -1;
   }

   public static void acceptChunk(int var0, int var1, byte[] var2) {
      if (chunkBuffer != null && var1 == expectedChunks && var0 >= 0 && var0 < expectedChunks) {
         if (chunkBuffer[var0] == null) {
            chunkBuffer[var0] = var2;
            chunksReceivedCount++;
            int var3 = (chunksReceivedCount - 1) * 4 / expectedChunks;
            int var4 = chunksReceivedCount * 4 / expectedChunks;
            if (var4 > var3) {
               FLPV.LOGGER.info("FLPV map sync: {}/{} chunks", chunksReceivedCount, expectedChunks);
            }
         }

         if (chunksReceivedCount >= expectedChunks) {
            byte[][] var6 = chunkBuffer;
            int var7 = expectedBytes;
            String var5 = syncingHash;
            syncingHash = "";
            chunkBuffer = null;
            chunksReceivedCount = 0;
            Util.ioPool().execute(() -> {
               ByteArrayOutputStream var3x = new ByteArrayOutputStream(var7);

               for (byte[] var7x : var6) {
                  if (var7x != null) {
                     var3x.writeBytes(var7x);
                  }
               }

               saveLocalMap(var3x.toByteArray());
               Minecraft.getInstance().execute(() -> {
                  if (Minecraft.getInstance().getConnection() != null) {
                     currentLoadedHash = var5;
                     tryLoadLocalMap();
                     FLPVNetwork.CHANNEL.sendToServer(new FLPVMapSyncStatusPacket(true));
                  }
               });
            });
         }
      }
   }

   private static void saveLocalMap(byte[] var0) {
      try {
         Path var1 = FMLPaths.CONFIGDIR.get().resolve("flpv");
         Files.createDirectories(var1);
         Path var2 = var1.resolve("client_map.png");
         Files.write(var2, var0);
         FLPV.LOGGER.info("Saved synchronized map PNG to client cache: {}", var2.toAbsolutePath());
      } catch (IOException var3) {
         FLPV.LOGGER.warn("Failed to save synchronized map to client cache", var3);
      }
   }

   private static String computeMD5(byte[] var0) {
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
            return "";
         }
      } else {
         return "";
      }
   }

   public static void acceptSupplyPoints(List<SupplyPoint> var0) {
      supplyPoints = var0 == null ? Collections.emptyList() : Collections.unmodifiableList(new ArrayList<>(var0));
   }

   public static List<SupplyPoint> supplyPoints() {
      return supplyPoints;
   }

   public static void acceptPoints(List<CapturePoint> var0) {
      points = var0 == null ? Collections.emptyList() : Collections.unmodifiableList(new ArrayList<>(var0));
   }

   public static List<CapturePoint> points() {
      return points;
   }

   public static synchronized int redScore() {
      return redScore;
   }

   public static synchronized int blueScore() {
      return blueScore;
   }

   public static synchronized void syncScores(int var0, int var1) {
      redScore = var0;
      blueScore = var1;
   }

   public static synchronized int redMS() {
      return redMS;
   }

   public static synchronized int blueMS() {
      return blueMS;
   }

   public static synchronized int redTickets() {
      return redTickets;
   }

   public static synchronized int blueTickets() {
      return blueTickets;
   }

   public static synchronized void syncEconomy(int var0, int var1, int var2, int var3) {
      redMS = var0;
      blueMS = var1;
      redTickets = var2;
      blueTickets = var3;
   }

   public static void syncSupply(Map<String, int[]> var0) {
      supplyPools.clear();
      supplyPools.putAll(var0);
   }

   public static int supply(String var0) {
      return 1000000;
   }

   public static int supplyMax(String var0) {
      int[] var1 = supplyPools.get(var0);
      return var1 == null ? 0 : var1[1];
   }

   public static List<FLPVClientData.PlacedStructure> placedStructures() {
      synchronized (PLACED_STRUCTURES) {
         return List.copyOf(PLACED_STRUCTURES.values());
      }
   }

   public static void addPlacedStructure(FLPVClientData.PlacedStructure var0) {
      if (var0 != null && var0.id() > 0L && var0.rotationQuarter() >= 0 && var0.rotationQuarter() <= 3) {
         FLPVClientData.PlacedStructure var1;
         synchronized (PLACED_STRUCTURES) {
            var1 = PLACED_STRUCTURES.get(var0.id());
            if (var0.equals(var1)) {
               return;
            }

            PLACED_STRUCTURES.put(var0.id(), var0);
         }

         if (var1 != null) {
            removePlacedCollision(var1);
         }

         addPlacedCollision(var0);
      }
   }

   public static void syncPlacedStructures(boolean var0, List<FLPVClientData.PlacedStructure> var1) {
      if (var0) {
         clearPlacedStructures();
      }

      if (var1 != null) {
         for (FLPVClientData.PlacedStructure var3 : var1) {
            addPlacedStructure(var3);
         }
      }
   }

   public static void removePlacedStructure(long var0) {
      FLPVClientData.PlacedStructure var2;
      synchronized (PLACED_STRUCTURES) {
         var2 = PLACED_STRUCTURES.remove(var0);
      }

      if (var2 != null) {
         removePlacedCollision(var2);
      }
   }

   public static void clearPlacedStructures() {
      Minecraft var0 = Minecraft.getInstance();
      if (var0.level != null) {
         StructureCollisionWorld.clear(var0.level);
      }

      synchronized (PLACED_STRUCTURES) {
         PLACED_STRUCTURES.clear();
      }
   }

   private static void addPlacedCollision(FLPVClientData.PlacedStructure var0) {
      Minecraft var1 = Minecraft.getInstance();
      if (var1.level != null && var0 != null && var0.complete()) {
         FLPVStructures[] var2 = FLPVStructures.values();
         if (var0.structureOrdinal() >= 0 && var0.structureOrdinal() < var2.length) {
            StructureCollisionWorld.register(var1.level, var0.id(), var2[var0.structureOrdinal()], var0.x(), var0.y(), var0.z(), var0.rotationQuarter());
         }
      }
   }

   private static void removePlacedCollision(FLPVClientData.PlacedStructure var0) {
      Minecraft var1 = Minecraft.getInstance();
      if (var1.level != null && var0 != null) {
         StructureCollisionWorld.unregister(var1.level, var0.id());
      }
   }

   public static String supplyPointKey(char var0) {
      return "P_" + Character.toUpperCase(var0);
   }

   public static String supplyBaseKey(FLPVTeam var0) {
      return "BASE_" + (var0 == FLPVTeam.RED ? "RED" : "BLUE");
   }

   public static synchronized FLPVTeam localTeam() {
      return team;
   }

   public static synchronized FLPVTeam team() {
      return localTeam();
   }

   public static synchronized FLPVTeam requireTeam() {
      if (!team.isPlayable()) {
         throw new IllegalStateException("FLPV team is not selected.");
      } else {
         return team;
      }
   }

   public static synchronized boolean canChangeTeam() {
      return !team.isPlayable();
   }

   public static synchronized boolean hasTeam() {
      return team.isPlayable();
   }

   public static synchronized boolean needsTeamSelection() {
      return teamSelectionRequired;
   }

   public static synchronized boolean isSpawnPending() {
      return spawnPending;
   }

   public static synchronized void setSpawnPending(boolean var0) {
      spawnPending = var0;
   }

   public static synchronized boolean consumeMainMenuOpenRequest() {
      boolean var0 = mainMenuOpenPending;
      mainMenuOpenPending = false;
      return var0;
   }

   public static synchronized void syncTeam(FLPVTeam var0) {
      team = var0 == null ? FLPVTeam.NONE : var0;
      teamSynced = true;
      teamSelectionRequired = !team.isPlayable();
      mainMenuOpenPending = false;
   }

   public static synchronized void resetTeamSession() {
      team = FLPVTeam.NONE;
      squad = FLPVSquadSnapshot.empty();
      teamSynced = false;
      teamSelectionRequired = false;
      authenticated = false;
      faqAcknowledgedSession = false;
      mainMenuOpenPending = false;
      spawnPending = false;
      redScore = 0;
      blueScore = 0;
      UNIFORMS.clear();
      winnerTeamOrdinal = 0;
      topPlayers = Collections.emptyList();
      cooldownEndMs = 0L;
      clearPings();
      FLPVAuthScreen.resetState();
      inventorySynced = false;
      cachedInventory.clear();
   }

   public static synchronized void syncUniforms(Map<UUID, String> var0) {
      UNIFORMS.clear();
      if (var0 != null) {
         UNIFORMS.putAll(var0);
      }
   }

   public static synchronized void setUniform(UUID var0, String var1) {
      if (var1 != null && !var1.isEmpty()) {
         UNIFORMS.put(var0, var1);
      } else {
         UNIFORMS.remove(var0);
      }
   }

   public static synchronized String getUniform(UUID var0) {
      return UNIFORMS.get(var0);
   }

   public static synchronized FLPVSquadSnapshot squad() {
      return squad;
   }

   public static synchronized void syncSquad(FLPVSquadSnapshot var0) {
      squad = var0 == null ? FLPVSquadSnapshot.empty() : var0;
   }

   public static synchronized List<LeaderInfo> squadLeaders() {
      return squadLeaders;
   }

   public static synchronized boolean isSquadLeaderByName(String var0) {
      if (var0 != null && !var0.isEmpty()) {
         for (LeaderInfo var2 : squadLeaders) {
            if (var0.equalsIgnoreCase(var2.name())) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   public static synchronized boolean isSquadLeader(UUID var0) {
      if (var0 == null) {
         return false;
      } else {
         for (LeaderInfo var2 : squadLeaders) {
            if (var0.equals(var2.uuid())) {
               return true;
            }
         }

         return false;
      }
   }

   public static synchronized void syncSquadLeaders(List<LeaderInfo> var0) {
      squadLeaders = var0 == null ? Collections.emptyList() : Collections.unmodifiableList(new ArrayList<>(var0));
   }

   public static synchronized List<LeaderInfo> teammates() {
      return teammates;
   }

   public static synchronized void syncTeammates(List<LeaderInfo> var0) {
      teammates = var0 == null ? Collections.emptyList() : Collections.unmodifiableList(new ArrayList<>(var0));
   }

   public static synchronized String getOwnSquadLeaderName() {
      FLPVSquadSnapshot var0 = squad;
      if (var0 != null && var0.members() != null) {
         for (FLPVSquadMember var2 : var0.members()) {
            if (var2.leader()) {
               return var2.name();
            }
         }

         return null;
      } else {
         return null;
      }
   }

   public static synchronized List<MapBase> bases() {
      return new ArrayList<>(BASES);
   }

   public static List<MapBase> visibleBases() {
      List var0 = bases();
      Minecraft var1 = Minecraft.getInstance();
      if (var1.player != null && var1.player.hasPermissions(2)) {
         return var0;
      } else if (OrgTags.ownPmc() != null) {
         return new ArrayList<>();
      } else {
         FLPVTeam var2 = localTeam();
         if (var2 != FLPVTeam.RED && var2 != FLPVTeam.BLUE) {
            return var0;
         } else {
            MapBase.Team var3 = var2 == FLPVTeam.RED ? MapBase.Team.RED : MapBase.Team.BLUE;
            ((List<MapBase>)var0).removeIf(var1x -> var1x.team() != var3);
            return var0;
         }
      }
   }

   public static synchronized void syncBases(List<MapBase> var0) {
      BASES.clear();
      if (var0 != null) {
         BASES.addAll(var0);
      }
   }

   public static synchronized List<AirstrikeTrack> airstrikes() {
      return new ArrayList<>(AIRSTRIKES);
   }

   public static synchronized void syncAirstrikes(List<AirstrikeTrack> var0) {
      AIRSTRIKES.clear();
      OPTIMISTIC_AIRSTRIKES.clear();
      OPTIMISTIC_CREATED.clear();
      if (var0 != null) {
         AIRSTRIKES.addAll(var0);
      }
   }

   public static synchronized void tickAirstrikes() {
      for (int var0 = AIRSTRIKES.size() - 1; var0 >= 0; var0--) {
         AirstrikeTrack var1 = AIRSTRIKES.get(var0);
         int var2 = var1.elapsedTicks() + 1;
         if (var2 > var1.totalTicks() + 300) {
            AIRSTRIKES.remove(var0);
         } else {
            AIRSTRIKES.set(
               var0,
               new AirstrikeTrack(
                  var1.id(),
                  var1.startX(),
                  var1.startY(),
                  var1.startZ(),
                  var1.targetX(),
                  var1.targetY(),
                  var1.targetZ(),
                  var1.radius(),
                  var1.totalTicks(),
                  var2,
                  var1.owner(),
                  var1.teamId()
               )
            );

            try {
               Minecraft var3 = Minecraft.getInstance();
               if (var3.level != null && !var1.isImpacted() && var1.secondsLeft() > 0.05F) {
                  double var4 = var1.trajectory().progress(var2);
                  if (var4 > 0.0 && var4 < 0.999) {
                     Vec3 var6 = var1.trajectory().positionAt((float)var4);
                     double var7 = var1.trajectory().progress(var1.elapsedTicks());
                     Vec3 var9 = var1.trajectory().positionAt((float)var7);
                     Vec3 var10 = var1.trajectory().directionAt((float)var4);
                     boolean var11 = var1.teamId() == FLPVTeam.BLUE.ordinal();
                     AABB var12 = new AABB(
                        var6.x - 24.0, var6.y - 24.0, var6.z - 24.0, var6.x + 24.0, var6.y + 24.0, var6.z + 24.0
                     );
                     boolean var13 = false;

                     for (Entity var15 : var3.level.getEntities((Entity)null, var12, var0x -> var0x instanceof AirstrikeMissileEntity)) {
                        if (var15.isAlive()) {
                           var13 = true;
                           break;
                        }
                     }

                     if (!var13) {
                        FLPVMissileTrailEngine.spawnTrail(var3.level, var9, var6, var10, var11);
                     }
                  }
               }
            } catch (Throwable var16) {
            }
         }
      }
   }

   public static synchronized List<AirstrikeTrack> optimisticAirstrikes() {
      long var0 = System.currentTimeMillis();

      for (int var2 = OPTIMISTIC_AIRSTRIKES.size() - 1; var2 >= 0; var2--) {
         if (var0 - OPTIMISTIC_CREATED.get(var2) > 3000L) {
            OPTIMISTIC_AIRSTRIKES.remove(var2);
            OPTIMISTIC_CREATED.remove(var2);
         }
      }

      return new ArrayList<>(OPTIMISTIC_AIRSTRIKES);
   }

   public static synchronized void addOptimisticAirstrike(double var0, double var2, float var4) {
      FLPVTeam var5 = localTeam();
      double var6 = var0;
      double var8 = var2;

      for (MapBase var11 : bases()) {
         boolean var12 = var5 == FLPVTeam.RED && var11.team() == MapBase.Team.RED || var5 == FLPVTeam.BLUE && var11.team() == MapBase.Team.BLUE;
         if (var12) {
            var6 = var11.centerX();
            var8 = var11.centerZ();
            break;
         }
      }

      double var18 = var0 - var6;
      double var19 = var2 - var8;
      double var14 = Math.sqrt(var18 * var18 + var19 * var19);
      int var16 = (int)Math.max(60L, Math.min(160L, Math.round(var14 / 14.0)));
      AirstrikeTrack var17 = new AirstrikeTrack(-1, var6, 0.0, var8, var0, 0.0, var2, var4, var16, 0, "ЗАПРОС ПРИНЯТ", team.ordinal());
      OPTIMISTIC_AIRSTRIKES.add(var17);
      OPTIMISTIC_CREATED.add(System.currentTimeMillis());
   }

   public static synchronized List<MapMarker> markers() {
      long var0 = System.currentTimeMillis();
      MARKERS.values().removeIf(var2 -> var2.isExpired(var0));
      return new ArrayList<>(MARKERS.values());
   }

   public static synchronized List<MapLine> lines() {
      long var0 = System.currentTimeMillis();
      LINES.values().removeIf(var2 -> var2.isExpired(var0));
      return new ArrayList<>(LINES.values());
   }

   public static synchronized void addMarker(MapMarker var0) {
      MARKERS.put(var0.id(), var0);
   }

   public static synchronized void removeMarker(UUID var0) {
      MARKERS.remove(var0);
   }

   public static synchronized void addLine(MapLine var0) {
      LINES.put(var0.id(), var0);
   }

   public static synchronized void removeLine(UUID var0) {
      LINES.remove(var0);
   }

   public static synchronized void syncMarkersAndLines(List<MapMarker> var0, List<MapLine> var1) {
      MARKERS.clear();

      for (MapMarker var3 : var0) {
         MARKERS.put(var3.id(), var3);
      }

      LINES.clear();

      for (MapLine var5 : var1) {
         LINES.put(var5.id(), var5);
      }
   }

   public static FLPVSettings settings() {
      return settings;
   }

   public static ResourceLocation mapTexture() {
      return KpkBridge.mapPicture();
   }

   public static void tryLoadLocalMap() {
      Minecraft.getInstance().execute(() -> {
         try {
            KpkBridge.mapSynced();
         } catch (Throwable var1) {
            FLPV.LOGGER.warn("The tablet could not be told about the new map", var1);
         }
      });
   }

   public static synchronized void syncGameState(int var0, long var1) {
      if (gameState == 1 && var0 == 2) {
         baseOpenedAtMillis = System.currentTimeMillis();
      } else if (var0 != 2) {
         baseOpenedAtMillis = 0L;
      }

      gameState = var0;
      timerEndMillis = var1;
   }

   public static synchronized int getGameState() {
      return gameState;
   }

   public static synchronized int getDisplayGameState() {
      return gameState;
   }

   public static synchronized boolean isTransitioning() {
      return gameState == 2 && transitionStartedMillis > 0L && System.currentTimeMillis() - transitionStartedMillis < 5000L;
   }

   public static synchronized long getTransitionStartedMillis() {
      return transitionStartedMillis;
   }

   public static synchronized long getTimerEndMillis() {
      return timerEndMillis;
   }

   public static synchronized boolean isDomeBarrierActive() {
      return gameState == 0 || gameState == 1 && System.currentTimeMillis() < timerEndMillis;
   }

   public static synchronized void syncMatchSummary(int var0, List<FLPVMatchSummaryPacket.PlayerSummary> var1) {
      winnerTeamOrdinal = var0;
      topPlayers = (List<FLPVMatchSummaryPacket.PlayerSummary>)(var1 == null ? Collections.emptyList() : new ArrayList<>(var1));
   }

   public static synchronized int winnerTeamOrdinal() {
      return winnerTeamOrdinal;
   }

   public static synchronized List<FLPVMatchSummaryPacket.PlayerSummary> topPlayers() {
      return topPlayers;
   }

   public static synchronized long getCooldownEndMs() {
      return cooldownEndMs;
   }

   public static synchronized void setCooldownEndMs(long var0) {
      cooldownEndMs = var0;
      cooldownTotalMs = Math.max(0L, var0 - System.currentTimeMillis());
   }

   public static synchronized long getCooldownTotalMs() {
      return cooldownTotalMs;
   }

   public static void updateSenderDistance(UUID var0, double var1) {
      SENDER_DISTANCES.put(var0, var1);
   }

   public static double getSenderDistance(UUID var0) {
      return SENDER_DISTANCES.getOrDefault(var0, 0.0);
   }

   public static boolean hasSenderDistance(UUID var0) {
      return SENDER_DISTANCES.containsKey(var0);
   }

   public static synchronized void acceptTps(double var0, double var2) {
      serverTps = var0;
      serverMspt = var2;
   }

   public static synchronized double getTps() {
      return serverTps;
   }

   public static synchronized double getMspt() {
      return serverMspt;
   }

   public static synchronized void setPlayerKnocked(UUID var0, boolean var1, long var2) {
      if (var1) {
         KNOCKED_PLAYERS.put(var0, true);
         BLEEDOUT_END_TIMES.put(var0, var2);
         FLPVKnockState.setKnocked(var0, true);
      } else {
         KNOCKED_PLAYERS.remove(var0);
         BLEEDOUT_END_TIMES.remove(var0);
         FLPVKnockState.setKnocked(var0, false);
      }
   }

   public static boolean isOperatorId(UUID var0) {
      LocalPlayer var1 = Minecraft.getInstance().player;
      return var1 != null && var0 != null && var1.getUUID().equals(var0) && var1.hasPermissions(2);
   }

   public static synchronized boolean isKnocked(UUID var0) {
      return KNOCKED_PLAYERS.getOrDefault(var0, false);
   }

   public static synchronized long getBleedoutEndMs(UUID var0) {
      return BLEEDOUT_END_TIMES.getOrDefault(var0, 0L);
   }

   public static List<FLPVClientData.Ping> getActivePings() {
      long var0 = System.currentTimeMillis();
      activePings.removeIf(var2 -> var0 >= var2.expiresAt);
      return activePings;
   }

   public static synchronized void addPing(double var0, double var2, double var4, String var6, long var7, boolean var9) {
      long var10 = System.currentTimeMillis();
      ArrayList<FLPVClientData.Ping> var12 = new ArrayList<>();

      for (FLPVClientData.Ping var14 : activePings) {
         if (var14.senderName.equalsIgnoreCase(var6) && var10 < var14.expiresAt) {
            var12.add(var14);
         }
      }

      if (var12.size() >= 3) {
         var12.sort((var0x, var1) -> Long.compare(var0x.expiresAt, var1.expiresAt));
         activePings.remove(var12.get(0));
      }

      activePings.add(new FLPVClientData.Ping(var0, var2, var4, var6, var10 + var7, var9));
   }

   public static synchronized void clearPings() {
      activePings.clear();
   }

   public static final class Ping {
      public final double x;
      public final double y;
      public final double z;
      public final String senderName;
      public final long expiresAt;
      public final long from = System.currentTimeMillis();
      public final boolean map;

      public Ping(double var1, double var3, double var5, String var7, long var8, boolean var10) {
         this.map = var10;
         this.x = var1;
         this.y = var3;
         this.z = var5;
         this.senderName = var7;
         this.expiresAt = var8;
      }
   }

   public record PlacedStructure(long id, int structureOrdinal, double x, double y, double z, int rotationQuarter, float constructionProgress, int side) {
      public float rotation() {
         return this.rotationQuarter * 90.0F;
      }

      public boolean complete() {
         return this.constructionProgress >= 0.9999F;
      }
   }

   public record TargetOrder(String action, char pointLetter) {
   }
}
