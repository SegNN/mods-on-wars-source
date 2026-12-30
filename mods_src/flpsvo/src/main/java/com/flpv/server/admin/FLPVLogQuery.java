package com.flpv.server.admin;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public final class FLPVLogQuery {
   public static final int SIGN_ALL = 0;
   public static final int SIGN_IN = 1;
   public static final int SIGN_OUT = 2;
   public static final int SORT_TIME_DESC = 0;
   public static final int SORT_TIME_ASC = 1;
   public static final int SORT_AMOUNT_DESC = 2;
   public static final int SORT_AMOUNT_ASC = 3;

   private FLPVLogQuery() {
   }

   public static boolean matches(FLPVActionLog.Entry var0, FLPVLogQuery.Query var1) {
      if (var1.catMask() != FLPVLogTypes.Cat.ALL_MASK && (var1.catMask() & var0.cat().bit()) == 0) {
         return false;
      } else if (var1.sign() == 1 && var0.amount() <= 0L) {
         return false;
      } else if (var1.sign() == 2 && var0.amount() >= 0L) {
         return false;
      } else if (!var1.currency().isEmpty() && !var1.currency().equals(var0.currency())) {
         return false;
      } else {
         String var2 = var1.text();
         if (var2.isEmpty()) {
            return true;
         } else {
            String[] var3 = var2.toLowerCase(Locale.ROOT).split("\\s+");

            for (String var7 : var3) {
               if (!var7.isEmpty()
                  && !has(var0.actor(), var7)
                  && !has(var0.target(), var7)
                  && !has(var0.action(), var7)
                  && !has(var0.details(), var7)
                  && !has(var0.place(), var7)
                  && !has(var0.type().title, var7)
                  && !has(var0.cat().title, var7)
                  && !has(Long.toString(var0.amount()), var7)) {
                  return false;
               }
            }

            return true;
         }
      }
   }

   private static boolean has(String var0, String var1) {
      return var0 != null && !var0.isEmpty() && var0.toLowerCase(Locale.ROOT).contains(var1);
   }

   private static Comparator<FLPVActionLog.Entry> comparator(int var0) {
      Comparator var1 = Comparator.comparingLong(FLPVActionLog.Entry::time).reversed();

      return switch (var0) {
         case 1 -> Comparator.comparingLong(FLPVActionLog.Entry::time);
         case 2 -> Comparator.<FLPVActionLog.Entry>comparingInt(var0x -> var0x.amount() == 0L ? 1 : 0)
            .thenComparing(Comparator.comparingLong(FLPVActionLog.Entry::amount).reversed())
            .thenComparing(var1);
         case 3 -> Comparator.<FLPVActionLog.Entry>comparingInt(var0x -> var0x.amount() == 0L ? 1 : 0)
            .thenComparingLong(FLPVActionLog.Entry::amount)
            .thenComparing(var1);
         default -> var1;
      };
   }

   public static FLPVLogQuery.Result run(List<FLPVActionLog.Entry> var0, FLPVLogQuery.Query var1, int var2) {
      ArrayList var3 = new ArrayList();
      long[] var4 = new long[3];
      long[] var5 = new long[3];

      for (FLPVActionLog.Entry var7 : var0) {
         if (matches(var7, var1)) {
            var3.add(var7);
            int var8 = FLPVLogTypes.currencyIndex(var7.currency());
            if (var8 >= 0 && var7.amount() != 0L) {
               if (var7.amount() > 0L) {
                  var4[var8] += var7.amount();
               } else {
                  var5[var8] -= var7.amount();
               }
            }
         }
      }

      var3.sort(comparator(var1.sort()));
      ArrayList var9 = var2 >= 0 && var3.size() > var2 ? new ArrayList(var3.subList(0, var2)) : var3;
      return new FLPVLogQuery.Result(var9, new FLPVLogQuery.Summary(var3.size(), var4, var5));
   }

   public static FLPVLogQuery.Result runLocal(List<FLPVActionLog.Entry> var0, FLPVLogQuery.Query var1) {
      return run(var0, var1, -1);
   }

   public record Query(int catMask, int sign, int sort, String currency, String text) {
      public static final FLPVLogQuery.Query ALL = new FLPVLogQuery.Query(FLPVLogTypes.Cat.ALL_MASK, 0, 0, "", "");

      public Query(int catMask, int sign, int sort, String currency, String text) {
         if (catMask == 0) {
            catMask = FLPVLogTypes.Cat.ALL_MASK;
         }

         if (sign < 0 || sign > 2) {
            sign = 0;
         }

         if (sort < 0 || sort > 3) {
            sort = 0;
         }

         currency = currency == null ? "" : currency;
         text = text == null ? "" : text.trim();
         this.catMask = catMask;
         this.sign = sign;
         this.sort = sort;
         this.currency = currency;
         this.text = text;
      }

      public int signature() {
         int var1 = this.catMask;
         var1 = var1 * 31 + this.sign;
         var1 = var1 * 31 + this.sort;
         var1 = var1 * 31 + this.currency.hashCode();
         return var1 * 31 + this.text.toLowerCase(Locale.ROOT).hashCode();
      }

      public boolean isDefault() {
         return this.catMask == FLPVLogTypes.Cat.ALL_MASK && this.sign == 0 && this.sort == 0 && this.currency.isEmpty() && this.text.isEmpty();
      }
   }

   public record Result(List<FLPVActionLog.Entry> shown, FLPVLogQuery.Summary summary) {
   }

   public record Summary(int total, long[] in, long[] out) {
      public static FLPVLogQuery.Summary empty() {
         return new FLPVLogQuery.Summary(0, new long[3], new long[3]);
      }
   }
}
