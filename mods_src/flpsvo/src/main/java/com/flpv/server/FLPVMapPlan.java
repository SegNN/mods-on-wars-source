package com.flpv.server;

import com.flpv.apps.FLPVApps;
import com.flpv.data.FLPVRanks;
import com.flpv.data.FLPVTeam;
import com.flpv.data.MapLine;
import com.flpv.data.MapLinePoint;
import com.flpv.data.MapMarker;
import com.flpv.data.MapMarkerType;
import com.flpv.data.MarkerTtl;
import com.flpv.faction.FLPVFactionApp;
import com.flpv.network.FLPVNetwork;
import com.flpv.network.LineAddPacket;
import com.flpv.network.LineRemovePacket;
import com.flpv.network.MarkerAddPacket;
import com.flpv.network.MarkerRemovePacket;
import com.flpv.org.FLPVOrgs;
import com.flpv.org.FLPVPmcFaction;
import com.flpv.server.network.ServerNetworkHelper;
import java.util.ArrayList;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.PacketDistributor;

public final class FLPVMapPlan {
   public static final String APP = "plan";
   public static final long TTL_MS = 1800000L;
   public static final int LIMIT = 12;
   public static final int MAX_CAPTION = 32;
   public static final int MAX_ARROW_POINTS = 16;
   private static final long RATE_MS = 600L;
   private static final Map<String, Long> LAST = new ConcurrentHashMap<>();

   private FLPVMapPlan() {
   }

   public static FLPVMapPlan.Level levelOf(ServerPlayer var0) {
      if (var0 == null) {
         return FLPVMapPlan.Level.NONE;
      } else {
         FLPVTeam var1 = FLPVTeams.teamOf(var0);
         if (!var1.isPlayable()) {
            return FLPVMapPlan.Level.NONE;
         } else {
            UUID var2 = var0.getUUID();
            if (!FLPVFactionApp.isLeader(var0) && (!FLPVPmcFaction.isMember(var2) || !FLPVOrgs.commands(var2))) {
               if (FLPVUnits.commandedUnit(var2, var1) != FLPVRanks.Subdivision.NONE) {
                  return FLPVMapPlan.Level.UNIT;
               } else {
                  return FLPVSquads.isLeader(var2) ? FLPVMapPlan.Level.SQUAD : FLPVMapPlan.Level.NONE;
               }
            } else {
               return FLPVMapPlan.Level.FACTION;
            }
         }
      }
   }

   public static boolean isPlanMarker(MapMarkerType var0) {
      return var0 == MapMarkerType.LABEL
         || var0 == MapMarkerType.OBJECTIVE_ATTACK
         || var0 == MapMarkerType.OBJECTIVE_DEFEND
         || var0 == MapMarkerType.MOVE
         || var0 == MapMarkerType.SQUAD_RHOMBUS
         || var0 == MapMarkerType.POINT;
   }

   public static FLPVMarkers.PlanScope scopeFor(ServerPlayer var0) {
      FLPVMapPlan.Level var1 = levelOf(var0);
      UUID var2 = var0.getUUID();
      FLPVTeam var3 = FLPVTeams.teamOf(var0);

      return switch (var1) {
         case FACTION -> new FLPVMarkers.PlanScope(FLPVMapPlan.Level.FACTION, FLPVRanks.Subdivision.NONE, 0, var2);
         case UNIT -> new FLPVMarkers.PlanScope(FLPVMapPlan.Level.UNIT, FLPVUnits.commandedUnit(var2, var3), 0, var2);
         default -> new FLPVMarkers.PlanScope(FLPVMapPlan.Level.SQUAD, FLPVRanks.Subdivision.NONE, FLPVSquads.getSquadNumber(var2), var2);
      };
   }

   public static boolean scopeOk(UUID var0, ServerPlayer var1) {
      FLPVMarkers.PlanScope var2 = FLPVMarkers.planScope(var0);
      if (var2 != null && var1 != null) {
         if (var1.getUUID().equals(var2.owner())) {
            return true;
         } else if (var2.level() == FLPVMapPlan.Level.FACTION) {
            return true;
         } else if (levelOf(var1) == FLPVMapPlan.Level.FACTION) {
            return true;
         } else {
            return var2.level() == FLPVMapPlan.Level.UNIT
               ? var2.unit() != FLPVRanks.Subdivision.NONE && FLPVUnits.getUnit(var1.getUUID()) == var2.unit()
               : var2.squad() > 0 && FLPVSquads.getSquadNumber(var1.getUUID()) == var2.squad();
         }
      } else {
         return true;
      }
   }

   public static boolean mayView(UUID var0, FLPVTeam var1, ServerPlayer var2) {
      return var2 != null && FLPVTeams.teamOf(var2) == var1 && FLPVMarkers.visibleToFaction(var0, var2) && scopeOk(var0, var2);
   }

   public static void announce(MinecraftServer var0, MapLine var1) {
      for (ServerPlayer var3 : var0.getPlayerList().getPlayers()) {
         if (mayView(var1.id(), var1.team(), var3)) {
            FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var3), new LineAddPacket(var1));
         }
      }
   }

   public static void announce(MinecraftServer var0, MapMarker var1) {
      for (ServerPlayer var3 : var0.getPlayerList().getPlayers()) {
         if (mayView(var1.id(), var1.team(), var3)) {
            FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var3), new MarkerAddPacket(var1));
         }
      }
   }

   private static void announceRemoval(MinecraftServer var0, FLPVTeam var1, UUID var2, boolean var3) {
      for (ServerPlayer var5 : var0.getPlayerList().getPlayers()) {
         if (FLPVTeams.teamOf(var5) == var1) {
            FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var5), var3 ? new LineRemovePacket(var2) : new MarkerRemovePacket(var2));
         }
      }
   }

   public static void sendRights(ServerPlayer var0) {
      FLPVMapPlan.Level var1 = levelOf(var0);
      FLPVApps.send(var0, "plan", 1, var1x -> var1x.writeByte(var1.ordinal()));
   }

   public static void handle(ServerPlayer var0, int var1, FriendlyByteBuf var2) {
      if (var1 == 1) {
         sendRights(var0);
         ServerNetworkHelper.sendMarkersAndLinesTo(var0);
      } else if (var1 >= 2 && var1 <= 6) {
         String var3 = var0.getGameProfile().getName();
         if (FLPVMarkers.isBanned(var3)) {
            var0.sendSystemMessage(Component.literal("§cВы забанены администратором и не можете рисовать на карте."));
         } else {
            FLPVMapPlan.Level var4 = levelOf(var0);
            FLPVTeam var5 = FLPVTeams.teamOf(var0);
            if (var4 != FLPVMapPlan.Level.NONE && var5.isPlayable()) {
               boolean var6 = var0.hasPermissions(2);
               long var7 = System.currentTimeMillis();
               if (!var6) {
                  Long var9 = LAST.get(var3.toLowerCase(Locale.ROOT));
                  if (var9 != null && var7 - var9 < 600L) {
                     return;
                  }

                  LAST.put(var3.toLowerCase(Locale.ROOT), var7);
               }

               MinecraftServer var17 = var0.server;
               switch (var1) {
                  case 2:
                     int var20 = var2.readVarInt();
                     if (var20 < 2 || var20 > 16) {
                        return;
                     }

                     ArrayList var22 = new ArrayList(var20);

                     for (int var23 = 0; var23 < var20; var23++) {
                        double var26 = var2.readDouble();
                        double var28 = var2.readDouble();
                        if (!valid(var26) || !valid(var28)) {
                           return;
                        }

                        var22.add(new MapLinePoint(var26, var28));
                     }

                     String var24 = caption(var2.readUtf(128));
                     if (!var6 && owned(var3) >= 12) {
                        tooMany(var0);
                        return;
                     }

                     MapLine var27 = FLPVMarkers.addLine(var22, var24, var3, var5, MarkerTtl.TWO_MINUTES, 1800000L);
                     FLPVMarkers.tagFaction(var27.id(), var0.getUUID());
                     FLPVMarkers.setPlanScope(var27.id(), scopeFor(var0));
                     announce(var17, var27);
                     break;
                  case 3:
                  case 4:
                     MapMarkerType var19 = MapMarkerType.LABEL;
                     if (var1 == 4) {
                        var19 = MapMarkerType.byId(var2.readByte());
                        if (!isPlanMarker(var19) || var19 == MapMarkerType.LABEL) {
                           return;
                        }

                        if ((var19 == MapMarkerType.OBJECTIVE_ATTACK || var19 == MapMarkerType.OBJECTIVE_DEFEND) && var4 != FLPVMapPlan.Level.FACTION) {
                           var0.sendSystemMessage(Component.literal("§c[План] Приказы на атаку и оборону отдаёт лидер стороны, генерал или его зам."));
                           return;
                        }
                     }

                     double var21 = var2.readDouble();
                     double var25 = var2.readDouble();
                     if (!valid(var21) || !valid(var25)) {
                        return;
                     }

                     String var15 = caption(var2.readUtf(128));
                     if (var19 == MapMarkerType.LABEL && var15.isEmpty()) {
                        return;
                     }

                     if (!var6 && owned(var3) >= 12) {
                        tooMany(var0);
                        return;
                     }

                     MapMarker var16 = FLPVMarkers.addMarker(var19, var21, var25, var15, var3, var5, 0, var0.getX(), var0.getZ(), 1800000L);
                     FLPVMarkers.tagFaction(var16.id(), var0.getUUID());
                     FLPVMarkers.setPlanScope(var16.id(), scopeFor(var0));
                     announce(var17, var16);
                     break;
                  case 5:
                     UUID var18 = var2.readUUID();
                     MapLine var11 = FLPVMarkers.getLine(var18);
                     MapMarker var12 = var11 == null ? FLPVMarkers.getMarker(var18) : null;
                     String var13 = var11 != null ? var11.owner() : (var12 != null ? var12.owner() : null);
                     FLPVTeam var14 = var11 != null ? var11.team() : (var12 != null ? var12.team() : FLPVTeam.NONE);
                     if (var13 == null || var14 != var5 || var12 != null && !isPlanMarker(var12.type())) {
                        return;
                     }

                     if (!var13.equalsIgnoreCase(var3) && var4 != FLPVMapPlan.Level.FACTION) {
                        return;
                     }

                     if (var11 != null) {
                        FLPVMarkers.removeLine(var18);
                     } else {
                        FLPVMarkers.removeMarker(var18);
                     }

                     announceRemoval(var17, var5, var18, var11 != null);
                     break;
                  case 6:
                     int var10 = removeAllOf(var17, var3, var5);
                     var0.sendSystemMessage(Component.literal("§a[План] Убрано ваших объектов плана: " + var10 + "."));
               }
            } else {
               var0.sendSystemMessage(
                  Component.literal("§c[План] Рисовать на карте могут лидер стороны, генерал и замы, командиры подразделений и командиры отрядов.")
               );
               sendRights(var0);
            }
         }
      }
   }

   public static int removeAllOf(MinecraftServer var0, String var1, FLPVTeam var2) {
      int var3 = 0;

      for (MapLine var5 : FLPVMarkers.lines()) {
         if (var5.owner().equalsIgnoreCase(var1) && FLPVMarkers.removeLine(var5.id())) {
            announceRemoval(var0, var5.team(), var5.id(), true);
            var3++;
         }
      }

      for (MapMarker var7 : FLPVMarkers.markers()) {
         if (var7.owner().equalsIgnoreCase(var1) && isPlanMarker(var7.type()) && FLPVMarkers.removeMarker(var7.id())) {
            announceRemoval(var0, var7.team(), var7.id(), false);
            var3++;
         }
      }

      return var3;
   }

   public static int owned(String var0) {
      int var1 = FLPVMarkers.getLineCount(var0);

      for (MapMarker var3 : FLPVMarkers.markers()) {
         if (var3.owner().equalsIgnoreCase(var0) && isPlanMarker(var3.type())) {
            var1++;
         }
      }

      return var1;
   }

   private static void tooMany(ServerPlayer var0) {
      var0.sendSystemMessage(Component.literal("§c[План] Достигнут предел: 12 объектов плана. Уберите старые (ПКМ по объекту на карте или «УБРАТЬ МОИ»)."));
   }

   public static String caption(String var0) {
      String var1 = FLPVOrgs.cleanName(var0);
      return var1.length() > 32 ? var1.substring(0, 32) : var1;
   }

   private static boolean valid(double var0) {
      return Double.isFinite(var0) && Math.abs(var0) <= 3.0E7;
   }

   public static void resetForTests() {
      LAST.clear();
   }

   public static enum Level {
      NONE,
      SQUAD,
      UNIT,
      FACTION;
   }
}
