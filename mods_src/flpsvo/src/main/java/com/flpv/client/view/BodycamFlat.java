package com.flpv.client.view;

import com.flpv.FLPV;
import java.lang.reflect.Field;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent.Opening;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class BodycamFlat {
   private static final String[] ZERO = new String[]{
      "wideAngle", "optics", "frameRoundness", "darkening", "grain", "condensation", "interference", "signalGlitch"
   };
   private static final String[] OFF = new String[]{
      "postProcessing", "colorGrade", "automaticExposure", "automaticWhiteBalance", "lowLightSensor", "waterDrops", "recordingOverlay", "signalScreen"
   };
   private static boolean looked;
   private static boolean broken;
   private static boolean told;
   private static final String[] MOTION = new String[]{
      "motion", "stabilizationSpeed", "looseMountReturnSpeed", "breathing", "impacts", "directionLean", "height"
   };
   private static final String[] NO_TURN_LAG = new String[]{"inertia", "followDelay"};
   private static Field config;
   private static Field fieldtape;
   private static Field trailcam;
   private static Field renderScale;
   private static Field looseMount;
   private static Field stableFov;
   private static Field enabled;
   private static Field[] zero;
   private static Field[] off;
   private static Field[] motion;
   private static Field[] noTurnLag;
   private static Field aimConfig;
   private static Field freeAim;
   private static Field adsBreathing;
   private static Field adsSway;
   private static boolean aimLooked;
   private static int tick;

   private BodycamFlat() {
   }

   @SubscribeEvent
   public static void onScreen(Opening var0) {
      if (var0.getNewScreen() != null && var0.getNewScreen().getClass().getName().startsWith("dev.fieldlens.")) {
         var0.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onTick(ClientTickEvent var0) {
      if (var0.phase == Phase.END && !broken && ++tick % 10 == 0) {
         try {
            if (!looked) {
               looked = true;
               Class var1 = Class.forName("dev.fieldlens.FieldLens");
               config = var1.getField("config");
               Class var2 = Class.forName("dev.fieldlens.LensConfig");
               Class var3 = Class.forName("dev.fieldlens.LensConfig$ProfileSettings");
               fieldtape = var2.getField("fieldtape");
               trailcam = var2.getField("trailcam");
               renderScale = var3.getField("renderScale");
               zero = new Field[ZERO.length];

               for (int var4 = 0; var4 < ZERO.length; var4++) {
                  zero[var4] = var3.getField(ZERO[var4]);
               }

               off = new Field[OFF.length];

               for (int var15 = 0; var15 < OFF.length; var15++) {
                  off[var15] = var3.getField(OFF[var15]);
               }

               motion = new Field[MOTION.length];

               for (int var16 = 0; var16 < MOTION.length; var16++) {
                  motion[var16] = var3.getField(MOTION[var16]);
               }

               noTurnLag = new Field[NO_TURN_LAG.length];

               for (int var17 = 0; var17 < NO_TURN_LAG.length; var17++) {
                  noTurnLag[var17] = var3.getField(NO_TURN_LAG[var17]);
               }

               looseMount = var3.getField("looseMount");
               stableFov = var3.getField("stableFov");
               enabled = var2.getField("enabled");
            }

            Object var12 = config.get(null);
            if (var12 == null) {
               return;
            }

            if (!enabled.getBoolean(var12)) {
               enabled.setBoolean(var12, true);
            }

            for (Object var5 : new Object[]{fieldtape.get(var12), trailcam.get(var12)}) {
               if (var5 != null) {
                  for (Field var9 : zero) {
                     if (var9.getDouble(var5) != 0.0) {
                        var9.setDouble(var5, 0.0);
                     }
                  }

                  for (Field var28 : off) {
                     if (var28.getBoolean(var5)) {
                        var28.setBoolean(var5, false);
                     }
                  }

                  if (renderScale.getDouble(var5) != 1.0) {
                     renderScale.setDouble(var5, 1.0);
                  }

                  for (Field var29 : motion) {
                     if (var29.getDouble(var5) != 1.0) {
                        var29.setDouble(var5, 1.0);
                     }
                  }

                  for (Field var30 : noTurnLag) {
                     if (var30.getDouble(var5) != 0.0) {
                        var30.setDouble(var5, 0.0);
                     }
                  }

                  if (looseMount.getBoolean(var5)) {
                     looseMount.setBoolean(var5, false);
                  }

                  if (!stableFov.getBoolean(var5)) {
                     stableFov.setBoolean(var5, true);
                  }
               }
            }

            holdFreeAimOff();
            if (!told) {
               told = true;
               FLPV.LOGGER.info("[FLPV] bodycam: the camera look (lens, frame, grain, grade, post pass) is held off; its motion and the TaCZ handling stay");
            }
         } catch (ClassNotFoundException var10) {
            broken = true;
         } catch (Throwable var11) {
            broken = true;
            FLPV.LOGGER.warn("[FLPV] bodycam flat view off: {}", var11.toString());
         }
      }
   }

   private static void holdFreeAimOff() {
      try {
         if (!aimLooked) {
            aimLooked = true;
            Class var0 = Class.forName("dev.fieldlens.weapon.ExperimentalAim");
            aimConfig = var0.getField("config");
            freeAim = Class.forName("dev.fieldlens.weapon.ExperimentalConfig").getField("freeAim");
            adsBreathing = freeAim.getDeclaringClass().getField("adsBreathing");
            adsSway = freeAim.getDeclaringClass().getField("adsSway");
         }

         if (aimConfig == null) {
            return;
         }

         Object var2 = aimConfig.get(null);
         if (var2 != null && freeAim.getBoolean(var2)) {
            freeAim.setBoolean(var2, false);
         }

         if (var2 != null && adsBreathing.getDouble(var2) != 0.0) {
            adsBreathing.setDouble(var2, 0.0);
         }

         if (var2 != null && adsSway.getDouble(var2) != 0.0) {
            adsSway.setDouble(var2, 0.0);
         }
      } catch (Throwable var1) {
         aimConfig = null;
      }
   }
}
