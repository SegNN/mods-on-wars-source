package com.fullfud.fullfud.client;

import com.fullfud.fullfud.common.entity.FpvDroneEntity;
import com.fullfud.fullfud.core.ModLog;
import com.fullfud.fullfud.core.config.FullfudClientConfig;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.shaders.Uniform;
import java.lang.reflect.Field;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.renderer.PostPass;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.RenderGuiEvent.Post;

@OnlyIn(Dist.CLIENT)
final class FpvVideoFeed {
   private static final ResourceLocation SHADER_LOC = new ResourceLocation("fullfud", "shaders/post/fpv_post.json");
   private static boolean fpvChainUnavailable;
   static PostChain fpvPostChain;
   private static Field passesFieldCache;
   private static int lastChainWidth = -1;
   private static int lastChainHeight = -1;
   private static final FpvVideoClock VIDEO_CLOCK = new FpvVideoClock();
   private static UUID smoothedVideoDroneId;
   private static float smoothedVideoSignal = 1.0F;
   private static long lastVideoSignalNanos;

   private FpvVideoFeed() {
   }

   static void onRenderVideo(Post event) {
      if (shouldUsePostShader()) {
         Minecraft minecraft = Minecraft.getInstance();
         if (minecraft != null && minecraft.level != null && minecraft.player != null) {
            FpvDroneEntity drone = FpvClientHandler.resolveFeedDrone(minecraft);
            if (FpvClientHandler.isFeedActive(minecraft, drone)) {
               event.getGuiGraphics().flush();
               ensureFpvChain(minecraft);
               if (fpvPostChain != null) {
                  try {
                     resizeFpvChainIfNeeded(minecraft);
                     if (fpvPostChain != null) {
                        long now = System.nanoTime();
                        float seconds = VIDEO_CLOCK.advance(now, minecraft.isPaused(), (Double)FullfudClientConfig.CLIENT.fpvPostShaderTimeScale.get());
                        float quality = smoothVideoSignal(drone);
                        FpvTearPattern.State tear = FpvTearPattern.sample(seconds, quality);
                        updateShaderUniforms(quality, seconds, tear);
                        fpvPostChain.process(event.getPartialTick());
                        return;
                     }
                  } catch (Exception var11) {
                     ModLog.warn("FPV analog video pass failed; disabling it for this session", var11);
                     destroyFpvChain();
                     fpvChainUnavailable = true;
                     return;
                  } finally {
                     minecraft.getMainRenderTarget().bindWrite(true);
                  }
               }
            }
         }
      }
   }

   private static void ensureFpvChain(Minecraft mc) {
      if (fpvPostChain == null && !fpvChainUnavailable) {
         try {
            fpvPostChain = new PostChain(mc.getTextureManager(), mc.getResourceManager(), mc.getMainRenderTarget(), SHADER_LOC);
            lastChainWidth = mc.getWindow().getWidth();
            lastChainHeight = mc.getWindow().getHeight();
            fpvPostChain.resize(lastChainWidth, lastChainHeight);
            resizeFpvVideoTarget(lastChainWidth, lastChainHeight);
            passesFieldCache = null;
            VIDEO_CLOCK.reset();
         } catch (Exception var2) {
            ModLog.warn("Could not create FPV analog video post chain", var2);
            destroyFpvChain();
            fpvChainUnavailable = true;
         }
      }
   }

   private static void resizeFpvChainIfNeeded(Minecraft mc) {
      if (fpvPostChain != null) {
         int w = mc.getWindow().getWidth();
         int h = mc.getWindow().getHeight();
         if (w != lastChainWidth || h != lastChainHeight) {
            lastChainWidth = w;
            lastChainHeight = h;

            try {
               fpvPostChain.resize(w, h);
               resizeFpvVideoTarget(w, h);
            } catch (Exception var4) {
               ModLog.warn("Could not resize FPV analog video target", var4);
               destroyFpvChain();
               fpvChainUnavailable = true;
            }
         }
      }
   }

   private static void resizeFpvVideoTarget(int windowWidth, int windowHeight) {
      if (fpvPostChain != null) {
         RenderTarget videoTarget = fpvPostChain.getTempTarget("swap");
         if (videoTarget != null) {
            double scale = Math.min(1.0, 576.0 / Math.max(1, windowHeight));
            int videoWidth = Math.max(1, (int)Math.round(windowWidth * scale));
            int videoHeight = Math.max(1, (int)Math.round(windowHeight * scale));
            videoTarget.resize(videoWidth, videoHeight, Minecraft.ON_OSX);
            videoTarget.setFilterMode(9729);
         }
      }
   }

   static void destroyFpvChain() {
      if (fpvPostChain != null) {
         try {
            fpvPostChain.close();
         } catch (Exception var1) {
         }
      }

      fpvPostChain = null;
      passesFieldCache = null;
      lastChainWidth = -1;
      lastChainHeight = -1;
      VIDEO_CLOCK.reset();
      smoothedVideoDroneId = null;
      smoothedVideoSignal = 1.0F;
      lastVideoSignalNanos = 0L;
      fpvChainUnavailable = false;
   }

   private static float smoothVideoSignal(FpvDroneEntity drone) {
      float raw = FpvGogglesFeed.videoQuality(Minecraft.getInstance(), drone);
      float target = Float.isFinite(raw) ? Mth.clamp(raw, 0.0F, 1.0F) : 1.0F;
      long now = System.nanoTime();
      if (drone.getUUID().equals(smoothedVideoDroneId) && lastVideoSignalNanos != 0L) {
         double elapsed = Mth.clamp((now - lastVideoSignalNanos) * 1.0E-9, 0.0, 0.1);
         float blend = (float)(1.0 - Math.exp(-elapsed / 0.28));
         smoothedVideoSignal = Mth.lerp(blend, smoothedVideoSignal, target);
      } else {
         smoothedVideoDroneId = drone.getUUID();
         smoothedVideoSignal = target;
      }

      lastVideoSignalNanos = now;
      return smoothedVideoSignal;
   }

   private static void updateShaderUniforms(float signalQuality, float seconds, FpvTearPattern.State tear) throws IllegalAccessException {
      if (fpvPostChain != null) {
         if (passesFieldCache == null) {
            for (Field f : PostChain.class.getDeclaredFields()) {
               if (List.class.isAssignableFrom(f.getType())) {
                  f.setAccessible(true);
                  if (f.get(fpvPostChain) instanceof List<?> list && !list.isEmpty() && list.get(0) instanceof PostPass) {
                     passesFieldCache = f;
                     break;
                  }
               }
            }
         }

         if (passesFieldCache == null) {
            throw new IllegalStateException("FPV receiver could not resolve its post passes");
         } else {
            for (PostPass pass : (List<PostPass>)passesFieldCache.get(fpvPostChain)) {
               Uniform tearState = pass.getEffect().getUniform("TearState");
               if (tearState != null) {
                  tearState.set(tear.strength(), tear.event(), tear.ageFrames());
               }

               Uniform signalQualityU = pass.getEffect().getUniform("SignalQuality");
               if (signalQualityU != null) {
                  signalQualityU.set(signalQuality);
               }

               Uniform timeU = pass.getEffect().getUniform("NoiseTime");
               if (timeU != null) {
                  timeU.set(seconds);
               }
            }
         }
      }
   }

   static boolean shouldUsePostShader() {
      return (Boolean)FullfudClientConfig.CLIENT.fpvPostShaderEnabled.get();
   }

   static void onRenderGogglesSnow(Post event) {
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft.player != null && minecraft.level != null) {
         FpvDroneEntity feed = FpvGogglesFeed.wearingGoggles(minecraft) ? FpvClientHandler.resolveFeedDrone(minecraft) : null;
         boolean receiving = FpvClientHandler.isFeedActive(minecraft, feed);
         FpvGogglesFeed.trackFeed(receiving ? feed : null);
         if (FpvGogglesFeed.wearingGoggles(minecraft) && !receiving) {
            if (!renderReceiverNoise(minecraft, event)) {
               FpvGogglesFeed.renderSnow(event.getGuiGraphics(), minecraft);
            }
         }
      }
   }

   private static boolean renderReceiverNoise(Minecraft minecraft, Post event) {
      if (!shouldUsePostShader()) {
         return false;
      } else {
         GuiGraphics graphics = event.getGuiGraphics();
         graphics.fill(0, 0, graphics.guiWidth(), graphics.guiHeight(), -16777216);
         graphics.flush();
         ensureFpvChain(minecraft);
         if (fpvPostChain == null) {
            return false;
         } else {
            boolean e;
            try {
               resizeFpvChainIfNeeded(minecraft);
               if (fpvPostChain != null) {
                  float seconds = VIDEO_CLOCK.advance(System.nanoTime(), minecraft.isPaused(), (Double)FullfudClientConfig.CLIENT.fpvPostShaderTimeScale.get());
                  updateShaderUniforms(0.0F, seconds, FpvTearPattern.sample(seconds, 0.0F));
                  fpvPostChain.process(event.getPartialTick());
                  return true;
               }

               e = false;
            } catch (Exception var8) {
               ModLog.warn("FPV receiver noise pass failed; disabling it for this session", var8);
               destroyFpvChain();
               fpvChainUnavailable = true;
               return false;
            } finally {
               minecraft.getMainRenderTarget().bindWrite(true);
            }

            return e;
         }
      }
   }
}
