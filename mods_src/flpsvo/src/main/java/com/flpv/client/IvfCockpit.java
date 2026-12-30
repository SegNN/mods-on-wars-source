package com.flpv.client;

import java.lang.reflect.Method;

public final class IvfCockpit {
   private static Method takesHotbar;
   private static boolean looked;

   private IvfCockpit() {
   }

   public static boolean takesHotbar() {
      if (!looked) {
         looked = true;

         try {
            takesHotbar = Class.forName("ivf.forge.aircraft.frame.client.CockpitScreen").getMethod("takesHotbar");
         } catch (Throwable var2) {
            takesHotbar = null;
         }
      }

      if (takesHotbar == null) {
         return false;
      } else {
         try {
            return (Boolean)takesHotbar.invoke(null);
         } catch (Throwable var1) {
            takesHotbar = null;
            return false;
         }
      }
   }
}
