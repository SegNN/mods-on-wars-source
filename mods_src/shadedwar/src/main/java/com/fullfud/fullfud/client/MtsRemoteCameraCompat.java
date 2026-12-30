package com.fullfud.fullfud.client;

import com.fullfud.fullfud.common.entity.FpvDroneEntity;
import com.fullfud.fullfud.common.entity.ShahedDroneEntity;
import com.fullfud.fullfud.core.ModLog;
import java.lang.reflect.Field;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "fullfud",
   value = {Dist.CLIENT},
   bus = Bus.FORGE
)
public final class MtsRemoteCameraCompat {
   private static Field renderLastSolidValue;
   private static Object renderLastSolidEntry;
   private static Boolean previousValue;
   private static boolean lookupFailed;
   private static boolean checkedThisView;

   private MtsRemoteCameraCompat() {
   }

   @SubscribeEvent
   public static void onRenderLevel(RenderLevelStageEvent event) {
      if (event.getStage() == Stage.AFTER_SKY) {
         update(remoteCamera(event.getCamera() == null ? null : event.getCamera().getEntity()));
      }
   }

   @SubscribeEvent
   public static void onClientTick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         Minecraft minecraft = Minecraft.getInstance();
         if (minecraft.level != null && minecraft.player != null) {
            update(remoteCamera(minecraft.getCameraEntity()));
         } else {
            update(false);
         }
      }
   }

   private static boolean remoteCamera(Entity entity) {
      return entity instanceof FpvDroneEntity || entity instanceof ShahedDroneEntity;
   }

   private static void update(boolean remote) {
      if (previousValue != null) {
         if (!remote) {
            try {
               renderLastSolidValue.set(renderLastSolidEntry, previousValue);
            } catch (ReflectiveOperationException var6) {
               ModLog.warn("Could not restore Immersive Vehicles render setting", var6);
            }

            previousValue = null;
         }
      } else if (!remote) {
         checkedThisView = false;
      } else if (!checkedThisView && !lookupFailed && ModList.get().isLoaded("mts")) {
         checkedThisView = true;

         try {
            Class<?> configClass = Class.forName("minecrafttransportsimulator.systems.ConfigSystem");
            Object settings = configClass.getField("settings").get(null);
            if (settings == null) {
               return;
            }

            Object general = settings.getClass().getField("general").get(settings);
            if (general == null) {
               return;
            }

            renderLastSolidEntry = general.getClass().getField("forceRenderLastSolid").get(general);
            if (renderLastSolidEntry == null) {
               return;
            }

            renderLastSolidValue = renderLastSolidEntry.getClass().getField("value");
            if (renderLastSolidValue.get(renderLastSolidEntry) instanceof Boolean value && !value) {
               previousValue = value;
               renderLastSolidValue.set(renderLastSolidEntry, Boolean.TRUE);
               ModLog.info("Immersive Vehicles camera render pass enabled for remote drone view");
            }
         } catch (RuntimeException | ReflectiveOperationException var7) {
            lookupFailed = true;
            ModLog.warn("Could not enable Immersive Vehicles remote camera render pass", var7);
         }
      }
   }
}
