package ivf.forge.client.light;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexBuffer.Usage;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import ivf.forge.IvfClientConfig;
import ivf.forge.client.TracerClient;
import ivf.humvee.light.Lamp;
import ivf.humvee.light.LampLayout;
import java.nio.FloatBuffer;
import java.util.Arrays;
import java.util.Iterator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL33;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

final class HeadlightPost {
   private static final Logger LOGGER = LoggerFactory.getLogger(HeadlightPost.class);
   private static TextureTarget target;
   private static VertexBuffer triangle;
   private static boolean broken;
   private static boolean hardwareBlit = true;
   private static final Matrix4f VIEW_PROJ = new Matrix4f();
   private static final Matrix4f INV_VIEW_PROJ = new Matrix4f();
   private static final Matrix4f LIGHT = new Matrix4f();
   private static final String[] LIGHT_NAMES = new String[]{"Light0", "Light1", "Light2", "Light3", "Light4", "Light5", "Light6", "Light7"};
   private static int occTexture;
   private static final int OCC_W = 8;
   private static final int OCC_H = 32;
   private static final FloatBuffer OCC_TEXELS = BufferUtils.createFloatBuffer(256);
   static float hazeDensity = Float.parseFloat(System.getProperty("ivf.lights.haze", "0.022"));
   static float surfaceGain = Float.parseFloat(System.getProperty("ivf.lights.gain", "0.85"));
   static boolean shadows = !Boolean.getBoolean("ivf.lights.noShadows");
   static int debugView = Integer.getInteger("ivf.lights.debugView", 0);
   private static int timerQuery;
   private static boolean loggedMatrices;
   private static long lastGpuNanos = -1L;
   static final float DAY = 0.2F;
   private static final int MAX_GLOWS = 16;
   private static final String[] GLOW_POS = new String[]{"GlowPos0", "GlowPos1", "GlowPos2", "GlowPos3"};
   private static final String[] GLOW_COL = new String[]{"GlowCol0", "GlowCol1", "GlowCol2", "GlowCol3"};
   private static final float[] GLOW_P = new float[64];
   private static final float[] GLOW_C = new float[64];
   private static final double[] GLOW_D = new double[16];
   private static final double[] LAUNCH = new double[4];
   private static boolean blitVerified;
   private static int blitVerifiedWidth;
   private static int blitVerifiedHeight;

   private HeadlightPost() {
   }

   static boolean broken() {
      return broken;
   }

   static long lastGpuNanos() {
      return lastGpuNanos;
   }

   static void release() {
      if (target != null) {
         target.destroyBuffers();
      }

      if (triangle != null) {
         triangle.close();
      }

      if (occTexture != 0) {
         GlStateManager._deleteTexture(occTexture);
      }

      target = null;
      triangle = null;
      occTexture = 0;
      broken = false;
   }

   static void render(RenderLevelStageEvent event, boolean pack) {
      if (!broken) {
         boolean day = LightScene.darkness < 0.2F;
         int glows = pack && !day ? gatherGlows(event) : 0;
         if (!pack || day) {
            Arrays.fill(GLOW_P, 0.0F);
            Arrays.fill(GLOW_C, 0.0F);
         }

         glows = launchLight(event, glows);
         if (LightScene.beamCount() != 0 && !day || glows != 0) {
            ShaderInstance shader = LightClientSetup.postShader();
            if (shader != null) {
               Minecraft mc = Minecraft.getInstance();
               RenderTarget main = mc.getMainRenderTarget();

               try {
                  ensure(main);
                  boolean timing = Boolean.getBoolean("ivf.lights.timer");
                  if (timing) {
                     beginTimer();
                  }

                  VIEW_PROJ.set(LightScene.PROJECTION).mul(LightScene.VIEW);
                  VIEW_PROJ.invert(INV_VIEW_PROJ);
                  if (debugView > 0 && !loggedMatrices) {
                     loggedMatrices = true;
                     LOGGER.info(
                        "IVF headlight debug: projection {} view {} viewProj {} inverse {} beams {} first origin {} {} {}",
                        new Object[]{
                           LightScene.PROJECTION,
                           LightScene.VIEW,
                           VIEW_PROJ,
                           INV_VIEW_PROJ,
                           LightScene.beamCount(),
                           LightScene.data()[LightScene.beamOffset(0)],
                           LightScene.data()[LightScene.beamOffset(0) + 1],
                           LightScene.data()[LightScene.beamOffset(0) + 2]
                        }
                     );
                  }

                  mc.gameRenderer.lightTexture().turnOnLightLayer();
                  int lightmap = RenderSystem.getShaderTexture(2);
                  mc.gameRenderer.lightTexture().turnOffLightLayer();
                  shader.setSampler("SceneSampler", main.getColorTextureId());
                  shader.setSampler("DepthSampler", main.getDepthTextureId());
                  shader.setSampler("LightmapSampler", lightmap);
                  shader.safeGetUniform("InvViewProj").set(INV_VIEW_PROJ);
                  shader.safeGetUniform("ViewProj").set(VIEW_PROJ);
                  int count = LightScene.beamCount();
                  double[] d = LightScene.data();

                  for (int i = 0; i < 8; i++) {
                     if (i < count) {
                        int k = LightScene.beamOffset(i);
                        LIGHT.set(
                           (float)d[k],
                           (float)d[k + 1],
                           (float)d[k + 2],
                           (float)d[k + 12],
                           (float)d[k + 3],
                           (float)d[k + 4],
                           (float)d[k + 5],
                           (float)d[k + 13],
                           (float)d[k + 6],
                           (float)d[k + 7],
                           (float)d[k + 8],
                           (float)d[k + 14],
                           (float)d[k + 9],
                           (float)d[k + 10],
                           (float)d[k + 11],
                           (float)d[k + 15]
                        );
                     } else {
                        LIGHT.zero();
                     }

                     shader.safeGetUniform(LIGHT_NAMES[i]).set(LIGHT);
                  }

                  shader.setSampler("OccSampler", uploadOcclusion(count));

                  for (int m = 0; m < 4; m++) {
                     shader.safeGetUniform(GLOW_POS[m]).set(LIGHT.set(GLOW_P, m * 16));
                     shader.safeGetUniform(GLOW_COL[m]).set(LIGHT.set(GLOW_C, m * 16));
                  }

                  shader.safeGetUniform("GlowCount").set(glows);
                  shader.safeGetUniform("LightCount").set(count);
                  shader.safeGetUniform("ScreenSize").set((float)main.width, (float)main.height);
                  float strength = (float)((Double)IvfClientConfig.HEADLIGHT_STRENGTH.get()).doubleValue();
                  float haze = hazeDensity * strength * (1.0F + 1.5F * LightScene.rain);
                  shader.safeGetUniform("Params").set(LightScene.darkness, haze, pack ? 1.0F : 0.0F, surfaceGain * strength);
                  float far = mc.gameRenderer.getRenderDistance();
                  shader.safeGetUniform("Params2")
                     .set(Math.max(0.0F, far - Math.max(4.0F, Math.min(64.0F, far / 10.0F))), far, shadows ? 1.0F : 0.0F, debugView);
                  target.bindWrite(true);
                  RenderSystem.disableDepthTest();
                  RenderSystem.depthMask(false);
                  RenderSystem.disableBlend();
                  RenderSystem.disableCull();
                  RenderSystem.colorMask(true, true, true, true);
                  shader.apply();
                  triangle.bind();
                  triangle.draw();
                  VertexBuffer.unbind();
                  shader.clear();
                  copyBack(target, main);
                  main.bindWrite(true);
                  RenderSystem.enableCull();
                  RenderSystem.depthMask(true);
                  RenderSystem.enableDepthTest();
                  if (timing) {
                     endTimer();
                  }
               } catch (Error | RuntimeException var15) {
                  broken = true;
                  LOGGER.error("IVF headlight pass failed; the beams fall back to plain cones from now on", var15);

                  try {
                     main.bindWrite(true);
                     RenderSystem.enableCull();
                     RenderSystem.depthMask(true);
                     RenderSystem.enableDepthTest();
                  } catch (RuntimeException var14) {
                  }
               }
            }
         }
      }
   }

   private static int gatherGlows(RenderLevelStageEvent event) {
      Arrays.fill(GLOW_P, 0.0F);
      Arrays.fill(GLOW_C, 0.0F);
      Vec3 cam = event.getCamera().getPosition();
      int n = 0;
      float gain = (0.3F + 0.7F * LightScene.darkness) * (float)((Double)IvfClientConfig.HEADLIGHT_STRENGTH.get()).doubleValue();

      label92:
      for (int i = 0; i < LightScene.litCount(); i++) {
         LightScene.Lit lit = LightScene.lit(i);
         if (lit.visible) {
            Iterator var6 = LampLayout.lamps(lit.variant).iterator();

            while (true) {
               double x;
               double y;
               double z;
               double dist;
               Lamp.Kind k;
               float power;
               float radius;
               int slot;
               while (true) {
                  if (!var6.hasNext()) {
                     continue label92;
                  }

                  Lamp lamp = (Lamp)var6.next();
                  float b = LampGlow.brightness(lit, lamp.kind());
                  if (!(b < 0.003F) && LampGlow.shown(lit, lamp)) {
                     ivf.physics.math.Vec3 c = LampGlow.worldPoint(lit, lamp, 0.05);
                     ivf.physics.math.Vec3 face = LampGlow.worldNormal(lit, lamp);
                     x = c.x() - cam.x;
                     y = c.y() - cam.y;
                     z = c.z() - cam.z;
                     dist = Math.sqrt(x * x + y * y + z * z);
                     if (!(dist > 150.0) && !(dist < 0.3)) {
                        float facing = (float)(-(face.x() * x + face.y() * y + face.z() * z) / dist);
                        float f = 0.1F + 0.9F * Math.max(0.0F, Math.min(1.0F, (facing + 0.25F) / 0.9F));
                        k = lamp.kind();

                        power = b * f * gain * switch (k) {
                           case HEAD -> lit.highBeam ? 1.35F : 1.0F;
                           case AUX -> 0.8F;
                           case TAIL -> 1.1F;
                           case REVERSE -> 0.6F;
                           case MARKER -> 0.4F;
                           case SEARCH, GUN_SEARCH -> 0.9F;
                        };

                        radius = switch (k) {
                           case HEAD -> 2.4F;
                           case AUX -> 1.6F;
                           case TAIL -> 1.7F;
                           case REVERSE -> 1.4F;
                           case MARKER -> 0.8F;
                           case SEARCH, GUN_SEARCH -> 1.9F;
                        };
                        if (n < 16) {
                           slot = n++;
                           break;
                        }

                        slot = 0;

                        for (int j = 1; j < 16; j++) {
                           if (GLOW_D[j] > GLOW_D[slot]) {
                              slot = j;
                           }
                        }

                        if (!(GLOW_D[slot] <= dist)) {
                           break;
                        }
                     }
                  }
               }

               GLOW_D[slot] = dist;
               int o = slot * 4;
               GLOW_P[o] = (float)x;
               GLOW_P[o + 1] = (float)y;
               GLOW_P[o + 2] = (float)z;
               GLOW_P[o + 3] = radius;
               GLOW_C[o] = k.red * power;
               GLOW_C[o + 1] = k.green * power;
               GLOW_C[o + 2] = k.blue * power;
            }
         }
      }

      return n;
   }

   private static int launchLight(RenderLevelStageEvent event, int n) {
      if (!TracerClient.launchLight(event.getPartialTick(), LAUNCH)) {
         return n;
      } else {
         Vec3 cam = event.getCamera().getPosition();
         int slot = n < 16 ? n++ : 15;
         int o = slot * 4;
         GLOW_P[o] = (float)(LAUNCH[0] - cam.x);
         GLOW_P[o + 1] = (float)(LAUNCH[1] - cam.y);
         GLOW_P[o + 2] = (float)(LAUNCH[2] - cam.z);
         GLOW_P[o + 3] = 24.0F;
         GLOW_C[o] = GLOW_C[o + 1] = GLOW_C[o + 2] = 0.0F;
         GLOW_C[o + 3] = (float)LAUNCH[3];
         return n;
      }
   }

   private static void ensure(RenderTarget main) {
      if (target == null) {
         target = new TextureTarget(main.width, main.height, false, Minecraft.ON_OSX);
         target.setClearColor(0.0F, 0.0F, 0.0F, 0.0F);
      } else if (target.width != main.width || target.height != main.height) {
         target.resize(main.width, main.height, Minecraft.ON_OSX);
      }

      if (triangle == null) {
         BufferBuilder builder = new BufferBuilder(64);
         builder.begin(Mode.TRIANGLES, DefaultVertexFormat.POSITION);
         builder.vertex(-1.0, -1.0, 0.0).endVertex();
         builder.vertex(3.0, -1.0, 0.0).endVertex();
         builder.vertex(-1.0, 3.0, 0.0).endVertex();
         triangle = new VertexBuffer(Usage.STATIC);
         triangle.bind();
         triangle.upload(builder.end());
         VertexBuffer.unbind();
      }
   }

   private static int uploadOcclusion(int count) {
      if (occTexture == 0) {
         occTexture = GlStateManager._genTexture();
         GlStateManager._bindTexture(occTexture);
         GlStateManager._texParameter(3553, 10241, 9729);
         GlStateManager._texParameter(3553, 10240, 9729);
         GlStateManager._texParameter(3553, 10242, 33071);
         GlStateManager._texParameter(3553, 10243, 33071);
         GlStateManager._texImage2D(3553, 0, 33326, 8, 32, 0, 6403, 5126, null);
      }

      float[] occ = LightScene.occlusion();

      for (int j = 0; j < 8; j++) {
         for (int iy = 0; iy < 4; iy++) {
            for (int ix = 0; ix < 8; ix++) {
               OCC_TEXELS.put((j * 4 + iy) * 8 + ix, j < count ? occ[j * 32 + ix * 4 + iy] : 0.0F);
            }
         }
      }

      GlStateManager._bindTexture(occTexture);
      GlStateManager._pixelStore(3314, 0);
      GlStateManager._pixelStore(3316, 0);
      GlStateManager._pixelStore(3315, 0);
      GlStateManager._pixelStore(3317, 4);
      OCC_TEXELS.rewind();
      GL11.glTexSubImage2D(3553, 0, 0, 0, 8, 32, 6403, 5126, OCC_TEXELS);
      return occTexture;
   }

   private static void copyBack(RenderTarget from, RenderTarget to) {
      if (hardwareBlit) {
         GlStateManager._glBindFramebuffer(36008, from.frameBufferId);
         GlStateManager._glBindFramebuffer(36009, to.frameBufferId);
         boolean verify = !blitVerified || blitVerifiedWidth != from.width || blitVerifiedHeight != from.height;
         if (verify) {
            while (GL11.glGetError() != 0) {
            }
         }

         GL30.glBlitFramebuffer(0, 0, from.width, from.height, 0, 0, to.width, to.height, 16384, 9728);
         int error = verify ? GL11.glGetError() : 0;
         GlStateManager._glBindFramebuffer(36160, 0);
         if (error == 0) {
            if (verify) {
               blitVerified = true;
               blitVerifiedWidth = from.width;
               blitVerifiedHeight = from.height;
            }

            return;
         }

         blitVerified = false;
         hardwareBlit = false;
         LOGGER.warn("IVF headlights: the hardware copy of the picture was refused (GL error 0x{}), a shader copy is used instead", Integer.toHexString(error));
      }

      ShaderInstance copy = LightClientSetup.copyShader();
      if (copy == null) {
         throw new IllegalStateException("No copy shader");
      } else {
         to.bindWrite(true);
         RenderSystem.disableDepthTest();
         RenderSystem.depthMask(false);
         RenderSystem.disableBlend();
         copy.setSampler("Source", from.getColorTextureId());
         copy.apply();
         triangle.bind();
         triangle.draw();
         VertexBuffer.unbind();
         copy.clear();
      }
   }

   private static void beginTimer() {
      if (timerQuery == 0) {
         timerQuery = GL15.glGenQueries();
      }

      GL15.glBeginQuery(35007, timerQuery);
   }

   private static void endTimer() {
      GL15.glEndQuery(35007);
      lastGpuNanos = GL33.glGetQueryObjecti64(timerQuery, 34918);
   }
}
