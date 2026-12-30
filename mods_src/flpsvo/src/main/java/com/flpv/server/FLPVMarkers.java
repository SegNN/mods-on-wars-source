package com.flpv.server;

import com.flpv.data.FLPVRanks;
import com.flpv.data.FLPVTeam;
import com.flpv.data.MapLine;
import com.flpv.data.MapLinePoint;
import com.flpv.data.MapMarker;
import com.flpv.data.MapMarkerType;
import com.flpv.data.MarkerTtl;
import com.flpv.network.FLPVNetwork;
import com.flpv.network.LineRemovePacket;
import com.flpv.network.MarkerAddPacket;
import com.flpv.network.MarkerRemovePacket;
import com.flpv.org.FLPVOrgs;
import com.flpv.server.combat.FLPVFriendlyFire;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.PacketDistributor;

public final class FLPVMarkers {
   private static final Map<UUID, MapMarker> MARKERS = new LinkedHashMap<>();
   private static final Map<UUID, MapLine> LINES = new LinkedHashMap<>();
   private static final Map<UUID, FLPVMarkers.DangerScope> DANGER_SCOPE = new HashMap<>();
   private static final Map<UUID, FLPVMarkers.PlanScope> PLAN_SCOPE = new HashMap<>();
   private static final Map<UUID, String> PMC_OF = new ConcurrentHashMap<>();
   private static final Set<String> BANNED_PLAYERS = ConcurrentHashMap.newKeySet();
   private static final Map<String, Long> LAST_PLACEMENT_TIME = new ConcurrentHashMap<>();

   public static synchronized void setPlanScope(UUID var0, FLPVMarkers.PlanScope var1) {
      if (var0 != null && var1 != null) {
         PLAN_SCOPE.put(var0, var1);
      }
   }

   public static synchronized FLPVMarkers.PlanScope planScope(UUID var0) {
      return var0 == null ? null : PLAN_SCOPE.get(var0);
   }

   public static synchronized void setDangerScope(UUID var0, FLPVMarkers.DangerScope var1) {
      if (var0 != null && var1 != null) {
         DANGER_SCOPE.put(var0, var1);
      }
   }

   public static void tagFaction(UUID var0, UUID var1) {
      if (var0 != null && var1 != null) {
         String var2 = FLPVFriendlyFire.factionOf(var1);
         if (var2.startsWith("pmc:")) {
            PMC_OF.put(var0, var2);
         }
      }
   }

   public static boolean visibleToFaction(UUID var0, ServerPlayer var1) {
      String var2 = var0 == null ? null : PMC_OF.get(var0);
      String var3 = FLPVFriendlyFire.factionOf(var1.getUUID());
      return var2 != null ? var2.equals(var3) : !var3.startsWith("pmc:");
   }

   private FLPVMarkers() {
   }

   public static synchronized List<MapMarker> markers() {
      return new ArrayList<>(MARKERS.values());
   }

   public static synchronized List<MapLine> lines() {
      return new ArrayList<>(LINES.values());
   }

   public static synchronized MapMarker addMarker(MapMarkerType var0, double var1, double var3, String var5, String var6, FLPVTeam var7, MarkerTtl var8) {
      return addMarker(var0, var1, var3, var5, var6, var7, 0, var1, var3, var8 != null ? (var8 == MarkerTtl.TEN_SECONDS ? 10000L : 180000L) : 180000L);
   }

   public static synchronized MapMarker addMarker(
      MapMarkerType var0, double var1, double var3, String var5, String var6, FLPVTeam var7, int var8, double var9, double var11, long var13
   ) {
      long var15 = System.currentTimeMillis();
      UUID var17 = UUID.randomUUID();
      long var18 = var13 > 0L ? var15 + var13 : 0L;
      MapMarker var20 = new MapMarker(var17, var1, var3, var0, FLPVOrgs.cleanName(var5), FLPVOrgs.cleanName(var6), var7, var8, var9, var11, var15, var18);
      MARKERS.put(var17, var20);
      return var20;
   }

   public static void announce(MinecraftServer var0, MapMarkerType var1, double var2, double var4, String var6, FLPVTeam var7, long var8) {
      if (var0 != null && var7 != null && var7.isPlayable()) {
         MapMarker var10 = addMarker(var1, var2, var4, var6, "", var7, 0, var2, var4, var8);

         for (ServerPlayer var12 : var0.getPlayerList().getPlayers()) {
            if (FLPVTeams.teamOf(var12) == var7 && visibleToFaction(var10.id(), var12)) {
               FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var12), new MarkerAddPacket(var10));
            }
         }
      }
   }

   public static synchronized MapMarker getMarker(UUID var0) {
      return MARKERS.get(var0);
   }

   public static boolean isMarkerVisibleTo(MapMarker var0, FLPVTeam var1, int var2, boolean var3, UUID var4) {
      if (var0 == null || var0.team() != var1) {
         return false;
      } else if (var0.type().isDanger() && var4 != null) {
         FLPVMarkers.DangerScope var5;
         synchronized (FLPVMarkers.class) {
            var5 = DANGER_SCOPE.get(var0.id());
         }

         if (var5 == null || var5.all() || var3 || var4.equals(var5.owner())) {
            return true;
         } else if (var5.unit() != null && var5.unit() != FLPVRanks.Subdivision.NONE) {
            return FLPVUnits.getUnit(var4) == var5.unit();
         } else {
            return var5.squad() > 0 ? var2 == var5.squad() : false;
         }
      } else {
         return isMarkerVisibleTo(var0, var1, var2, var3);
      }
   }

   public static boolean isMarkerVisibleTo(MapMarker var0, FLPVTeam var1, int var2, boolean var3) {
      if (var0 == null) {
         return false;
      } else if (var0.team() != var1) {
         return false;
      } else if (var0.type().name().startsWith("DANGER_")
         || var0.type() == MapMarkerType.OBJECTIVE_ATTACK
         || var0.type() == MapMarkerType.OBJECTIVE_DEFEND
         || var0.type() == MapMarkerType.SKULL
         || var0.type() == MapMarkerType.CRATE_HACK) {
         return true;
      } else {
         return var3 ? true : var0.squadId() <= 0 || var0.squadId() == var2;
      }
   }

   public static boolean isMarkerVisibleTo(MapMarker var0, FLPVTeam var1, int var2) {
      return isMarkerVisibleTo(var0, var1, var2, false);
   }

   public static synchronized MapLine addLine(List<MapLinePoint> var0, String var1, String var2, FLPVTeam var3, MarkerTtl var4) {
      return addLine(var0, var1, var2, var3, var4, 0L);
   }

   public static synchronized MapLine addLine(List<MapLinePoint> var0, String var1, String var2, FLPVTeam var3, MarkerTtl var4, long var5) {
      long var7 = System.currentTimeMillis();
      UUID var9 = UUID.randomUUID();
      long var10 = var5 > 0L ? var7 + var5 : (var4 != null ? (var4 == MarkerTtl.TEN_SECONDS ? var7 + 10000L : var7 + 180000L) : var7 + 180000L);
      MapLine var12 = new MapLine(var9, List.copyOf(var0), FLPVOrgs.cleanName(var1), var2 == null ? "" : var2, var3, var10);
      LINES.put(var9, var12);
      return var12;
   }

   public static synchronized boolean removeMarker(UUID var0) {
      DANGER_SCOPE.remove(var0);
      PLAN_SCOPE.remove(var0);
      PMC_OF.remove(var0);
      return MARKERS.remove(var0) != null;
   }

   public static synchronized boolean removeLine(UUID var0) {
      PLAN_SCOPE.remove(var0);
      PMC_OF.remove(var0);
      return LINES.remove(var0) != null;
   }

   public static synchronized MapLine getLine(UUID var0) {
      return LINES.get(var0);
   }

   public static synchronized List<UUID> pruneExpired() {
      long var0 = System.currentTimeMillis();
      ArrayList var2 = new ArrayList();
      MARKERS.values().removeIf(var3 -> {
         if (var3.isExpired(var0)) {
            var2.add(var3.id());
            DANGER_SCOPE.remove(var3.id());
            PLAN_SCOPE.remove(var3.id());
            PMC_OF.remove(var3.id());
            return true;
         } else {
            return false;
         }
      });
      LINES.values().removeIf(var3 -> {
         if (var3.isExpired(var0)) {
            var2.add(var3.id());
            PLAN_SCOPE.remove(var3.id());
            PMC_OF.remove(var3.id());
            return true;
         } else {
            return false;
         }
      });
      return var2;
   }

   public static synchronized void clear() {
      DANGER_SCOPE.clear();
      PLAN_SCOPE.clear();
      PMC_OF.clear();
      MARKERS.clear();
      LINES.clear();
   }

   public static void banPlayer(String var0) {
      BANNED_PLAYERS.add(var0.toLowerCase());
   }

   public static void unbanPlayer(String var0) {
      BANNED_PLAYERS.remove(var0.toLowerCase());
   }

   public static boolean isBanned(String var0) {
      return BANNED_PLAYERS.contains(var0.toLowerCase());
   }

   public static boolean checkRateLimit(String var0) {
      long var1 = System.currentTimeMillis();
      long var3 = LAST_PLACEMENT_TIME.getOrDefault(var0.toLowerCase(), 0L);
      if (var1 - var3 < 1500L) {
         return false;
      } else {
         LAST_PLACEMENT_TIME.put(var0.toLowerCase(), var1);
         return true;
      }
   }

   public static synchronized int getMarkerCount(String var0) {
      return (int)MARKERS.values().stream().filter(var1 -> var1.owner().equalsIgnoreCase(var0)).count();
   }

   public static synchronized int getLineCount(String var0) {
      return (int)LINES.values().stream().filter(var1 -> var1.owner().equalsIgnoreCase(var0)).count();
   }

   public static synchronized void removeElementsOf(String var0, MinecraftServer var1) {
      String var2 = var0.toLowerCase();
      ArrayList<UUID> var3 = new ArrayList<>();
      MARKERS.forEach((var2x, var3x) -> {
         if (var3x.owner().equalsIgnoreCase(var2)) {
            var3.add(var2x);
         }
      });

      for (UUID var5 : var3) {
         MARKERS.remove(var5);
         DANGER_SCOPE.remove(var5);
         PLAN_SCOPE.remove(var5);
         PMC_OF.remove(var5);
         FLPVNetwork.CHANNEL.send(PacketDistributor.ALL.noArg(), new MarkerRemovePacket(var5));
      }

      ArrayList<UUID> var7 = new ArrayList<>();
      LINES.forEach((var2x, var3x) -> {
         if (var3x.owner().equalsIgnoreCase(var2)) {
            var7.add(var2x);
         }
      });

      for (UUID var6 : var7) {
         LINES.remove(var6);
         PLAN_SCOPE.remove(var6);
         PMC_OF.remove(var6);
         FLPVNetwork.CHANNEL.send(PacketDistributor.ALL.noArg(), new LineRemovePacket(var6));
      }
   }

   public record DangerScope(boolean all, FLPVRanks.Subdivision unit, int squad, UUID owner) {
   }

   public record PlanScope(FLPVMapPlan.Level level, FLPVRanks.Subdivision unit, int squad, UUID owner) {
   }
}
