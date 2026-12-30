package com.flpv.client;

import com.flpv.compat.voicechat.FLPVVoicechatPlugin;
import com.flpv.compat.voicechat.RadioMode;
import com.flpv.data.FLPVRanks;
import com.flpv.data.FLPVSquadMember;
import com.flpv.data.FLPVSquadSnapshot;
import com.flpv.network.FLPVNetwork;
import com.flpv.network.RadioConfigPacket;
import java.util.UUID;
import net.minecraft.client.Minecraft;

public final class FLPVRadioClient {
   private static RadioMode selected = RadioMode.SQUAD;
   private static int offMask;

   private FLPVRadioClient() {
   }

   public static void reset() {
      selected = RadioMode.SQUAD;
      offMask = 0;
   }

   public static void sendConfig() {
      FLPVNetwork.sendToServerSafe(new RadioConfigPacket(offMask));
   }

   public static boolean canUse(RadioMode var0) {
      Minecraft var1 = Minecraft.getInstance();
      if (var1.player == null || var0 == null || var0 == RadioMode.NONE) {
         return false;
      } else if (var0 == RadioMode.SQUAD) {
         return true;
      } else {
         UUID var2 = var1.player.getUUID();
         boolean var3 = var1.player.hasPermissions(2)
            || FLPVClientData.localPlayerIsTeamLeader
            || FLPVClientData.isTeamLeader(var2)
            || FLPVClientData.isGeneral(var2)
            || FLPVClientData.isDeputyGeneral(var2)
            || FLPVClientData.isUnitCommander(var2);
         return var0 == RadioMode.OFFICER
            ? var3 || FLPVClientData.knownPlayerRankLevel(var2) >= FLPVRanks.Rank.JUNIOR_LIEUTENANT.level()
            : var3 || isSquadLeader(var1);
      }
   }

   private static boolean isSquadLeader(Minecraft var0) {
      FLPVSquadSnapshot var1 = FLPVClientData.squad();
      if (var1 != null && var1.members() != null) {
         String var2 = var0.player.getGameProfile().getName();

         for (FLPVSquadMember var4 : var1.members()) {
            if (var4.name().equalsIgnoreCase(var2) && var4.leader()) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   public static boolean hasSpecialRadio() {
      return canUse(RadioMode.OFFICER) || canUse(RadioMode.COMMANDER);
   }

   public static boolean isOn(RadioMode var0) {
      return var0 != null && var0 != RadioMode.NONE && (offMask & 1 << var0.ordinal()) == 0;
   }

   public static void setOn(RadioMode var0, boolean var1) {
      if (var0 != null && var0 != RadioMode.NONE) {
         if (var1) {
            offMask = offMask & ~(1 << var0.ordinal());
         } else {
            offMask = offMask | 1 << var0.ordinal();
            FLPVVoicechatPlugin.clearRemoteTalkers(var0);
         }

         sendConfig();
      }
   }

   public static RadioMode transmitMode() {
      return selected != RadioMode.NONE && canUse(selected) ? selected : RadioMode.SQUAD;
   }

   public static void select(RadioMode var0) {
      if (var0 != null && var0 != RadioMode.NONE && canUse(var0)) {
         selected = var0;
         if (!isOn(var0)) {
            setOn(var0, true);
         }
      }
   }

   public static String label(RadioMode var0) {
      return switch (var0 == null ? RadioMode.SQUAD : var0) {
         case COMMANDER -> "КОМАНДИРСКАЯ";
         case OFFICER -> "ОФИЦЕРСКАЯ";
         default -> "ОБЩАЯ";
      };
   }

   public static String plateLabel(RadioMode var0) {
      return switch (var0 == null ? RadioMode.SQUAD : var0) {
         case COMMANDER -> "КОМАНДНЫЙ";
         case OFFICER -> "ОФИЦЕРСКАЯ";
         default -> {
            FLPVSquadSnapshot var1 = FLPVClientData.squad();
            yield var1 != null && var1.hasSquad() ? "ОТРЯД" : "ОБЩАЯ";
         }
      };
   }

   public static int color(RadioMode var0) {
      return switch (var0 == null ? RadioMode.SQUAD : var0) {
         case COMMANDER -> -998837;
         case OFFICER -> -2307672;
         default -> -11870106;
      };
   }
}
