package com.flpv.server.combat;

import com.flpv.data.FLPVTeam;
import com.flpv.server.FLPVLevels;
import com.flpv.server.FLPVServerData;
import com.flpv.server.FLPVServerEvents;
import com.flpv.server.FLPVStats;
import com.flpv.server.FLPVTeams;
import com.flpv.server.network.ServerNetworkHelper;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class PvPManager {
   public static final long COMBAT_DURATION_MS = 60000L;
   public static final long DISCONNECT_GRACE_PERIOD_MS = 45000L;
   private static final Map<UUID, Long> LAST_PVP_DAMAGE_TIME = new ConcurrentHashMap<>();
   private static final Map<UUID, PvPManager.DisconnectRecord> PENDING_DISCONNECTS = new ConcurrentHashMap<>();

   private PvPManager() {
   }

   public static void enterCombat(UUID var0) {
      if (var0 != null) {
         LAST_PVP_DAMAGE_TIME.put(var0, System.currentTimeMillis());
      }
   }

   public static boolean isInCombat(UUID var0) {
      if (var0 == null) {
         return false;
      } else {
         Long var1 = LAST_PVP_DAMAGE_TIME.get(var0);
         return var1 == null ? false : System.currentTimeMillis() - var1 < 60000L;
      }
   }

   public static void onPlayerDisconnect(ServerPlayer var0, UUID var1, boolean var2) {
      if (var0 != null) {
         UUID var3 = var0.getUUID();
         if (isInCombat(var3)) {
            FLPVTeam var4 = FLPVTeams.teamOf(var0);
            PENDING_DISCONNECTS.put(var3, new PvPManager.DisconnectRecord(System.currentTimeMillis(), var0.getGameProfile().getName(), var4, var1, var2));
         } else {
            PENDING_DISCONNECTS.remove(var3);
         }
      }
   }

   public static void onPlayerReconnect(ServerPlayer var0) {
      if (var0 != null) {
         UUID var1 = var0.getUUID();
         PvPManager.DisconnectRecord var2 = PENDING_DISCONNECTS.remove(var1);
         if (var2 != null) {
            long var3 = System.currentTimeMillis() - var2.logoutTime();
            if (var3 < 45000L) {
               return;
            }
         }
      }
   }

   public static void tick(MinecraftServer var0) {
      if (var0 != null) {
         long var1 = System.currentTimeMillis();
         LAST_PVP_DAMAGE_TIME.entrySet().removeIf(var2 -> var1 - var2.getValue() > 120000L);
         Iterator var3 = PENDING_DISCONNECTS.entrySet().iterator();

         while (var3.hasNext()) {
            Entry var4 = (Entry)var3.next();
            UUID var5 = (UUID)var4.getKey();
            PvPManager.DisconnectRecord var6 = (PvPManager.DisconnectRecord)var4.getValue();
            if (var1 - var6.logoutTime() >= 45000L) {
               var3.remove();
               handleCombatLogDeath(var0, var5, var6);
            }
         }
      }
   }

   private static void handleCombatLogDeath(MinecraftServer var0, UUID var1, PvPManager.DisconnectRecord var2) {
      FLPVStats.recordDeath(var1, var2.playerName(), var2.team());
      if (var2.lastAttackerUuid() != null && !var2.lastAttackerUuid().equals(var1)) {
         ServerPlayer var3 = var0.getPlayerList().getPlayer(var2.lastAttackerUuid());
         if (var3 != null) {
            FLPVTeam var4 = FLPVTeams.teamOf(var3);
            if (var4.isPlayable() && var4 != var2.team()) {
               FLPVStats.recordKill(var3.getUUID(), var3.getGameProfile().getName(), var4);
               if (var2.wasMine()) {
                  FLPVStats.recordMineKill(var3.getUUID(), var3.getGameProfile().getName(), var4);
               }

               int var5 = var2.wasMine() ? FLPVLevels.getXpMineKill() : FLPVLevels.getXpPlayerKill();
               String var6 = var2.wasMine() ? "Убийство миной" : "Убийство в бою";
               FLPVLevels.addLevel(var3.getUUID(), var5, var6);
            }
         }
      }

      if (FLPVServerEvents.isMatchRunning()) {
         byte var7 = -2;
         if (var2.team() == FLPVTeam.RED) {
            FLPVServerData.addRedTickets(var7);
         } else if (var2.team() == FLPVTeam.BLUE) {
            FLPVServerData.addBlueTickets(var7);
         }

         FLPVServerEvents.updateTicketBars();
         ServerNetworkHelper.sendEconomyToAll(var0);
      }
   }

   public static void clear() {
      LAST_PVP_DAMAGE_TIME.clear();
      PENDING_DISCONNECTS.clear();
   }

   private record DisconnectRecord(long logoutTime, String playerName, FLPVTeam team, UUID lastAttackerUuid, boolean wasMine) {
   }
}
