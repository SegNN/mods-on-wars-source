package com.flpv.industry;

public final class FLPVIndustryQuality {
   public static final int DESTROY_PERCENT = 20;
   public static final double FACTORY_PRICE_RISE = 1.0;
   public static final int MINE_SELL_MIN_PERCENT = 25;

   private FLPVIndustryQuality() {
   }

   public static int percent(double var0) {
      return var0 <= 0.0 ? 0 : (int)Math.max(1.0, Math.min(100.0, Math.ceil(var0 * 100.0 - 1.0E-9)));
   }

   public static int hpFor(int var0, int var1, int var2) {
      if (var0 > 0 && var2 > 0 && var1 > 0) {
         int var3 = Math.max(1, (int)Math.ceil(var2 * 20 / 100.0));
         if (var1 >= var3) {
            return 0;
         } else {
            double var4 = 1.0 - (double)var1 / var3;
            return (int)Math.max(1.0, Math.ceil(var0 * var4 - 1.0E-9));
         }
      } else {
         return Math.max(0, var0);
      }
   }

   public static int oilAmount(int var0, double var1) {
      return var1 <= 0.0 ? 0 : (int)Math.floor(var0 * Math.min(1.0, var1));
   }

   public static boolean mineBuys(double var0) {
      return percent(var0) >= 25;
   }

   public static int minePrice(int var0, double var1) {
      return !mineBuys(var1) ? 0 : Math.max(1, (int)Math.round(var0 * Math.min(1.0, var1)));
   }

   public static int factoryMinPercent(String var0) {
      if (var0 == null) {
         return 0;
      } else {
         return switch (var0) {
            case "VEHICLE" -> 80;
            case "WEAPON" -> 65;
            case "ARMOR" -> 50;
            case "ATTACHMENT" -> 35;
            case "AMMO" -> 20;
            default -> 0;
         };
      }
   }

   public static boolean factoryAllows(double var0, String var2) {
      return percent(var0) >= factoryMinPercent(var2);
   }

   public static String factoryNote(String var0) {
      return "ЦЕХ ОТ " + factoryMinPercent(var0) + "%";
   }

   public static int factoryPrice(int var0, double var1) {
      if (var0 <= 0) {
         return var0;
      } else {
         double var3 = Math.max(0.0, Math.min(1.0, var1));
         return var3 >= 0.999 ? var0 : (int)Math.min(2.147483647E9, Math.ceil(var0 * (1.0 + (1.0 - var3) * 1.0) - 1.0E-9));
      }
   }

   public static boolean machineWorks(int var0, double var1, int var3) {
      int var4 = percent(var1);
      if (var4 < var3) {
         return false;
      } else if (var4 >= 100) {
         return true;
      } else {
         double var5 = var0 * 0.6180339887498949 % 1.0;
         return var5 < var1;
      }
   }
}
