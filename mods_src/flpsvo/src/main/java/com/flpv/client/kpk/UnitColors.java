package com.flpv.client.kpk;

import com.flpv.client.FLPVClientData;
import com.flpv.client.couple.CoupleClient;
import com.flpv.client.group.GroupClient;
import com.flpv.client.org.OrgTags;
import com.flpv.data.FLPVRanks;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;

public final class UnitColors {
   public static final int TB = -13730510;
   public static final int RB = -6035915;
   public static final int SB = -13854222;
   public static final int VS = -12743681;
   public static final int VP = -14796150;
   public static final int LB = -5745161;
   public static final int LEADER = -11725;
   public static final int PMC = -3880754;
   public static final int PARTNER = -34106;
   public static final int GROUP = -13638029;

   private UnitColors() {
   }

   public static int of(FLPVRanks.Subdivision var0) {
      if (var0 == null) {
         return 0;
      } else {
         return switch (var0) {
            case TB -> -13730510;
            case RB -> -6035915;
            case SB -> -13854222;
            case VS -> -12743681;
            case VP -> -14796150;
            case LB -> -5745161;
            default -> 0;
         };
      }
   }

   public static int ofPlayer(UUID var0, int var1) {
      if (var0 == null) {
         return var1;
      } else {
         int var2 = close(var0);
         return var2 != 0 ? var2 : ofSoldier(var0, var1);
      }
   }

   public static int close(UUID var0) {
      if (var0 == null) {
         return 0;
      } else {
         return CoupleClient.mine(var0) ? -34106 : (GroupClient.mine(var0) ? -13638029 : 0);
      }
   }

   private static int ofSoldier(UUID var0, int var1) {
      if (var0.equals(FLPVClientData.redTeamLeaderUuid) || var0.equals(FLPVClientData.blueTeamLeaderUuid) || FLPVClientData.isGeneral(var0)) {
         return -11725;
      } else if (OrgTags.isPmc(var0)) {
         return -3880754;
      } else {
         int var2 = of(FLPVClientData.getPlayerUnit(var0));
         return var2 == 0 ? var1 : var2;
      }
   }

   public static int ofName(String var0, int var1) {
      if (var0 != null && !var0.isEmpty()) {
         Minecraft var2 = Minecraft.getInstance();
         PlayerInfo var3 = var2.getConnection() == null ? null : var2.getConnection().getPlayerInfo(var0);
         return var3 == null ? var1 : ofSoldier(var3.getProfile().getId(), var1);
      } else {
         return var1;
      }
   }
}
