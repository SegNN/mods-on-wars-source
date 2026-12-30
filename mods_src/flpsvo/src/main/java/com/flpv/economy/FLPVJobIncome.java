package com.flpv.economy;

import com.flpv.haul.FLPVHaul;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public final class FLPVJobIncome {
   public static final double DEFAULT_FACTOR = 0.9;
   private static final double MAX_FACTOR = 2.0;
   public static final double OVER_CAP_SHARE = 0.3;
   public static volatile Double testFactor;
   public static volatile Double testEarnMoney;
   public static volatile Double testEarnMats;
   public static volatile Double testMachineFactor;
   private static final Map<String, Double> CARRY = new HashMap<>();
   public static final double DEFAULT_EARN_MONEY = 1.0;
   public static final double DEFAULT_EARN_MATS = 1.5;

   public static int overCapPercent() {
      return (int)Math.round(30.0);
   }

   private FLPVJobIncome() {
   }

   public static double factor() {
      Double var0 = testFactor;
      double var1 = var0 != null ? var0 : FLPVHaul.config().jobIncomeFactor;
      return var1 > 0.0 && var1 <= 2.0 ? var1 : 0.9;
   }

   public static double earnMoney() {
      Double var0 = testEarnMoney;
      double var1 = var0 != null ? var0 : FLPVHaul.config().earnMoneyFactor;
      return var1 > 0.0 && var1 <= 3.0 ? var1 : 1.0;
   }

   public static double earnMats() {
      Double var0 = testEarnMats;
      if (var0 == null) {
         return 0.0;
      } else {
         double var1 = var0;
         return var1 > 0.0 && var1 <= 5.0 ? var1 : 1.5;
      }
   }

   public static double moneyFactor() {
      return factor() * earnMoney();
   }

   public static double matFactor() {
      return factor() * earnMats();
   }

   public static long money(long var0) {
      double var2 = earnMoney();
      return var0 > 0L && var2 != 1.0 ? Math.max(1L, Math.round(var0 * var2)) : var0;
   }

   public static int money(int var0) {
      return (int)Math.min(2147483647L, money(var0 + 0L));
   }

   public static long mats(long var0) {
      double var2 = earnMats();
      if (var2 <= 0.0) {
         return 0L;
      } else {
         return var0 > 0L && var2 != 1.0 ? Math.max(1L, Math.round(var0 * var2)) : var0;
      }
   }

   public static int mats(int var0) {
      return (int)Math.min(2147483647L, mats(var0 + 0L));
   }

   public static double machineFactor() {
      Double var0 = testMachineFactor;
      double var1 = var0 != null ? var0 : FLPVHaul.config().machineIncomeFactor;
      return var1 > 0.0 && var1 <= 3.0 ? var1 : 1.2;
   }

   public static long scaleMachine(long var0) {
      double var2 = moneyFactor() * machineFactor();
      return var0 > 0L && var2 != 1.0 ? Math.round(var0 * var2) : var0;
   }

   public static long scaleMachineMat(long var0) {
      double var2 = matFactor() * machineFactor();
      return var0 > 0L && var2 != 1.0 ? Math.round(var0 * var2) : var0;
   }

   public static long capMachine(long var0) {
      return var0 <= 0L ? var0 : Math.max(1L, scaleMachine(var0));
   }

   public static int capMachine(int var0) {
      return (int)Math.min(2147483647L, capMachine(var0 + 0L));
   }

   public static long scale(long var0) {
      double var2 = moneyFactor();
      return var0 > 0L && var2 != 1.0 ? Math.round(var0 * var2) : var0;
   }

   public static long scaleMat(long var0) {
      double var2 = matFactor();
      return var0 > 0L && var2 != 1.0 ? Math.round(var0 * var2) : var0;
   }

   private static double earnOf(String var0) {
      return var0 != null && var0.contains("mat") ? earnMats() : earnMoney();
   }

   public static long scale(Object var0, String var1, long var2) {
      return scale(var0, var1, var2, 1.0);
   }

   public static long scale(Object var0, String var1, long var2, double var4) {
      double var6 = factor() * earnOf(var1) * (var4 > 0.0 ? var4 : 1.0);
      if (var2 > 0L && var6 != 1.0) {
         String var8 = var0 + "|" + var1;
         synchronized (CARRY) {
            double var10 = var2 * var6 + CARRY.getOrDefault(var8, 0.5);
            long var12 = (long)Math.floor(var10 + 1.0E-9);
            CARRY.put(var8, Math.max(0.0, var10 - var12));
            return var12;
         }
      } else {
         return var2;
      }
   }

   public static long cap(long var0) {
      return var0 <= 0L ? var0 : Math.max(1L, scale(var0));
   }

   public static int cap(int var0) {
      return (int)Math.min(2147483647L, cap(var0 + 0L));
   }

   public static long capMat(long var0) {
      return var0 > 0L && !(earnMats() <= 0.0) ? Math.max(1L, scaleMat(var0)) : Math.min(var0, 0L);
   }

   public static void resetForTests() {
      synchronized (CARRY) {
         CARRY.clear();
      }

      testFactor = null;
      testEarnMoney = 1.0;
      testEarnMats = 1.0;
   }

   public static String note() {
      double var0 = factor();
      if (var0 == 1.0) {
         return "";
      } else {
         long var2 = Math.round((1.0 - var0) * 100.0);
         return " Выплаты за работу умножены на "
            + (var0 == Math.rint(var0 * 100.0) / 100.0 ? String.valueOf(var0) : String.format(Locale.ROOT, "%.2f", var0))
            + (var2 > 0L ? " (−" + var2 + " %)." : (var2 < 0L ? " (+" + -var2 + " %)." : "."));
      }
   }
}
