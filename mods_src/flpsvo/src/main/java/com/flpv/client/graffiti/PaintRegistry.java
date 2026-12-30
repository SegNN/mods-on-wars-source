package com.flpv.client.graffiti;

import com.flpv.FLPV;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import minecrafttransportsimulator.entities.instances.EntityVehicleF_Physics;

public final class PaintRegistry {
   private static final Map<String, PaintOverlay> OVERLAYS = new HashMap<>();
   private static int ticks;

   private PaintRegistry() {
   }

   public static synchronized PaintOverlay get(String var0) {
      return OVERLAYS.get(var0);
   }

   public static synchronized List<PaintOverlay> all() {
      return new ArrayList<>(OVERLAYS.values());
   }

   public static synchronized int count() {
      return OVERLAYS.size();
   }

   public static synchronized PaintOverlay attach(String var0, EntityVehicleF_Physics var1, byte[] var2) {
      return attach(var0, new IvPaintSource(var1), var2);
   }

   public static synchronized PaintOverlay attach(String var0, PaintSource var1, byte[] var2) {
      detach(var0);

      try {
         PaintOverlay var3 = new PaintOverlay(var0, var1, PaintContainer.decode(var2));
         OVERLAYS.put(var0, var3);
         return var3;
      } catch (Throwable var4) {
         FLPV.LOGGER.warn("Paint: cannot put a drawing on a vehicle", var4);
         return null;
      }
   }

   public static synchronized void detach(String var0) {
      PaintOverlay var1 = OVERLAYS.remove(var0);
      if (var1 != null) {
         var1.close();
      }
   }

   public static synchronized void detachAll() {
      for (PaintOverlay var1 : OVERLAYS.values()) {
         var1.close();
      }

      OVERLAYS.clear();
   }

   public static synchronized void tick() {
      if (!OVERLAYS.isEmpty()) {
         boolean var0 = ++ticks % 10 == 0;

         for (String var2 : new ArrayList<>(OVERLAYS.keySet())) {
            PaintOverlay var3 = OVERLAYS.get(var2);

            try {
               if (!var3.valid()) {
                  detach(var2);
               } else if (var0) {
                  var3.refresh();
               }
            } catch (Throwable var5) {
               detach(var2);
            }
         }
      }
   }
}
