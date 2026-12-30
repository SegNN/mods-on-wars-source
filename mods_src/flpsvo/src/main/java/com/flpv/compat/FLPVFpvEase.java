package com.flpv.compat;

import com.flpv.FLPV;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.phys.AABB;

public final class FLPVFpvEase {
   public static final float DAMAGE_FACTOR = 12.0F;
   public static final double MARGIN = 0.12;
   private static boolean broken;
   private static Constructor<?> layoutCtor;
   private static Constructor<?> boxCtor;
   private static Method rotorsM;
   private static Method propM;
   private static Method motorM;
   private static Method boxesM;
   private static Method partM;
   private static Method aabbM;

   private FLPVFpvEase() {
   }

   public static Object widen(Object var0) {
      if (!broken && var0 != null) {
         try {
            Class var1 = var0.getClass();
            if (layoutCtor == null) {
               rotorsM = var1.getMethod("rotors");
               propM = var1.getMethod("propRadius");
               motorM = var1.getMethod("motorRadius");
               boxesM = var1.getMethod("boxes");
               layoutCtor = var1.getConstructors()[0];
            }

            List var2 = (List)boxesM.invoke(var0);
            ArrayList var3 = new ArrayList(var2.size());

            for (Object var5 : var2) {
               if (boxCtor == null) {
                  Class var6 = var5.getClass();
                  partM = var6.getMethod("part");
                  aabbM = var6.getMethod("box");
                  boxCtor = var6.getConstructors()[0];
               }

               var3.add(boxCtor.newInstance(partM.invoke(var5), ((AABB)aabbM.invoke(var5)).inflate(0.12)));
            }

            return layoutCtor.newInstance(rotorsM.invoke(var0), (Double)propM.invoke(var0) + 0.12, (Double)motorM.invoke(var0) + 0.06, var3);
         } catch (Throwable var7) {
            broken = true;
            FLPV.LOGGER.warn("FPV easier to shoot down is off (the drone model of Shaded War is not the known one)", var7);
            return var0;
         }
      } else {
         return var0;
      }
   }
}
