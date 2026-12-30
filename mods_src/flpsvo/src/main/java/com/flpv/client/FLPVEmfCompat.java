package com.flpv.client;

import com.flpv.FLPV;
import com.flpv.compat.emf.EmfPoseCompat;
import java.lang.reflect.Field;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT},
   bus = Bus.MOD
)
public final class FLPVEmfCompat {
   static final int LOD_DISTANCE = 8;

   private FLPVEmfCompat() {
   }

   @SubscribeEvent
   public static void setup(FMLClientSetupEvent var0) {
      var0.enqueueWork(FLPVEmfCompat::useCompiler);
      var0.enqueueWork(EmfPoseCompat::register);
   }

   private static void useCompiler() {
      try {
         Class var0 = Class.forName("traben.entity_model_features.EMF");
         Object var1 = var0.getMethod("config").invoke(null);
         Object var2 = var1.getClass().getMethod("getConfig").invoke(var1);
         boolean var3 = false;

         try {
            Field var4 = var2.getClass().getField("animationLODDistance");
            if (var4.getInt(var2) == 20 || var4.getInt(var2) == 0) {
               var4.setInt(var2, 8);
               var3 = true;
            }

            Field var5 = var2.getClass().getField("retainDetailOnLowFps");
            if (var5.getBoolean(var2)) {
               var5.setBoolean(var2, false);
               var3 = true;
            }
         } catch (NoSuchFieldException var6) {
         }

         Field var9 = var2.getClass().getField("asmMaths");
         if (!var9.getBoolean(var2)) {
            var9.setBoolean(var2, true);
            var3 = true;
            FLPV.LOGGER.info("FrontPunch: Entity Model Features animation compiler switched back on (the animation pack compiles)");
         }

         if (!var3) {
            return;
         }

         var1.getClass().getMethod("saveToFile").invoke(var1);
         FLPV.LOGGER.info("FrontPunch: Entity Model Features: animations of far players from {} blocks, no full detail on a low frame rate", 8);
      } catch (ClassNotFoundException var7) {
      } catch (Throwable var8) {
         FLPV.LOGGER
            .warn("FrontPunch: cannot switch Entity Model Features back to its compiler; set \"asmMaths\": true in config/entity_model_features.json", var8);
      }
   }
}
