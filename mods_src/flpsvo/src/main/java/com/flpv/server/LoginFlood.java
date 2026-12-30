package com.flpv.server;

import com.flpv.FLPV;

public final class LoginFlood {
   private static final int CALM = 5;
   private static long second;
   private static long said;
   private static int inSecond;
   private static long closed;

   private LoginFlood() {
   }

   public static synchronized boolean over() {
      long var0 = System.nanoTime();
      if (second == 0L || var0 - second > 1000000000L) {
         second = var0;
         inSecond = 0;
      }

      if (++inSecond <= 5) {
         return false;
      } else {
         closed++;
         if (said == 0L || var0 - said > 10000000000L) {
            said = var0;
            FLPV.LOGGER.warn("[FLPV] a flood of logins without Forge, closed without an answer since the start: {}", closed);
         }

         return true;
      }
   }

   public static synchronized long closed() {
      return closed;
   }
}
