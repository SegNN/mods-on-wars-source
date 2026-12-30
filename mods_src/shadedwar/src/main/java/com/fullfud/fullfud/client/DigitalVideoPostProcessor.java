package com.fullfud.fullfud.client;

import com.fullfud.fullfud.client.screen.CameraDroneScreen;
import com.fullfud.fullfud.client.screen.ShahedMonitorScreen;
import com.fullfud.fullfud.common.entity.CameraDroneEntity;
import com.fullfud.fullfud.common.entity.ShahedDroneEntity;
import com.fullfud.fullfud.core.ModLog;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.shaders.Uniform;
import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.renderer.PostPass;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderGuiEvent.Pre;

final class DigitalVideoPostProcessor {
   private static final ResourceLocation SHADER = new ResourceLocation("fullfud", "shaders/post/shahed_post.json");
   private static final FpvFrameHistory HISTORY = new FpvFrameHistory();
   private static final double SCENE_DEPTH = 25.0;
   private static final int POSES = 64;
   private static PostChain chain;
   private static Field passesField;
   private static int width = -1;
   private static int height = -1;
   private static boolean unavailable;
   private static UUID cameraId;
   private static Object cameraLevel;
   private static long startedAt;
   private static int moshEvent = -1;
   private static float freezeUntil;
   private static float moshUntil;
   private static final long[] poseTime = new long[64];
   private static final float[] poseYaw = new float[64];
   private static final float[] posePitch = new float[64];
   private static final Vec3[] posePosition = new Vec3[64];
   private static int poseNext;

   private DigitalVideoPostProcessor() {
   }

   static void render(Pre event) {
      Minecraft mc = Minecraft.getInstance();
      Entity drone;
      float quality;
      double fov;
      if (mc.level != null && mc.screen instanceof ShahedMonitorScreen screen && mc.getCameraEntity() instanceof ShahedDroneEntity shahed) {
         drone = shahed;
         quality = 1.0F - Mth.clamp(screen.videoNoiseStrength(), 0.0F, 1.0F);
         fov = ((Integer)mc.options.fov().get()).intValue();
      } else {
         if (mc.level == null || !(mc.screen instanceof CameraDroneScreen screen) || screen.drone() == null) {
            close();
            return;
         }

         CameraDroneEntity camera = screen.drone();
         drone = camera;
         quality = camera.hasWarning(8) ? 0.0F : Mth.clamp(camera.getSignal(), 0.0F, 1.0F);
         fov = CameraDroneClient.fieldOfView();
      }

      if (!unavailable) {
         try {
            long now = System.nanoTime();
            if (!drone.getUUID().equals(cameraId) || cameraLevel != mc.level) {
               HISTORY.invalidate();
               cameraId = drone.getUUID();
               cameraLevel = mc.level;
               startedAt = now;
               moshEvent = -1;
               moshUntil = 0.0F;
               freezeUntil = 0.0F;
            }

            if (chain == null) {
               chain = new PostChain(mc.getTextureManager(), mc.getResourceManager(), mc.getMainRenderTarget(), SHADER);
            }

            int currentWidth = mc.getWindow().getWidth();
            int currentHeight = mc.getWindow().getHeight();
            if (width != currentWidth || height != currentHeight) {
               width = currentWidth;
               height = currentHeight;
               HISTORY.invalidate();
               chain.resize(width, height);
               RenderTarget feed = chain.getTempTarget("swap");
               if (feed != null) {
                  double scale = Math.min(1.0, 720.0 / Math.max(1, height));
                  feed.resize(Math.max(1, (int)Math.round(width * scale)), Math.max(1, (int)Math.round(height * scale)), Minecraft.ON_OSX);
                  feed.setFilterMode(9729);
               }
            }

            float seconds = (float)(now - startedAt) * 1.0E-9F;
            ShahedDigitalLinkPattern.State state = ShahedDigitalLinkPattern.sample(seconds, quality);
            RenderTarget live = mc.getMainRenderTarget();
            RenderTarget feed = chain.getTempTarget("swap");
            trackKeyframeLoss(seconds, state, quality);
            Camera camera = mc.gameRenderer.getMainCamera();
            recordPose(now, camera);
            int previous = HISTORY.previousTexture(now);
            float[] motion = motionSince(HISTORY.capturedAtOf(previous), camera, fov, feed != null ? feed.height : height);
            updateUniforms(
               quality,
               seconds,
               previous > 0 ? previous : live.getColorTextureId(),
               previous > 0,
               seconds < freezeUntil,
               seconds < moshUntil,
               0.04F + 0.08F * quality,
               motion
            );
            chain.process(event.getPartialTick());
            if (feed != null) {
               HISTORY.capture(live.frameBufferId, live.width, live.height, feed.width, feed.height, now);
            }
         } catch (Exception var21) {
            ModLog.warn("Digital video post shader failed; camera feed will render unfiltered", var21);
            close();
            unavailable = true;
         } finally {
            mc.getMainRenderTarget().bindWrite(true);
         }
      }
   }

   private static void trackKeyframeLoss(float seconds, ShahedDigitalLinkPattern.State state, float quality) {
      if (!(seconds < moshUntil) && state.active() && state.event() != moshEvent) {
         moshEvent = state.event();
         float loss = 1.0F - quality;
         float a = unit(moshEvent, 1);
         float b = unit(moshEvent, 2);
         freezeUntil = seconds + (state.freezeFrame() ? 0.08F + 0.3F * a : 0.0F);
         moshUntil = freezeUntil + 0.3F + (0.4F + 1.4F * b) * loss;
      }
   }

   private static float unit(int event, int salt) {
      int value = event * -1640531527 + salt * -2048144789;
      value ^= value >>> 16;
      value *= 2146121005;
      value ^= value >>> 15;
      return (value >>> 8) * 5.9604645E-8F;
   }

   private static void recordPose(long now, Camera camera) {
      poseTime[poseNext] = now;
      poseYaw[poseNext] = camera.getYRot();
      posePitch[poseNext] = camera.getXRot();
      posePosition[poseNext] = camera.getPosition();
      poseNext = (poseNext + 1) % 64;
   }

   private static float[] motionSince(long capturedAt, Camera camera, double fov, int feedHeight) {
      int found = -1;

      for (int i = 0; i < 64; i++) {
         if (posePosition[i] != null && poseTime[i] <= capturedAt && (found < 0 || poseTime[i] > poseTime[found])) {
            found = i;
         }
      }

      if (capturedAt >= 0L && found >= 0) {
         double focal = feedHeight / 2.0 / Math.tan(Math.toRadians(fov) / 2.0);
         double yaw = Math.toRadians(Mth.wrapDegrees(camera.getYRot() - poseYaw[found]));
         double pitch = Math.toRadians(camera.getXRot() - posePitch[found]);
         Vec3 look = Vec3.directionFromRotation(camera.getXRot(), camera.getYRot());
         double forward = camera.getPosition().subtract(posePosition[found]).dot(look);
         float scale = (float)Mth.clamp(1.0 + forward / 25.0, 0.8, 1.25);
         return new float[]{(float)(yaw * focal), (float)(-pitch * focal), scale, 2.5F};
      } else {
         return new float[]{0.0F, 0.0F, 1.0F, 0.0F};
      }
   }

   private static void updateUniforms(
      float quality, float seconds, int previousTexture, boolean historyValid, boolean frozen, boolean moshing, float residual, float[] motion
   ) throws IllegalAccessException {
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

      if (passesField == null) {
         throw new IllegalStateException("Could not resolve digital video post passes");
      } else {
         for (PostPass pass : (List<PostPass>)passesField.get(chain)) {
            set(pass, "SignalQuality", quality);
            set(pass, "NoiseTime", seconds);
            Uniform previousValid = pass.getEffect().getUniform("PreviousValid");
            if (previousValid != null) {
               pass.getEffect().setSampler("PreviousSampler", () -> previousTexture);
               previousValid.set(historyValid ? 1.0F : 0.0F);
               Uniform digitalState = pass.getEffect().getUniform("DigitalState");
               if (digitalState != null) {
                  digitalState.set(frozen ? 1.0F : 0.0F, moshing ? 1.0F : 0.0F, residual);
               }

               Uniform motionUniform = pass.getEffect().getUniform("Motion");
               if (motionUniform != null) {
                  motionUniform.set(motion[0], motion[1], motion[2], motion[3]);
               }
            }
         }
      }
   }

   private static void set(PostPass pass, String name, float value) {
      Uniform uniform = pass.getEffect().getUniform(name);
      if (uniform != null) {
         uniform.set(value);
      }
   }

   static void close() {
      HISTORY.close();
      if (chain != null) {
         try {
            chain.close();
         } catch (Exception var1) {
            ModLog.warn("Could not fully release digital video post shader", var1);
         }
      }

      chain = null;
      passesField = null;
      width = -1;
      height = -1;
      unavailable = false;
      cameraId = null;
      cameraLevel = null;
      startedAt = 0L;
      moshEvent = -1;
      moshUntil = 0.0F;
      freezeUntil = 0.0F;
      Arrays.fill(posePosition, null);
   }
}
