package com.fullfud.fullfud.client.particle;

import java.lang.reflect.Method;
import net.minecraft.world.level.Level;
import net.minecraftforge.fml.ModList;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

final class IvfBlast {
   private static final Logger LOGGER = LoggerFactory.getLogger("ShadedWar");
   private static Method blast;
   private static boolean looked;

   private IvfBlast() {
   }

   private static double charge(byte type) {
      return switch (type) {
         case 1 -> 1.5;
         case 2 -> 50.0;
         case 3 -> 1150.0;
         case 4 -> 90.0;
         case 5 -> 1.0;
         default -> 1.0;
      };
   }

   static boolean draw(Level level, double x, double y, double z, byte type, boolean airburst) {
      if (!looked) {
         looked = true;
         if (ModList.get().isLoaded("ivf")) {
            try {
               blast = Class.forName("ivf.forge.api.IvfFleetApi")
                  .getMethod("blast", Level.class, double.class, double.class, double.class, double.class, String.class, boolean.class);
            } catch (LinkageError | ReflectiveOperationException var12) {
               LOGGER.info("IVF is older than API 24: drone blasts keep their own cloud");
            }
         }
      }

      if (blast == null) {
         return false;
      } else {
         boolean shaped = type == 1 || type == 5;

         try {
            return (Boolean)blast.invoke(null, level, x, y, z, charge(type), shaped ? "heat" : "he", airburst);
         } catch (RuntimeException | ReflectiveOperationException var11) {
            LOGGER.warn("IVF did not draw a blast; the own cloud from now on", var11);
            blast = null;
            return false;
         }
      }
   }
}
