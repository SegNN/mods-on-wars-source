package com.flpv.inbound.compat;

import com.mojang.logging.LogUtils;
import org.slf4j.Logger;

public interface SplitGuard {
   Logger LOG = LogUtils.getLogger();
   String REMOVED_PLOT = "Sub-level assembly attempted inside plot of already removed sub-level";

   static boolean isRemovedPlot(RuntimeException var0) {
      return "Sub-level assembly attempted inside plot of already removed sub-level".equals(var0.getMessage());
   }

   static void swallowed(RuntimeException var0) {
      LOG.warn("Sable: aircraft split skipped, otherwise the world would crash ({})", var0.getMessage());
   }
}
