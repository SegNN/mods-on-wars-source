package com.flpv.economy;

import com.flpv.pvd.PvdCargo;

public final class FLPVShiftModes {
   public static final int STANDARD = 0;
   public static final int SHORT = 1;
   public static final int LONG = 2;
   public static final int COUNT = 3;
   public static final int AMMO_CRATE = 3;
   public static final int SUPPLY_CRATE = 4;
   public static final int ALL = 5;
   public static final int STORE_PERMILLE = 556;
   private static final int[] QUOTA = new int[]{10, 5, 15, 10, 10};
   private static final int[] PAY_PERMILLE = new int[]{1000, 380, 1500, 694, 694};
   private static final int[] TIME_PERMILLE = new int[]{1000, 600, 1000, 1000, 1000};
   private static final String[] TITLES = new String[]{"СТАНДАРТНАЯ", "КОРОТКАЯ", "УВЕЛИЧЕННАЯ", "ЯЩИК БОЕПРИПАСОВ", "ЯЩИК СНАБЖЕНИЯ"};
   public static final int TYPICAL_GLUE_MS = 20000;

   private FLPVShiftModes() {
   }

   public static boolean valid(int var0) {
      return var0 >= 0 && var0 < 5;
   }

   public static PvdCargo cargo(int var0) {
      return var0 == 3 ? PvdCargo.AMMO : (var0 == 4 ? PvdCargo.SUPPLY : null);
   }

   public static int clamp(int var0) {
      return valid(var0) ? var0 : 0;
   }

   public static int quota(int var0) {
      return QUOTA[clamp(var0)];
   }

   public static int payPermille(int var0) {
      return PAY_PERMILLE[clamp(var0)];
   }

   public static int timePermille(int var0) {
      return TIME_PERMILLE[clamp(var0)];
   }

   public static String title(int var0) {
      return TITLES[clamp(var0)];
   }

   public static int scaled(int var0, int var1) {
      return (int)Math.round(var0 * payPermille(var1) / 1000.0);
   }

   public static long typicalMs(int var0) {
      return 32000L - 20000L * (1000 - timePermille(var0)) / 1000L;
   }

   public static long normMs(int var0, long var1) {
      return quota(var0) * (typicalMs(var0) + var1);
   }

   public static double paceHourDollars(int var0, long var1) {
      return 3600000.0 / normMs(var0, var1) * scaled(100, var0);
   }
}
