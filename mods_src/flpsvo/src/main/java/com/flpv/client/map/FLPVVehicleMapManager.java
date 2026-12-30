package com.flpv.client.map;

import com.flpv.client.FLPVClientData;
import com.flpv.data.FLPVSquadSnapshot;
import com.flpv.data.FLPVSquadSummary;
import com.flpv.data.FLPVTeam;
import com.flpv.network.FLPVVehiclesSyncPacket;
import com.flpv.network.LeaderInfo;
import com.flpv.util.FLPVUtils;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import mcinterface1201.WrapperWorld;
import minecrafttransportsimulator.entities.instances.AEntityVehicleE_Powered;
import minecrafttransportsimulator.entities.instances.APart;
import minecrafttransportsimulator.jsondefs.JSONVehicle;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

public final class FLPVVehicleMapManager {
   private static final List<FLPVVehicleMapManager.VehicleMapEntry> CACHED_VEHICLES = new ArrayList<>();
   private static final List<FLPVVehiclesSyncPacket.VehicleData> SERVER_VEHICLES = new CopyOnWriteArrayList<>();
   private static final Map<UUID, Boolean> VEHICLE_LAST_OCCUPIED_BY_ALLY = new ConcurrentHashMap<>();
   private static long lastScanTimeMs = 0L;

   private FLPVVehicleMapManager() {
   }

   public static synchronized void syncServerVehicles(List<FLPVVehiclesSyncPacket.VehicleData> var0) {
      SERVER_VEHICLES.clear();
      if (var0 != null) {
         SERVER_VEHICLES.addAll(var0);
      }
   }

   public static synchronized void clientTick() {
      long var0 = System.currentTimeMillis();
      if (var0 - lastScanTimeMs >= 200L) {
         lastScanTimeMs = var0;
         updateCache(1.0F);
      }
   }

   public static synchronized List<FLPVVehicleMapManager.VehicleMapEntry> getVehicles(float var0) {
      updateCache(var0);
      return new ArrayList<>(CACHED_VEHICLES);
   }

   public static synchronized List<FLPVVehicleMapManager.VehicleMapEntry> getVehicles() {
      return getVehicles(1.0F);
   }

   private static int resolveLeaderSquadNumber(UUID var0, Minecraft var1) {
      if (var0 != null && var1 != null) {
         FLPVSquadSnapshot var2 = FLPVClientData.squad();
         if (var1.player == null || !var0.equals(var1.player.getUUID())) {
            String var7 = null;
            if (var1.level != null) {
               for (Player var5 : var1.level.players()) {
                  if (var0.equals(var5.getUUID())) {
                     var7 = var5.getGameProfile().getName();
                     break;
                  }
               }
            }

            if (var7 == null && var1.getConnection() != null) {
               PlayerInfo var9 = var1.getConnection().getPlayerInfo(var0);
               if (var9 != null && var9.getProfile() != null) {
                  var7 = var9.getProfile().getName();
               }
            }

            if (var7 == null) {
               for (LeaderInfo var14 : FLPVClientData.teammates()) {
                  if (var0.equals(var14.uuid())) {
                     var7 = var14.name();
                     break;
                  }
               }
            }

            if (var7 == null) {
               for (LeaderInfo var15 : FLPVClientData.squadLeaders()) {
                  if (var0.equals(var15.uuid())) {
                     var7 = var15.name();
                     break;
                  }
               }
            }

            if (var7 != null && var2 != null && var2.availableSquads() != null) {
               for (int var12 = 0; var12 < var2.availableSquads().size(); var12++) {
                  FLPVSquadSummary var16 = var2.availableSquads().get(var12);
                  if (var16.leaderName() != null && var16.leaderName().equalsIgnoreCase(var7)) {
                     return var12 + 1;
                  }
               }
            }

            for (LeaderInfo var17 : FLPVClientData.squadLeaders()) {
               if (var0.equals(var17.uuid()) || var7 != null && var7.equalsIgnoreCase(var17.name())) {
                  if (var2 != null && var2.availableSquads() != null) {
                     for (int var6 = 0; var6 < var2.availableSquads().size(); var6++) {
                        if (var2.availableSquads().get(var6).leaderName().equalsIgnoreCase(var17.name())) {
                           return var6 + 1;
                        }
                     }
                  }

                  return 1;
               }
            }

            return 0;
         } else if (var2 != null && var2.hasSquad() && var2.localLeader()) {
            String var3 = var2.leaderName();
            if (var3 != null && var2.availableSquads() != null) {
               for (int var4 = 0; var4 < var2.availableSquads().size(); var4++) {
                  if (var2.availableSquads().get(var4).leaderName().equalsIgnoreCase(var3)) {
                     return var4 + 1;
                  }
               }
            }

            return 1;
         } else {
            return 0;
         }
      } else {
         return 0;
      }
   }

   private static void updateCache(float var0) {
      Minecraft var1 = Minecraft.getInstance();
      if (var1.level != null && var1.player != null) {
         ArrayList var2 = new ArrayList();
         HashSet var3 = new HashSet();
         UUID var4 = var1.player.getUUID();
         FLPVTeam var5 = FLPVClientData.team();
         FLPVSquadSnapshot var6 = FLPVClientData.squad();
         int var7 = 0;
         if (var6 != null && var6.hasSquad()) {
            String var8 = var6.leaderName();
            if (var8 != null && var6.availableSquads() != null) {
               for (int var9 = 0; var9 < var6.availableSquads().size(); var9++) {
                  if (var6.availableSquads().get(var9).leaderName().equalsIgnoreCase(var8)) {
                     var7 = var9 + 1;
                     break;
                  }
               }
            }

            if (var7 == 0) {
               var7 = 1;
            }
         }

         ArrayList var31 = new ArrayList();

         try {
            WrapperWorld var32 = WrapperWorld.getWrapperFor(var1.level);
            if (var32 != null) {
               var31.addAll(var32.getEntitiesOfType(AEntityVehicleE_Powered.class));
            }
         } catch (Throwable var30) {
         }

         for (Entity var10 : var1.level.entitiesForRendering()) {
            if (var10 != null && FLPVUtils.getMtsVehicleFromEntity(var10) instanceof AEntityVehicleE_Powered var12 && !var31.contains(var12)) {
               var31.add(var12);
            }
         }

         for (AEntityVehicleE_Powered var36 : (List<AEntityVehicleE_Powered>)var31) {
            if (var36 != null && var36.uniqueUUID != null && var3.add(var36.uniqueUUID)) {
               if (!var36.outOfHealth && var36.isValid) {
                  FLPVVehicleCategory var38 = FLPVVehicleCategory.resolve(var36);
                  String var40 = "Техника";
                  if (var36.subDefinition != null && var36.subDefinition.name != null && !var36.subDefinition.name.isBlank()) {
                     var40 = var36.subDefinition.name;
                  } else if (var36.definition != null && ((JSONVehicle)var36.definition).systemName != null) {
                     var40 = ((JSONVehicle)var36.definition).systemName;
                  }

                  boolean var13 = false;
                  boolean var14 = false;
                  boolean var15 = false;
                  int var16 = 0;
                  boolean var17 = false;
                  boolean var18 = false;
                  ArrayList<UUID> var19 = new ArrayList<>();
                  if (var36.rider != null && var36.rider.getID() != null) {
                     var19.add(var36.rider.getID());
                  }

                  if (var36.allParts != null) {
                     for (APart var21 : var36.allParts) {
                        if (var21 != null && var21.rider != null && var21.rider.getID() != null) {
                           var19.add(var21.rider.getID());
                        }
                     }
                  }

                  for (UUID var48 : var19) {
                     if (var48.equals(var4)) {
                        var15 = true;
                        var13 = true;
                     } else if (FLPVClientData.isTeammate(var48)) {
                        var13 = true;
                     } else {
                        var14 = true;
                     }

                     if (FLPVClientData.isTeamLeader(var48)) {
                        var17 = true;
                     }

                     if (var16 == 0) {
                        int var22 = resolveLeaderSquadNumber(var48, var1);
                        if (var22 > 0) {
                           var16 = var22;
                           if (var22 == var7) {
                              var18 = true;
                           }
                        }
                     }
                  }

                  if (var14) {
                     VEHICLE_LAST_OCCUPIED_BY_ALLY.remove(var36.uniqueUUID);
                  } else {
                     FLPVVehicleMapManager.VehicleFactionState var47;
                     if (var13) {
                        VEHICLE_LAST_OCCUPIED_BY_ALLY.put(var36.uniqueUUID, true);
                        var47 = FLPVVehicleMapManager.VehicleFactionState.ALLY;
                     } else if (var38 != FLPVVehicleCategory.STATIC_ZU
                        && (var40 == null || !var40.toLowerCase().contains("mortar") && !var40.toLowerCase().contains("миномет"))) {
                        Boolean var49 = VEHICLE_LAST_OCCUPIED_BY_ALLY.get(var36.uniqueUUID);
                        if (!Boolean.TRUE.equals(var49)) {
                           continue;
                        }

                        var47 = FLPVVehicleMapManager.VehicleFactionState.EMPTY;
                     } else {
                        var47 = FLPVVehicleMapManager.VehicleFactionState.ALLY;
                     }

                     if (var47 != FLPVVehicleMapManager.VehicleFactionState.ENEMY) {
                        double var23;
                        double var25;
                        double var50;
                        if (var36.position != null && var36.prevPosition != null) {
                           var50 = Mth.lerp(var0, var36.prevPosition.x, var36.position.x);
                           var23 = Mth.lerp(var0, var36.prevPosition.y, var36.position.y);
                           var25 = Mth.lerp(var0, var36.prevPosition.z, var36.position.z);
                        } else {
                           if (var36.position == null) {
                              continue;
                           }

                           var50 = var36.position.x;
                           var23 = var36.position.y;
                           var25 = var36.position.z;
                        }

                        float var27;
                        if (var36.orientation != null
                           && var36.orientation.angles != null
                           && var36.prevOrientation != null
                           && var36.prevOrientation.angles != null) {
                           float var28 = (float)var36.orientation.angles.y;
                           float var29 = (float)var36.prevOrientation.angles.y;
                           var27 = Mth.rotLerp(var0, var29, var28);
                        } else if (var36.orientation != null && var36.orientation.angles != null) {
                           var27 = (float)var36.orientation.angles.y;
                        } else {
                           var27 = 0.0F;
                        }

                        var2.add(
                           new FLPVVehicleMapManager.VehicleMapEntry(
                              var36.uniqueUUID, var50, var23, var25, var27, var38, var47, var40, var15, var16, var17, var18
                           )
                        );
                     }
                  }
               } else {
                  VEHICLE_LAST_OCCUPIED_BY_ALLY.remove(var36.uniqueUUID);
               }
            }
         }

         for (FLPVVehiclesSyncPacket.VehicleData var37 : SERVER_VEHICLES) {
            if (var37 != null && var37.id() != null && var3.add(var37.id())) {
               int var39 = Mth.clamp(var37.categoryOrdinal(), 0, FLPVVehicleCategory.values().length - 1);
               FLPVVehicleCategory var41 = FLPVVehicleCategory.values()[var39];
               int var42 = Mth.clamp(var37.stateOrdinal(), 0, FLPVVehicleMapManager.VehicleFactionState.values().length - 1);
               FLPVVehicleMapManager.VehicleFactionState var43 = FLPVVehicleMapManager.VehicleFactionState.values()[var42];
               if (var43 != FLPVVehicleMapManager.VehicleFactionState.ENEMY) {
                  boolean var44 = var37.riderUuids() != null && var37.riderUuids().contains(var4);
                  boolean var45 = var37.squadLeaderNumber() > 0 && var37.squadLeaderNumber() == var7;
                  var2.add(
                     new FLPVVehicleMapManager.VehicleMapEntry(
                        var37.id(),
                        var37.x(),
                        var37.y(),
                        var37.z(),
                        var37.yaw(),
                        var41,
                        var43,
                        var37.name(),
                        var44,
                        var37.squadLeaderNumber(),
                        var37.isSideLeader(),
                        var45
                     )
                  );
               }
            }
         }

         CACHED_VEHICLES.clear();
         CACHED_VEHICLES.addAll(var2);
      } else {
         CACHED_VEHICLES.clear();
      }
   }

   public static enum VehicleFactionState {
      ALLY(-12877066),
      ENEMY(-1096636),
      EMPTY(-6511697);

      private final int color;

      private VehicleFactionState(int var3) {
         this.color = var3;
      }

      public int color() {
         return this.color;
      }
   }

   public record VehicleMapEntry(
      UUID id,
      double x,
      double y,
      double z,
      float yaw,
      FLPVVehicleCategory category,
      FLPVVehicleMapManager.VehicleFactionState state,
      String name,
      boolean isLocalInside,
      int squadLeaderNumber,
      boolean isSideLeader,
      boolean isMySquadLeader
   ) {
   }
}
