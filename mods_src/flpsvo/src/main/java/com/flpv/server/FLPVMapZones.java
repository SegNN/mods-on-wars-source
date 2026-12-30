package com.flpv.server;

import com.flpv.apps.FLPVApps;
import com.flpv.data.FLPVTeam;
import com.flpv.data.Zone;
import com.flpv.data.ZoneType;
import com.flpv.hangar.FLPVGarageTerminals;
import com.flpv.hangar.FLPVHangar;
import com.flpv.org.FLPVOrgs;
import com.flpv.pbr.FLPVPbr;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.server.ServerLifecycleHooks;

public final class FLPVMapZones {
   public static final String APP = "mzn";
   public static final int S_LIST = 1;
   private static final ZoneType[] KINDS = new ZoneType[]{ZoneType.RANGE, ZoneType.FACTORY, ZoneType.MINE, ZoneType.OIL};
   private static long lastHash = Long.MIN_VALUE;
   private static int tick;
   private static final Map<UUID, String> SENT = new HashMap<>();

   private FLPVMapZones() {
   }

   private static int kindOf(ZoneType var0) {
      for (int var1 = 0; var1 < KINDS.length; var1++) {
         if (KINDS[var1] == var0) {
            return var1;
         }
      }

      return -1;
   }

   private static int kindOf(Zone var0) {
      if (var0.type == ZoneType.SPAWN && "neutral".equals(var0.side)) {
         return 4;
      } else if (var0.type == ZoneType.LUMBER) {
         return 5;
      } else {
         return var0.type == null ? -1 : kindOf(var0.type);
      }
   }

   private static List<Zone> shown() {
      ArrayList var0 = new ArrayList();

      for (Zone var2 : FLPVZones.all()) {
         if (kindOf(var2) >= 0 && (var2.side == null || !var2.side.startsWith("pmc:"))) {
            var0.add(var2);
         }
      }

      return var0;
   }

   private static long hash(List<Zone> var0) {
      long var1 = 17L;

      for (Zone var4 : var0) {
         var1 = var1 * 31L + var4.id.hashCode();
         var1 = var1 * 31L + var4.type.ordinal();
         var1 = var1 * 31L + Double.hashCode(var4.minX + var4.maxX * 3.0 + var4.minZ * 7.0 + var4.maxZ * 11.0);
         double[] var5 = FLPVPoi.spotOf(var4);
         if (var5 != null) {
            var1 = var1 * 31L + Double.hashCode(var5[0] + var5[2] * 3.0 + var5[1] * 7.0 + var5[3] * 11.0);
         }

         var1 = var1 * 31L + (var4.name == null ? 0 : var4.name.hashCode());
      }

      return var1;
   }

   private static List<FLPVPbr.Point> pvd(ServerPlayer var0) {
      return FLPVPbr.pointsFor(var0);
   }

   private static long pvdHash() {
      long var0 = 7L;

      for (FLPVPbr.Point var3 : FLPVPbr.all()) {
         var0 = var0 * 31L + var3.id;
         var0 = var0 * 31L + Double.hashCode(var3.x * 3.0 + var3.z * 7.0);
         var0 = var0 * 31L + (var3.name == null ? 0 : var3.name.hashCode());
         var0 = var0 * 31L + var3.side.hashCode();
      }

      return var0;
   }

   private static long rentHash() {
      long var0 = 3L;

      for (FLPVPoi.Renter var3 : FLPVPoi.renters()) {
         var0 += (31L * Double.hashCode(var3.x() * 3.0 + var3.z() * 7.0) + var3.side().ordinal()) * 31L + var3.dim().hashCode();
      }

      return var0;
   }

   private static List<FLPVGarageTerminals.Entry> garages(ServerPlayer var0) {
      String var1 = FLPVHangar.groupOf(var0);
      ArrayList<FLPVGarageTerminals.Entry> var2 = new ArrayList<>();

      for (FLPVGarageTerminals.Entry var4 : FLPVGarageTerminals.all()) {
         if (!var4.field && !var4.gone && (var4.side == null || var4.side.isEmpty() || var4.side.equals(var1))) {
            boolean var5 = false;

            for (FLPVGarageTerminals.Entry var7 : var2) {
               if (var7.air == var4.air && var7.dim.equals(var4.dim) && Math.abs(var7.x - var4.x) < 24 && Math.abs(var7.z - var4.z) < 24) {
                  var5 = true;
               }
            }

            if (!var5) {
               var2.add(var4);
            }
         }
      }

      return var2;
   }

   private static long garageHash() {
      long var0 = 5L;

      for (FLPVGarageTerminals.Entry var3 : FLPVGarageTerminals.all()) {
         var0 = (var0 * 31L + var3.x * 7L + var3.z) * 31L
            + (var3.gone ? 5 : (var3.air ? 2 : (var3.field ? 1 : 0)))
            + (var3.side == null ? 0 : var3.side.hashCode())
            + var3.dim.hashCode();
      }

      return var0;
   }

   private static long areaHash() {
      long var0 = 13L;

      for (FLPVAreas.Area var3 : FLPVAreas.all()) {
         var0 = (var0 * 31L + Double.hashCode(var3.minX + var3.maxX * 3.0 + var3.minZ * 7.0 + var3.maxZ * 11.0)) * 31L
            + (var3.team == null ? 0 : var3.team.hashCode());
      }

      return var0;
   }

   private static String sentKey(ServerPlayer var0) {
      FLPVOrgs.Org var1 = FLPVPoi.pmcOf(var0);
      return FLPVTeams.teamOf(var0).name() + "/" + FLPVHangar.groupOf(var0) + (var1 == null ? "" : "/" + var1.id);
   }

   private static void send(ServerPlayer var0, List<Zone> var1) {
      List<FLPVPbr.Point> var2 = pvd(var0);
      FLPVTeam var3 = FLPVTeams.teamOf(var0);
      SENT.put(var0.getUUID(), sentKey(var0));
      List<FLPVGarageTerminals.Entry> var4 = garages(var0);
      ArrayList<FLPVPoi.Renter> var5 = new ArrayList<>(FLPVPoi.renters());
      var5.removeIf(var2x -> var2x.side().isPlayable() && var2x.side() != var3 && !var0.hasPermissions(2));
      ArrayList<FLPVPoi.Renter> var6 = new ArrayList<>(FLPVPoi.npcs(FLPVPoi.Kind.PEREBIV));
      var6.removeIf(var2x -> var2x.side().isPlayable() && var2x.side() != var3 && !var0.hasPermissions(2));
      int var7 = var5.size();
      var5.addAll(var6);
      FLPVApps.send(var0, "mzn", 1, var5x -> {
         var5x.writeVarInt(var1.size() + var2.size() + var5.size() + var4.size());

         for (FLPVGarageTerminals.Entry var7x : var4) {
            var5x.writeByte(var7x.air ? 9 : 8);
            var5x.writeUtf(var7x.dim, 96);
            var5x.writeDouble(var7x.x - 1);
            var5x.writeDouble(var7x.z - 1);
            var5x.writeDouble(var7x.x + 2);
            var5x.writeDouble(var7x.z + 2);
            var5x.writeUtf("", 160);
         }

         for (int var10 = 0; var10 < var5.size(); var10++) {
            FLPVPoi.Renter var13 = (FLPVPoi.Renter)var5.get(var10);
            var5x.writeByte(var10 < var7 ? 7 : 10);
            var5x.writeUtf(var13.dim(), 96);
            var5x.writeDouble(var13.x() - 1.0);
            var5x.writeDouble(var13.z() - 1.0);
            var5x.writeDouble(var13.x() + 1.0);
            var5x.writeDouble(var13.z() + 1.0);
            var5x.writeUtf("", 160);
         }

         for (FLPVPbr.Point var14 : var2) {
            var5x.writeByte(6);
            var5x.writeUtf(var14.dim == null ? "" : var14.dim, 96);
            var5x.writeDouble(var14.x - 6.0);
            var5x.writeDouble(var14.z - 6.0);
            var5x.writeDouble(var14.x + 6.0);
            var5x.writeDouble(var14.z + 6.0);
            String var8 = var14.name == null ? "" : var14.name;
            var5x.writeUtf(var8.length() > 40 ? var8.substring(0, 40) : var8, 160);
         }

         for (Zone var15 : var1) {
            var5x.writeByte(kindOf(var15));
            var5x.writeUtf(var15.dimension == null ? "" : var15.dimension, 96);
            double[] var16 = FLPVPoi.spotOf(var15);
            var5x.writeDouble(var16 != null ? var16[0] : Math.min(var15.minX, var15.maxX));
            var5x.writeDouble(var16 != null ? var16[1] : Math.min(var15.minZ, var15.maxZ));
            var5x.writeDouble(var16 != null ? var16[2] : Math.max(var15.minX, var15.maxX));
            var5x.writeDouble(var16 != null ? var16[3] : Math.max(var15.minZ, var15.maxZ));
            String var9 = var15.name == null ? "" : var15.name;
            var5x.writeUtf(var9.length() > 40 ? var9.substring(0, 40) : var9, 160);
         }
      });
      FLPVNav.places(var0);
   }

   @SubscribeEvent
   public static void onLogin(PlayerLoggedInEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         send(var1, shown());
      }
   }

   @SubscribeEvent
   public static void onLogout(PlayerLoggedOutEvent var0) {
      SENT.remove(var0.getEntity().getUUID());
   }

   @SubscribeEvent
   public static void onTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END && ++tick % 200 == 0) {
         MinecraftServer var1 = ServerLifecycleHooks.getCurrentServer();
         if (var1 != null) {
            FLPVPoi.forgetGone(var1);
         }

         List var2 = shown();
         long var3 = ((((hash(var2) * 31L + pvdHash()) * 31L + rentHash()) * 31L + garageHash()) * 31L + FLPVPoi.placesHash()) * 31L + areaHash();
         if (var3 == lastHash) {
            MinecraftServer var9 = ServerLifecycleHooks.getCurrentServer();
            if (var9 != null) {
               for (ServerPlayer var11 : var9.getPlayerList().getPlayers()) {
                  if (!sentKey(var11).equals(SENT.get(var11.getUUID()))) {
                     send(var11, var2);
                  }
               }
            }
         } else {
            boolean var5 = lastHash == Long.MIN_VALUE;
            lastHash = var3;
            if (!var5) {
               MinecraftServer var6 = ServerLifecycleHooks.getCurrentServer();
               if (var6 != null) {
                  for (ServerPlayer var8 : var6.getPlayerList().getPlayers()) {
                     send(var8, var2);
                  }
               }
            }
         }
      }
   }
}
