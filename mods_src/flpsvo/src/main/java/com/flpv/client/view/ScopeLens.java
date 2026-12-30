package com.flpv.client.view;

import com.flpv.client.VideoMemory;
import java.lang.reflect.Method;

public final class ScopeLens {
   public static volatile boolean exactRim = Boolean.getBoolean("flpv.exactRim");
   public static volatile Boolean glass = System.getProperty("flpv.scopeGlass") == null ? null : Boolean.valueOf(System.getProperty("flpv.scopeGlass"));
   private static Method mode;
   private static boolean failed;

   private ScopeLens() {
   }

   public static boolean plain(Object var0) {
      Boolean var1 = glass;
      if (var1 != null ? !var1 : VideoMemory.tight()) {
         if (!failed && var0 != null) {
            try {
               if (mode == null) {
                  mode = var0.getClass().getMethod("getVisionMode");
               }

               return mode.invoke(var0) instanceof Enum var2 && var2.ordinal() == 0;
            } catch (RuntimeException | ReflectiveOperationException var4) {
               failed = true;
               return false;
            }
         } else {
            return false;
         }
      } else {
         return false;
      }
   }
}
