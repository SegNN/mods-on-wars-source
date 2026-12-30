package com.flpv.client.util;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.LoggerContext;
import org.apache.logging.log4j.core.Filter.Result;
import org.apache.logging.log4j.core.config.Configuration;
import org.apache.logging.log4j.core.filter.AbstractFilter;

public final class FLPVNetShield {
   private static final String HOST = "frontpolemc.ru";

   private FLPVNetShield() {
   }

   public static String getHost() {
      return "frontpolemc.ru";
   }

   public static void initShield() {
      try {
         String var0 = getHost();
         LoggerContext var1 = (LoggerContext)LogManager.getContext(false);
         Configuration var2 = var1.getConfiguration();
         var2.addFilter(
            new AbstractFilter() {
               public Result filter(LogEvent var1) {
                  if (var1 != null && var1.getMessage() != null) {
                     String var2x = var1.getMessage().getFormattedMessage();
                     return var2x == null
                           || !var2x.contains("Connecting to")
                              && !var2x.contains("frontpolemc.ru")
                              && !var2x.contains("5.83.140")
                              && !var2x.contains("25574")
                              && !var2x.contains("25565")
                        ? Result.NEUTRAL
                        : Result.DENY;
                  } else {
                     return Result.NEUTRAL;
                  }
               }
            }
         );
         var1.updateLoggers();
      } catch (Throwable var3) {
      }
   }
}
