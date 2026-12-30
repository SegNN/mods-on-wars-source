package com.flpv.client;

import java.lang.reflect.Method;

public final class IvfHitPanelSwitch {
   private static Method visible;
   private static Method toggle;
   private static boolean looked;

   private IvfHitPanelSwitch() {
   }

   private static void look() {
      if (!looked) {
         looked = true;

         try {
            Class var0 = Class.forName("ivf.forge.client.HitPanelApi");
            visible = var0.getMethod("visible");
            toggle = var0.getMethod("toggle");
         } catch (Throwable var1) {
            visible = null;
            toggle = null;
         }
      }
   }

   public static boolean available() {
      look();
      return visible != null && toggle != null;
   }

   public static boolean visible() {
      if (!available()) {
         return true;
      } else {
         try {
            return (Boolean)visible.invoke(null);
         } catch (Throwable var1) {
            return true;
         }
      }
   }

   public static boolean toggle() {
      if (!available()) {
         return true;
      } else {
         try {
            return (Boolean)toggle.invoke(null);
         } catch (Throwable var1) {
            return visible();
         }
      }
   }
}
