package com.flpv.client.diag;

import com.flpv.FLPV;
import java.util.HashMap;
import java.util.Map;

public final class ClientFaults {
   private static final Map<String, Integer> SEEN = new HashMap<>();

   private ClientFaults() {
   }

   public static void caught(String var0, Throwable var1) {
      String var2 = var0 + "|" + var1.getClass().getName() + "|" + (var1.getStackTrace().length > 0 ? var1.getStackTrace()[0] : "");
      int var3 = SEEN.merge(var2, 1, Integer::sum);
      if (var3 == 1) {
         FLPV.LOGGER.error("[FLPV] a fault in {}", var0, var1);
         ClientCrashes.fault(var0, var1);
      } else if (var3 % 500 == 0) {
         FLPV.LOGGER.warn("[FLPV] a fault in {} came {} times: {}", new Object[]{var0, var3, var1.toString()});
      }
   }
}
