package com.flpv.apps;

import com.flpv.data.FLPVRanks;
import com.flpv.data.FLPVTeam;
import com.flpv.org.FLPVOrgs;
import com.flpv.server.FLPVLevels;
import com.flpv.server.FLPVTeams;
import com.flpv.server.FLPVUnits;
import com.flpv.server.FLPVUserDataManager;
import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;

public final class FLPVAnnounceInfo {
   private FLPVAnnounceInfo() {
   }

   public static void write(FriendlyByteBuf var0, String var1) {
      UUID var2 = null;

      try {
         var2 = var1 != null && !var1.isEmpty() ? UUID.fromString(var1) : null;
      } catch (IllegalArgumentException var12) {
      }

      String var3 = "";
      int var4 = 0;
      int var5 = 0;
      int var6 = 0;
      boolean var7 = false;
      if (var2 != null) {
         String var8 = FLPVPlayerIds.nameOf(var2);
         FLPVUserDataManager.UserData var9 = var8 == null ? null : FLPVUserDataManager.getUserData(var2, var8);
         if (var9 != null && var9.firstName != null && !var9.firstName.isBlank()) {
            var3 = (var9.firstName + (var9.lastName != null && !var9.lastName.isBlank() ? " " + var9.lastName : "")).replaceAll("[§\\p{Cntrl}]", "").trim();
            if (var3.length() > 40) {
               var3 = var3.substring(0, 40);
            }
         }

         var4 = FLPVOrgs.noRank(var2) ? 0 : FLPVLevels.getRankLevel(var2) + 1;
         FLPVRanks.Subdivision var10 = FLPVUnits.getUnit(var2);
         if (var10 != null && var10 != FLPVRanks.Subdivision.NONE) {
            var5 = var10.getId();
            var7 = FLPVUnits.commanderUnit(var2) == var10;
         }

         FLPVTeam var11 = FLPVTeams.teamOf(var2);
         var6 = var11.id();
      }

      var0.writeUtf(var3, 64);
      var0.writeVarInt(var4);
      var0.writeVarInt(var5);
      var0.writeBoolean(var7);
      var0.writeVarInt(var6);
   }
}
