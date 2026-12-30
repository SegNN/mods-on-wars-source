package com.flpv.client;

import com.flpv.FLPV;
import java.lang.reflect.Method;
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
public final class FLPVMixinCheck {
   private FLPVMixinCheck() {
   }

   @SubscribeEvent
   public static void setup(FMLClientSetupEvent var0) {
      var0.enqueueWork(
         () -> {
            check("com.tacz.guns.client.particle.BulletHoleParticle", "flpv$decal", "bullet hole decals");
            check("com.tacz.guns.client.event.FirstPersonRenderGunEvent", "flpv$viewModelOffset", "view model offset");
            check("com.raiiiden.taczso.PipScopeRenderer", "flpv$lpvoZoom", "LPVO zoom in the taczso lens");
            check("com.raiiiden.taczso.PipScope", "flpv$voxyLens", "Voxy LOD in the taczso lens (round 108)");
            check(
               "net.minecraft.client.renderer.entity.EntityRenderDispatcher",
               "flpv$thermalSight",
               "thermal sight hides bodies beyond the built terrain (round 172)"
            );
         }
      );
   }

   private static void check(String var0, String var1, String var2) {
      try {
         Class var3 = Class.forName(var0, false, FLPVMixinCheck.class.getClassLoader());
         boolean var4 = false;

         for (Method var8 : var3.getDeclaredMethods()) {
            if (var8.getName().contains(var1)) {
               var4 = true;
               break;
            }
         }

         FLPV.LOGGER.info("FrontPunch: mixin check, {}: {}", var2, var4 ? "applied" : "NOT applied");
      } catch (ClassNotFoundException var9) {
         FLPV.LOGGER.info("FrontPunch: mixin check, {}: target class is not in this pack", var2);
      } catch (Throwable var10) {
         FLPV.LOGGER.warn("FrontPunch: mixin check, {}: {}", var2, var10.toString());
      }
   }
}
