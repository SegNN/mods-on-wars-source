package com.flpv.server;

import com.flpv.compat.voicechat.RadioMode;
import com.flpv.data.FLPVRanks;
import com.flpv.data.FLPVTeam;
import com.flpv.faction.FLPVFactionApp;
import com.flpv.knock.FLPVKnockState;
import com.flpv.kpz.FLPVKpz;
import com.flpv.org.FLPVOrgs;
import com.flpv.server.combat.FLPVFriendlyFire;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerPlayer;

public final class FLPVRadio {
   private static final Map<UUID, Integer> OFF = new ConcurrentHashMap<>();

   private FLPVRadio() {
   }

   public static boolean canUse(ServerPlayer var0, RadioMode var1) {
      if (var0 == null || var1 == null) {
         return false;
      } else if (var1 == RadioMode.SQUAD) {
         return true;
      } else {
         FLPVTeam var2 = FLPVTeams.teamOf(var0);
         if (!var2.isPlayable()) {
            return false;
         } else {
            UUID var3 = var0.getUUID();
            boolean var4 = var0.hasPermissions(2)
               || FLPVFactionApp.isLeader(var0)
               || FLPVUnits.commandedUnit(var3, var2) != FLPVRanks.Subdivision.NONE
               || FLPVPoi.pmcOf(var0) != null && FLPVOrgs.commands(var3);
            if (var1 == RadioMode.COMMANDER) {
               return var4 || FLPVSquads.isLeader(var3);
            } else {
               return var1 != RadioMode.OFFICER ? false : var4 || FLPVLevels.getRankLevel(var3) >= FLPVRanks.Rank.JUNIOR_LIEUTENANT.level();
            }
         }
      }
   }

   public static boolean isOn(UUID var0, RadioMode var1) {
      return var0 != null && var1 != null && var1 != RadioMode.NONE ? (OFF.getOrDefault(var0, 0) & 1 << var1.ordinal()) == 0 : false;
   }

   public static void setOffMask(UUID var0, int var1) {
      int var2 = (1 << RadioMode.values().length) - 1;
      var1 &= var2 & -2;
      if (var1 == 0) {
         OFF.remove(var0);
      } else {
         OFF.put(var0, var1);
      }
   }

   public static void forget(UUID var0) {
      if (var0 != null) {
         OFF.remove(var0);
      }
   }

   public static boolean canSpeak(ServerPlayer var0, RadioMode var1) {
      if (var0 == null || !var0.isAlive() || var0.isSpectator()) {
         return false;
      } else {
         return !FLPVKnockState.isKnocked(var0.getUUID()) && !FLPVKpz.handsTied(var0) ? canUse(var0, var1) && isOn(var0.getUUID(), var1) : false;
      }
   }

   public static Set<UUID> receivers(ServerPlayer var0, RadioMode var1) {
      HashSet<UUID> var2 = new HashSet<>();
      if (var0 != null && var0.server != null && var1 != null && var1 != RadioMode.NONE) {
         FLPVTeam var3 = FLPVTeams.teamOf(var0);
         if (var1 == RadioMode.SQUAD) {
            var2.addAll(FLPVSquads.getSquadMemberUuids(var0.getUUID()));
            if (var2.isEmpty() && var3.isPlayable()) {
               for (ServerPlayer var5 : var0.server.getPlayerList().getPlayers()) {
                  if (FLPVFriendlyFire.sameFaction(var5, var0)) {
                     var2.add(var5.getUUID());
                  }
               }
            }
         } else if (var3.isPlayable()) {
            for (ServerPlayer var7 : var0.server.getPlayerList().getPlayers()) {
               if (FLPVFriendlyFire.sameFaction(var7, var0) && canUse(var7, var1)) {
                  var2.add(var7.getUUID());
               }
            }
         }

         var2.removeIf(var2x -> !isOn(var2x, var1) || FLPVIgnore.hides(var2x, var0.getUUID()));
         var2.remove(var0.getUUID());
         return var2;
      } else {
         return var2;
      }
   }
}
