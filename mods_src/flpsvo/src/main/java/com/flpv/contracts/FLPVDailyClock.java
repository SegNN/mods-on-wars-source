package com.flpv.contracts;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;

public final class FLPVDailyClock {
   public static final ZoneId MSK = ZoneId.of("Europe/Moscow");
   public static volatile String testDay;

   private FLPVDailyClock() {
   }

   public static String today() {
      String var0 = testDay;
      return var0 != null ? var0 : LocalDate.now(MSK).toString();
   }

   public static long msToNextDay() {
      ZonedDateTime var0 = ZonedDateTime.now(MSK);
      ZonedDateTime var1 = var0.toLocalDate().plusDays(1L).atStartOfDay(MSK);
      return Math.max(0L, var1.toInstant().toEpochMilli() - var0.toInstant().toEpochMilli());
   }
}
