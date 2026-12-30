package com.fullfud.fullfud.client.vfx;

import com.fullfud.fullfud.core.ModLog;
import com.fullfud.fullfud.core.config.FullfudClientConfig;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.io.IOException;
import java.util.Arrays;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.RegisterShadersEvent;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

@OnlyIn(Dist.CLIENT)
public final class BlastWaveRenderer {
   private static final int MAX_WAVES = 4;
   private static final float LIFE_SECONDS = 2.6F;
   private static final float RING_SECONDS = 0.65F;
   private static final BlastWaveRenderer.Wave[] WAVES = new BlastWaveRenderer.Wave[4];
   private static final BufferBuilder BUFFER = new BufferBuilder(256);
   private static final Vector4f CLIP = new Vector4f();
   private static final float[] PACK = new float[40];
   private static final long START = System.nanoTime();
   private static final String[] WAVE_NAMES = new String[]{"Wave0", "Wave1", "Wave2", "Wave3"};
   private static final String[] HAZE_NAMES = new String[]{"Haze0", "Haze1", "Haze2", "Haze3"};
   private static ShaderInstance shader;
   private static TextureTarget target;
   private static boolean broken;

   private BlastWaveRenderer() {
   }

   public static void registerShader(RegisterShadersEvent event) throws IOException {
      event.registerShader(
         new ShaderInstance(event.getResourceProvider(), new ResourceLocation("fullfud", "vfx_blast_wave"), DefaultVertexFormat.POSITION), loaded -> {
            shader = loaded;
            broken = false;
         }
      );
   }

   public static void trigger(Vec3 position, float radius) {
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft != null && minecraft.level != null && position != null && radius > 0.0F) {
         double seconds = (System.nanoTime() - START) * 1.0E-9;
         int slot = 0;

         for (int i = 0; i < 4; i++) {
            if (WAVES[i] == null) {
               slot = i;
               break;
            }

            if (WAVES[i].start < WAVES[slot].start) {
               slot = i;
            }
         }

         WAVES[slot] = new BlastWaveRenderer.Wave(position, radius, seconds);
      }
   }

   public static void clear() {
      for (int i = 0; i < 4; i++) {
         WAVES[i] = null;
      }
   }

   public static void render(Matrix4f projection, Matrix4f view) {
      if (!broken && shader != null) {
         boolean any = false;

         for (BlastWaveRenderer.Wave w : WAVES) {
            any |= w != null;
         }

         if (any) {
            FullfudClientConfig.Client config = FullfudClientConfig.CLIENT;
            if ((Boolean)config.vfxEnabled.get() && (Boolean)config.vfxExplosionFlashEnabled.get()) {
               Minecraft minecraft = Minecraft.getInstance();
               if (minecraft != null && minecraft.level != null) {
                  RenderTarget main = minecraft.getMainRenderTarget();
                  Vec3 eye = minecraft.gameRenderer.getMainCamera().getPosition();
                  float seconds = (float)((System.nanoTime() - START) * 1.0E-9);
                  float halfH = main.height * 0.5F;
                  float halfW = main.width * 0.5F;
                  float focal = Math.abs(projection.m11()) * halfH;
                  float minX = Float.MAX_VALUE;
                  float minY = Float.MAX_VALUE;
                  float maxX = -Float.MAX_VALUE;
                  float maxY = -Float.MAX_VALUE;
                  int live = 0;
                  Arrays.fill(PACK, 0.0F);

                  for (int i = 0; i < 4; i++) {
                     BlastWaveRenderer.Wave w = WAVES[i];
                     if (w != null) {
                        float age = (float)(seconds - w.start);
                        if (!(age >= 2.6F) && !(age < 0.0F)) {
                           double rx = w.position.x - eye.x;
                           double ry = w.position.y - eye.y;
                           double rz = w.position.z - eye.z;
                           float dist = (float)Math.sqrt(rx * rx + ry * ry + rz * rz);
                           CLIP.set((float)rx, (float)ry, (float)rz, 1.0F);
                           view.transform(CLIP);
                           projection.transform(CLIP);
                           if (CLIP.w > 0.3F) {
                              float cx = (CLIP.x / CLIP.w * 0.5F + 0.5F) * main.width;
                              float cy = (CLIP.y / CLIP.w * 0.5F + 0.5F) * main.height;
                              float ring = age < 0.65F ? w.radius * 2.2F * (float)Math.pow(age / 0.65F, 0.4) : 0.0F;
                              float ringStrength = age < 0.65F ? (1.0F - age / 0.65F) * 1.3F : 0.0F;
                              float hazeRadius = w.radius * (0.9F + age * 0.35F);
                              float hazeIn = Math.min(1.0F, age / 0.15F);
                              float hazeStrength = hazeIn * (float)Math.pow(1.0F - age / 2.6F, 1.6);
                              float ringPx = ring * focal / CLIP.w;
                              float hazePx = hazeRadius * focal / CLIP.w;
                              if (!(ringPx < 2.0F) || !(hazePx < 2.0F)) {
                                 float reach = Math.max(ringPx * 1.2F, hazePx * 1.25F) + 16.0F;
                                 if (!(cx + reach < 0.0F) && !(cx - reach > main.width) && !(cy + reach < 0.0F) && !(cy - reach > main.height)) {
                                    minX = Math.min(minX, cx - reach);
                                    maxX = Math.max(maxX, cx + reach);
                                    minY = Math.min(minY, cy - reach);
                                    maxY = Math.max(maxY, cy + reach + hazePx * 0.3F);
                                    int o = i * 10;
                                    PACK[o] = cx;
                                    PACK[o + 1] = cy;
                                    PACK[o + 2] = ringPx;
                                    PACK[o + 3] = ringStrength;
                                    PACK[o + 4] = cx;
                                    PACK[o + 5] = cy;
                                    PACK[o + 6] = hazePx;
                                    PACK[o + 7] = hazeStrength;
                                    PACK[o + 8] = dist;
                                    PACK[o + 9] = Math.max(ring, hazeRadius);
                                    live++;
                                 }
                              }
                           }
                        } else {
                           WAVES[i] = null;
                        }
                     }
                  }

                  if (live != 0) {
                     int x0 = Math.max(0, (int)Math.floor(minX));
                     int y0 = Math.max(0, (int)Math.floor(minY));
                     int x1 = Math.min(main.width, (int)Math.ceil(maxX));
                     int y1 = Math.min(main.height, (int)Math.ceil(maxY));
                     if (x1 > x0 && y1 > y0) {
                        draw(main, projection, seconds, x0, y0, x1 - x0, y1 - y0);
                     }
                  }
               } else {
                  clear();
               }
            } else {
               clear();
            }
         }
      }
   }

   private static void draw(RenderTarget main, Matrix4f projection, float seconds, int x, int y, int w, int h) {
      ShaderInstance previousShader = RenderSystem.getShader();
      boolean depth = GL11.glIsEnabled(2929);
      boolean cull = GL11.glIsEnabled(2884);
      boolean blend = GL11.glIsEnabled(3042);
      boolean scissor = GL11.glIsEnabled(3089);
      boolean depthMask = GL11.glGetBoolean(2930);

      try {
         if (target == null) {
            target = new TextureTarget(main.width, main.height, false, Minecraft.ON_OSX);
            target.setClearColor(0.0F, 0.0F, 0.0F, 0.0F);
         } else if (target.width != main.width || target.height != main.height) {
            target.resize(main.width, main.height, Minecraft.ON_OSX);
         }

         shader.setSampler("SceneSampler", main.getColorTextureId());
         shader.setSampler("DepthSampler", main.getDepthTextureId());
         shader.safeGetUniform("ScreenSize").set((float)main.width, (float)main.height);
         shader.safeGetUniform("Proj").set(projection.m22(), projection.m32(), seconds % 600.0F);

         for (int i = 0; i < 4; i++) {
            int o = i * 10;
            shader.safeGetUniform(WAVE_NAMES[i]).set(PACK[o], PACK[o + 1], PACK[o + 2], PACK[o + 3]);
            shader.safeGetUniform(HAZE_NAMES[i]).set(PACK[o + 4], PACK[o + 5], PACK[o + 6], PACK[o + 7]);
         }

         shader.safeGetUniform("WaveDist").set(PACK[8], PACK[18], PACK[28], PACK[38]);
         shader.safeGetUniform("WaveRange").set(PACK[9], PACK[19], PACK[29], PACK[39]);
         target.bindWrite(true);
         RenderSystem.disableDepthTest();
         RenderSystem.depthMask(false);
         RenderSystem.disableBlend();
         RenderSystem.disableCull();
         RenderSystem.enableScissor(x, y, w, h);
         shader.apply();
         BufferBuilder builder = ReusableVfxBuffer.prepare(BUFFER);
         builder.begin(Mode.QUADS, DefaultVertexFormat.POSITION);
         builder.vertex(-1.0, -1.0, 0.0).endVertex();
         builder.vertex(1.0, -1.0, 0.0).endVertex();
         builder.vertex(1.0, 1.0, 0.0).endVertex();
         builder.vertex(-1.0, 1.0, 0.0).endVertex();
         BufferUploader.draw(builder.end());
         shader.clear();
         RenderSystem.disableScissor();
         GlStateManager._glBindFramebuffer(36008, target.frameBufferId);
         GlStateManager._glBindFramebuffer(36009, main.frameBufferId);
         GL30.glBlitFramebuffer(x, y, x + w, y + h, x, y, x + w, y + h, 16384, 9728);
         GlStateManager._glBindFramebuffer(36160, 0);
      } catch (Throwable var18) {
         broken = true;
         ModLog.warn("[FULLFUD] Blast air distortion failed; off until the next resource reload", var18);
      } finally {
         ReusableVfxBuffer.finish(BUFFER);
         main.bindWrite(true);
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

   private record Wave(Vec3 position, float radius, double start) {
   }
}
