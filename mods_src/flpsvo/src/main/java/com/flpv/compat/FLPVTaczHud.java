package com.flpv.compat;

import com.flpv.FLPV;
import com.tacz.guns.client.gui.overlay.GunHudOverlay;
import java.lang.reflect.Method;

public final class FLPVTaczHud {
   private static Method method;
   private static boolean tried;

   private FLPVTaczHud() {
   }

   public static void countAmmo(Object var0, Object var1, Object var2, Object var3, boolean var4) {
      if (!tried) {
         tried = true;

         try {
            for (Method var8 : GunHudOverlay.class.getDeclaredMethods()) {
               if (var8.getName().equals("handleCacheCount")) {
                  var8.setAccessible(true);
                  method = var8;
               }
            }
         } catch (Throwable var10) {
            FLPV.LOGGER.warn("TaCZ HUD: the ammunition count is not available: {}", var10.toString());
         }
      }

      if (method != null) {
         try {
            if (method.getParameterCount() == 5) {
               method.invoke(null, var0, var1, var2, var3, var4);
            } else {
               method.invoke(null, var0, var1, var2, var3);
            }
         } catch (Throwable var9) {
            method = null;
         }
      }
   }
}
