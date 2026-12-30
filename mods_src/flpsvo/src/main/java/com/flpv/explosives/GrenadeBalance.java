package com.flpv.explosives;

import com.flpv.apps.FLPVJson;
import java.nio.file.Path;

public final class GrenadeBalance {
   public static final int VERSION = 2;
   private static volatile GrenadeBalance.Config config;

   private GrenadeBalance() {
   }

   public static GrenadeBalance.Config config() {
      GrenadeBalance.Config var0 = config;
      if (var0 == null) {
         synchronized (GrenadeBalance.class) {
            if (config == null) {
               Path var2 = FLPVJson.dir().resolve("grenades.json");
               GrenadeBalance.Config var3 = FLPVJson.read(var2, GrenadeBalance.Config.class);
               if (var3 == null || var3.version < 2) {
                  var3 = new GrenadeBalance.Config();
                  FLPVJson.write(var2, var3, true);
               }

               config = var3;
            }

            var0 = config;
         }
      }

      return var0;
   }

   public static void resetForTests() {
      config = null;
   }

   public static float soft(float var0, float var1, float var2) {
      return var0 <= var1 ? var0 : var1 + (var0 - var1) * Math.max(0.0F, var2);
   }

   public static final class Config {
      public int version = 2;
      public float centerDamage = 26.0F;
      public float killRadiusCap = 3.5F;
      public float reachCap = 12.0F;
      public float beyondCapShare = 0.15F;
      public float shrapnelScale = 0.7F;
   }
}
