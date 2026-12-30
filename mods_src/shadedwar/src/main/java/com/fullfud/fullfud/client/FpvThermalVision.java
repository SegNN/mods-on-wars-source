package com.fullfud.fullfud.client;

import com.fullfud.fullfud.common.entity.CameraDroneEntity;
import com.fullfud.fullfud.common.entity.FpvDroneEntity;
import com.fullfud.fullfud.common.entity.drone.CameraOptics;
import com.fullfud.fullfud.core.ModLog;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.shaders.Uniform;
import java.lang.reflect.Field;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.renderer.PostPass;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.client.event.ViewportEvent.ComputeFogColor;

@OnlyIn(Dist.CLIENT)
public final class FpvThermalVision {
   private static final ResourceLocation CHAIN = new ResourceLocation("fullfud", "shaders/post/fpv_thermal.json");
   private static final int SENSOR_WIDTH = 384;
   private static final int SENSOR_HEIGHT = 288;
   private static final float THERMAL_FOG = 0.0F;
   private static PostChain chain;
   private static boolean unavailable;
   private static int chainWidth = -1;
   private static int chainHeight = -1;
   private static Field passesField;
   private static boolean active;
   private static int sensorWidth = 384;
   private static int sensorHeight = 288;
   private static int palette;
   private static boolean lowGain;
   private static float grade;

   private FpvThermalVision() {
   }

   public static boolean isActive() {
      return active;
   }

   static void update(Minecraft minecraft, FpvDroneEntity feed) {
      active = feed != null && feed.hasThermalCamera() && minecraft.getCameraEntity() == feed;
      sensorWidth = 384;
      sensorHeight = 288;
      palette = 0;
      lowGain = false;
      grade = 0.0F;
      if (!active && minecraft.getCameraEntity() instanceof CameraDroneEntity drone && drone.getView() == CameraOptics.View.IR) {
         active = true;
         double zoom = CameraOptics.clampZoom(CameraOptics.View.IR, drone.getThermalZoom());
         double aspect = (double)minecraft.getWindow().getWidth() / Math.max(1, minecraft.getWindow().getHeight());
         sensorHeight = Math.max(16, (int)Math.round(512.0 / zoom));
         sensorWidth = Math.max(16, (int)Math.round(sensorHeight * aspect));
         grade = 1.0F;
         palette = drone.getPalette();
         lowGain = !drone.isHighGain();
      }

      if (!active && chain != null) {
         close();
      }
   }

   static void onComputeFogColor(ComputeFogColor event) {
      if (active) {
         event.setRed(0.0F);
         event.setGreen(0.0F);
         event.setBlue(0.0F);
      }
   }

   static void onRenderLevelStage(RenderLevelStageEvent event) {
      if (active && !unavailable) {
         if (event.getStage() == Stage.AFTER_WEATHER) {
            ThermalSignatures.captureView(event);
         } else if (event.getStage() == Stage.AFTER_LEVEL) {
            Minecraft minecraft = Minecraft.getInstance();

            try {
               ensureChain(minecraft);
               if (chain != null) {
                  ThermalSignatures.render(event);
                  setUniforms();
                  setTime((float)(minecraft.level != null ? minecraft.level.getGameTime() : 0L) / 20.0F + event.getPartialTick() / 20.0F);
                  chain.process(event.getPartialTick());
                  return;
               }
            } catch (Exception var6) {
               ModLog.warn("FPV thermal camera pass failed; disabling it for this session", var6);
               close();
               unavailable = true;
               return;
            } finally {
               minecraft.getMainRenderTarget().bindWrite(true);
            }
         }
      }
   }

   private static void ensureChain(Minecraft minecraft) throws Exception {
      int width = minecraft.getWindow().getWidth();
      int height = minecraft.getWindow().getHeight();
      if (chain == null) {
         chain = new PostChain(minecraft.getTextureManager(), minecraft.getResourceManager(), minecraft.getMainRenderTarget(), CHAIN);
         chainWidth = -1;
      }

      RenderTarget current = chain.getTempTarget("sensor");
      if (current != null && (current.width != sensorWidth || current.height != sensorHeight)) {
         chainWidth = -1;
      }

      if (width != chainWidth || height != chainHeight) {
         chain.resize(width, height);
         chainWidth = width;
         chainHeight = height;
         RenderTarget sensor = chain.getTempTarget("sensor");
         if (sensor != null && (sensor.width != sensorWidth || sensor.height != sensorHeight)) {
            sensor.resize(sensorWidth, sensorHeight, Minecraft.ON_OSX);
         }
      }
   }

   private static void setUniforms() throws IllegalAccessException {
      if (passesField == null) {
         setTime(0.0F);
      }

      if (passesField != null) {
         for (PostPass pass : (List<PostPass>)passesField.get(chain)) {
            Uniform size = pass.getEffect().getUniform("SensorSize");
            if (size != null) {
               size.set(sensorWidth, sensorHeight);
            }

            Uniform paletteUniform = pass.getEffect().getUniform("Palette");
            if (paletteUniform != null) {
               paletteUniform.set(palette);
            }

            Uniform gain = pass.getEffect().getUniform("LowGain");
            if (gain != null) {
               gain.set(lowGain ? 1.0F : 0.0F);
            }

            Uniform gradeUniform = pass.getEffect().getUniform("SensorGrade");
            if (gradeUniform != null) {
               gradeUniform.set(grade);
            }
         }
      }
   }

   private static void setTime(float seconds) throws IllegalAccessException {
      if (passesField == null) {
         for (Field field : PostChain.class.getDeclaredFields()) {
            if (List.class.isAssignableFrom(field.getType())) {
               field.setAccessible(true);
               if (field.get(chain) instanceof List<?> list && !list.isEmpty() && list.get(0) instanceof PostPass) {
                  passesField = field;
                  break;
               }
            }
         }
      }

      if (passesField != null) {
         for (PostPass pass : (List<PostPass>)passesField.get(chain)) {
            Uniform time = pass.getEffect().getUniform("NoiseTime");
            if (time != null) {
               time.set(seconds);
            }
         }
      }
   }

   private static void close() {
      if (chain != null) {
         try {
            chain.close();
         } catch (Exception var1) {
         }
      }

      chain = null;
      chainWidth = -1;
      chainHeight = -1;
      passesField = null;
   }
}
