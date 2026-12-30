package com.flpv.faction;

import com.flpv.apps.FLPVJson;
import com.flpv.data.FLPVRanks;
import com.flpv.data.FLPVTeam;
import com.flpv.org.FLPVPmcFaction;
import com.flpv.server.FLPVUnits;
import java.nio.file.Path;
import java.util.UUID;
import java.util.Map.Entry;

public final class FLPVUnitLimits {
   private static FLPVUnitLimits.Config config;

   private FLPVUnitLimits() {
   }

   public static synchronized FLPVUnitLimits.Config config() {
      if (config == null) {
         Path var0 = FLPVJson.dir().resolve("unit_limits.json");
         config = FLPVJson.read(var0, FLPVUnitLimits.Config.class);
         if (config == null) {
            config = new FLPVUnitLimits.Config();
            FLPVJson.write(var0, config, true);
         }
      }

      return config;
   }

   public static int[] counts(FLPVTeam var0) {
      int[] var1 = new int[7];

      for (Entry var3 : FLPVRoster.members(var0)) {
         int var4 = FLPVUnits.getUnit((UUID)var3.getKey()).getId();
         if (var4 >= 1 && var4 <= 6 && !FLPVPmcFaction.isMember((UUID)var3.getKey())) {
            var1[var4]++;
            var1[0]++;
         }
      }

      return var1;
   }

   public static int limit(int var0, int var1, FLPVUnitLimits.Config var2) {
      return Math.max(var2.base, Math.min((int)Math.ceil(var2.share * (var0 + 1)), var1 + var2.sideGap));
   }

   public static int limit(FLPVTeam var0, FLPVRanks.Subdivision var1) {
      FLPVUnitLimits.Config var2 = config();
      return var2.enabled && var0 != null && var0.isPlayable() && var1 != null && var1 != FLPVRanks.Subdivision.NONE
         ? limit(counts(var0)[0], counts(var0 == FLPVTeam.RED ? FLPVTeam.BLUE : FLPVTeam.RED)[var1.getId()], var2)
         : 0;
   }

   public static String refusal(FLPVTeam var0, FLPVRanks.Subdivision var1) {
      int var2 = limit(var0, var1);
      if (var2 <= 0) {
         return null;
      } else {
         int var3 = counts(var0)[var1.getId()];
         return var3 < var2 ? null : "В " + var1.getTag() + " мест нет: " + var3 + " из " + var2 + ". Лимит держит баланс подразделений, выберите другое.";
      }
   }

   public static final class Config {
      public int version = 1;
      public boolean enabled = true;
      public int base = 10;
      public double share = 0.3;
      public int sideGap = 10;
   }
}
