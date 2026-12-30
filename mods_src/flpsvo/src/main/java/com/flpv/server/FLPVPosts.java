package com.flpv.server;

import com.flpv.data.FLPVTeam;
import java.util.UUID;

public final class FLPVPosts {
   private FLPVPosts() {
   }

   public static boolean highPost(UUID var0) {
      return var0 == null ? false : highPost(var0, FLPVTeams.teamOf(var0));
   }

   public static boolean highPost(UUID var0, FLPVTeam var1) {
      return var0 == null
         ? false
         : FLPVUnits.isCommander(var0)
            || var1 != null && var1.isPlayable() && FLPVCommandRoles.isGeneral(var0, var1)
            || FLPVTeamLeaderManager.isTeamLeader(var0);
   }
}
