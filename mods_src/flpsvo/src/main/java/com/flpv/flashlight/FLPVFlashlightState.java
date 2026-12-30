package com.flpv.flashlight;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class FLPVFlashlightState {
   private static final Map<UUID, Boolean> ON = new ConcurrentHashMap<>();

   private FLPVFlashlightState() {
   }

   public static void accept(UUID var0, boolean var1) {
      if (var1) {
         ON.put(var0, Boolean.TRUE);
      } else {
         ON.remove(var0);
      }
   }

   public static boolean isOn(UUID var0) {
      return ON.containsKey(var0);
   }

   public static Iterable<UUID> players() {
      return ON.keySet();
   }

   public static void clear() {
      ON.clear();
   }
}
