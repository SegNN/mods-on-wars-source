package com.flpv.server.interaction;

import com.flpv.apps.FLPVApps;
import com.flpv.data.FLPVRanks;
import com.flpv.data.FLPVTeam;
import com.flpv.org.FLPVOrgs;
import com.flpv.server.FLPVLevels;
import com.flpv.server.FLPVTeamLeaderManager;
import com.flpv.server.FLPVTeams;
import com.flpv.server.FLPVUnits;
import com.flpv.server.FLPVUserDataManager;
import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

public final class FLPVPlayerCardNet {
   public static final String APP = "pcard";
   public static final int OP_CARD = 1;
   private static final double RANGE = 24.0;

   private FLPVPlayerCardNet() {
   }

   public static void handle(ServerPlayer var0, int var1, FriendlyByteBuf var2) {
      if (var1 == 1) {
         UUID var3 = var2.readUUID();
         ServerPlayer var4 = var0.server.getPlayerList().getPlayer(var3);
         FLPVPlayerCardNet.Card var5 = var4 == null ? null : cardFor(var0, var4);
         FLPVApps.send(var0, "pcard", 1, var2x -> write(var2x, var3, var5));
      }
   }

   public static FLPVPlayerCardNet.Card cardFor(ServerPlayer var0, ServerPlayer var1) {
      if (!mayView(var0, var1)) {
         return null;
      } else {
         UUID var2 = var1.getUUID();
         FLPVUserDataManager.UserData var3 = FLPVUserDataManager.getUserData(var2, var1.getGameProfile().getName());
         String var4 = var3 != null && var3.firstName != null ? clean(var3.firstName) : "";
         String var5 = var3 != null && var3.lastName != null ? clean(var3.lastName) : "";
         boolean var6 = FLPVOrgs.noRank(var2);
         int var7 = var6 ? -1 : FLPVLevels.getRankLevel(var2);
         FLPVRanks.Subdivision var8 = FLPVUnits.getUnit(var2);
         if (var8 == null) {
            var8 = FLPVRanks.Subdivision.NONE;
         }

         boolean var9 = var8 != FLPVRanks.Subdivision.NONE && FLPVUnits.commanderUnit(var2) == var8;
         FLPVTeam var10 = FLPVTeams.teamOf(var1);
         FLPVOrgs.Org var11 = FLPVOrgs.of(var2);
         String var12 = var11 == null ? "" : var11.tag();
         String var13 = var11 != null && var11.name != null ? clean(var11.name) : "";
         boolean var14 = FLPVTeamLeaderManager.isTeamLeader(var2);
         return new FLPVPlayerCardNet.Card(var4, var5, var7, var8.getId(), var9, var10.id(), var12, var13, var14);
      }
   }

   public static boolean mayView(ServerPlayer var0, ServerPlayer var1) {
      if (var0 == null || var1 == null) {
         return false;
      } else if (!var0.hasPermissions(2) && !var0.isSpectator()) {
         if (var0.level() != var1.level() || var0.distanceToSqr(var1) > 576.0) {
            return false;
         } else if (var0.getUUID().equals(var1.getUUID())) {
            return true;
         } else {
            FLPVTeam var2 = FLPVTeams.teamOf(var0);
            FLPVTeam var3 = FLPVTeams.teamOf(var1);
            if (var2.isPlayable() && var2 == var3) {
               return true;
            } else {
               FLPVOrgs.Org var4 = FLPVOrgs.of(var0.getUUID());
               FLPVOrgs.Org var5 = FLPVOrgs.of(var1.getUUID());
               return var4 != null && var4 == var5;
            }
         }
      } else {
         return true;
      }
   }

   private static String clean(String var0) {
      String var1 = var0.replaceAll("[§\\p{Cntrl}]", "").trim();
      return var1.length() > 40 ? var1.substring(0, 40) : var1;
   }

   private static void write(FriendlyByteBuf var0, UUID var1, FLPVPlayerCardNet.Card var2) {
      var0.writeUUID(var1);
      var0.writeBoolean(var2 != null);
      if (var2 != null) {
         var0.writeUtf(var2.first(), 64);
         var0.writeUtf(var2.last(), 64);
         var0.writeVarInt(var2.rank() + 1);
         var0.writeVarInt(var2.unit());
         var0.writeBoolean(var2.commander());
         var0.writeVarInt(var2.side());
         var0.writeUtf(var2.orgTag(), 16);
         var0.writeUtf(var2.orgName(), 64);
         var0.writeBoolean(var2.leader());
      }
   }

   public record Card(String first, String last, int rank, int unit, boolean commander, int side, String orgTag, String orgName, boolean leader) {
   }
}
