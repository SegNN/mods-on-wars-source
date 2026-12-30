package com.flpv.couple;

import com.flpv.apps.FLPVJson;
import java.nio.file.Path;

public final class CoupleConfig {
   private static CoupleConfig.Data data;

   private CoupleConfig() {
   }

   private static Path file() {
      return FLPVJson.dir().resolve("couples.json");
   }

   public static synchronized CoupleConfig.Data get() {
      if (data == null) {
         CoupleConfig.Data var0 = FLPVJson.read(file(), CoupleConfig.Data.class);
         boolean var1 = var0 == null;
         if (var1) {
            var0 = new CoupleConfig.Data();
         }

         var0.askReach = clamp(var0.askReach, 1.0, 32.0);
         var0.askSeconds = (int)clamp(var0.askSeconds, 10.0, 600.0);
         var0.askAgainSeconds = (int)clamp(var0.askAgainSeconds, 0.0, 3600.0);
         var0.weddingPrice = Math.max(0, var0.weddingPrice);
         var0.hugReach = clamp(var0.hugReach, 1.0, 3.0);
         var0.hugPauseSeconds = (int)clamp(var0.hugPauseSeconds, 0.0, 600.0);
         var0.carryReach = clamp(var0.carryReach, 1.0, 5.0);
         var0.carrySpeed = clamp(var0.carrySpeed, 0.2, 1.0);
         data = var0;
         if (var1) {
            FLPVJson.write(file(), var0, true);
         }
      }

      return data;
   }

   private static double clamp(double var0, double var2, double var4) {
      return var0 >= var2 && var0 <= var4 ? var0 : (var0 < var2 ? var2 : (var0 > var4 ? var4 : var2));
   }

   public static synchronized void forget() {
      data = null;
   }

   public static final class Data {
      public int version = 1;
      public boolean enabled = true;
      public boolean onlyManAndWoman = false;
      public double askReach = 6.0;
      public int askSeconds = 60;
      public int askAgainSeconds = 30;
      public int weddingPrice = 5000;
      public boolean ringNeeded = true;
      public boolean markOverHead = true;
      public boolean weddingInChat = true;
      public double hugReach = 2.0;
      public int hugPauseSeconds = 4;
      public double carryReach = 3.0;
      public double carrySpeed = 0.7;
   }
}
