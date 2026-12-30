package com.flpv.server.network;

import com.flpv.FLPV;
import com.flpv.apps.FLPVBank;
import com.flpv.client.gui.reforger.ReforgerInventoryMenu;
import com.flpv.compat.MtsVehicleSpawnCompat;
import com.flpv.data.CapturePoint;
import com.flpv.data.FLPVRanks;
import com.flpv.data.FLPVStructures;
import com.flpv.data.FLPVTeam;
import com.flpv.data.MapBase;
import com.flpv.data.MapLine;
import com.flpv.data.MapLinePoint;
import com.flpv.data.MapMarker;
import com.flpv.data.MapMarkerType;
import com.flpv.data.MarkerTtl;
import com.flpv.faction.FLPVFactionApp;
import com.flpv.gunskin.FLPVGunSkins;
import com.flpv.housing.FLPVHomeSpawn;
import com.flpv.item.MedicalItem;
import com.flpv.knock.FLPVKnockState;
import com.flpv.kpz.FLPVKpz;
import com.flpv.kpz.FLPVKpzSafeZone;
import com.flpv.medical.FLPVBodyDamageSystem;
import com.flpv.network.AdminRequestScreenshotPacket;
import com.flpv.network.AdminScreenshotChunkPacket;
import com.flpv.network.DeleteScreenshotPacket;
import com.flpv.network.ElementDeleteRequestPacket;
import com.flpv.network.FLPVAirstrikeRequestPacket;
import com.flpv.network.FLPVAuthRequestPacket;
import com.flpv.network.FLPVBroadcastPingPacket;
import com.flpv.network.FLPVMapSyncStatusPacket;
import com.flpv.network.FLPVNetwork;
import com.flpv.network.FLPVPlacePingPacket;
import com.flpv.network.FLPVSupplySyncPacket;
import com.flpv.network.HealBodyPartPacket;
import com.flpv.network.KitCountsRequestPacket;
import com.flpv.network.LineCreateRequestPacket;
import com.flpv.network.LineRemovePacket;
import com.flpv.network.MarkerAddPacket;
import com.flpv.network.MarkerCreateRequestPacket;
import com.flpv.network.MarkerRemovePacket;
import com.flpv.network.MortarActionPacket;
import com.flpv.network.OpenReforgerInventoryPacket;
import com.flpv.network.ReportActionC2SPacket;
import com.flpv.network.RequestCapturedDataPacket;
import com.flpv.network.RequestScreenshotListPacket;
import com.flpv.network.RequestScreenshotPacket;
import com.flpv.network.ReviveCompletePacket;
import com.flpv.network.ReviveStatePacket;
import com.flpv.network.ScreenshotChunkPacket;
import com.flpv.network.ScreenshotListPacket;
import com.flpv.network.SpawnRequestPacket;
import com.flpv.network.SquadActionRequestPacket;
import com.flpv.network.TeamLeaderCandidatePacket;
import com.flpv.network.TeamSelectRequestPacket;
import com.flpv.network.UnlockWeaponNodeC2SPacket;
import com.flpv.network.UnlockWeaponNodeS2CPacket;
import com.flpv.network.VicinityActionPacket;
import com.flpv.optics.OpticItem;
import com.flpv.org.FLPVPmcFaction;
import com.flpv.org.FLPVPmcZones;
import com.flpv.ragdoll.entity.RagdollEntity;
import com.flpv.server.FLPVAirstrike;
import com.flpv.server.FLPVAuthStorage;
import com.flpv.server.FLPVBaseRegistry;
import com.flpv.server.FLPVBases;
import com.flpv.server.FLPVBuild;
import com.flpv.server.FLPVCorpseFast;
import com.flpv.server.FLPVDeadPlayerLootManager;
import com.flpv.server.FLPVKits;
import com.flpv.server.FLPVLevels;
import com.flpv.server.FLPVMapPlan;
import com.flpv.server.FLPVMarkers;
import com.flpv.server.FLPVOnboarding;
import com.flpv.server.FLPVPoi;
import com.flpv.server.FLPVReports;
import com.flpv.server.FLPVServerEvents;
import com.flpv.server.FLPVServerPoints;
import com.flpv.server.FLPVSideBalance;
import com.flpv.server.FLPVSpawns;
import com.flpv.server.FLPVSquads;
import com.flpv.server.FLPVStats;
import com.flpv.server.FLPVSupply;
import com.flpv.server.FLPVTeamLeaderManager;
import com.flpv.server.FLPVTeams;
import com.flpv.server.FLPVUnits;
import com.flpv.server.FLPVUserDataManager;
import com.flpv.server.admin.FLPVSuspicion;
import com.flpv.server.combat.FLPVBackpackRules;
import com.flpv.server.combat.FLPVCarryLimits;
import com.flpv.server.combat.FLPVFriendlyFire;
import com.flpv.server.interaction.FLPVRecruiterSessions;
import com.flpv.server.interaction.FLPVRecruiterVoice;
import com.flpv.tech.FLPVWeaponTechRegistry;
import com.flpv.tech.WeaponResearchNode;
import com.flpv.vehicledmg.VehicleLifecycle;
import com.raiiiden.ragdollifiedpc.entity.CorpseEntity;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.FileWriter;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import mcinterface1201.WrapperWorld;
import minecrafttransportsimulator.entities.instances.EntityVehicleF_Physics;
import minecrafttransportsimulator.jsondefs.JSONVehicle;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.ClickEvent.Action;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.NetworkEvent.Context;
import net.minecraftforge.registries.ForgeRegistries;

public final class ServerPacketHandler {
   private static final int MAX_MAP_LINE_POINTS = 64;
   private static final int MAX_SCREENSHOT_CHUNKS = 512;
   private static final int MAX_SCREENSHOT_CHUNK_BYTES = 16384;
   private static final int MAX_SCREENSHOT_TOTAL_BYTES = 8388608;
   private static final long SCREENSHOT_TIMEOUT_MS = 12000L;
   private static final Map<UUID, Map<Integer, byte[]>> pendingScreenshotChunks = new ConcurrentHashMap<>();
   private static final Map<UUID, ServerPacketHandler.ScreenshotRequest> pendingScreenshotRequests = new ConcurrentHashMap<>();
   public static final String EXPECTED_DLL_HASH = "44f224e9ba6bea4de6aff11f0239f4ea99471286cc95b7cfe155408d04978d78";
   private static final String SECRET_SALT = "FLPV_SCREENSHOT_SECRET_SALT_2026_#";
   private static final Set<String> allowedJarHashes = new HashSet<>(
      Arrays.asList(
         "e73152a59f529d42f7b7b6206dfb7e219403f32625d271d2d8fca24b6271e7eb",
         "ae44a2df85e135f479e0a058d839bb07fb880cbbfd35df9058b87195cbb41a24",
         "59c1fd7a8c109b1bf047bb22cfc89e6a81a94da83de4d0d9365b72c1589d1a1d"
      )
   );
   private static boolean hashesLoadedFromFile = false;
   private static final Map<UUID, ServerPacketHandler.ServerPlayerPingState> playerPingStates = new ConcurrentHashMap<>();
   private static final Map<UUID, ServerPacketHandler.MortarDeploySession> DEPLOY_SESSIONS = new ConcurrentHashMap<>();
   private static final Map<UUID, ServerPacketHandler.MortarPackSession> PACK_SESSIONS = new ConcurrentHashMap<>();
   public static final List<ServerPacketHandler.ActiveBandageHeal> ACTIVE_BANDAGE_HEALS = new CopyOnWriteArrayList<>();

   private ServerPacketHandler() {
   }

   public static void handle(ElementDeleteRequestPacket var0, Context var1) {
      ServerPlayer var2 = var1.getSender();
      if (var2 != null && FLPVAuthStorage.isAuthenticated(var2.getUUID())) {
         String var3 = var2.getGameProfile().getName();
         boolean var4 = var2.hasPermissions(2);
         if (var0.isLine()) {
            MapLine var5 = FLPVMarkers.lines().stream().filter(var1x -> var1x.id().equals(var0.id())).findFirst().orElse(null);
            if (var5 != null && (var4 || var5.owner().equalsIgnoreCase(var3)) && FLPVMarkers.removeLine(var0.id())) {
               for (ServerPlayer var7 : var2.server.getPlayerList().getPlayers()) {
                  if (FLPVTeams.teamOf(var7) == var5.team()) {
                     FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var7), new LineRemovePacket(var0.id()));
                  }
               }
            }
         } else {
            MapMarker var8 = FLPVMarkers.markers().stream().filter(var1x -> var1x.id().equals(var0.id())).findFirst().orElse(null);
            if (var8 != null && (var4 || var8.owner().equalsIgnoreCase(var3)) && FLPVMarkers.removeMarker(var0.id())) {
               for (ServerPlayer var10 : var2.server.getPlayerList().getPlayers()) {
                  if (FLPVTeams.teamOf(var10) == var8.team()) {
                     FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var10), new MarkerRemovePacket(var0.id()));
                  }
               }
            }
         }
      }
   }

   public static void handle(ReportActionC2SPacket var0, Context var1) {
      ServerPlayer var2 = var1.getSender();
      if (var2 != null && FLPVAuthStorage.isAuthenticated(var2.getUUID())) {
         switch (var0.action()) {
            case 1:
               FLPVReports.playerSubmit(var2, var0.text(), var0.extra());
               break;
            case 2:
               FLPVReports.adminSelect(var2, var0.ticketId());
               break;
            case 3:
               FLPVReports.adminMessage(var2, var0.ticketId(), var0.text());
               break;
            case 4:
               FLPVReports.adminTake(var2, var0.ticketId());
               break;
            case 5:
               FLPVReports.adminClose(var2, var0.ticketId());
               break;
            case 6:
               FLPVReports.adminMute(var2, var0.ticketId());
               break;
            case 7:
               FLPVReports.adminTpTo(var2, var0.ticketId());
               break;
            case 8:
               FLPVReports.adminTpFrom(var2, var0.ticketId());
               break;
            case 9:
               FLPVReports.adminSurveil(var2, var0.ticketId());
         }
      }
   }

   public static void handle(FLPVAuthRequestPacket var0, Context var1) {
      ServerPlayer var2 = var1.getSender();
      if (var2 != null) {
         FLPVAuthStorage.handleAuthRequest(var2, var0.password());
      }
   }

   public static void handle(FLPVMapSyncStatusPacket var0, Context var1) {
      ServerPlayer var2 = var1.getSender();
      if (var2 != null) {
         if (var0.fullySynced()) {
            ServerNetworkHelper.sendPointsTo(var2);
            ServerNetworkHelper.sendScoresTo(var2);
            ServerNetworkHelper.sendEconomyTo(var2);
            ServerNetworkHelper.sendGameStateTo(var2);
            ServerNetworkHelper.sendMarkersAndLinesTo(var2);
         } else {
            ServerNetworkHelper.enqueueMapSend(var2);
         }
      }
   }

   public static void handle(KitCountsRequestPacket var0, Context var1) {
      ServerPlayer var2 = var1.getSender();
      if (var2 != null && FLPVAuthStorage.isAuthenticated(var2.getUUID())) {
         FLPVKits.registerMenuViewer(var2, var0.open());
      }
   }

   public static void handle(LineCreateRequestPacket var0, Context var1) {
      ServerPlayer var2 = var1.getSender();
      if (var2 != null && FLPVAuthStorage.isAuthenticated(var2.getUUID())) {
         if (var0.points().size() >= 2 && var0.points().size() <= 64) {
            String var3 = var2.getGameProfile().getName();
            if (FLPVMarkers.isBanned(var3)) {
               var2.sendSystemMessage(Component.literal("§cВЫ ЗАБАНЕНЫ АДМИНИСТРАТОРОМ И НЕ МОЖЕТЕ РАЗМЕЩАТЬ ЛИНИИ!"));
            } else {
               boolean var4 = FLPVTeamLeaderManager.isTeamLeader(var2.getUUID());
               boolean var5 = FLPVSquads.isLeader(var2.getUUID());
               boolean var6 = var2.hasPermissions(2);
               if (FLPVMapPlan.levelOf(var2) == FLPVMapPlan.Level.NONE) {
                  var2.sendSystemMessage(
                     Component.literal("§cМЕТКИ И СТРЕЛКИ МОГУТ РАЗМЕЩАТЬ ТОЛЬКО ЛИДЕР СТОРОНЫ, ГЕНЕРАЛ И ЗАМЫ, КОМАНДИРЫ ПОДРАЗДЕЛЕНИЙ И ОТРЯДОВ!")
                  );
               } else {
                  if (!var6) {
                     if (!FLPVMarkers.checkRateLimit(var3)) {
                        var2.sendSystemMessage(Component.literal("§cСЛИШКОМ ЧАСТО! РАЗМЕЩЕНИЕ ВОЗМОЖНО РАЗ В 1.5 СЕКУНДЫ."));
                        return;
                     }

                     if (FLPVMapPlan.owned(var3) >= 12) {
                        var2.sendSystemMessage(Component.literal("§cДОСТИГНУТ ПРЕДЕЛ ПЛАНА (МАКС. 12 ОБЪЕКТОВ)! УДАЛИТЕ СТАРЫЕ."));
                        return;
                     }
                  }

                  MarkerTtl var7 = MarkerTtl.TWO_MINUTES;
                  FLPVTeam var8 = FLPVTeams.teamOf(var2);
                  if (var8.isPlayable() && validLinePoints(var0.points())) {
                     MapLine var9 = FLPVMarkers.addLine(var0.points(), FLPVMapPlan.caption(var0.name()), var3, var8, var7, 1800000L);
                     FLPVMarkers.tagFaction(var9.id(), var2.getUUID());
                     FLPVMarkers.setPlanScope(var9.id(), FLPVMapPlan.scopeFor(var2));
                     FLPVMapPlan.announce(var2.server, var9);
                  }
               }
            }
         }
      }
   }

   public static void handle(MarkerCreateRequestPacket var0, Context var1) {
      ServerPlayer var2 = var1.getSender();
      if (var2 != null && FLPVAuthStorage.isAuthenticated(var2.getUUID())) {
         if (var0.type() != MapMarkerType.LINE && var0.type() != MapMarkerType.LABEL) {
            if (validMapCoord(var0.x()) && validMapCoord(var0.z())) {
               String var3 = var2.getGameProfile().getName();
               if (FLPVMarkers.isBanned(var3)) {
                  var2.sendSystemMessage(Component.literal("§cВЫ ЗАБАНЕНЫ АДМИНИСТРАТОРОМ И НЕ МОЖЕТЕ РАЗМЕЩАТЬ МАРКЕРЫ!"));
               } else {
                  boolean var4 = FLPVTeamLeaderManager.isTeamLeader(var2.getUUID());
                  boolean var5 = FLPVSquads.isLeader(var2.getUUID());
                  boolean var6 = var2.hasPermissions(2);
                  FLPVMapPlan.Level var7 = FLPVMapPlan.levelOf(var2);
                  if (var0.type() != MapMarkerType.OBJECTIVE_ATTACK && var0.type() != MapMarkerType.OBJECTIVE_DEFEND) {
                     if (var7 == FLPVMapPlan.Level.NONE && !var0.type().isDanger()) {
                        var2.sendSystemMessage(
                           Component.literal("§cМЕТКИ И СТРЕЛКИ МОГУТ РАЗМЕЩАТЬ ТОЛЬКО ЛИДЕР СТОРОНЫ, ГЕНЕРАЛ И ЗАМЫ, КОМАНДИРЫ ПОДРАЗДЕЛЕНИЙ И ОТРЯДОВ!")
                        );
                        return;
                     }
                  } else if (var7 != FLPVMapPlan.Level.FACTION) {
                     var2.sendSystemMessage(Component.literal("§cПРИКАЗЫ НА АТАКУ/ЗАЩИТУ МОЖЕТ ОТДАВАТЬ ТОЛЬКО ЛИДЕР СТОРОНЫ, ГЕНЕРАЛ ИЛИ ЕГО ЗАМ!"));
                     return;
                  }

                  if (!var6 && !FLPVMarkers.checkRateLimit(var3)) {
                     var2.sendSystemMessage(Component.literal("§cСЛИШКОМ ЧАСТО! РАЗМЕЩЕНИЕ ВОЗМОЖНО РАЗ В 1.5 СЕКУНДЫ."));
                  } else {
                     MarkerTtl var8 = MarkerTtl.TWO_MINUTES;
                     if (var0.type() == MapMarkerType.SKULL) {
                        var8 = MarkerTtl.TEN_SECONDS;
                     }

                     FLPVTeam var9 = FLPVTeams.teamOf(var2);
                     if (var9.isPlayable()) {
                        int var10 = FLPVSquads.getSquadNumber(var2.getUUID());
                        int var11 = var0.type() != MapMarkerType.SQUAD_RHOMBUS && var0.type() != MapMarkerType.MOVE && var0.type() != MapMarkerType.PING_EYE
                           ? 0
                           : var10;
                        if (var0.type() == MapMarkerType.MOVE) {
                           ArrayList<UUID> var12 = new ArrayList<>();

                           for (MapMarker var14 : FLPVMarkers.markers()) {
                              if (var14.team() == var9
                                 && var14.type() == MapMarkerType.MOVE
                                 && (var14.squadId() == var11 || var14.owner().equalsIgnoreCase(var3))) {
                                 var12.add(var14.id());
                              }
                           }

                           for (UUID var31 : var12) {
                              FLPVMarkers.removeMarker(var31);

                              for (ServerPlayer var16 : var2.server.getPlayerList().getPlayers()) {
                                 if (FLPVTeams.teamOf(var16) == var9) {
                                    FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var16), new MarkerRemovePacket(var31));
                                 }
                              }
                           }
                        } else if (var0.type() == MapMarkerType.PING_EYE) {
                           List var23 = FLPVMarkers.markers()
                              .stream()
                              .filter(var1x -> var1x.owner().equalsIgnoreCase(var3) && var1x.type() == MapMarkerType.PING_EYE)
                              .sorted(Comparator.comparingLong(MapMarker::createdAtMillis))
                              .toList();
                           if (var23.size() >= 2) {
                              for (int var28 = 0; var28 <= var23.size() - 2; var28++) {
                                 UUID var32 = ((MapMarker)var23.get(var28)).id();
                                 FLPVMarkers.removeMarker(var32);

                                 for (ServerPlayer var39 : var2.server.getPlayerList().getPlayers()) {
                                    if (FLPVTeams.teamOf(var39) == var9) {
                                       FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var39), new MarkerRemovePacket(var32));
                                    }
                                 }
                              }
                           }
                        } else if (var0.type() == MapMarkerType.SQUAD_RHOMBUS) {
                           List var24 = FLPVMarkers.markers()
                              .stream()
                              .filter(var2x -> var2x.team() == var9 && var2x.squadId() == var11 && var2x.type() == MapMarkerType.SQUAD_RHOMBUS)
                              .sorted(Comparator.comparingLong(MapMarker::createdAtMillis))
                              .toList();
                           if (var24.size() >= 4) {
                              for (int var29 = 0; var29 <= var24.size() - 4; var29++) {
                                 UUID var33 = ((MapMarker)var24.get(var29)).id();
                                 FLPVMarkers.removeMarker(var33);

                                 for (ServerPlayer var40 : var2.server.getPlayerList().getPlayers()) {
                                    if (FLPVTeams.teamOf(var40) == var9) {
                                       FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var40), new MarkerRemovePacket(var33));
                                    }
                                 }
                              }
                           }
                        } else if (var0.type().isDanger()) {
                           List var25 = FLPVMarkers.markers()
                              .stream()
                              .filter(var1x -> var1x.owner().equalsIgnoreCase(var3) && var1x.type().isDanger())
                              .sorted(Comparator.comparingLong(MapMarker::createdAtMillis))
                              .toList();
                           if (var25.size() >= 6) {
                              for (int var30 = 0; var30 <= var25.size() - 6; var30++) {
                                 UUID var34 = ((MapMarker)var25.get(var30)).id();
                                 FLPVMarkers.removeMarker(var34);

                                 for (ServerPlayer var41 : var2.server.getPlayerList().getPlayers()) {
                                    if (FLPVTeams.teamOf(var41) == var9) {
                                       FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var41), new MarkerRemovePacket(var34));
                                    }
                                 }
                              }
                           }
                        }

                        double var26 = var2.getX();
                        double var35 = var2.getZ();
                        long var42 = var8 == MarkerTtl.TEN_SECONDS ? 10000L : 180000L;
                        MapMarker var18 = FLPVMarkers.addMarker(var0.type(), var0.x(), var0.z(), var0.name(), var3, var9, var11, var26, var35, var42);
                        FLPVMarkers.tagFaction(var18.id(), var2.getUUID());
                        if (!var0.type().isDanger() && var7 != FLPVMapPlan.Level.NONE) {
                           FLPVMarkers.setPlanScope(var18.id(), FLPVMapPlan.scopeFor(var2));
                        }

                        if (var0.type().isDanger()) {
                           FLPVMarkers.setDangerScope(
                              var18.id(),
                              new FLPVMarkers.DangerScope(FLPVFactionApp.isLeader(var2), FLPVUnits.getUnit(var2.getUUID()), var10, var2.getUUID())
                           );
                        }

                        for (ServerPlayer var20 : var2.server.getPlayerList().getPlayers()) {
                           int var21 = FLPVSquads.getSquadNumber(var20.getUUID());
                           boolean var22 = FLPVTeamLeaderManager.isTeamLeader(var20.getUUID()) || var20.hasPermissions(2);
                           if (FLPVMarkers.isMarkerVisibleTo(var18, FLPVTeams.teamOf(var20), var21, var22, var20.getUUID())
                              && FLPVMarkers.visibleToFaction(var18.id(), var20)
                              && FLPVMapPlan.scopeOk(var18.id(), var20)) {
                              FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var20), new MarkerAddPacket(var18));
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   public static void handle(FLPVAirstrikeRequestPacket var0, Context var1) {
      ServerPlayer var2 = var1.getSender();
      if (var2 != null && FLPVAuthStorage.isAuthenticated(var2.getUUID())) {
         FLPVAirstrike.request(var2, var0.x(), var0.z(), var0.radius());
      }
   }

   public static boolean isVehicleFull(ServerPlayer var0) {
      return MtsVehicleSpawnCompat.isVehicleFull(var0);
   }

   public static void handle(SpawnRequestPacket var0, Context var1) {
      ServerPlayer var2 = var1.getSender();
      if (var2 != null && FLPVAuthStorage.isAuthenticated(var2.getUUID())) {
         request(var2, var0);
      }
   }

   public static void respawnAtBase(ServerPlayer var0) {
      request(var0, new SpawnRequestPacket(true, ' '));
   }

   private static void request(ServerPlayer var0, SpawnRequestPacket var1) {
      FLPVTeam var2 = FLPVTeams.teamOf(var0);
      if (var2.isPlayable()) {
         if (FLPVServerEvents.isPlayerKnocked(var0.getUUID())) {
            if (!var0.isSpectator()) {
               var0.sendSystemMessage(Component.literal("§cСначала нужно истечь кровью или сдаться."));
               return;
            }

            FLPVKnockState.clearStale(var0.getUUID());
         }

         if (FLPVOnboarding.isPending(var0.getUUID())) {
            var0.sendSystemMessage(Component.literal("§e[Вербовщик] §fСначала закончите оформление у вербовщика — он сам отправит вас на базу."));
         } else {
            GameType var3 = var0.gameMode.getGameModeForPlayer();
            if (var0.isAlive() && var3 != GameType.SPECTATOR) {
               var0.sendSystemMessage(Component.literal("§cВозрождение доступно только из экрана респавна."));
            } else if (FLPVKpz.isCuffed(var0.getUUID()) && !var0.hasPermissions(2) && var0.isAlive()) {
               var0.setGameMode(GameType.ADVENTURE);
               var0.sendSystemMessage(Component.literal("§c[КПЗ] §fВы в наручниках: возвращены на место, где вышли из игры."));
            } else {
               long var4 = FLPVServerEvents.getRespawnCooldownEnd(var0.getUUID());
               long var6 = var4 - System.currentTimeMillis();
               if (var6 > 0L) {
                  var0.sendSystemMessage(Component.literal("§cРеспавн заблокирован! Подождите еще " + (var6 / 1000L + 1L) + " сек."));
               } else if (!var1.base() && var1.pointLetter() != 1 && FLPVPoi.pmcOf(var0) != null) {
                  var0.sendSystemMessage(Component.literal("§e[ЧВК] §fБоец ЧВК возрождается только на базе своей ЧВК, на точках сторон нельзя."));
               } else {
                  UUID var8 = FLPVSquads.getLeaderUuid(var0.getUUID());
                  if (var8 == null && !var1.base() && var1.pointLetter() == 1) {
                     var0.sendSystemMessage(Component.literal("§cВы должны состоять в отряде для возрождения!"));
                  } else {
                     if (!var1.base() && var1.pointLetter() != 1) {
                        String var9 = FLPVSupply.pointKey(var1.pointLetter());
                        int var10 = FLPVSupply.get(var9);
                        if (var10 < 150 && !var0.isCreative()) {
                           var0.sendSystemMessage(Component.literal("§cНедостаточно Supplies на точке! Требуется: 150 MS (доступно " + var10 + ")."));
                           return;
                        }
                     }

                     if (var1.base() || var1.pointLetter() != 1) {
                        double[] var13 = var1.base() ? FLPVHomeSpawn.arrival(var0) : null;
                        ServerPacketHandler.Target var15 = var13 != null
                           ? new ServerPacketHandler.Target(var13[0], var13[1], var13[2])
                           : (var1.base() ? baseTarget(var0, var2) : pointTarget(var0, var2, var1.pointLetter()));
                        if (var15 == null) {
                           if (!var1.base() && var1.pointLetter() != 1) {
                              var0.sendSystemMessage(Component.literal("§cНа точке отсутствует Радиорелейная станция!"));
                              return;
                           }

                           BlockPos var11 = var0.serverLevel().getSharedSpawnPos();
                           var15 = new ServerPacketHandler.Target(var11.getX() + 0.5, var11.getY(), var11.getZ() + 0.5);
                           var0.sendSystemMessage(Component.literal("§eПредупреждение: Базовая точка возрождения не настроена. Спавн на спавне мира!"));
                        }

                        if (!var1.base() && var1.pointLetter() != 1) {
                           String var16 = FLPVSupply.pointKey(var1.pointLetter());
                           if (!var0.isCreative()) {
                              FLPVSupply.spend(var16, 150);
                              FLPVNetwork.CHANNEL.send(PacketDistributor.ALL.noArg(), new FLPVSupplySyncPacket(FLPVSupply.snapshot()));
                           }
                        }

                        teleport(var0, var15);
                        var0.setGameMode(GameType.ADVENTURE);
                        var0.setHealth(var0.getMaxHealth());
                        var0.getFoodData().setFoodLevel(20);
                        var0.removeAllEffects();
                        FLPVKits.resetForSpawn(var0);
                        FLPVServerEvents.unknockPlayer(var0);
                        if (!var1.base() || var13 != null) {
                           FLPVServerEvents.protectSpawn(var0.getUUID());
                        }

                        sendSpawnWelcome(var0);
                     } else if (var8.equals(var0.getUUID())) {
                        var0.sendSystemMessage(Component.literal("§cВы являетесь лидером отряда! Нельзя возродиться на самом себе."));
                     } else {
                        ServerPlayer var12 = var0.server.getPlayerList().getPlayer(var8);
                        if (var12 == null || var12.isSpectator() || !var12.isAlive() || var12.isDeadOrDying()) {
                           var0.sendSystemMessage(Component.literal("§cЛидер отряда сейчас мертв или отсутствует!"));
                        } else if (FLPVTeams.teamOf(var12) != var2
                           || FLPVServerEvents.isPlayerKnocked(var12.getUUID())
                           || FLPVKnockState.isKnocked(var12.getUUID())) {
                           var0.sendSystemMessage(Component.literal("§cЛидер отряда выведен из строя (нокнут) или погиб!"));
                        } else if (FLPVKits.isInMenu(var8)) {
                           var0.sendSystemMessage(Component.literal("§cЛидер отряда находится в меню!"));
                        } else if (!FLPVKpz.isCuffed(var8)
                           && !FLPVKpz.isJailed(var8)
                           && !FLPVKpzSafeZone.inZone(var12)
                           && !MtsVehicleSpawnCompat.hasEnemyAboard(var12, var2)) {
                           MtsVehicleSpawnCompat.MountResult var14 = MtsVehicleSpawnCompat.mountInFreeSeat(var0, var12);
                           if (var14 == MtsVehicleSpawnCompat.MountResult.FULL) {
                              var0.sendSystemMessage(Component.literal("§cТранспорт лидера полностью заполнен!"));
                           } else {
                              if (var14 == MtsVehicleSpawnCompat.MountResult.MOUNTED) {
                                 var0.sendSystemMessage(Component.literal("§aВы успешно заспавнились в технике лидера!"));
                              } else {
                                 if (var14 == MtsVehicleSpawnCompat.MountResult.FAILED) {
                                    FLPV.LOGGER
                                       .warn(
                                          "Failed to mount {} in leader {}'s MTS vehicle; spawning next to leader instead",
                                          var0.getGameProfile().getName(),
                                          var12.getGameProfile().getName()
                                       );
                                 }

                                 var0.teleportTo(var12.serverLevel(), var12.getX(), var12.getY() + 1.0, var12.getZ(), var0.getYRot(), var0.getXRot());
                                 var0.sendSystemMessage(Component.literal("§aВы успешно заспавнились на лидере отряда!"));
                              }

                              var0.setGameMode(GameType.ADVENTURE);
                              var0.setHealth(var0.getMaxHealth());
                              var0.getFoodData().setFoodLevel(20);
                              var0.removeAllEffects();
                              FLPVKits.resetForSpawn(var0);
                              FLPVServerEvents.unknockPlayer(var0);
                              FLPVServerEvents.protectSpawn(var0.getUUID());
                              sendSpawnWelcome(var0);
                           }
                        } else {
                           var0.sendSystemMessage(Component.literal("§cНа лидера отряда сейчас нельзя возродиться (он в плену, в КПЗ или в чужой технике)."));
                        }
                     }
                  }
               }
            }
         }
      }
   }

   public static void forceBase(ServerPlayer var0) {
      FLPVTeam var1 = FLPVTeams.teamOf(var0);
      if (var1.isPlayable() && var0.isAlive()) {
         ServerPacketHandler.Target var2 = baseTarget(var0, var1);
         if (var2 == null) {
            BlockPos var3 = var0.serverLevel().getSharedSpawnPos();
            var2 = new ServerPacketHandler.Target(var3.getX() + 0.5, var3.getY(), var3.getZ() + 0.5);
         }

         FLPVKnockState.clearStale(var0.getUUID());
         teleport(var0, var2);
         var0.setGameMode(GameType.ADVENTURE);
         var0.setHealth(var0.getMaxHealth());
         var0.getFoodData().setFoodLevel(20);
         var0.removeAllEffects();
         FLPVKits.resetForSpawn(var0);
         FLPVServerEvents.unknockPlayer(var0);
         FLPV.LOGGER.info("[FLPV] {} taken to the base by force (the respawn request stopped on a check)", var0.getGameProfile().getName());
         sendSpawnWelcome(var0);
      }
   }

   private static ServerPacketHandler.Target baseTarget(ServerPlayer var0, FLPVTeam var1) {
      FLPVBaseRegistry.Base var2 = FLPVBaseRegistry.getAssignedBase(var0.getUUID());
      if (var2 != null && var2.hasSpawn) {
         return new ServerPacketHandler.Target(var2.spawnX, var2.spawnY, var2.spawnZ);
      } else {
         double[] var3 = FLPVPmcZones.spawnOf(var0);
         if (var3 != null) {
            return new ServerPacketHandler.Target(var3[0], var3[1], var3[2]);
         } else if (FLPVPoi.pmcOf(var0) != null) {
            FLPVPmcFaction.noBase(var0, FLPVPoi.pmcOf(var0));
            return null;
         } else {
            return baseTarget(var1);
         }
      }
   }

   private static ServerPacketHandler.Target baseTarget(FLPVTeam var0) {
      FLPVSpawns.SpawnPos var1 = FLPVSpawns.getBaseSpawn(var0.name());
      if (var1 != null) {
         return new ServerPacketHandler.Target(var1.x(), var1.y(), var1.z());
      } else {
         for (MapBase var3 : FLPVBases.all()) {
            if (var0 == FLPVTeam.RED && var3.team() == MapBase.Team.RED || var0 == FLPVTeam.BLUE && var3.team() == MapBase.Team.BLUE) {
               return new ServerPacketHandler.Target(var3.centerX(), var3.centerZ());
            }
         }

         return null;
      }
   }

   private static ServerPacketHandler.Target pointTarget(ServerPlayer var0, FLPVTeam var1, char var2) {
      Optional var3 = FLPVServerPoints.get(var2);
      if (var3.isEmpty()) {
         return null;
      } else {
         CapturePoint var4 = (CapturePoint)var3.get();
         boolean var5 = var1 == FLPVTeam.RED && var4.owner() == CapturePoint.Owner.RED || var1 == FLPVTeam.BLUE && var4.owner() == CapturePoint.Owner.BLUE;
         if (!var5) {
            return null;
         } else {
            FLPVBuild.PlacedStructureState var6 = null;
            double var7 = var4.radius();
            synchronized (FLPVBuild.PLACED) {
               for (FLPVBuild.PlacedStructureState var11 : FLPVBuild.PLACED) {
                  if (var11.structure == FLPVStructures.RADIO && var11.complete()) {
                     double var12 = var4.x() - var11.x;
                     double var14 = var4.z() - var11.z;
                     if (var12 * var12 + var14 * var14 <= var7 * var7) {
                        var6 = var11;
                        break;
                     }
                  }
               }
            }

            if (var6 == null) {
               return null;
            } else {
               FLPVSpawns.SpawnPos var18 = FLPVSpawns.getPointSpawn(var2, var1.name());
               return var18 != null
                  ? new ServerPacketHandler.Target(var18.x(), var18.y(), var18.z())
                  : findSafeRadioSpawn(var0 != null ? var0.serverLevel() : null, var6);
            }
         }
      }
   }

   private static ServerPacketHandler.Target findSafeRadioSpawn(ServerLevel var0, FLPVBuild.PlacedStructureState var1) {
      double[][] var2 = new double[][]{
         {-1.2, 0.5}, {-1.2, 1.5}, {-1.2, -0.8}, {0.0, 1.5}, {0.0, -1.2}, {-2.0, 0.0}, {-2.0, 1.2}, {-2.0, -1.2}, {-2.5, 0.5}, {0.5, 2.2}
      };
      double var3 = Math.toRadians(var1.rotation);
      double var5 = Math.cos(var3);
      double var7 = Math.sin(var3);

      for (double[] var12 : var2) {
         double var13 = var12[0];
         double var15 = var12[1];
         double var17 = var13 * var5 + var15 * var7;
         double var19 = -var13 * var7 + var15 * var5;
         double var21 = var1.x + var17;
         double var23 = var1.z + var19;
         double var25 = var1.y + 0.1;
         if (var0 == null) {
            return new ServerPacketHandler.Target(var21, var25, var23);
         }

         AABB var27 = new AABB(var21 - 0.35, var25, var23 - 0.35, var21 + 0.35, var25 + 1.85, var23 + 0.35);
         if (var0.noCollision(null, var27)) {
            return new ServerPacketHandler.Target(var21, var25, var23);
         }
      }

      double var28 = -1.2 * var5 + 0.5 * var7;
      double var29 = 1.2 * var7 + 0.5 * var5;
      return new ServerPacketHandler.Target(var1.x + var28, var1.y + 0.2, var1.z + var29);
   }

   private static boolean validLinePoints(List<MapLinePoint> var0) {
      for (MapLinePoint var2 : var0) {
         if (!validMapCoord(var2.x()) || !validMapCoord(var2.z())) {
            return false;
         }
      }

      return true;
   }

   private static boolean validMapCoord(double var0) {
      return Double.isFinite(var0) && Math.abs(var0) <= 3.0E7;
   }

   private static void teleport(ServerPlayer var0, ServerPacketHandler.Target var1) {
      ServerLevel var2 = var0.serverLevel();
      double var3 = var1.x;
      double var5 = var1.z;
      double var7;
      if (var1.hasY) {
         var7 = var1.y;
      } else {
         int var9 = (int)Math.floor(var3);
         int var10 = (int)Math.floor(var5);
         var7 = var2.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, var9, var10) + 1;
      }

      FLPVServerEvents.preloadArrival(var2, var3, var5);
      var0.teleportTo(var2, var3, var7, var5, var0.getYRot(), var0.getXRot());
   }

   public static void handle(SquadActionRequestPacket var0, Context var1) {
      ServerPlayer var2 = var1.getSender();
      if (var2 != null && FLPVAuthStorage.isAuthenticated(var2.getUUID())) {
         if (!FLPVServerEvents.isPlayerKnocked(var2.getUUID())) {
            FLPVTeam var3 = FLPVTeams.teamOf(var2);
            if (var3.isPlayable()) {
               if (var0.action() == SquadActionRequestPacket.Action.CREATE) {
                  FLPVSquads.create(var2, var0.targetName());
               } else if (var0.action() == SquadActionRequestPacket.Action.JOIN) {
                  FLPVSquads.join(var2, var0.targetName());
               } else if (var0.action() == SquadActionRequestPacket.Action.LEAVE) {
                  FLPVSquads.leave(var2);
               } else if (var0.action() == SquadActionRequestPacket.Action.CLOSE) {
                  FLPVSquads.close(var2);
               } else if (var0.action() == SquadActionRequestPacket.Action.KICK) {
                  FLPVSquads.kick(var2, var0.targetName());
               } else if (var0.action() == SquadActionRequestPacket.Action.TRANSFER) {
                  FLPVSquads.transferLeadership(var2, var0.targetName());
               } else if (var0.action() == SquadActionRequestPacket.Action.RENAME) {
                  FLPVSquads.rename(var2, var0.targetName());
               }

               ServerNetworkHelper.sendSquadsToAll(var2.server);
            }
         }
      }
   }

   public static void handle(TeamLeaderCandidatePacket var0, Context var1) {
      ServerPlayer var2 = var1.getSender();
      if (var2 != null && FLPVAuthStorage.isAuthenticated(var2.getUUID())) {
         FLPVTeamLeaderManager.handleCandidate(var2, var0.optIn());
      }
   }

   public static void handle(TeamSelectRequestPacket var0, Context var1) {
      ServerPlayer var2 = var1.getSender();
      if (var2 != null && FLPVAuthStorage.isAuthenticated(var2.getUUID())) {
         if (var0.team() == FLPVTeam.NONE) {
            FLPVRecruiterSessions.onSkip(var2);
         } else if (!FLPVPmcFaction.join(var2, var0.pmc())) {
            if (!var2.hasPermissions(2) && !FLPVRecruiterSessions.inSession(var2) && FLPVPoi.nearest(var2, FLPVPoi.Kind.RECRUITER) != null) {
               var2.sendSystemMessage(Component.literal("§e[Вербовщик] §fСторону выбирают у меня. Подойди и нажми на меня."));
               FLPVRecruiterVoice.say(var2, "8_3");
               ServerNetworkHelper.sendTeamTo(var2);
            } else if (!var2.hasPermissions(2) && var0.team().isPlayable() && FLPVTeams.canChangeTeam(var2) && FLPVSideBalance.closed(var0.team())) {
               var2.sendSystemMessage(Component.literal("§c[Вербовщик] §f" + FLPVSideBalance.closedText(var0.team())));
               FLPVRecruiterVoice.say(var2, "8_4");
               ServerNetworkHelper.sendTeamTo(var2);
               FLPVSideBalance.sendCounts(var2);
               if (FLPVRecruiterSessions.inSession(var2)) {
                  FLPVRecruiterSessions.onSkip(var2);
               }
            } else {
               if (FLPVTeams.canChangeTeam(var2) && var0.team().isPlayable()) {
                  boolean var3 = FLPVRecruiterSessions.inSession(var2);
                  FLPVRecruiterSessions.onTeamChosen(var2.getUUID());
                  FLPVTeams.setTeam(var2, var0.team());
                  FLPVTeamLeaderManager.onPlayerTeamAssigned(var2, var0.team());
                  if (var3) {
                     FLPVOnboarding.markPending(var2);
                     if (var2.isSpectator()) {
                        var2.setGameMode(GameType.ADVENTURE);
                     }
                  } else if (var2.gameMode.getGameModeForPlayer() != GameType.CREATIVE) {
                     var2.setGameMode(GameType.SPECTATOR);
                     FLPVSpawns.SpawnPos var4 = FLPVSpawns.getBaseSpawn(var0.team().name());
                     if (var4 != null) {
                        var2.teleportTo(var2.serverLevel(), var4.x(), var4.y() + 3.0, var4.z(), var2.getYRot(), var2.getXRot());
                        FLPVServerEvents.lockSpectator(var2.getUUID(), var4.x(), var4.y() + 3.0, var4.z());
                     }
                  }

                  ServerNetworkHelper.sendTeamsToAll(var2.server);
                  ServerNetworkHelper.sendUniformsToAll(var2.server);
                  ServerNetworkHelper.sendSquadTo(var2);
                  ServerNetworkHelper.sendMarkersAndLinesTo(var2);
               } else {
                  ServerNetworkHelper.sendTeamTo(var2);
               }
            }
         }
      }
   }

   private static synchronized Set<String> getAllowedJarHashes() {
      if (!hashesLoadedFromFile) {
         hashesLoadedFromFile = true;

         try {
            File var0 = new File(FMLPaths.CONFIGDIR.get().toFile(), "flpv");
            if (!var0.exists()) {
               var0.mkdirs();
            }

            File var1 = new File(var0, "allowed_hashes.txt");
            if (!var1.exists()) {
               try (FileWriter var2 = new FileWriter(var1)) {
                  var2.write("# Put allowed client jar SHA-256 hashes here, one per line\n");

                  for (String var4 : allowedJarHashes) {
                     var2.write(var4 + "\n");
                  }
               }
            } else {
               String var11;
               try (BufferedReader var10 = new BufferedReader(new FileReader(var1))) {
                  while ((var11 = var10.readLine()) != null) {
                     var11 = var11.trim().toLowerCase();
                     if (!var11.isEmpty() && !var11.startsWith("#")) {
                        allowedJarHashes.add(var11);
                     }
                  }
               }
            }
         } catch (Exception var9) {
            var9.printStackTrace();
         }
      }

      return allowedJarHashes;
   }

   public static void registerRequest(UUID var0, ServerPlayer var1, ServerPlayer var2) {
      registerRequest(var0, var1, var2 != null ? var2.getGameProfile().getName() : "Console");
   }

   public static void registerRequest(UUID var0, ServerPlayer var1, String var2) {
      purgeExpiredScreenshotState();
      pendingScreenshotRequests.put(
         var0,
         new ServerPacketHandler.ScreenshotRequest(var1.getUUID(), var1.getGameProfile().getName(), var2 != null ? var2 : "Console", System.currentTimeMillis())
      );
   }

   public static void handle(ScreenshotChunkPacket var0, Context var1) {
      var1.enqueueWork(
         () -> {
            UUID var2 = var0.getTransactionId();
            int var3 = var0.getChunkIndex();
            int var4 = var0.getTotalChunks();
            byte[] var5 = var0.getData();
            ServerPlayer var6 = var1.getSender();
            if (var6 != null && FLPVAuthStorage.isAuthenticated(var6.getUUID())) {
               purgeExpiredScreenshotState();
               ServerPacketHandler.ScreenshotRequest var7 = pendingScreenshotRequests.get(var2);
               if (var7 == null || !var7.targetId().equals(var6.getUUID())) {
                  FLPV.LOGGER.warn("[ScreenshotMod] Rejected unsolicited screenshot chunk from {}", var6.getGameProfile().getName());
                  FLPVSuspicion.report(var6, "пакеты", "скриншот: чужой пакет", "");
               } else if (System.currentTimeMillis() - var7.createdAtMs() > 12000L) {
                  pendingScreenshotRequests.remove(var2);
                  pendingScreenshotChunks.remove(var2);
               } else if (var3 >= 0 && var4 > 0 && var4 <= 512 && var3 < var4 && var5 != null && var5.length > 0 && var5.length <= 16384) {
                  Map var8 = pendingScreenshotChunks.computeIfAbsent(var2, var0xx -> new ConcurrentHashMap<>());
                  var8.put(var3, var5);
                  if (var8.size() == var4) {
                     pendingScreenshotChunks.remove(var2);
                     pendingScreenshotRequests.remove(var2);
                     int var9 = 0;

                     for (int var10 = 0; var10 < var4; var10++) {
                        byte[] var11 = (byte[])var8.get(var10);
                        if (var11 != null) {
                           var9 += var11.length;
                        }
                     }

                     if (var9 <= 0 || var9 > 8388608) {
                        FLPV.LOGGER.warn("[ScreenshotMod] Rejected oversized screenshot payload from {}", var6.getGameProfile().getName());
                        FLPVSuspicion.report(var6, "пакеты", "скриншот: слишком большой", "");
                        return;
                     }

                     byte[] var31 = new byte[var9];
                     int var32 = 0;

                     for (int var12 = 0; var12 < var4; var12++) {
                        byte[] var13 = (byte[])var8.get(var12);
                        if (var13 != null) {
                           System.arraycopy(var13, 0, var31, var32, var13.length);
                           var32 += var13.length;
                        }
                     }

                     String var33 = var7.targetName();
                     boolean var34 = false;
                     String var14 = "";
                     byte[] var15 = null;
                     String var16 = "";
                     String var17 = "";
                     if (var31.length < 96) {
                        var14 = "Payload too small (less than 96-byte header)";
                     } else {
                        byte[] var18 = new byte[32];
                        byte[] var19 = new byte[32];
                        byte[] var20 = new byte[32];
                        var15 = new byte[var31.length - 96];
                        System.arraycopy(var31, 0, var18, 0, 32);
                        System.arraycopy(var31, 32, var19, 0, 32);
                        System.arraycopy(var31, 64, var20, 0, 32);
                        System.arraycopy(var31, 96, var15, 0, var15.length);
                        var16 = bytesToHex(var19);
                        var17 = bytesToHex(var20);
                        if (!var16.equalsIgnoreCase("44f224e9ba6bea4de6aff11f0239f4ea99471286cc95b7cfe155408d04978d78")) {
                           var14 = "DLL Hash Mismatch! Expected: 44f224e9ba6bea4de6aff11f0239f4ea99471286cc95b7cfe155408d04978d78, Got: " + var16;
                        } else if (!getAllowedJarHashes().contains(var17.toLowerCase())) {
                           var14 = "Jar Hash Mismatch! Got: " + var17;
                        } else if (System.currentTimeMillis() - var7.createdAtMs() > 12000L) {
                           var14 = "Screenshot timeout! Response took " + (System.currentTimeMillis() - var7.createdAtMs()) + "ms (max 12000ms allowed)";
                        } else {
                           try {
                              byte[] var21 = var2.toString().getBytes(StandardCharsets.UTF_8);
                              byte[] var22 = "FLPV_SCREENSHOT_SECRET_SALT_2026_#".getBytes(StandardCharsets.UTF_8);
                              MessageDigest var23 = MessageDigest.getInstance("SHA-256");
                              var23.update(var15);
                              var23.update(var21);
                              var23.update(var19);
                              var23.update(var22);
                              byte[] var24 = var23.digest();
                              if (Arrays.equals(var18, var24)) {
                                 var34 = true;
                              } else {
                                 var14 = "HMAC signature mismatch! The image or execution payload was tampered with.";
                              }
                           } catch (Exception var30) {
                              var14 = "Error during HMAC verification: " + var30.getMessage();
                           }
                        }
                     }

                     boolean var35 = var34;
                     String var36 = var14;
                     byte[] var37 = var15 != null ? var15 : var31;
                     String var38 = var16;
                     String var39 = var17;
                     long var40 = System.currentTimeMillis();
                     CompletableFuture.runAsync(
                        () -> {
                           try {
                              File var8x = new File("screenshotmod-captured");
                              if (!var8x.exists()) {
                                 var8x.mkdirs();
                              }

                              File var9x = new File(var8x, var33.replaceAll("[^A-Za-z0-9_.-]", "_") + "__" + var40 + ".png");

                              try (FileOutputStream var10x = new FileOutputStream(var9x)) {
                                 var10x.write(var37);
                              }

                              FLPV.LOGGER.info("[ScreenshotMod] Screenshot of " + var33 + " saved locally to " + var9x.getPath());
                              FLPV.LOGGER
                                 .info(
                                    "[ScreenshotMod] Details for "
                                       + var33
                                       + " -> Verified: "
                                       + var35
                                       + ", Jar Hash: "
                                       + var39
                                       + ", DLL Hash: "
                                       + var38
                                       + (var35 ? "" : ", Mismatch Reason: " + var36)
                                 );
                           } catch (Exception var15x) {
                              FLPV.LOGGER.error("[ScreenshotMod] Failed to save screenshot locally: ", var15x);
                           }
                        }
                     );
                     MinecraftServer var25 = var6.getServer();
                     if (var25 != null) {
                        ServerPlayer var26 = var25.getPlayerList().getPlayerByName(var7.adminName());
                        if (var26 != null) {
                           String var27 = var35
                              ? "§a[ScreenshotMod] Скриншот игрока " + var33 + " успешно получен и верифицирован. "
                              : "§c[ScreenshotMod] ВНИМАНИЕ! Скриншот игрока " + var33 + " НЕ ПРОШЕЛ ВЕРИФИКАЦИЮ (" + var36 + "). ";
                           MutableComponent var28 = Component.literal(var27);
                           MutableComponent var29 = Component.literal("§e§n[Открыть GUI]");
                           var29.withStyle(var0xx -> var0xx.withClickEvent(new ClickEvent(Action.RUN_COMMAND, "/screenshot gui")));
                           var28.append(var29);
                           var26.sendSystemMessage(var28);
                        } else {
                           FLPV.LOGGER.info("[ScreenshotMod] Screenshot of " + var33 + " captured by " + var7.adminName() + ", Verified: " + var35);
                        }
                     }
                  }
               } else {
                  pendingScreenshotRequests.remove(var2);
                  pendingScreenshotChunks.remove(var2);
                  FLPV.LOGGER.warn("[ScreenshotMod] Rejected malformed screenshot chunk from {}", var6.getGameProfile().getName());
                  FLPVSuspicion.report(var6, "пакеты", "скриншот: битый пакет", "");
               }
            }
         }
      );
   }

   private static void purgeExpiredScreenshotState() {
      long var0 = System.currentTimeMillis();

      for (Entry var3 : pendingScreenshotRequests.entrySet()) {
         if (var0 - ((ServerPacketHandler.ScreenshotRequest)var3.getValue()).createdAtMs() > 12000L) {
            UUID var4 = (UUID)var3.getKey();
            pendingScreenshotRequests.remove(var4);
            pendingScreenshotChunks.remove(var4);
         }
      }
   }

   private static String bytesToHex(byte[] var0) {
      StringBuilder var1 = new StringBuilder();

      for (byte var5 : var0) {
         var1.append(String.format("%02x", var5));
      }

      return var1.toString();
   }

   public static void handle(RequestScreenshotListPacket var0, Context var1) {
      var1.enqueueWork(() -> {
         ServerPlayer var1x = var1.getSender();
         if (var1x != null && var1x.hasPermissions(2) && FLPVAuthStorage.isAuthenticated(var1x.getUUID())) {
            sendScreenshotListToPlayer(var1x);
         }
      });
   }

   public static void sendScreenshotListToPlayer(ServerPlayer var0) {
      File var1 = new File("screenshotmod-captured");
      ArrayList var2 = new ArrayList();
      if (var1.exists() && var1.isDirectory()) {
         File[] var3 = var1.listFiles((var0x, var1x) -> var1x.endsWith(".png") && var1x.contains("__"));
         if (var3 != null) {
            Arrays.sort(var3, (var0x, var1x) -> Long.compare(var1x.lastModified(), var0x.lastModified()));
            SimpleDateFormat var4 = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

            for (File var8 : var3) {
               try {
                  String var9 = var8.getName();
                  int var10 = var9.lastIndexOf("__");
                  if (var10 != -1) {
                     String var11 = var9.substring(0, var10);
                     String var12 = var9.substring(var10 + 2).replace(".png", "");
                     long var13 = Long.parseLong(var12);
                     String var15 = var4.format(new Date(var13));
                     long var16 = var8.length();
                     var2.add(new ScreenshotListPacket.Entry(var9, var11, var15, var16));
                  }
               } catch (Exception var18) {
                  FLPV.LOGGER.error("[ScreenshotMod] Failed to parse screenshot file name: " + var8.getName(), var18);
                  var2.add(new ScreenshotListPacket.Entry(var8.getName(), "Unknown", "Unknown", var8.length()));
               }
            }
         }
      }

      ScreenshotListPacket var19 = new ScreenshotListPacket(var2);
      FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var0), var19);
   }

   public static void handle(RequestCapturedDataPacket var0, Context var1) {
      var1.enqueueWork(() -> {
         ServerPlayer var2 = var1.getSender();
         if (var2 != null && var2.hasPermissions(2) && FLPVAuthStorage.isAuthenticated(var2.getUUID())) {
            String var3 = var0.getFilename();
            if (var3.contains("/") || var3.contains("\\") || var3.contains("..")) {
               FLPV.LOGGER.warn("[ScreenshotMod] Blocked path traversal attempt by: " + var2.getName().getString());
               return;
            }

            CompletableFuture.runAsync(() -> {
               try {
                  File var2x = new File("screenshotmod-captured", var3);
                  if (var2x.exists() && var2x.isFile()) {
                     byte[] var3x = new byte[(int)var2x.length()];

                     try (FileInputStream var4 = new FileInputStream(var2x)) {
                        var4.read(var3x);
                     }

                     short var14 = 16384;
                     int var5 = (var3x.length + var14 - 1) / var14;

                     for (int var6 = 0; var6 < var5; var6++) {
                        int var7 = var6 * var14;
                        int var8 = Math.min(var14, var3x.length - var7);
                        byte[] var9 = new byte[var8];
                        System.arraycopy(var3x, var7, var9, 0, var8);
                        AdminScreenshotChunkPacket var10 = new AdminScreenshotChunkPacket(var3, var6, var5, var9);
                        FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var2), var10);
                        Thread.sleep(15L);
                     }
                  } else {
                     FLPV.LOGGER.warn("[ScreenshotMod] Requested file not found: " + var3);
                  }
               } catch (Exception var13) {
                  FLPV.LOGGER.error("[ScreenshotMod] Error sending captured screenshot to admin: ", var13);
               }
            });
         }
      });
   }

   public static void handle(AdminRequestScreenshotPacket var0, Context var1) {
      var1.enqueueWork(() -> {
         ServerPlayer var2 = var1.getSender();
         if (var2 != null && var2.hasPermissions(2) && FLPVAuthStorage.isAuthenticated(var2.getUUID())) {
            String var3 = var0.getTargetPlayerName();
            MinecraftServer var4 = var2.getServer();
            if (var4 != null) {
               ServerPlayer var5 = var4.getPlayerList().getPlayerByName(var3);
               if (var5 != null) {
                  UUID var6 = UUID.randomUUID();
                  registerRequest(var6, var5, var2);
                  var2.sendSystemMessage(Component.literal("§e[ScreenshotMod] Запрос скриншота игрока " + var3 + "..."));
                  RequestScreenshotPacket var7 = new RequestScreenshotPacket(var6, var2.getName().getString());
                  FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var5), var7);
               } else {
                  var2.sendSystemMessage(Component.literal("§c[ScreenshotMod] Игрок " + var3 + " не в сети."));
               }
            }
         }
      });
   }

   public static void handle(DeleteScreenshotPacket var0, Context var1) {
      var1.enqueueWork(() -> {
         ServerPlayer var2 = var1.getSender();
         if (var2 != null && var2.hasPermissions(2) && FLPVAuthStorage.isAuthenticated(var2.getUUID())) {
            String var3 = var0.getFilename();
            if (var3.contains("/") || var3.contains("\\") || var3.contains("..")) {
               FLPV.LOGGER.warn("[ScreenshotMod] Blocked delete path traversal attempt by: " + var2.getName().getString());
               return;
            }

            File var4 = new File("screenshotmod-captured", var3);
            if (var4.exists() && var4.isFile()) {
               boolean var5 = var4.delete();
               if (var5) {
                  FLPV.LOGGER.info("[ScreenshotMod] Admin " + var2.getName().getString() + " deleted screenshot " + var3);
                  var2.sendSystemMessage(Component.literal("§a[ScreenshotMod] Скриншот успешно удален."));
                  sendScreenshotListToPlayer(var2);
               } else {
                  var2.sendSystemMessage(Component.literal("§c[ScreenshotMod] Не удалось удалить скриншот."));
               }
            } else {
               var2.sendSystemMessage(Component.literal("§c[ScreenshotMod] Файл не найден."));
            }
         }
      });
   }

   public static void handle(ReviveCompletePacket var0, Context var1) {
      var1.enqueueWork(() -> {
         ServerPlayer var2 = var1.getSender();
         if (var2 != null && FLPVAuthStorage.isAuthenticated(var2.getUUID())) {
            FLPVServerEvents.handlePlayerRevive(var2, var0.targetUuid());
         }
      });
      var1.setPacketHandled(true);
   }

   public static void handle(ReviveStatePacket var0, Context var1) {
      var1.enqueueWork(() -> {
         ServerPlayer var2 = var1.getSender();
         if (var2 != null && FLPVAuthStorage.isAuthenticated(var2.getUUID())) {
            FLPVServerEvents.handleReviveStateChange(var2, var0.targetUuid(), var0.active());
         }
      });
      var1.setPacketHandled(true);
   }

   private static void sendSpawnWelcome(ServerPlayer var0) {
      FLPVServerEvents.RESPAWN_COOLDOWN_ENDS.remove(var0.getUUID());
      int var1 = 0;
      FLPVStats.PlayerStats var2 = FLPVStats.allStats().get(var0.getUUID());
      if (var2 != null) {
         var1 = var2.deaths;
      }

      if (var1 == 0) {
         var0.sendSystemMessage(Component.literal("§aДОБРО ПОЖАЛОВАТЬ!"));
         var0.connection.send(new ClientboundSetTitleTextPacket(Component.literal("")));
         var0.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal("§aДОБРО ПОЖАЛОВАТЬ!")));
      } else {
         var0.sendSystemMessage(Component.literal("§aС ВОЗВРАЩЕНИЕМ!"));
         var0.connection.send(new ClientboundSetTitleTextPacket(Component.literal("")));
         var0.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal("§aС ВОЗВРАЩЕНИЕМ!")));
         var0.level().playSound(null, var0.getX(), var0.getY(), var0.getZ(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 1.0F, 1.0F);
      }
   }

   public static void handle(FLPVPlacePingPacket var0, Context var1) {
      ServerPlayer var2 = var1.getSender();
      if (var2 != null && FLPVAuthStorage.isAuthenticated(var2.getUUID())) {
         boolean var3 = var0.map();
         if (var3 ? canUseHands(var2) && !FLPVMarkers.isBanned(var2.getGameProfile().getName()) : OpticItem.isLookingThroughBinoculars(var2)) {
            long var4 = System.currentTimeMillis();
            ServerPacketHandler.ServerPlayerPingState var6 = playerPingStates.computeIfAbsent(
               var2.getUUID(), var0x -> new ServerPacketHandler.ServerPlayerPingState()
            );
            if (var4 >= var6.cooldownEndTime) {
               if (var4 - var6.lastPingTime > 20000L) {
                  var6.count = 0;
               }

               FLPVTeam var7 = FLPVTeams.teamOf(var2);
               if (var7 != FLPVTeam.NONE && var7.isPlayable()) {
                  double var8 = var0.x();
                  double var10 = var3 ? Double.NaN : var0.y();
                  double var12 = var0.z();
                  if (validMapCoord(var8) && validMapCoord(var12) && (var3 || validMapCoord(var10) && !(var2.distanceToSqr(var8, var10, var12) > 65536.0))) {
                     String var14 = var2.getGameProfile().getName();
                     boolean var15 = var3 && (FLPVFactionApp.isLeader(var2) || FLPVFriendlyFire.factionOf(var2.getUUID()).startsWith("pmc:"));
                     double var16 = 22500.0;

                     for (ServerPlayer var19 : var2.server.getPlayerList().getPlayers()) {
                        if (FLPVTeams.teamOf(var19) == var7
                           && !FLPVFriendlyFire.mapSeparated(var2.getUUID(), var19.getUUID())
                           && (var3 ? var15 || ofHisOwn(var2, var19) : var19.distanceToSqr(var8, var10, var12) <= var16)) {
                           FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var19), new FLPVBroadcastPingPacket(var8, var10, var12, var14, var3));
                        }
                     }

                     var6.lastPingTime = var4;
                     var6.count++;
                     if (var6.count >= 3) {
                        var6.cooldownEndTime = var4 + 20000L;
                        var6.count = 0;
                     }
                  }
               }
            }
         }
      }
   }

   private static boolean ofHisOwn(ServerPlayer var0, ServerPlayer var1) {
      if (var0 == var1) {
         return true;
      } else {
         FLPVRanks.Subdivision var2 = FLPVUnits.getUnit(var0.getUUID());
         if (var2 != null && var2 != FLPVRanks.Subdivision.NONE) {
            return FLPVUnits.getUnit(var1.getUUID()) == var2;
         } else {
            int var3 = FLPVSquads.getSquadNumber(var0.getUUID());
            return var3 > 0 && FLPVSquads.getSquadNumber(var1.getUUID()) == var3;
         }
      }
   }

   public static boolean canUseHands(ServerPlayer var0) {
      return var0 != null
         && FLPVAuthStorage.isAuthenticated(var0.getUUID())
         && var0.isAlive()
         && !var0.isSpectator()
         && !FLPVKnockState.isKnocked(var0.getUUID())
         && !FLPVKpz.isCuffed(var0.getUUID())
         && !FLPVKpz.isJailed(var0.getUUID());
   }

   public static void handle(MortarActionPacket var0, Context var1) {
      ServerPlayer var2 = var1.getSender();
      if (canUseHands(var2)) {
         switch (var0.action()) {
            case DEPLOY_START:
            case DEPLOY_FINISH:
               double var18 = var0.x();
               double var19 = var0.y();
               double var22 = var0.z();
               float var24 = var0.yaw();
               if (var2.distanceToSqr(var18, var19, var22) > 36.0) {
                  var18 = var2.getX() + var2.getLookAngle().x * 2.0;
                  var19 = var2.getY();
                  var22 = var2.getZ() + var2.getLookAngle().z * 2.0;
               }

               ItemStack var10 = ItemStack.EMPTY;
               if (isMortarItem(var2.getMainHandItem())) {
                  var10 = var2.getMainHandItem();
               } else if (isMortarItem(var2.getOffhandItem())) {
                  var10 = var2.getOffhandItem();
               } else {
                  for (int var25 = 0; var25 < var2.getInventory().getContainerSize(); var25++) {
                     ItemStack var12 = var2.getInventory().getItem(var25);
                     if (isMortarItem(var12)) {
                        var10 = var12;
                        break;
                     }
                  }
               }

               if (!var10.isEmpty() || var2.isCreative()) {
                  MtsVehicleSpawnCompat.SpawnResult var26 = MtsVehicleSpawnCompat.spawnMortar(var2, var18, var19, var22, var24);
                  if (var26.success()) {
                     if (!var2.isCreative() && !var10.isEmpty()) {
                        var10.shrink(1);
                     }

                     var2.sendSystemMessage(Component.literal("§aМиномёт 2Б14 успешно установлен!"));
                  } else {
                     var2.sendSystemMessage(Component.literal("§c" + var26.message()));
                  }
               }
               break;
            case PACK_START:
               PACK_SESSIONS.put(var2.getUUID(), new ServerPacketHandler.MortarPackSession(System.currentTimeMillis(), var0.vehicleUuid()));
               break;
            case PACK_FINISH:
               ServerPacketHandler.MortarPackSession var3 = PACK_SESSIONS.remove(var2.getUUID());
               if (var3 != null && System.currentTimeMillis() - var3.startTime() >= 4500L) {
                  try {
                     WrapperWorld var4 = WrapperWorld.getWrapperFor(var2.level());
                     EntityVehicleF_Physics var5 = null;

                     for (EntityVehicleF_Physics var7 : var4.getEntitiesOfType(EntityVehicleF_Physics.class)) {
                        boolean var8 = var7.definition != null
                           && ((JSONVehicle)var7.definition).systemName != null
                           && ((JSONVehicle)var7.definition).systemName.contains("2b14");
                        if (var8) {
                           double var9 = var7.position.x - var2.getX();
                           double var11 = var7.position.y - var2.getY();
                           double var13 = var7.position.z - var2.getZ();
                           double var15 = var9 * var9 + var11 * var11 + var13 * var13;
                           if (var3.vehicleUuid() != null && var3.vehicleUuid().equals(var7.uniqueUUID)) {
                              if (var15 <= 64.0) {
                                 var5 = var7;
                              }
                              break;
                           }

                           if (var15 <= 25.0) {
                              var5 = var7;
                              break;
                           }
                        }
                     }

                     FLPVTeam var20 = var5 == null ? null : FLPVServerEvents.VEHICLE_TEAMS.get(var5.uniqueUUID);
                     if (var5 != null && var20 != null && var20.isPlayable() && var20 != FLPVTeams.teamOf(var2) && !var2.hasPermissions(2)) {
                        var2.sendSystemMessage(Component.literal("§cЭто миномёт противника: свернуть его нельзя."));
                        var5 = null;
                     }

                     if (var5 != null) {
                        VehicleLifecycle.removeWreck(var5);
                        Item var21 = (Item)ForgeRegistries.ITEMS.getValue(new ResourceLocation("mts:qmp_s.2b14"));
                        if (var21 != null && var21 != Items.AIR) {
                           ItemStack var23 = new ItemStack(var21, 1);
                           if (!var2.getInventory().add(var23)) {
                              var2.drop(var23, false);
                           }
                        }
                     }
                  } catch (Throwable var17) {
                     var17.printStackTrace();
                  }
               }
               break;
            case CANCEL:
               DEPLOY_SESSIONS.remove(var2.getUUID());
               PACK_SESSIONS.remove(var2.getUUID());
         }
      }
   }

   private static boolean isMortarItem(ItemStack var0) {
      if (var0.isEmpty()) {
         return false;
      } else {
         ResourceLocation var1 = ForgeRegistries.ITEMS.getKey(var0.getItem());
         return var1 != null && ("mts:qmp_s.2b14".equals(var1.toString()) || var1.getPath().contains("2b14"));
      }
   }

   public static void handle(OpenReforgerInventoryPacket var0, Context var1) {
      ServerPlayer var2 = var1.getSender();
      if (var0.corpseEntityId() <= -10) {
         if (canUseHands(var2)) {
            FLPVCorpseFast.loot(var2, -10 - var0.corpseEntityId());
         }
      } else {
         openInventory(var2, var0.corpseEntityId());
      }
   }

   public static void openInventory(ServerPlayer var0, int var1) {
      if (canUseHands(var0)) {
         Entity var2 = null;
         if (!var0.isSpectator() && var0.isAlive()) {
            if (var1 >= 0) {
               var2 = var0.level().getEntity(var1);
               if (var2 != null && (var2 instanceof Player || var0.distanceToSqr(var2) > 36.0)) {
                  var2 = null;
               }
            }

            if (var2 == null) {
               var2 = findNearestCorpseOnServer(var0, 2.0);
            }

            Container var3 = null;
            if (var2 != null) {
               if (var2 instanceof RagdollEntity var4) {
                  var3 = var4.getCorpseInventory();
               } else if (var2 instanceof CorpseEntity var5) {
                  var3 = var5.getInventory();
               } else if (var2.getClass().getSimpleName().toLowerCase(Locale.ROOT).contains("corpse")) {
                  try {
                     Method var6 = var2.getClass().getMethod("getInventory");
                     if (var6.invoke(var2) instanceof Container var8) {
                        var3 = var8;
                     }
                  } catch (Throwable var10) {
                  }
               }
            }

            String var11 = null;
            if (var3 == null) {
               FLPVDeadPlayerLootManager.DeadLoot var12 = FLPVDeadPlayerLootManager.getNearestLoot(var0.position(), 2.0);
               if (var12 != null) {
                  var3 = var12.container;
                  var11 = "Труп: " + var12.playerName;
               }
            }

            Entity var13 = var2;
            Container var14 = var3;
            int var15 = var14 != null ? var14.getContainerSize() : 54;
            if (var11 == null) {
               var11 = var13 != null ? var13.getDisplayName().getString() : "Инвентарь";
            }

            String var16 = var11 != null && !var11.isBlank() ? var11 : "Инвентарь";
            int var9 = var13 != null ? var13.getId() : (var14 != null ? -2 : -1);
            NetworkHooks.openScreen(
               var0,
               new SimpleMenuProvider((var2x, var3x, var4x) -> new ReforgerInventoryMenu(var2x, var3x, var14, var13), Component.literal(var16)),
               var3x -> {
                  var3x.writeInt(var9);
                  var3x.writeInt(var15);
                  var3x.writeUtf(var16);
               }
            );
         }
      }
   }

   private static Entity findNearestCorpseOnServer(ServerPlayer var0, double var1) {
      if (var0 != null && var0.level() != null) {
         AABB var3 = var0.getBoundingBox().inflate(var1);
         double var4 = var1 * var1;
         Entity var6 = null;

         for (Entity var8 : var0.level().getEntities(var0, var3, var0x -> {
            if (var0x == null) {
               return false;
            } else if (var0x instanceof RagdollEntity var2) {
               return var2.isCorpse();
            } else {
               String var1x = var0x.getClass().getName().toLowerCase(Locale.ROOT);
               return var1x.contains("corpse");
            }
         })) {
            double var9 = var0.distanceToSqr(var8);
            if (var9 <= var4) {
               var4 = var9;
               var6 = var8;
            }
         }

         return var6;
      } else {
         return null;
      }
   }

   public static void handle(VicinityActionPacket var0, Context var1) {
      ServerPlayer var2 = var1.getSender();
      if (canUseHands(var2)) {
         switch (var0.action()) {
            case TAKE_GROUND_ITEM:
               if (var2.level().getEntity(var0.entityId()) instanceof ItemEntity var20
                  && var20.isAlive()
                  && !var20.hasPickUpDelay()
                  && var2.isAlive()
                  && !var2.isSpectator()) {
                  Vec3 var23 = var2.getEyePosition();
                  Vec3 var28 = var20.position().add(0.0, 0.15, 0.0);
                  BlockHitResult var32 = var2.level().clip(new ClipContext(var23, var28, Block.COLLIDER, Fluid.NONE, var2));
                  boolean var34 = var32.getType() == Type.MISS || var32.getLocation().distanceToSqr(var28) < 0.6400000000000001;
                  if (var34 && var2.distanceToSqr(var20) <= 49.0) {
                     ItemStack var36 = var20.getItem();
                     if (!var36.isEmpty() && FLPVBackpackRules.mayTakeIntoInventory(var2, var36)) {
                        ItemStack var37 = var36.copy();
                        if (var2.containerMenu instanceof ReforgerInventoryMenu var11 && var11.hasBackpackEquipped()) {
                           ItemStack var38 = ReforgerInventoryMenu.getEquippedBackpackStack(var2);
                           LazyOptional var13 = var38.getCapability(ForgeCapabilities.ITEM_HANDLER);
                           if (var13.isPresent()) {
                              var37 = FLPVBackpackRules.insert(var2, (IItemHandler)var13.resolve().get(), var37);
                           }
                        }

                        if (!var37.isEmpty()) {
                           FLPVCarryLimits.add(var2, var37);
                        }

                        if (var37.isEmpty()) {
                           var20.discard();
                        } else {
                           var20.setItem(var37);
                        }
                     }
                  }
               }
               break;
            case DROP_ITEM:
               int var15 = var0.slotFrom();
               int var19 = var0.count() <= 0 ? 1 : var0.count();
               if (var2.containerMenu instanceof ReforgerInventoryMenu var22) {
                  if (var15 >= 0 && var15 < var22.slots.size()) {
                     Slot var26 = var22.getSlot(var15);
                     if (var26.hasItem() && var26.mayPickup(var2)) {
                        ItemStack var30 = var26.remove(var19);
                        if (!var30.isEmpty()) {
                           var2.drop(var30, true);
                           var22.broadcastChanges();
                        }
                     }
                  }
               } else if (var15 >= 0 && var15 < var2.getInventory().getContainerSize()) {
                  ItemStack var27 = var2.getInventory().getItem(var15);
                  if (!var27.isEmpty()) {
                     ItemStack var31 = var2.getInventory().removeItem(var15, var19);
                     if (!var31.isEmpty()) {
                        var2.drop(var31, true);
                     }
                  }
               }
               break;
            case EQUIP_QUICK_SLOT:
               int var14 = var0.slotFrom();
               int var18 = var0.slotTo();
               if (var18 >= 0 && var18 < 9 && var14 >= 9 && var14 < var2.getInventory().getContainerSize()) {
                  ItemStack var21 = var2.getInventory().getItem(var14);
                  ItemStack var24 = var2.getInventory().getItem(var18);
                  if (var14 >= 36 && var14 <= 39 && !var24.isEmpty()) {
                     EquipmentSlot var29 = LivingEntity.getEquipmentSlotForItem(var24);
                     if (var29.getType() != net.minecraft.world.entity.EquipmentSlot.Type.ARMOR || var29.getIndex() != var14 - 36) {
                        return;
                     }
                  }

                  var2.getInventory().setItem(var18, var21);
                  var2.getInventory().setItem(var14, var24);
               }
               break;
            case LOOT_ALL_CORPSE:
               if (var2.containerMenu instanceof ReforgerInventoryMenu var3 && var3.getCorpseContainer() != null) {
                  Container var17 = var3.getCorpseContainer();
                  int var5 = var3.corpsePageSplit() >= 0 ? Math.min(var3.corpsePageSplit(), var17.getContainerSize()) : var17.getContainerSize();

                  for (int var6 = 0; var6 < var5; var6++) {
                     ItemStack var7 = var17.getItem(var6);
                     if (var3.getCorpseEntity() instanceof Player var8) {
                        FLPVGunSkins.stripOwned(var7, var8.getUUID());
                     }

                     if (!var7.isEmpty() && !ReforgerInventoryMenu.isForbiddenCorpseItem(var7) && FLPVBackpackRules.mayTakeIntoInventory(var2, var7)) {
                        ItemStack var33 = var7.copy();
                        if (var3.hasBackpackEquipped()) {
                           ItemStack var35 = ReforgerInventoryMenu.getEquippedBackpackStack(var2);
                           LazyOptional var10 = var35.getCapability(ForgeCapabilities.ITEM_HANDLER);
                           if (var10.isPresent()) {
                              var33 = FLPVBackpackRules.insert(var2, (IItemHandler)var10.resolve().get(), var33);
                           }
                        }

                        if (!var33.isEmpty()) {
                           FLPVCarryLimits.add(var2, var33);
                        }

                        var17.setItem(var6, var33);
                     }
                  }
               }
         }
      }
   }

   public static void consumeBandageCharge(ItemStack var0) {
      if (var0 != null && !var0.isEmpty()) {
         if (MedicalItem.isKit(var0)) {
            var0.setDamageValue(var0.getDamageValue() + 1);
            if (var0.getDamageValue() >= var0.getMaxDamage()) {
               var0.shrink(1);
            }
         } else {
            int var1 = var0.hasTag() ? var0.getTag().getInt("flpv_uses") : 0;
            if (var1 >= 1) {
               var0.shrink(1);
               if (!var0.isEmpty() && var0.hasTag()) {
                  var0.getTag().remove("flpv_uses");
                  if (var0.getTag().isEmpty()) {
                     var0.setTag(null);
                  }
               }
            } else {
               var0.getOrCreateTag().putInt("flpv_uses", 1);
            }
         }
      }
   }

   public static void handle(HealBodyPartPacket var0, Context var1) {
      ServerPlayer var2 = var1.getSender();
      if (canUseHands(var2)) {
         boolean var3 = false;
         boolean var4 = false;
         if (var0.fromCarried()) {
            ItemStack var5 = var2.containerMenu.getCarried();
            if (!var5.isEmpty() && isHealingItem(var5)) {
               var4 = MedicalItem.isKit(var5);
               consumeBandageCharge(var5);
               var3 = true;
               var2.containerMenu.broadcastChanges();
            }
         }

         if (!var3 && var0.slotIndex() >= 0 && var0.slotIndex() < var2.getInventory().getContainerSize()) {
            ItemStack var8 = var2.getInventory().getItem(var0.slotIndex());
            if (!var8.isEmpty() && isHealingItem(var8)) {
               var4 = MedicalItem.isKit(var8);
               consumeBandageCharge(var8);
               var3 = true;
               var2.getInventory().setChanged();
               var2.containerMenu.broadcastChanges();
            }
         }

         if (!var3) {
            int var9 = -1;

            for (int var6 = 0; var6 < var2.getInventory().getContainerSize(); var6++) {
               ItemStack var7 = var2.getInventory().getItem(var6);
               if (!var7.isEmpty() && isHealingItem(var7)) {
                  if (var7.hasTag() && var7.getTag().getInt("flpv_uses") >= 1) {
                     var9 = var6;
                     break;
                  }

                  if (var9 < 0 || MedicalItem.isKit(var2.getInventory().getItem(var9))) {
                     var9 = var6;
                  }
               }
            }

            if (var9 >= 0) {
               ItemStack var11 = var2.getInventory().getItem(var9);
               var4 = MedicalItem.isKit(var11);
               consumeBandageCharge(var11);
               var3 = true;
               var2.getInventory().setChanged();
               var2.containerMenu.broadcastChanges();
            }
         }

         if (var3 && var0.partOrdinal() >= 0 && var0.partOrdinal() <= 7) {
            ACTIVE_BANDAGE_HEALS.removeIf(var2x -> var2x.playerUUID.equals(var2.getUUID()) && var2x.partOrdinal == var0.partOrdinal());
            ACTIVE_BANDAGE_HEALS.add(new ServerPacketHandler.ActiveBandageHeal(var2.getUUID(), var0.partOrdinal()));
            if (var4) {
               for (int var10 = 0; var10 < 8; var10++) {
                  int var12 = var10;
                  if (var12 != var0.partOrdinal()
                     && !(FLPVBodyDamageSystem.getServerHealths(var2.getUUID())[var12] >= FLPVBodyDamageSystem.getMaxHealth(var12))) {
                     ACTIVE_BANDAGE_HEALS.removeIf(var2x -> var2x.playerUUID.equals(var2.getUUID()) && var2x.partOrdinal == var12);
                     ACTIVE_BANDAGE_HEALS.add(new ServerPacketHandler.ActiveBandageHeal(var2.getUUID(), var12));
                  }
               }
            }

            healPartOnServer(var2, var0.partOrdinal(), 1.0F, false);
            var2.level().playSound(null, var2.getX(), var2.getY(), var2.getZ(), SoundEvents.ARMOR_EQUIP_LEATHER, SoundSource.PLAYERS, 1.0F, 1.0F);
         }
      }
   }

   public static void healPartOnServer(ServerPlayer var0, int var1, float var2, boolean var3) {
      if (var0 != null && var0.isAlive()) {
         try {
            FLPVBodyDamageSystem.healPart(var0, var1, var2, var3);
         } catch (Throwable var5) {
            var5.printStackTrace();
         }
      }
   }

   public static boolean isHealingItem(ItemStack var0) {
      if (var0 != null && !var0.isEmpty()) {
         try {
            if (var0.getItem().getClass().getName().contains("ItemHealing")) {
               return true;
            }
         } catch (Throwable var3) {
         }

         try {
            ResourceLocation var1 = ForgeRegistries.ITEMS.getKey(var0.getItem());
            if (var1 != null) {
               String var2 = var1.toString().toLowerCase(Locale.ROOT);
               if (var2.contains("bandage")
                  || var2.contains("medkit")
                  || var2.contains("med_kit")
                  || var2.contains("pills")
                  || var2.contains("morphine")
                  || var2.contains("firstaid")
                  || var2.contains("бинт")
                  || var2.contains("аптечк")
                  || var2.contains("plaster")
                  || var2.contains("tourniquet")
                  || var2.contains("жгут")
                  || var2.contains("splint")
                  || var2.contains("gauze")
                  || var2.contains("salve")
                  || var2.contains("injector")
                  || var2.contains("marbledsfirstaid")
                  || var2.contains("heal")) {
                  return true;
               }
            }
         } catch (Throwable var6) {
         }

         try {
            String var7 = var0.getItem().getDescriptionId().toLowerCase(Locale.ROOT);
            if (var7.contains("bandage")
               || var7.contains("medkit")
               || var7.contains("firstaid")
               || var7.contains("plaster")
               || var7.contains("morphine")
               || var7.contains("tourniquet")
               || var7.contains("бинт")
               || var7.contains("аптечк")
               || var7.contains("жгут")
               || var7.contains("пластыр")
               || var7.contains("heal")) {
               return true;
            }
         } catch (Throwable var5) {
         }

         try {
            if (var0.hasCustomHoverName()) {
               return false;
            } else {
               String var8 = var0.getHoverName().getString().toLowerCase(Locale.ROOT);
               return var8.contains("бинт")
                  || var8.contains("аптечк")
                  || var8.contains("bandage")
                  || var8.contains("medkit")
                  || var8.contains("жгут")
                  || var8.contains("пластыр")
                  || var8.contains("морф")
                  || var8.contains("перевяз")
                  || var8.contains("heal");
            }
         } catch (Throwable var4) {
            return false;
         }
      } else {
         return false;
      }
   }

   public static void handle(UnlockWeaponNodeC2SPacket var0, Context var1) {
      ServerPlayer var2 = var1.getSender();
      if (var2 != null && FLPVAuthStorage.isAuthenticated(var2.getUUID())) {
         String var3 = var0.nodeId();
         if (var3 != null && !var3.isEmpty()) {
            FLPVWeaponTechRegistry.ensureInitialized();
            String var4 = var2.getGameProfile().getName();
            synchronized (FLPVUserDataManager.class) {
               FLPVUserDataManager.UserData var6 = FLPVUserDataManager.getUserData(var2.getUUID(), var4);
               if (var6.unlockedWeaponNodes == null) {
                  var6.unlockedWeaponNodes = new HashSet<>();
               }

               var6.unlockedWeaponNodes.add("start");
               var6.unlockedWeaponNodes.add("center_hub");
               var6.unlockedWeaponNodes.add("rf_hub");
               var6.unlockedWeaponNodes.add("nato_hub");
               var6.unlockedWeaponNodes.addAll(FLPVWeaponTechRegistry.getDefaultUnlockedNodeIds());
               WeaponResearchNode var7 = FLPVWeaponTechRegistry.getNode(var3);
               if (var7 == null) {
                  FLPVNetwork.CHANNEL
                     .send(
                        PacketDistributor.PLAYER.with(() -> var2),
                        new UnlockWeaponNodeS2CPacket(var3, false, var6.dollars, new ArrayList<>(var6.unlockedWeaponNodes), "§cУзел не найден!")
                     );
               } else if (var7.isSponsorItem()) {
                  FLPVNetwork.CHANNEL
                     .send(
                        PacketDistributor.PLAYER.with(() -> var2),
                        new UnlockWeaponNodeS2CPacket(
                           var3,
                           false,
                           var6.dollars,
                           new ArrayList<>(var6.unlockedWeaponNodes),
                           "§cЭтого предмета пока не существует! Поддержите проект — и мы обязательно закажем разработку этого предмета!"
                        )
                     );
               } else if (!var6.unlockedWeaponNodes.contains(var3)
                  && !"center_hub".equals(var3)
                  && !"rf_hub".equals(var3)
                  && !"nato_hub".equals(var3)
                  && !var7.isDefaultUnlocked()) {
                  int var8 = FLPVLevels.getPlayerLevelNumber(var2.getUUID());
                  if (var8 < var7.requiredLevel()) {
                     FLPVNetwork.CHANNEL
                        .send(
                           PacketDistributor.PLAYER.with(() -> var2),
                           new UnlockWeaponNodeS2CPacket(
                              var3,
                              false,
                              var6.dollars,
                              new ArrayList<>(var6.unlockedWeaponNodes),
                              "§cНедостаточный уровень! Требуется уровень " + var7.requiredLevel() + " (Ваш: " + var8 + ")"
                           )
                        );
                  } else if (var7.parentNodeId() != null
                     && !var7.parentNodeId().isEmpty()
                     && !var6.unlockedWeaponNodes.contains(var7.parentNodeId())
                     && !"center_hub".equals(var7.parentNodeId())
                     && !"rf_hub".equals(var7.parentNodeId())
                     && !"nato_hub".equals(var7.parentNodeId())) {
                     FLPVNetwork.CHANNEL
                        .send(
                           PacketDistributor.PLAYER.with(() -> var2),
                           new UnlockWeaponNodeS2CPacket(
                              var3, false, var6.dollars, new ArrayList<>(var6.unlockedWeaponNodes), "§cНе открыты предшествующие узлы ветки!"
                           )
                        );
                  } else {
                     if (var7.requiredNodeIds() != null && !var7.requiredNodeIds().isEmpty()) {
                        for (String var10 : var7.requiredNodeIds()) {
                           if (var10 != null
                              && !var10.isEmpty()
                              && !var6.unlockedWeaponNodes.contains(var10)
                              && !"center_hub".equals(var10)
                              && !"rf_hub".equals(var10)
                              && !"nato_hub".equals(var10)) {
                              FLPVNetwork.CHANNEL
                                 .send(
                                    PacketDistributor.PLAYER.with(() -> var2),
                                    new UnlockWeaponNodeS2CPacket(
                                       var3, false, var6.dollars, new ArrayList<>(var6.unlockedWeaponNodes), "§cНе открыты предшествующие узлы ветки!"
                                    )
                                 );
                              return;
                           }
                        }
                     }

                     if (var6.dollars < var7.costDollars()) {
                        FLPVNetwork.CHANNEL
                           .send(
                              PacketDistributor.PLAYER.with(() -> var2),
                              new UnlockWeaponNodeS2CPacket(
                                 var3,
                                 false,
                                 var6.dollars,
                                 new ArrayList<>(var6.unlockedWeaponNodes),
                                 "§cНедостаточно долларов! Требуется: "
                                    + String.format(Locale.US, "%,d$", var7.costDollars())
                                    + ", у вас: "
                                    + String.format(Locale.US, "%,d$", var6.dollars)
                              )
                           );
                     } else {
                        FLPVBank.note(var4, "Улучшение оружия");
                        var6.dollars = var6.dollars - var7.costDollars();
                        var6.unlockedWeaponNodes.add(var3);
                        FLPVUserDataManager.saveUserData(var4, var6);
                        FLPVNetwork.CHANNEL
                           .send(
                              PacketDistributor.PLAYER.with(() -> var2),
                              new UnlockWeaponNodeS2CPacket(
                                 var3,
                                 true,
                                 var6.dollars,
                                 new ArrayList<>(var6.unlockedWeaponNodes),
                                 "§aОружие «" + var7.displayName() + "» успешно исследовано!"
                              )
                           );
                        var2.sendSystemMessage(
                           Component.literal(
                              "§6★ [ВООРУЖЕНИЕ] §fВы успешно изучили: §e"
                                 + var7.displayName()
                                 + " §7(Остаток: §a"
                                 + String.format(Locale.US, "%,d$", var6.dollars)
                                 + "§7)"
                           )
                        );
                     }
                  }
               } else {
                  var6.unlockedWeaponNodes.add(var3);
                  FLPVNetwork.CHANNEL
                     .send(
                        PacketDistributor.PLAYER.with(() -> var2),
                        new UnlockWeaponNodeS2CPacket(var3, false, var6.dollars, new ArrayList<>(var6.unlockedWeaponNodes), "§eОружие уже изучено!")
                     );
               }
            }
         }
      }
   }

   public static class ActiveBandageHeal {
      public final UUID playerUUID;
      public final int partOrdinal;
      public final long startTimeMs;

      public ActiveBandageHeal(UUID var1, int var2) {
         this.playerUUID = var1;
         this.partOrdinal = var2;
         this.startTimeMs = System.currentTimeMillis();
      }
   }

   private record MortarDeploySession(long startTime, double x, double y, double z, float yaw) {
   }

   private record MortarPackSession(long startTime, UUID vehicleUuid) {
   }

   private record ScreenshotRequest(UUID targetId, String targetName, String adminName, long createdAtMs) {
   }

   private static class ServerPlayerPingState {
      int count = 0;
      long lastPingTime = 0L;
      long cooldownEndTime = 0L;
   }

   private record Target(double x, double y, double z, boolean hasY) {
      Target(double var1, double var3) {
         this(var1, 0.0, var3, false);
      }

      Target(double var1, double var3, double var5) {
         this(var1, var3, var5, true);
      }
   }
}
