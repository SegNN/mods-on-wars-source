package com.flpv.server;

import com.flpv.data.FLPVTeam;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class FLPVStats {
   private static final Map<UUID, FLPVStats.PlayerStats> STATS = new ConcurrentHashMap<>();

   private FLPVStats() {
   }

   public static synchronized void reset() {
      STATS.clear();
   }

   public static synchronized void recordKill(UUID var0, String var1, FLPVTeam var2) {
      FLPVStats.PlayerStats var3 = STATS.computeIfAbsent(var0, var2x -> new FLPVStats.PlayerStats(var1, var2));
      var3.kills++;
      lifetime(var0, var1, true);
   }

   private static void lifetime(UUID var0, String var1, boolean var2) {
      try {
         FLPVUserDataManager.UserData var3 = FLPVUserDataManager.getUserData(var0, var1);
         if (var3 == null) {
            return;
         }

         if (var2) {
            var3.kills++;
         } else {
            var3.deaths++;
         }
      } catch (Throwable var4) {
      }
   }

   public static synchronized void recordDeath(UUID var0, String var1, FLPVTeam var2) {
      FLPVStats.PlayerStats var3 = STATS.computeIfAbsent(var0, var2x -> new FLPVStats.PlayerStats(var1, var2));
      var3.deaths++;
      lifetime(var0, var1, false);
   }

   public static synchronized void recordVehicleKill(UUID var0, String var1, FLPVTeam var2) {
      FLPVStats.PlayerStats var3 = STATS.computeIfAbsent(var0, var2x -> new FLPVStats.PlayerStats(var1, var2));
      var3.vehicleKills++;
   }

   public static synchronized void recordMineKill(UUID var0, String var1, FLPVTeam var2) {
      FLPVStats.PlayerStats var3 = STATS.computeIfAbsent(var0, var2x -> new FLPVStats.PlayerStats(var1, var2));
      var3.mineKills++;
   }

   public static synchronized void recordDamage(UUID var0, String var1, FLPVTeam var2, double var3) {
      FLPVStats.PlayerStats var5 = STATS.computeIfAbsent(var0, var2x -> new FLPVStats.PlayerStats(var1, var2));
      var5.damageDealt += var3;
   }

   public static synchronized FLPVStats.PlayerStats getStats(UUID var0) {
      return var0 == null ? null : STATS.get(var0);
   }

   public static synchronized Map<UUID, FLPVStats.PlayerStats> allStats() {
      return new ConcurrentHashMap<>(STATS);
   }

   public static class PlayerStats {
      public final String name;
      public int kills;
      public int deaths;
      public int vehicleKills;
      public int mineKills;
      public double damageDealt;
      public final FLPVTeam team;

      public PlayerStats(String var1, FLPVTeam var2) {
         this.name = var1;
         this.team = var2;
      }
   }
}
