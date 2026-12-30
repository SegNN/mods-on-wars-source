package com.flpv.client.ui;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class Calm {
   private static final Set<String> NAMES = Set.of(
      "НАТО",
      "ССО",
      "ГАЗ",
      "ЗИЛ",
      "МАЗ",
      "КАМАЗ",
      "АГС",
      "ПТУР",
      "РЭБ",
      "ПВО",
      "АФК",
      "БПЛА",
      "ЛЦУ",
      "США",
      "УАЗ",
      "ВАЗ",
      "ЗУ",
      "САУ",
      "АК",
      "АКМ",
      "АКС",
      "АШ",
      "РСЗО",
      "БО",
      "ТОС",
      "ОК",
      "ИИ",
      "ГАИ",
      "УДО"
   );
   private static final Set<String> SMALL = Set.of("КМ", "СМ", "ММ", "КГ", "ШТ", "ДН", "ВКЛ", "ВЫКЛ", "ФР", "ТЫС", "СТР");
   private static final Set<String> CUT = Set.of("ПОДР", "ТРОФ", "УР", "УБ", "ДН", "ФР", "НАРУЧН", "МИН", "СЕК", "ШТ", "ТЫС", "МЕС", "СМ", "МАКС", "ЗАМ", "СТР");
   private static final Map<String, String> OWN = Map.of(
      "РОССИЯ", "Россия", "РОССИИ", "России", "РОССИЮ", "Россию", "РОССИЕЙ", "Россией", "PVP", "PvP", "BATTLE", "Battle", "КОРД", "Корд"
   );
   private static final Map<String, String> CACHE = new HashMap<>();

   private Calm() {
   }

   private static boolean big(char var0) {
      return var0 >= 1040 && var0 <= 1071 || var0 == 1025;
   }

   private static boolean word(char var0) {
      return Character.isLetterOrDigit(var0);
   }

   public static String of(String var0) {
      if (var0 == null) {
         return null;
      } else {
         if (var0.indexOf(8594) >= 0 || var0.indexOf(8592) >= 0 || var0.contains("->")) {
            var0 = var0.replace('→', '›').replace("->", "›").replace('←', '‹');
         }

         boolean var1 = false;

         for (int var2 = 1; var2 < var0.length() && !var1; var2++) {
            var1 = big(var0.charAt(var2)) && big(var0.charAt(var2 - 1));
         }

         if (!var1 && !var0.contains("PVP")) {
            return var0;
         } else {
            String var3 = CACHE.get(var0);
            if (var3 != null) {
               return var3;
            } else {
               if (CACHE.size() > 6000) {
                  CACHE.clear();
               }

               var3 = make(var0);
               CACHE.put(var0, var3);
               return var3;
            }
         }
      }
   }

   private static String make(String var0) {
      StringBuilder var1 = new StringBuilder(var0.length());
      boolean var2 = true;
      boolean var3 = false;
      String var4 = "";
      int var5 = var0.length();
      int var6 = 0;

      while (var6 < var5) {
         char var7 = var0.charAt(var6);
         if (!word(var7)) {
            var1.append(var7);
            if (var7 != '\n' && var7 != 183 && var7 != 8226 && var7 != 171) {
               if (var7 == '!' || var7 == '?' || var7 == 8230 || var7 == '.' && !CUT.contains(var4) && (var6 + 1 >= var5 || var0.charAt(var6 + 1) == ' ')) {
                  var2 = true;
               }
            } else {
               var2 = true;
            }

            var6++;
         } else {
            int var8 = var6;

            while (var8 < var5 && (word(var0.charAt(var8)) || var0.charAt(var8) == '-' && var8 + 1 < var5 && word(var0.charAt(var8 + 1)) && var8 > var6)) {
               var8++;
            }

            String var9 = var0.substring(var6, var8);
            String var10 = down(var9, var3 || next(var0, var8));
            boolean var11 = true;

            for (int var12 = 0; var12 < var9.length(); var12++) {
               var11 &= !Character.isLetter(var9.charAt(var12));
            }

            var3 = var11 || caps(var9);
            if (var2 && !var10.isEmpty() && !var10.equals(var9)) {
               var10 = Character.toUpperCase(var10.charAt(0)) + var10.substring(1);
            }

            var1.append(var10);
            var2 = false;
            var4 = var9;
            var6 = var8;
         }
      }

      return var1.toString();
   }

   private static boolean next(String var0, int var1) {
      while (var1 < var0.length() && !word(var0.charAt(var1))) {
         var1++;
      }

      return var1 + 1 < var0.length() && big(var0.charAt(var1)) && big(var0.charAt(var1 + 1));
   }

   private static boolean caps(String var0) {
      int var1 = 0;

      for (int var2 = 0; var2 < var0.length(); var2++) {
         char var3 = var0.charAt(var2);
         if (big(var3)) {
            var1++;
         } else if (Character.isLetter(var3)) {
            return false;
         }
      }

      return var1 >= 2;
   }

   private static String down(String var0, boolean var1) {
      String var2 = OWN.get(var0);
      if (var2 != null) {
         return var2;
      } else if (var0.length() == 1) {
         return var1 && big(var0.charAt(0)) ? var0.toLowerCase(Locale.ROOT) : var0;
      } else if (var0.indexOf(45) < 0) {
         return part(var0, false);
      } else {
         String[] var3 = var0.split("-");
         StringBuilder var4 = new StringBuilder(var0.length());

         for (int var5 = 0; var5 < var3.length; var5++) {
            if (var5 > 0) {
               var4.append('-');
            }

            boolean var6 = var5 + 1 < var3.length && var3[var5].length() <= 3 && !var3[var5 + 1].isEmpty() && Character.isDigit(var3[var5 + 1].charAt(0));
            var4.append(part(var3[var5], var6));
         }

         return var4.toString();
      }
   }

   private static String part(String var0, boolean var1) {
      if (!var1 && !var0.isEmpty() && !NAMES.contains(var0)) {
         boolean var2 = false;

         for (int var3 = 0; var3 < var0.length(); var3++) {
            char var4 = var0.charAt(var3);
            if (!big(var4)) {
               return var0;
            }

            var2 |= "АЕЁИОУЫЭЮЯ".indexOf(var4) >= 0;
         }

         return var0.length() <= 1 || !var2 && !SMALL.contains(var0) ? var0 : var0.toLowerCase(Locale.ROOT);
      } else {
         return var0;
      }
   }
}
