package com.flpv.couple;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;

public final class CoupleText {
   public static final int NONE = 0;
   public static final int PAIR = 1;
   public static final int MARRIED = 2;
   private static final ZoneId MOSCOW = ZoneId.of("Europe/Moscow");
   private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd.MM.yyyy");

   private CoupleText() {
   }

   public static String line(int var0, boolean var1, boolean var2, String var3) {
      if (var0 == 0 || var3 == null || var3.isEmpty()) {
         return "Не в браке";
      } else {
         return var0 == 1 ? "Встречается с " + var3 : (var1 && !var2 ? "Замужем за " : (!var1 && var2 ? "Женат на " : "В браке с ")) + var3;
      }
   }

   public static String date(long var0) {
      return DAY.format(day(var0));
   }

   private static LocalDate day(long var0) {
      return Instant.ofEpochMilli(var0).atZone(MOSCOW).toLocalDate();
   }

   public static String since(int var0, long var1, long var3) {
      if (var0 != 0 && var1 > 0L) {
         long var5 = ChronoUnit.DAYS.between(day(var1), day(var3));
         return "с " + date(var1) + (var5 > 0L ? ", " + var5 + " дн." : "");
      } else {
         return "";
      }
   }
}
