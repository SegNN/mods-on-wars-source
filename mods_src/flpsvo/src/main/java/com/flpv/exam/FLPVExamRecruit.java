package com.flpv.exam;

import com.flpv.apps.FLPVBank;
import java.util.List;
import java.util.Locale;

public final class FLPVExamRecruit {
   private static final String[] NOT_EARNED = new String[]{
      "пополнение",
      "перевод",
      "обмен",
      "возврат",
      "путь новобранца",
      "экзамен",
      "выдача администратором",
      "изменение администратором",
      "pvp",
      "сброс",
      "бонус проходки",
      "операция",
      "обыск",
      "лицензия"
   };

   private FLPVExamRecruit() {
   }

   public static boolean earned(String var0) {
      if (var0 == null) {
         return false;
      } else {
         String var1 = var0.toLowerCase(Locale.ROOT);

         for (String var5 : NOT_EARNED) {
            if (var1.startsWith(var5)) {
               return false;
            }
         }

         return true;
      }
   }

   public static long earnedSince(String var0, long var1) {
      List<FLPVBank.Tx> var3 = FLPVBank.history(var0);
      long var4 = 0L;

      for (FLPVBank.Tx var7 : var3) {
         if (var7.ts >= var1 && var7.delta > 0 && earned(var7.text)) {
            var4 += var7.delta;
         }
      }

      return var4;
   }
}
