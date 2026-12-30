package com.flpv.config;

import com.flpv.data.FLPVTeam;
import java.util.Random;

public class WalkieTalkieFrequencyManager {
   public static double redBase = 446.1;
   public static double blueBase = 446.7;

   public static void randomize() {
      Random var0 = new Random();
      redBase = 446.1 + var0.nextDouble() * 0.1;
      blueBase = 446.7 + var0.nextDouble() * 0.1;
   }

   public static double getTeamFrequency(FLPVTeam var0) {
      if (var0 == FLPVTeam.RED) {
         return Math.round((redBase + 0.1) * 100000.0) / 100000.0;
      } else {
         return var0 == FLPVTeam.BLUE ? Math.round((blueBase + 0.1) * 100000.0) / 100000.0 : 0.0;
      }
   }

   public static double getPmcFrequency(String var0) {
      if (var0 != null && !var0.isEmpty()) {
         double var1 = 448.0 + Math.abs(var0.hashCode()) % 80 * 0.0125;
         return Math.round(var1 * 100000.0) / 100000.0;
      } else {
         return 0.0;
      }
   }

   public static double getSquadFrequency(FLPVTeam var0, String var1) {
      if (var1 != null && !var1.isEmpty()) {
         double var2 = var0 == FLPVTeam.RED ? redBase : blueBase;
         double var4 = var2 + 0.2 + Math.abs(var1.hashCode()) % 80 * 0.0125;
         return Math.round(var4 * 100000.0) / 100000.0;
      } else {
         return 0.0;
      }
   }

   static {
      randomize();
   }
}
