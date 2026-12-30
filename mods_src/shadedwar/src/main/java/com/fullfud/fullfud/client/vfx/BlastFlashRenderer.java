package com.fullfud.fullfud.client.vfx;

import com.fullfud.fullfud.core.ModLog;
import com.fullfud.fullfud.core.config.FullfudClientConfig;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.GlStateManager.DestFactor;
import com.mojang.blaze3d.platform.GlStateManager.SourceFactor;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.RegisterShadersEvent;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.opengl.GL11;

@OnlyIn(Dist.CLIENT)
public final class BlastFlashRenderer {
   private static final int MAX_FLASHES = 8;
   private static final List<BlastFlashRenderer.Pulse> PULSES = new ArrayList<>(8);
   private static final BufferBuilder BUFFER = new BufferBuilder(256);
   private static ShaderInstance shader;
   private static boolean loggedFailure;

   private BlastFlashRenderer() {
   }

   public static void registerShader(RegisterShadersEvent event) throws IOException {
      event.registerShader(
         new ShaderInstance(event.getResourceProvider(), new ResourceLocation("fullfud", "vfx_blast_flash"), DefaultVertexFormat.POSITION),
         loaded -> shader = loaded
      );
   }

   public static void trigger(Vec3 position, float chargeKg) {
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft != null
         && minecraft.level != null
         && position != null
         && Double.isFinite(position.x)
         && Double.isFinite(position.y)
         && Double.isFinite(position.z)) {
         BlastFlashProfile profile = new BlastFlashProfile(chargeKg);
         if (!(minecraft.gameRenderer.getMainCamera().getPosition().distanceToSqr(position) > profile.sourceVisibilityDistance() * profile.sourceVisibilityDistance())) {
            if (PULSES.size() >= 8) {
               PULSES.remove(0);
            }

            PULSES.add(new BlastFlashRenderer.Pulse(position, profile, (double)((float)minecraft.level.getGameTime() + minecraft.getFrameTime())));
         }
      }
   }

   public static void clear() {
      PULSES.clear();
      loggedFailure = false;
   }

   public static void render(float partialTick) {
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft != null && minecraft.level != null && minecraft.player != null) {
         double clock = (float)minecraft.level.getGameTime() + partialTick;
         PULSES.removeIf(pulsex -> (clock - pulsex.startTick) * 0.05 >= pulsex.profile.durationSeconds());
         FullfudClientConfig.Client config = FullfudClientConfig.CLIENT;
         if (!PULSES.isEmpty()
            && shader != null
            && (Boolean)config.vfxEnabled.get()
            && (Boolean)config.vfxExplosionFlashEnabled.get()
            && !VfxRenderPipeline.isShaderShadowPass()) {
            float strength = ((Double)config.vfxExplosionFlashStrength.get()).floatValue();
            if (!(strength <= 0.0F)) {
               Camera camera = minecraft.gameRenderer.getMainCamera();
               Vec3 eye = camera.getPosition();
               Vector3f look = camera.getLookVector();
               float alpha = 0.0F;
               float veilGreen = 0.0F;
               float veilBlue = 0.0F;

               for (BlastFlashRenderer.Pulse pulse : PULSES) {
                  float age = (float)Math.max(0.0, (clock - pulse.startTick) * 0.05);
                  Vec3 direction = pulse.position.subtract(eye);
                  double distance = direction.length();
                  double facing = distance < 1.0E-5
                     ? 1.0
                     : (direction.x * look.x + direction.y * look.y + direction.z * look.z) / distance;
                  float visibleWeight = pulse.profile.viewWeight(distance, facing);
                  if (visibleWeight > 0.001F && occluded(minecraft, pulse, eye, clock) && !pulse.upperVisible) {
                     visibleWeight = 0.0F;
                  }

                  float weight = strength * pulse.exposure.observe(visibleWeight);
                  if (!(weight <= 0.001F)) {
                     float veil = Math.min(.78F, weight * pulse.profile.veilAlpha(age) * ru.front.field.FieldDynamics.LIGHT.get().floatValue());
                     float nextAlpha = 1.0F - (1.0F - alpha) * (1.0F - veil);
                     if (nextAlpha > 0.0F) {
                        veilGreen = (veilGreen * alpha * (1.0F - veil) + pulse.profile.green(age) * veil) / nextAlpha;
                        veilBlue = (veilBlue * alpha * (1.0F - veil) + pulse.profile.blue(age) * veil) / nextAlpha;
                     }

                     alpha = nextAlpha;
                  }
               }

               if (!(alpha <= 1.0E-4F)) {
                  composite(minecraft.getMainRenderTarget(), alpha, veilGreen, veilBlue);
               }
            }
         }
      } else {
         clear();
      }
   }

   public static void renderSources(Matrix4f projection, Matrix4f view, float partialTick) {
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft != null
         && minecraft.level != null
         && shader != null
         && (Boolean)FullfudClientConfig.CLIENT.vfxEnabled.get()
         && !VfxRenderPipeline.isShaderShadowPass()) {
         double clock = (float)minecraft.level.getGameTime() + partialTick;
         PULSES.removeIf(pulsex -> (clock - pulsex.startTick) * 0.05 >= pulsex.profile.durationSeconds());
         Vec3 eye = minecraft.gameRenderer.getMainCamera().getPosition();

         for (BlastFlashRenderer.Pulse pulse : PULSES) {
            float age = (float)Math.max(0.0, (clock - pulse.startTick) * 0.05);
            boolean blocked = occluded(minecraft, pulse, eye, clock);
            if (!blocked || pulse.upperVisible) {
               Vec3 relative = (blocked ? pulse.position.add(0.0, pulse.profile.sourceRadius(0.2F) * 0.9F, 0.0) : pulse.position).subtract(eye);
               if (!(relative.lengthSqr() > pulse.profile.sourceVisibilityDistance() * pulse.profile.sourceVisibilityDistance())) {
                  Vector4f clip = new Vector4f((float)relative.x, (float)relative.y, (float)relative.z, 1.0F);
                  view.transform(clip);
                  projection.transform(clip);
                  if (Float.isFinite(clip.w) && !(clip.w <= 0.05F)) {
                     float x = clip.x / clip.w;
                     float y = clip.y / clip.w;
                     float radius = pulse.profile.sourceGlareRadius(age) * (blocked ? 0.45F : 1.0F);
                     float rx = Math.min(2.0F, Math.abs(projection.m00()) * radius / clip.w);
                     float ry = Math.min(2.0F, Math.abs(projection.m11()) * radius / clip.w);
                     if (!(x + rx < -1.0F) && !(x - rx > 1.0F) && !(y + ry < -1.0F) && !(y - ry > 1.0F)) {
                        float glow = pulse.profile.sourceGlow(age) * ru.front.field.FieldDynamics.LIGHT.get().floatValue() * (blocked ? 0.35F : 1.0F);
                        if (glow > 0.002F) {
                           sourceComposite(minecraft.getMainRenderTarget(), x, y, rx, ry, glow, pulse.profile.green(age), pulse.profile.blue(age), blocked);
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static boolean occluded(Minecraft minecraft, BlastFlashRenderer.Pulse pulse, Vec3 eye, double clock) {
      if (eye.distanceToSqr(pulse.position) < 4.0) {
         return false;
      } else {
         if (pulse.lastEye == null || clock - pulse.lastClipTick >= 2.0 || eye.distanceToSqr(pulse.lastEye) > 4.0) {
            pulse.blocked = blockedByWorld(minecraft, eye, pulse.position);
            pulse.upperVisible = false;
            if (pulse.blocked) {
               Vec3 upper = pulse.position.add(0.0, pulse.profile.sourceRadius(0.2F) * 0.9F, 0.0);
               pulse.upperVisible = !blockedByWorld(minecraft, eye, upper);
            }

            pulse.lastEye = eye;
            pulse.lastClipTick = clock;
         }

         return pulse.blocked;
      }
   }

   private static boolean blockedByWorld(Minecraft minecraft, Vec3 eye, Vec3 target) {
      Vec3 ray = target.subtract(eye);
      Vec3 end = ray.lengthSqr() > 262144.0 ? eye.add(ray.normalize().scale(512.0)) : target;
      BlockHitResult hit = minecraft.level.clip(new ClipContext(eye, end, Block.COLLIDER, Fluid.NONE, minecraft.getCameraEntity()));
      return hit.getType() != Type.MISS && eye.distanceTo(hit.getLocation()) + 1.0 < eye.distanceTo(end);
   }

   private static void composite(RenderTarget main, float alpha, float green, float blue) {
      ShaderInstance previousShader = RenderSystem.getShader();
      boolean depth = GL11.glIsEnabled(2929);
      boolean cull = GL11.glIsEnabled(2884);
      boolean blend = GL11.glIsEnabled(3042);
      boolean scissor = GL11.glIsEnabled(3089);
      boolean depthMask = GL11.glGetBoolean(2930);
      int srcRgb = GL11.glGetInteger(32969);
      int dstRgb = GL11.glGetInteger(32968);
      int srcAlpha = GL11.glGetInteger(32971);
      int dstAlpha = GL11.glGetInteger(32970);

      try {
         main.bindWrite(true);
         RenderSystem.viewport(0, 0, main.width, main.height);
         GlStateManager._disableScissorTest();
         RenderSystem.disableDepthTest();
         RenderSystem.depthMask(false);
         RenderSystem.disableCull();
         RenderSystem.setShader(() -> shader);
         shader.getUniform("FlashColor").set(1.0F, green, blue);
         shader.getUniform("FlashAlpha").set(alpha);
         if (alpha > 1.0E-4F) {
            drawPass(0.0F, SourceFactor.SRC_ALPHA, DestFactor.ONE_MINUS_SRC_ALPHA);
         }
      } catch (Throwable var18) {
         if (!loggedFailure) {
            loggedFailure = true;
            ModLog.warn("[FULLFUD] Blast flash composite failed", var18);
         }
      } finally {
         ReusableVfxBuffer.finish(BUFFER);
         RenderSystem.depthMask(depthMask);
         if (depth) {
            RenderSystem.enableDepthTest();
         } else {
            RenderSystem.disableDepthTest();
         }

         if (cull) {
            RenderSystem.enableCull();
         } else {
            RenderSystem.disableCull();
         }

         GlStateManager._blendFuncSeparate(srcRgb, dstRgb, srcAlpha, dstAlpha);
         if (blend) {
            RenderSystem.enableBlend();
         } else {
            RenderSystem.disableBlend();
         }

         if (scissor) {
            GlStateManager._enableScissorTest();
         } else {
            GlStateManager._disableScissorTest();
         }

         if (previousShader != null) {
            RenderSystem.setShader(() -> previousShader);
         }
      }
   }

   private static void sourceComposite(RenderTarget main, float x, float y, float rx, float ry, float glow, float green, float blue, boolean blocked) {
      ShaderInstance previousShader = RenderSystem.getShader();
      boolean depth = GL11.glIsEnabled(2929);
      boolean cull = GL11.glIsEnabled(2884);
      boolean blend = GL11.glIsEnabled(3042);
      boolean scissor = GL11.glIsEnabled(3089);
      boolean depthMask = GL11.glGetBoolean(2930);
      int srcRgb = GL11.glGetInteger(32969);
      int dstRgb = GL11.glGetInteger(32968);
      int srcAlpha = GL11.glGetInteger(32971);
      int dstAlpha = GL11.glGetInteger(32970);

      try {
         main.bindWrite(true);
         RenderSystem.viewport(0, 0, main.width, main.height);
         GlStateManager._disableScissorTest();
         RenderSystem.disableDepthTest();
         RenderSystem.depthMask(false);
         RenderSystem.disableCull();
         RenderSystem.setShader(() -> shader);
         shader.getUniform("SourceCenter").set(x * 0.5F + 0.5F, y * 0.5F + 0.5F);
         shader.getUniform("SourceRadius").set(rx * 0.5F, ry * 0.5F);
         shader.getUniform("SourceGlow").set(glow);
         shader.getUniform("SourceCore").set(blocked ? 0.0F : 1.0F);
         shader.getUniform("FlashColor").set(1.0F, green, blue);
         drawPassBounds(1.0F, SourceFactor.ONE, DestFactor.ONE, x - rx, y - ry, x + rx, y + ry);
      } catch (Throwable var23) {
         if (!loggedFailure) {
            loggedFailure = true;
            ModLog.warn("[FULLFUD] World blast glare failed", var23);
         }
      } finally {
         ReusableVfxBuffer.finish(BUFFER);
         RenderSystem.depthMask(depthMask);
         if (depth) {
            RenderSystem.enableDepthTest();
         } else {
            RenderSystem.disableDepthTest();
         }

         if (cull) {
            RenderSystem.enableCull();
         } else {
            RenderSystem.disableCull();
         }

         GlStateManager._blendFuncSeparate(srcRgb, dstRgb, srcAlpha, dstAlpha);
         if (blend) {
            RenderSystem.enableBlend();
         } else {
            RenderSystem.disableBlend();
         }

         if (scissor) {
            GlStateManager._enableScissorTest();
         } else {
            GlStateManager._disableScissorTest();
         }

         if (previousShader != null) {
            RenderSystem.setShader(() -> previousShader);
         }
      }
   }

   private static void drawPass(float mode, SourceFactor source, DestFactor destination) {
      drawPassBounds(mode, source, destination, -1.0F, -1.0F, 1.0F, 1.0F);
   }

   private static void drawPassBounds(float mode, SourceFactor source, DestFactor destination, float left, float bottom, float right, float top) {
      shader.getUniform("Pass").set(mode);
      shader.apply();

      try {
         RenderSystem.enableBlend();
         RenderSystem.blendFuncSeparate(source, destination, SourceFactor.ZERO, DestFactor.ONE);
         BufferBuilder builder = ReusableVfxBuffer.prepare(BUFFER);
         builder.begin(Mode.QUADS, DefaultVertexFormat.POSITION);
         builder.vertex(left, bottom, 0.0).endVertex();
         builder.vertex(left, top, 0.0).endVertex();
         builder.vertex(right, top, 0.0).endVertex();
         builder.vertex(right, bottom, 0.0).endVertex();
         BufferUploader.draw(builder.end());
      } finally {
         shader.clear();
      }
   }

   private static final class Pulse {
      private final Vec3 position;
      private final BlastFlashProfile profile;
      private final BlastFlashProfile.Exposure exposure = new BlastFlashProfile.Exposure();
      private final double startTick;
      private Vec3 lastEye;
      private double lastClipTick;
      private boolean blocked;
      private boolean upperVisible;

      private Pulse(Vec3 position, BlastFlashProfile profile, double startTick) {
         this.position = position;
         this.profile = profile;
         this.startTick = startTick;
      }
   }
}
