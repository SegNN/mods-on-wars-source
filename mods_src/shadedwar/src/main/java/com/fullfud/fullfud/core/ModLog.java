package com.fullfud.fullfud.core;

import java.util.concurrent.atomic.AtomicBoolean;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ModLog {
   private static final Logger LOGGER = LoggerFactory.getLogger("ShadedWar");
   private static final boolean DIAGNOSTICS = Boolean.getBoolean("shadedwar.debug");
   private static final AtomicBoolean STARTED = new AtomicBoolean();

   private ModLog() {
   }

   public static void startup() {
      if (STARTED.compareAndSet(false, true)) {
         LOGGER.info("Shaded War initialized");
      }
   }

   public static void info(String message, Object... arguments) {
      if (DIAGNOSTICS) {
         LOGGER.info(message, arguments);
      }
   }

   public static void warn(String message, Object... arguments) {
      if (DIAGNOSTICS) {
         LOGGER.warn(message, arguments);
      }
   }

   public static void error(String message, Object... arguments) {
      if (DIAGNOSTICS) {
         LOGGER.error(message, arguments);
      }
   }
}
