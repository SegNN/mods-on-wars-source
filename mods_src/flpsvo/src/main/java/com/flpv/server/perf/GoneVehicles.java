package com.flpv.server.perf;

import com.flpv.FLPV;
import com.flpv.server.FLPVServerEvents;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class GoneVehicles {
   private static final List<Map<?, ?>> MAPS = find();

   private GoneVehicles() {
   }

   public static void gone(UUID var0) {
      for (Map var2 : MAPS) {
         var2.remove(var0);
      }
   }

   private static List<Map<?, ?>> find() {
      ArrayList var0 = new ArrayList();

      for (String var4 : new String[]{"PERSISTENT_TRACKED_VEHICLES", "SERVER_VEHICLE_TEAM_MAP", "SERVER_VEHICLE_FACTION_MAP"}) {
         try {
            Field var5 = FLPVServerEvents.class.getDeclaredField(var4);
            var5.setAccessible(true);
            var0.add((Map)var5.get(null));
         } catch (Throwable var6) {
            FLPV.LOGGER.error("[FLPV] removed vehicles of MTS stay on the map: no {}", var4, var6);
         }
      }

      return var0;
   }
}
