package com.fullfud.fullfud.client.vfx;

import com.fullfud.fullfud.client.particle.DroneParticleManager;
import com.fullfud.fullfud.core.ModLog;
import com.fullfud.fullfud.core.config.FullfudClientConfig;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.GlStateManager.DestFactor;
import com.mojang.blaze3d.platform.GlStateManager.SourceFactor;
import com.mojang.blaze3d.shaders.Uniform;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.io.IOException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.client.event.RenderGuiEvent.Post;
import net.minecraftforge.client.event.RenderGuiEvent.Pre;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.level.LevelEvent.Unload;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.fml.ModList;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.opengl.GL11;

@OnlyIn(Dist.CLIENT)
public final class VfxRenderPipeline {
   private static final ResourceLocation VOLUME_TEXTURE = new ResourceLocation("fullfud", "textures/particle/explosion/flash_glow.png");
   private static ShaderInstance volumeShader;
   private static ShaderInstance sceneLightingShader;
   private static ShaderInstance shadowShader;
   private static ShaderInstance emissiveShader;
   private static final Matrix4f blastProjection = new Matrix4f();
   private static final Matrix4f blastView = new Matrix4f();
   private static boolean blastFrameReady;
   private static int surfaceDepthTexture;
   private static TextureTarget sceneTarget;
   private static int sceneSourceFramebufferId = -1;
   private static int sceneSourceColorTextureId = -1;
   private static int sceneSourceDepthTextureId = -1;
   private static int sceneSourceDepthFormat = -1;
   private static RenderTarget sceneSource;
   private static final BufferBuilder SCENE_BUFFER = new BufferBuilder(256);
   private static final BufferBuilder SHADOW_BUFFER = new BufferBuilder(1024);
   private static final BufferBuilder VOLUME_BUFFER = new BufferBuilder(1024);
   private static final BufferBuilder OVERLAY_BUFFER = new BufferBuilder(4096);
   private static final BufferBuilder FLARE_BUFFER = new BufferBuilder(256);
   private static final BufferBuilder[] EMISSIVE_BUFFERS = new BufferBuilder[]{
      new BufferBuilder(4096), new BufferBuilder(4096), new BufferBuilder(4096), new BufferBuilder(4096)
   };
   private static float[] ribbonX = new float[1026];
   private static float[] ribbonY = new float[1026];
   private static float[] ribbonZ = new float[1026];
   private static float[] ribbonGlow = new float[1026];
   private static float[] ribbonHot = new float[1026];
   private static boolean initialized;
   private static boolean irisApiResolved;
   private static Object irisApi;
   private static Method irisPackInUse;
   private static Method irisShadowPass;
   private static boolean loggedRenderFailure;
   private static boolean loggedEmissiveFailure;
   private static boolean loggedFallbackFailure;
   private static final boolean[] loggedSubPass = new boolean[4];
   private static final List<VfxRenderPipeline.ShaderpackFlare> SHADERPACK_FLARES = new ArrayList<>();
   private static final List<VfxRenderPipeline.LaunchFlash> LAUNCH_FLASHES = new ArrayList<>();
   private static final String[] RENDERER_REPLACEMENT_MODS = new String[]{"oculus", "iris", "sodium", "embeddium", "rubidium", "rubidium-extra", "optifine"};
   private static long startNanos;
   private static float nightBoost = 1.0F;
   private static float dayFactor = 1.0F;
   private static float nightAmount = 0.0F;
   private static final Set<UUID> flareClaimsThisFrame = new HashSet<>();
   private static final Matrix4f IDENTITY_VIEW = new Matrix4f();

   public static boolean isRendererReplaced() {
      try {
         for (String modId : RENDERER_REPLACEMENT_MODS) {
            if (ModList.get().isLoaded(modId)) {
               return true;
            }
         }
      } catch (Throwable var4) {
      }

      return false;
   }

   private VfxRenderPipeline() {
   }

   public static void registerShaders(RegisterShadersEvent event) {
      try {
         event.registerShader(
            new ShaderInstance(event.getResourceProvider(), new ResourceLocation("fullfud", "vfx_volume"), DefaultVertexFormat.POSITION_COLOR_TEX),
            shader -> volumeShader = shader
         );
         event.registerShader(
            new ShaderInstance(event.getResourceProvider(), new ResourceLocation("fullfud", "vfx_scene_lighting"), DefaultVertexFormat.POSITION_TEX),
            shader -> sceneLightingShader = shader
         );
         event.registerShader(
            new ShaderInstance(event.getResourceProvider(), new ResourceLocation("fullfud", "vfx_shadow"), DefaultVertexFormat.POSITION_COLOR_TEX),
            shader -> shadowShader = shader
         );
         event.registerShader(
            new ShaderInstance(event.getResourceProvider(), new ResourceLocation("fullfud", "vfx_emissive"), DefaultVertexFormat.POSITION_COLOR_TEX),
            shader -> emissiveShader = shader
         );
         BlastFlashRenderer.registerShader(event);
         DroneParticleManager.registerShader(event);
      } catch (IOException var3) {
         ModLog.error("[FULLFUD] Could not register custom VFX shaders; legacy particle renderer will be used", var3);
      }

      try {
         BlastWaveRenderer.registerShader(event);
      } catch (RuntimeException | IOException var2) {
         ModLog.error("[FULLFUD] Could not register the blast air-distortion shader; it stays off", var2);
      }
   }

   public static void init() {
      if (!initialized) {
         initialized = true;
         startNanos = System.nanoTime();
         MinecraftForge.EVENT_BUS.addListener(VfxRenderPipeline::onClientTick);
         MinecraftForge.EVENT_BUS.addListener(VfxRenderPipeline::onRenderLevelStage);
         MinecraftForge.EVENT_BUS.addListener(VfxRenderPipeline::onRenderGui);
         MinecraftForge.EVENT_BUS.addListener(EventPriority.HIGHEST, VfxRenderPipeline::onRenderGuiPre);
         MinecraftForge.EVENT_BUS.addListener(VfxRenderPipeline::onLoggingOut);
         MinecraftForge.EVENT_BUS.addListener(VfxRenderPipeline::onLevelUnload);
      }
   }

   public static boolean isTrailRendererReady() {
      return sceneLightingShader != null;
   }

   public static void clear() {
      VfxTrailManager.clear();
      VfxLightingRegistry.clear();
      BlastFlashRenderer.clear();
      blastFrameReady = false;
      if (sceneTarget != null) {
         sceneTarget.destroyBuffers();
         sceneTarget = null;
      }

      sceneSourceFramebufferId = -1;
      sceneSourceColorTextureId = -1;
      sceneSourceDepthTextureId = -1;
      sceneSourceDepthFormat = -1;
      sceneSource = null;
      loggedRenderFailure = false;
      loggedEmissiveFailure = false;
      loggedFallbackFailure = false;
      SHADERPACK_FLARES.clear();
      LAUNCH_FLASHES.clear();

      for (int i = 0; i < loggedSubPass.length; i++) {
         loggedSubPass[i] = false;
      }
   }

   public static void onLoggingOut(LoggingOut event) {
      clear();
   }

   public static void onLevelUnload(Unload event) {
      if (event.getLevel() != null && event.getLevel().isClientSide()) {
         clear();
      }
   }

   private static void onClientTick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         VfxTrailManager.tick();
         VfxLightingRegistry.tick();
         WorldLightOcclusion.tick();
         LAUNCH_FLASHES.removeIf(flash -> ++flash.age >= 10);
         updateDayNight();
      }
   }

   private static void updateDayNight() {
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft != null && minecraft.level != null) {
         long dayTime = Math.floorMod(minecraft.level.getDayTime(), 24000L);
         float night;
         if (dayTime >= 13000L && dayTime <= 23000L) {
            night = 1.0F;
         } else if (dayTime > 23000L) {
            night = Math.max(0.0F, (24000.0F - (float)dayTime) / 1000.0F);
         } else if (dayTime >= 12000L) {
            night = Math.max(0.0F, ((float)dayTime - 12000.0F) / 1000.0F);
         } else {
            night = 0.0F;
         }

         try {
            float rain = minecraft.level.getRainLevel(1.0F);
            float thunder = minecraft.level.getThunderLevel(1.0F);
            float ambient = minecraft.level.dimensionType().ambientLight();
            night = Math.max(night, Math.min(0.65F, rain * 0.35F + thunder * 0.5F));
            night = Math.max(night, Mth.clamp(ambient * 4.0F, 0.0F, 0.8F));
         } catch (Throwable var7) {
         }

         nightBoost = 1.0F + night * 1.85F;
         dayFactor = 1.0F - night * 0.72F;
         nightAmount = Mth.clamp(night, 0.0F, 1.0F);
      } else {
         nightBoost = 1.0F;
         dayFactor = 1.0F;
      }
   }

   public static float nightBoost() {
      return nightBoost;
   }

   public static float dayFactor() {
      return dayFactor;
   }

   public static float nightAmount() {
      return nightAmount;
   }

   public static boolean hasBlastFrame() {
      return blastFrameReady;
   }

   public static Matrix4f blastProjection() {
      return blastProjection;
   }

   public static Matrix4f blastView() {
      return blastView;
   }

   public static boolean isShaderPackActive() {
      try {
         if (!irisApiResolved) {
            irisApiResolved = true;
            if (!ModList.get().isLoaded("oculus") && !ModList.get().isLoaded("iris")) {
               return false;
            }

            Class<?> apiClass = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            irisApi = apiClass.getMethod("getInstance").invoke(null);
            irisPackInUse = apiClass.getMethod("isShaderPackInUse");

            try {
               irisShadowPass = apiClass.getMethod("isRenderingShadowPass");
            } catch (NoSuchMethodException var2) {
            }
         }

         return irisApi != null && irisPackInUse != null && Boolean.TRUE.equals(irisPackInUse.invoke(irisApi));
      } catch (Throwable var3) {
         return false;
      }
   }

   public static boolean isShaderShadowPass() {
      if (!isShaderPackActive()) {
         return false;
      } else {
         try {
            return irisApi != null && irisShadowPass != null && Boolean.TRUE.equals(irisShadowPass.invoke(irisApi));
         } catch (Throwable var1) {
            return false;
         }
      }
   }

   public static void addShaderpackLaunchFlash(Vec3 position) {
      if (position != null && isShaderPackActive()) {
         LAUNCH_FLASHES.add(new VfxRenderPipeline.LaunchFlash(position));
      }
   }

   private static void onRenderLevelStage(RenderLevelStageEvent event) {
      if (event.getStage() == Stage.AFTER_SKY) {
         beginFlameFrame();
         if (!isShaderShadowPass()) {
            blastFrameReady = false;
            surfaceDepthTexture = 0;
         }
      } else if (event.getStage() == Stage.AFTER_TRIPWIRE_BLOCKS) {
         if (!VfxLightingRegistry.isEmpty()
            && sceneLightingShader != null
            && (Boolean)FullfudClientConfig.CLIENT.vfxEnabled.get()
            && (Boolean)FullfudClientConfig.CLIENT.vfxCustomLightingEnabled.get()
            && !isShaderShadowPass()) {
            surfaceDepthTexture = Math.max(0, SoftParticleDepth.SURFACES.capture());
         }
      } else if (event.getStage() == Stage.AFTER_LEVEL) {
         Minecraft minecraft = Minecraft.getInstance();
         if (minecraft != null && !isShaderShadowPass()) {
            renderResolvedBlastLighting(event.getPartialTick());
            BlastWaveRenderer.render(blastProjection, blastView);
            BlastFlashRenderer.renderSources(blastProjection, blastView, event.getPartialTick());
         }

         if (minecraft != null && minecraft.options.hideGui && minecraft.screen == null && isShaderPackActive() && !isShaderShadowPass()) {
            renderShaderpackFlareOverlay();
         }

         if (minecraft != null && minecraft.options.hideGui && minecraft.screen == null && !isShaderShadowPass()) {
            BlastFlashRenderer.render(event.getPartialTick());
         }
      } else if (event.getStage() == Stage.AFTER_PARTICLES) {
         FullfudClientConfig.Client config = FullfudClientConfig.CLIENT;
         if ((Boolean)config.vfxEnabled.get()) {
            Minecraft minecraftx = Minecraft.getInstance();
            if (minecraftx != null && minecraftx.level != null && minecraftx.player != null) {
               Camera camera = event.getCamera();
               if (camera != null) {
                  boolean shaderPackActive = isShaderPackActive();
                  if (!isShaderShadowPass()) {
                     blastProjection.set(event.getProjectionMatrix());
                     blastView.set(event.getPoseStack().last().pose());
                     blastFrameReady = true;
                  }

                  VfxTrailManager.prepareRocketLights(event.getPartialTick());
                  VfxLightingRegistry.prepareDetonations(event.getPartialTick());
                  if (shaderPackActive) {
                     queueLaunchFlashes(event, camera);
                  }

                  List<VfxLightingRegistry.Light> lights = VfxLightingRegistry.snapshot(
                     camera.getPosition(),
                     resolveLightBudget(config, minecraftx),
                     new LongRangeVisibility(
                        event.getPoseStack().last().pose(),
                        event.getProjectionMatrix(),
                        camera.getPosition().x,
                        camera.getPosition().y,
                        camera.getPosition().z
                     )
                  );
                  if (!lights.isEmpty() || VfxTrailManager.activeTrailCount() != 0) {
                     try {
                        if (!shaderPackActive) {
                           renderSceneLighting(event, camera, lights, config);
                           if ((Boolean)config.vfxShadowsEnabled.get()) {
                              renderContactShadows(event, camera, lights);
                           }

                           if ((Boolean)config.vfxVolumetricEnabled.get()) {
                              renderLightVolumes(event, camera, lights);
                           }
                        }
                     } catch (Throwable var8) {
                        discardSharedBuffer();
                        if (!loggedRenderFailure) {
                           loggedRenderFailure = true;
                           ModLog.warn("[FULLFUD] Custom VFX scene pass failed; emitters keep running", var8);
                        }
                     }

                     if (!shaderPackActive) {
                        try {
                           renderEmissive(event, camera, config);
                        } catch (Throwable var7) {
                           discardSharedBuffer();
                           if (!loggedEmissiveFailure) {
                              loggedEmissiveFailure = true;
                              ModLog.warn("[FULLFUD] Emissive VFX pass failed", var7);
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static void discardSharedBuffer() {
      ReusableVfxBuffer.finish(SCENE_BUFFER);
      ReusableVfxBuffer.finish(SHADOW_BUFFER);
      ReusableVfxBuffer.finish(VOLUME_BUFFER);

      for (BufferBuilder builder : EMISSIVE_BUFFERS) {
         ReusableVfxBuffer.finish(builder);
      }
   }

   public static void invalidateSceneCapture(RenderTarget recreated) {
      if (recreated == sceneSource) {
         sceneSourceFramebufferId = -1;
      }
   }

   private static void ensureSceneTarget(Minecraft minecraft) {
      RenderTarget source = minecraft.getMainRenderTarget();
      int width = source.width;
      int height = source.height;
      int depthFormat = SceneFrameCapture.depthFormat(source.getDepthTextureId());
      if (sceneTarget == null
         || sceneTarget.width != width
         || sceneTarget.height != height
         || sceneSourceFramebufferId != source.frameBufferId
         || sceneSourceColorTextureId != source.getColorTextureId()
         || sceneSourceDepthTextureId != source.getDepthTextureId()
         || sceneSourceDepthFormat != depthFormat) {
         if (sceneTarget != null) {
            sceneTarget.destroyBuffers();
            sceneTarget = null;
         }

         try {
            sceneTarget = SceneFrameCapture.create(width, height, depthFormat);
            sceneTarget.setClearColor(0.0F, 0.0F, 0.0F, 0.0F);
            sceneSourceFramebufferId = source.frameBufferId;
            sceneSourceColorTextureId = source.getColorTextureId();
            sceneSourceDepthTextureId = source.getDepthTextureId();
            sceneSourceDepthFormat = depthFormat;
            sceneSource = source;
            ModLog.info("[FULLFUD] VFX scene capture recreated: {}x{}, depth format 0x{}", width, height, Integer.toHexString(depthFormat));
         } catch (Throwable var6) {
            if (sceneTarget != null) {
               sceneTarget.destroyBuffers();
            }

            sceneTarget = null;
            sceneSourceFramebufferId = -1;
            sceneSourceColorTextureId = -1;
            sceneSourceDepthTextureId = -1;
            if (!loggedRenderFailure) {
               ModLog.warn("[FULLFUD] Could not allocate the VFX scene target; custom scene lighting is disabled", var6);
            }
         }
      }
   }

   private static int resolveLightBudget(FullfudClientConfig.Client config, Minecraft minecraft) {
      int configured = Mth.clamp((Integer)config.vfxMaxLights.get(), 1, 8);
      if (config.vfxQuality.get() == FullfudClientConfig.VfxQuality.LOW) {
         return Math.min(configured, 4);
      } else {
         return config.vfxQuality.get() == FullfudClientConfig.VfxQuality.AUTO && minecraft.getFps() < 45 ? Math.min(configured, 4) : configured;
      }
   }

   private static void renderSceneLighting(
      RenderLevelStageEvent event, Camera camera, List<VfxLightingRegistry.Light> lights, FullfudClientConfig.Client config
   ) {
      renderSceneLighting(new Matrix4f(event.getProjectionMatrix()), new Matrix4f(event.getPoseStack().last().pose()), camera, lights, config);
   }

   private static void renderSceneLighting(
      Matrix4f projection, Matrix4f view, Camera camera, List<VfxLightingRegistry.Light> lights, FullfudClientConfig.Client config
   ) {
      if ((Boolean)config.vfxCustomLightingEnabled.get() && sceneLightingShader != null && !lights.isEmpty()) {
         Minecraft minecraft = Minecraft.getInstance();
         int depthTexture = minecraft.getMainRenderTarget().getDepthTextureId();
         if (depthTexture > 0) {
            Matrix4f inverseProjection = new Matrix4f(projection).invert();
            Matrix4f inverseView = new Matrix4f(view).invert();
            if (inverseProjection.isFinite() && inverseView.isFinite()) {
               RenderTarget mainTarget = minecraft.getMainRenderTarget();
               boolean scissorWasEnabled = GL11.glIsEnabled(3089);
               boolean depthWasEnabled = GL11.glIsEnabled(2929);
               boolean cullWasEnabled = GL11.glIsEnabled(2884);
               boolean blendWasEnabled = GL11.glIsEnabled(3042);
               boolean depthWasWritable = GL11.glGetBoolean(2930);
               ShaderInstance previousShader = RenderSystem.getShader();

               try {
                  GlStateManager._disableScissorTest();
                  RenderSystem.depthMask(true);
                  RenderSystem.colorMask(true, true, true, true);
                  ensureSceneTarget(minecraft);
                  if (sceneTarget == null || !SceneFrameCapture.copy(mainTarget, sceneTarget)) {
                     if (!loggedRenderFailure) {
                        loggedRenderFailure = true;
                        ModLog.warn("[FULLFUD] VFX frame capture failed; skipped lighting for this frame");
                     }

                     return;
                  }

                  sceneLightingShader.setSampler("DepthSampler", sceneTarget.getDepthTextureId());
                  sceneLightingShader.setSampler("SceneSampler", sceneTarget.getColorTextureId());
                  boolean layers = surfaceDepthTexture > 0 && !Boolean.getBoolean("fullfud.noLayerLight");
                  sceneLightingShader.setSampler("SurfaceSampler", layers ? surfaceDepthTexture : sceneTarget.getDepthTextureId());
                  sceneLightingShader.setSampler("WorldShadowSampler", WorldLightOcclusion.prepare(lights));
                  setFloat(sceneLightingShader, "WorldLightStrength", ((Double)config.vfxExplosionLightingStrength.get()).floatValue());
                  setMatrix(sceneLightingShader, "ProjectionMat", projection);
                  setMatrix(sceneLightingShader, "ViewMat", view);
                  setMatrix(sceneLightingShader, "InvProjectionMat", inverseProjection);
                  setMatrix(sceneLightingShader, "InvViewMat", inverseView);
                  setVector3(sceneLightingShader, "CameraPos", 0.0F, 0.0F, 0.0F);
                  float ambientSetting = ((Double)config.vfxAmbientStrength.get()).floatValue();
                  setFloat(sceneLightingShader, "AmbientStrength", ambientSetting);
                  setFloat(sceneLightingShader, "NightBoost", nightBoost);
                  setFloat(sceneLightingShader, "NightAmount", nightAmount);
                  float ambientFloor = Mth.clamp(0.62F + (ambientSetting - 0.7F) * 0.6F, 0.35F, 1.0F);
                  setFloat(sceneLightingShader, "AmbientFloor", ambientFloor);
                  setFloat2(
                     sceneLightingShader, "TexelSize", 1.0F / Math.max(1.0F, (float)sceneTarget.width), 1.0F / Math.max(1.0F, (float)sceneTarget.height)
                  );
                  setFloat(sceneLightingShader, "BloomStrength", config.vfxBloomEnabled.get() ? 1.0F : 0.0F);
                  setInt(sceneLightingShader, "LightCount", Math.min(lights.size(), 8));
                  setCameraRelativeLightUniforms(sceneLightingShader, lights, camera.getPosition(), (Boolean)config.vfxShadowsEnabled.get());
                  setFloat(sceneLightingShader, "SceneContribution", sceneContribution(config));
                  mainTarget.bindWrite(true);
                  RenderSystem.viewport(0, 0, mainTarget.width, mainTarget.height);
                  RenderSystem.enableBlend();
                  RenderSystem.blendFuncSeparate(SourceFactor.ONE, DestFactor.ONE_MINUS_SRC_ALPHA, SourceFactor.ZERO, DestFactor.ONE);
                  RenderSystem.disableDepthTest();
                  RenderSystem.depthMask(false);
                  RenderSystem.disableCull();
                  RenderSystem.setShader(() -> sceneLightingShader);
                  drawFullscreenQuad();
               } finally {
                  mainTarget.bindWrite(true);
                  RenderSystem.viewport(0, 0, mainTarget.width, mainTarget.height);
                  if (scissorWasEnabled) {
                     GlStateManager._enableScissorTest();
                  } else {
                     GlStateManager._disableScissorTest();
                  }

                  RenderSystem.depthMask(depthWasWritable);
                  if (depthWasEnabled) {
                     RenderSystem.enableDepthTest();
                  } else {
                     RenderSystem.disableDepthTest();
                  }

                  if (cullWasEnabled) {
                     RenderSystem.enableCull();
                  } else {
                     RenderSystem.disableCull();
                  }

                  if (blendWasEnabled) {
                     RenderSystem.enableBlend();
                  } else {
                     RenderSystem.disableBlend();
                  }

                  RenderSystem.defaultBlendFunc();
                  if (previousShader != null) {
                     RenderSystem.setShader(() -> previousShader);
                  }
               }
            }
         }
      }
   }

   private static void drawFullscreenQuad() {
      BufferBuilder builder = ReusableVfxBuffer.prepare(SCENE_BUFFER);
      builder.begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
      builder.vertex(-1.0, -1.0, 0.0).uv(0.0F, 0.0F).endVertex();
      builder.vertex(-1.0, 1.0, 0.0).uv(0.0F, 1.0F).endVertex();
      builder.vertex(1.0, 1.0, 0.0).uv(1.0F, 1.0F).endVertex();
      builder.vertex(1.0, -1.0, 0.0).uv(1.0F, 0.0F).endVertex();
      BufferUploader.drawWithShader(builder.end());
   }

   private static float sceneContribution(FullfudClientConfig.Client config) {
      return switch ((FullfudClientConfig.VfxLightingMode)config.vfxLightingMode.get()) {
         case CUSTOM_REPLACE -> 1.0F;
         case CUSTOM_PLUS -> 0.72F;
         case CUSTOM_ONLY -> 1.35F;
      };
   }

   private static void renderContactShadows(RenderLevelStageEvent event, Camera camera, List<VfxLightingRegistry.Light> lights) {
      if (shadowShader != null && !lights.isEmpty()) {
         Minecraft minecraft = Minecraft.getInstance();
         Vec3 cameraPosition = camera.getPosition();
         BufferBuilder builder = ReusableVfxBuffer.prepare(SHADOW_BUFFER);
         builder.begin(Mode.QUADS, DefaultVertexFormat.POSITION_COLOR_TEX);
         boolean hasGeometry = false;

         for (VfxLightingRegistry.Light light : lights) {
            if (!(light.shadowStrength <= 0.01F)) {
               int surface = minecraft.level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(light.x), Mth.floor(light.z));
               double heightAboveGround = light.y - surface;
               if (!(heightAboveGround < -1.0) && !(heightAboveGround > 90.0)) {
                  float distanceScale = (float)Math.max(0.25, 1.0 - heightAboveGround / 100.0);
                  float radius = Math.min(18.0F, Math.max(0.8F, light.shadowRadius * distanceScale));
                  int alpha = Mth.clamp((int)(light.shadowStrength * distanceScale * 145.0F), 0, 150);
                  if (alpha > 1) {
                     float y = surface + 0.035F;
                     float x0 = (float)(light.x - radius - cameraPosition.x);
                     float x1 = (float)(light.x + radius - cameraPosition.x);
                     float z0 = (float)(light.z - radius - cameraPosition.z);
                     float z1 = (float)(light.z + radius - cameraPosition.z);
                     float wy = (float)(y - cameraPosition.y);
                     appendVertex(builder, event.getPoseStack(), x0, wy, z0, 0.0F, 0.0F, 0, 0, 0, alpha);
                     appendVertex(builder, event.getPoseStack(), x1, wy, z0, 1.0F, 0.0F, 0, 0, 0, alpha);
                     appendVertex(builder, event.getPoseStack(), x1, wy, z1, 1.0F, 1.0F, 0, 0, 0, alpha);
                     appendVertex(builder, event.getPoseStack(), x0, wy, z1, 0.0F, 1.0F, 0, 0, 0, alpha);
                     hasGeometry = true;
                  }
               }
            }
         }

         if (!hasGeometry) {
            ReusableVfxBuffer.finish(builder);
         } else {
            setCommonUniforms(shadowShader, event.getPoseStack());
            RenderSystem.enableBlend();
            RenderSystem.blendFunc(SourceFactor.SRC_ALPHA, DestFactor.ONE_MINUS_SRC_ALPHA);
            RenderSystem.enableDepthTest();
            RenderSystem.depthMask(false);
            RenderSystem.disableCull();
            RenderSystem.setShader(() -> shadowShader);

            try {
               shadowShader.apply();
               BufferUploader.drawWithShader(builder.end());
            } finally {
               ReusableVfxBuffer.finish(builder);
               RenderSystem.depthMask(true);
               RenderSystem.enableCull();
               RenderSystem.defaultBlendFunc();
            }
         }
      }
   }

   private static void renderLightVolumes(RenderLevelStageEvent event, Camera camera, List<VfxLightingRegistry.Light> lights) {
      if (volumeShader != null && !lights.isEmpty()) {
         Minecraft minecraft = Minecraft.getInstance();
         AbstractTexture texture = minecraft.getTextureManager().getTexture(VOLUME_TEXTURE);
         if (texture != null && texture.getId() != 0) {
            Vec3 cameraPosition = camera.getPosition();
            BufferBuilder builder = ReusableVfxBuffer.prepare(VOLUME_BUFFER);
            builder.begin(Mode.QUADS, DefaultVertexFormat.POSITION_COLOR_TEX);
            boolean hasGeometry = false;

            for (VfxLightingRegistry.Light light : lights) {
               if (light.volumetric) {
                  double dx = light.x - cameraPosition.x;
                  double dy = light.y - cameraPosition.y;
                  double dz = light.z - cameraPosition.z;
                  double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
                  if (!(distance > 150.0) && !(distance < 0.1)) {
                     float size = Math.min(64.0F, Math.max(1.0F, light.radius * 0.86F));
                     float alpha = Math.min(0.78F, (0.055F + effectiveLightIntensity(light) * 0.034F) * nightBoost);
                     int red = Mth.clamp((int)(light.red * 45.0F), 0, 255);
                     int green = Mth.clamp((int)(light.green * 45.0F), 0, 255);
                     int blue = Mth.clamp((int)(light.blue * 45.0F), 0, 255);
                     int colorAlpha = Mth.clamp((int)(alpha * 255.0F), 0, 255);
                     event.getPoseStack().pushPose();
                     event.getPoseStack().translate(dx, dy, dz);
                     event.getPoseStack().mulPose(DroneParticleManager.billboardRotationFor(event.getPoseStack().last().pose()));
                     appendVertex(builder, event.getPoseStack(), -size, -size, 0.0F, 0.0F, 0.0F, red, green, blue, colorAlpha);
                     appendVertex(builder, event.getPoseStack(), size, -size, 0.0F, 1.0F, 0.0F, red, green, blue, colorAlpha);
                     appendVertex(builder, event.getPoseStack(), size, size, 0.0F, 1.0F, 1.0F, red, green, blue, colorAlpha);
                     appendVertex(builder, event.getPoseStack(), -size, size, 0.0F, 0.0F, 1.0F, red, green, blue, colorAlpha);
                     event.getPoseStack().popPose();
                     hasGeometry = true;
                  }
               }
            }

            if (!hasGeometry) {
               ReusableVfxBuffer.finish(builder);
            } else {
               setCommonUniforms(volumeShader, event.getPoseStack());
               setFloat(volumeShader, "Time", elapsedSeconds());
               RenderSystem.setShaderTexture(0, texture.getId());
               volumeShader.setSampler("Sampler0", texture.getId());
               RenderSystem.enableBlend();
               RenderSystem.blendFunc(SourceFactor.SRC_ALPHA, DestFactor.ONE);
               RenderSystem.enableDepthTest();
               RenderSystem.depthMask(false);
               RenderSystem.disableCull();
               RenderSystem.setShader(() -> volumeShader);

               try {
                  volumeShader.apply();
                  BufferUploader.drawWithShader(builder.end());
               } finally {
                  ReusableVfxBuffer.finish(builder);
                  RenderSystem.depthMask(true);
                  RenderSystem.enableCull();
                  RenderSystem.defaultBlendFunc();
               }
            }
         }
      }
   }

   private static void renderEmissive(RenderLevelStageEvent event, Camera camera, FullfudClientConfig.Client config) {
      if (emissiveShader != null && !VfxTrailManager.states().isEmpty()) {
         Vec3 cameraPosition = camera.getPosition();
         float partialTick = event.getPartialTick();
         PoseStack poseStack = event.getPoseStack();
         RenderSystem.enableBlend();
         RenderSystem.blendFunc(SourceFactor.ONE, DestFactor.ONE);
         RenderSystem.depthMask(false);
         RenderSystem.disableCull();
         RenderSystem.setShader(() -> emissiveShader);
         setCommonUniforms(emissiveShader, poseStack);
         setFloat(emissiveShader, "GlowStrength", config.vfxBloomEnabled.get() ? 1.0F : 0.35F);

         try {
            RenderSystem.enableDepthTest();
            drawEmissiveSubPass(0, builder -> {
               boolean any = false;

               for (VfxTrailManager.TrailState state : VfxTrailManager.states()) {
                  any |= appendTrailRibbon(builder, poseStack, state, cameraPosition, partialTick);
               }

               return any;
            });
            drawEmissiveSubPass(2, builder -> {
               boolean any = false;

               for (VfxTrailManager.TrailState state : VfxTrailManager.states()) {
                  any |= appendHotExhaust(builder, poseStack, state, cameraPosition, partialTick);
               }

               return any;
            });
            RenderSystem.enableDepthTest();
            drawEmissiveSubPass(1, builder -> {
               boolean any = false;

               for (VfxTrailManager.TrailState state : VfxTrailManager.states()) {
                  any |= appendGlare(builder, poseStack, state, cameraPosition, partialTick);
               }

               return any;
            });
         } finally {
            RenderSystem.enableDepthTest();
            RenderSystem.depthMask(true);
            RenderSystem.enableCull();
            RenderSystem.defaultBlendFunc();
         }
      }
   }

   private static void drawEmissiveSubPass(int mode, VfxRenderPipeline.GeometryFiller filler) {
      BufferBuilder builder = EMISSIVE_BUFFERS[mode];

      try {
         ReusableVfxBuffer.prepare(builder);
         builder.begin(Mode.QUADS, DefaultVertexFormat.POSITION_COLOR_TEX);
         boolean emitted = filler.fill(builder);
         if (emitted) {
            setFloat(emissiveShader, "Mode", mode);
            BufferUploader.drawWithShader(builder.end());
         } else {
            ReusableVfxBuffer.finish(builder);
         }
      } catch (Throwable var7) {
         if (mode >= 0 && mode < loggedSubPass.length && !loggedSubPass[mode]) {
            loggedSubPass[mode] = true;
            ModLog.warn("[FULLFUD] Emissive VFX sub-pass failed (mode " + mode + ")", var7);
         }
      } finally {
         ReusableVfxBuffer.finish(builder);
      }
   }

   private static boolean appendTrailRibbon(
      BufferBuilder builder, PoseStack poseStack, VfxTrailManager.TrailState state, Vec3 cameraPosition, float partialTick
   ) {
      List<VfxTrailManager.Sample> samples = state.samples();
      if (samples.size() < 2) {
         return false;
      } else {
         long tick = VfxTrailManager.currentTick();
         int newestPreviousTick = samples.size() - 1;

         while (newestPreviousTick >= 0 && samples.get(newestPreviousTick).createdTick >= tick) {
            newestPreviousTick--;
         }

         boolean emitted = false;
         int oldest = newestPreviousTick;

         while (oldest > 0 && VfxTrailManager.ageSeconds(samples.get(oldest), partialTick) < 2.0F) {
            oldest--;
         }

         int stride = Math.max(1, (int)Math.ceil((newestPreviousTick - oldest) / 96.0));
         int toIndex = newestPreviousTick;

         while (toIndex > oldest) {
            int fromIndex = Math.max(oldest, toIndex - stride);
            VfxTrailManager.Sample from = samples.get(fromIndex);
            VfxTrailManager.Sample to = samples.get(toIndex);
            toIndex = fromIndex;
            if (!(from.heat < 0.5F) && !(to.heat < 0.5F)) {
               emitted |= appendRibbonSegment(
                  builder,
                  poseStack,
                  new Vec3(from.x, from.y, from.z),
                  new Vec3(to.x, to.y, to.z),
                  cameraPosition,
                  VfxTrailManager.ageSeconds(from, partialTick),
                  VfxTrailManager.ageSeconds(to, partialTick),
                  state.boosterScale()
               );
            }
         }

         if (state.isBoosterActive() && state.hasHead() && newestPreviousTick >= 0) {
            VfxTrailManager.Sample from = samples.get(newestPreviousTick);
            Vec3 head = state.interpolatedHead(partialTick);
            if (from.heat >= 0.5F && head != null) {
               emitted |= appendRibbonSegment(
                  builder,
                  poseStack,
                  new Vec3(from.x, from.y, from.z),
                  head,
                  cameraPosition,
                  VfxTrailManager.ageSeconds(from, partialTick),
                  0.0F,
                  state.boosterScale()
               );
            }
         }

         return emitted;
      }
   }

   private static boolean appendRibbonSegment(
      BufferBuilder builder,
      PoseStack poseStack,
      Vec3 fromWorld,
      Vec3 toWorld,
      Vec3 cameraPosition,
      float fromAgeSeconds,
      float toAgeSeconds,
      float exhaustScale
   ) {
      Vec3 from = fromWorld.subtract(cameraPosition);
      Vec3 to = toWorld.subtract(cameraPosition);
      Vec3 axis = to.subtract(from);
      double lengthSq = axis.lengthSqr();
      if (!(lengthSq < 0.01) && !(lengthSq > 1024.0) && !(Math.min(from.lengthSqr(), to.lengthSqr()) > 1.6777216E7)) {
         Vec3 side = axis.cross(from.add(to).scale(-0.5));
         if (side.lengthSqr() < 1.0E-6) {
            side = axis.cross(Math.abs(axis.normalize().y) < 0.9 ? new Vec3(0.0, 1.0, 0.0) : new Vec3(1.0, 0.0, 0.0));
         }

         side = side.normalize().scale(0.22 * exhaustScale);
         float fromFade = Mth.clamp(1.0F - fromAgeSeconds / 2.0F, 0.0F, 1.0F);
         float toFade = Mth.clamp(1.0F - toAgeSeconds / 2.0F, 0.0F, 1.0F);
         float fromHot = Mth.clamp(1.0F - fromAgeSeconds / 1.2F, 0.0F, 1.0F);
         float toHot = Mth.clamp(1.0F - toAgeSeconds / 1.2F, 0.0F, 1.0F);
         float fromGlow = fromFade * fromFade * (3.0F - 2.0F * fromFade) * 0.72F;
         float toGlow = toFade * toFade * (3.0F - 2.0F * toFade) * 0.72F;
         Vec3 a = from.subtract(side);
         Vec3 b = to.subtract(side);
         Vec3 c = to.add(side);
         Vec3 d = from.add(side);
         appendEmissiveVertex(builder, poseStack, (float)a.x, (float)a.y, (float)a.z, 0.0F, 0.0F, fromHot, fromGlow);
         appendEmissiveVertex(builder, poseStack, (float)b.x, (float)b.y, (float)b.z, 1.0F, 0.0F, toHot, toGlow);
         appendEmissiveVertex(builder, poseStack, (float)c.x, (float)c.y, (float)c.z, 1.0F, 1.0F, toHot, toGlow);
         appendEmissiveVertex(builder, poseStack, (float)d.x, (float)d.y, (float)d.z, 0.0F, 1.0F, fromHot, fromGlow);
         return true;
      } else {
         return false;
      }
   }

   private static boolean appendHotExhaust(BufferBuilder builder, PoseStack poseStack, VfxTrailManager.TrailState state, Vec3 cameraPosition, float partialTick) {
      if (state.hasHead() && !(state.interpolatedForward(partialTick).lengthSqr() < 1.0E-6)) {
         Vec3 head = state.interpolatedHead(partialTick);
         if (head != null && !(head.distanceToSqr(cameraPosition) > 1.6777216E7)) {
            Vec3 backward = state.interpolatedForward(partialTick).scale(-1.0);
            Vec3 toCamera = cameraPosition.subtract(head);
            Vec3 side = backward.cross(toCamera);
            if (side.lengthSqr() < 1.0E-6) {
               side = backward.cross(Math.abs(backward.y) < 0.9 ? new Vec3(0.0, 1.0, 0.0) : new Vec3(1.0, 0.0, 0.0));
            }

            side = side.normalize();
            Vec3 up = backward.cross(side).normalize();
            float boosterBlend = state.boosterBlend();
            Vec3 start = head.subtract(cameraPosition);
            Vec3 end = start.add(backward.scale((2.7 + 5.3 * boosterBlend) * state.exhaustScale()));
            double halfWidth = (0.3 + 0.44 * boosterBlend) * state.exhaustScale();
            float alpha = 0.3F + 0.54F * boosterBlend;
            Matrix4f pose = poseStack.last().pose();
            appendJetQuad(builder, pose, start, end, side.scale(halfWidth), alpha);
            appendJetQuad(builder, pose, start, end, up.scale(halfWidth * 0.72), alpha * 0.5714F);
            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private static void appendJetQuad(BufferBuilder builder, Matrix4f pose, Vec3 start, Vec3 end, Vec3 width, float alpha) {
      appendHotExhaustVertex(builder, pose, start.subtract(width), 0.0F, 0.0F, alpha);
      appendHotExhaustVertex(builder, pose, end.subtract(width), 1.0F, 0.0F, alpha);
      appendHotExhaustVertex(builder, pose, end.add(width), 1.0F, 1.0F, alpha);
      appendHotExhaustVertex(builder, pose, start.add(width), 0.0F, 1.0F, alpha);
   }

   private static void appendHotExhaustVertex(BufferBuilder builder, Matrix4f pose, Vec3 position, float u, float v, float alpha) {
      builder.vertex(pose, (float)position.x, (float)position.y, (float)position.z)
         .color(1.0F, 0.75F, 0.45F, alpha)
         .uv(u, v)
         .endVertex();
   }

   private static boolean appendGlare(BufferBuilder builder, PoseStack poseStack, VfxTrailManager.TrailState state, Vec3 cameraPosition, float partialTick) {
      if (!state.hasHead()) {
         return false;
      } else {
         Vec3 head = state.interpolatedHead(partialTick);
         if (head != null && !(head.distanceToSqr(cameraPosition) > 1.6777216E7)) {
            Vec3 toCamera = cameraPosition.subtract(head);
            double dist = toCamera.length();
            float distanceFade = dist > 3840.0 ? (float)Math.max(0.0, 1.0 - (dist - 3840.0) / 256.0) : 1.0F;
            float boosterBlend = state.boosterBlend();
            float alpha = NozzleFlareProfile.alphaFor((float)dist, distanceFade, boosterBlend);
            if (alpha <= 0.004F) {
               return false;
            } else if (!claimFlame(state.id())) {
               return false;
            } else {
               float glareSize = NozzleFlareProfile.sizeForDistance((float)dist, boosterBlend) * state.exhaustScale();
               float cameraOffset = NozzleFlareProfile.cameraOffset(glareSize);
               Vec3 facing = toCamera.lengthSqr() > 1.0E-6 ? toCamera.scale(1.0 / dist) : Vec3.ZERO;
               Vec3 position = head.add(facing.scale(cameraOffset)).subtract(cameraPosition);
               poseStack.pushPose();
               poseStack.translate(position.x, position.y, position.z);
               poseStack.mulPose(DroneParticleManager.billboardRotationFor(poseStack.last().pose()));
               appendGlareQuad(
                  builder,
                  poseStack.last().pose(),
                  glareSize,
                  NozzleFlareProfile.greenFor(boosterBlend),
                  NozzleFlareProfile.blueFor(boosterBlend),
                  alpha
               );
               poseStack.popPose();
               return true;
            }
         } else {
            return false;
         }
      }
   }

   private static void appendGlareQuad(BufferBuilder builder, Matrix4f pose, float size, float green, float blue, float alpha) {
      builder.vertex(pose, -size, -size, 0.0F).color(1.0F, green, blue, alpha).uv(0.0F, 0.0F).endVertex();
      builder.vertex(pose, size, -size, 0.0F).color(1.0F, green, blue, alpha).uv(1.0F, 0.0F).endVertex();
      builder.vertex(pose, size, size, 0.0F).color(1.0F, green, blue, alpha).uv(1.0F, 1.0F).endVertex();
      builder.vertex(pose, -size, size, 0.0F).color(1.0F, green, blue, alpha).uv(0.0F, 1.0F).endVertex();
   }

   public static boolean isEmissiveReady() {
      return emissiveShader != null;
   }

   public static boolean isEmissiveFlareOwner() {
      try {
         return emissiveShader != null && (Boolean)FullfudClientConfig.CLIENT.vfxEnabled.get() && !isShaderPackActive() && !isRendererReplaced();
      } catch (Throwable var1) {
         return false;
      }
   }

   public static void beginFlameFrame() {
      flareClaimsThisFrame.clear();
      SHADERPACK_FLARES.clear();
   }

   public static boolean claimFlame(UUID rocketId) {
      return rocketId != null && flareClaimsThisFrame.add(rocketId);
   }

   private static void queueLaunchFlashes(RenderLevelStageEvent event, Camera camera) {
      Matrix4f view = event.getPoseStack().last().pose();
      Vec3 cameraPosition = camera.getPosition();

      for (VfxRenderPipeline.LaunchFlash flash : LAUNCH_FLASHES) {
         Vec3 relative = flash.position.subtract(cameraPosition);
         Vector3f viewPosition = view.transformPosition((float)relative.x, (float)relative.y, (float)relative.z, new Vector3f());
         float distance = (float)relative.length();
         float fade = 1.0F - flash.age / 10.0F;
         queueShaderpackFlare(
            new Vec3(viewPosition.x, viewPosition.y, viewPosition.z),
            event.getProjectionMatrix(),
            flash.position,
            NozzleFlareProfile.sizeForDistance(distance, 1.0F) * 1.2F,
            0.72F,
            0.35F,
            0.9F * fade * fade
         );
      }
   }

   private static void queueShaderpackFlare(Vec3 viewPosition, Matrix4f projection, Vec3 worldPosition, float size, float green, float blue, float alpha) {
      if (viewPosition != null
         && projection != null
         && worldPosition != null
         && Double.isFinite(viewPosition.x)
         && Double.isFinite(viewPosition.y)
         && Double.isFinite(viewPosition.z)
         && !(alpha <= 0.004F)
         && !(viewPosition.z >= -0.05)
         && SHADERPACK_FLARES.size() < 64) {
         Vector4f clip = projection.transform(
            new Vector4f((float)viewPosition.x, (float)viewPosition.y, (float)viewPosition.z, 1.0F), new Vector4f()
         );
         if (Float.isFinite(clip.w) && !(clip.w <= 0.05F)) {
            float x = clip.x / clip.w;
            float y = clip.y / clip.w;
            float depth = (float)(-viewPosition.z);
            float radiusX = Math.min(1.0F, size * Math.abs(projection.m00()) / depth);
            float radiusY = Math.min(1.0F, size * Math.abs(projection.m11()) / depth);
            if (Float.isFinite(x)
               && Float.isFinite(y)
               && Float.isFinite(radiusX)
               && Float.isFinite(radiusY)
               && !(radiusX < 1.0E-5F)
               && !(radiusY < 1.0E-5F)
               && !(Math.abs(x) > 1.0F + radiusX)
               && !(Math.abs(y) > 1.0F + radiusY)) {
               SHADERPACK_FLARES.add(new VfxRenderPipeline.ShaderpackFlare(x, y, radiusX, radiusY, green, blue, alpha, worldPosition));
            }
         }
      }
   }

   private static boolean isFlareOccluded(Minecraft minecraft, Camera camera, Vec3 target) {
      if (minecraft.level != null && minecraft.getCameraEntity() != null) {
         Vec3 eye = camera.getPosition();
         Vec3 ray = target.subtract(eye);
         Vec3 rayEnd = ray.lengthSqr() > 262144.0 ? eye.add(ray.normalize().scale(512.0)) : target;
         BlockHitResult hit = minecraft.level.clip(new ClipContext(eye, rayEnd, Block.COLLIDER, Fluid.NONE, minecraft.getCameraEntity()));
         return hit.getType() != Type.MISS && hit.getLocation().distanceToSqr(eye) + 2.25 < rayEnd.distanceToSqr(eye);
      } else {
         return false;
      }
   }

   private static void onRenderGui(Post event) {
      renderShaderpackFlareOverlay();
   }

   private static void onRenderGuiPre(Pre event) {
      BlastFlashRenderer.render(event.getPartialTick());
      ConcussionScreen.render(event.getGuiGraphics(), event.getPartialTick());
   }

   private static void renderResolvedBlastLighting(float partialTick) {
      Minecraft minecraft = Minecraft.getInstance();
      FullfudClientConfig.Client config = FullfudClientConfig.CLIENT;
      if (minecraft != null && minecraft.level != null && (Boolean)config.vfxEnabled.get() && !isShaderShadowPass()) {
         if (blastFrameReady && isShaderPackActive()) {
            VfxLightingRegistry.prepareDetonations(partialTick);
            List<VfxLightingRegistry.Light> flashes = VfxLightingRegistry.snapshotWorldExplosions(
               minecraft.gameRenderer.getMainCamera().getPosition(), resolveLightBudget(config, minecraft)
            );
            if (!flashes.isEmpty()) {
               try {
                  renderSceneLighting(blastProjection, blastView, minecraft.gameRenderer.getMainCamera(), flashes, config);
               } catch (Throwable var5) {
                  discardSharedBuffer();
                  if (!loggedRenderFailure) {
                     loggedRenderFailure = true;
                     ModLog.warn("[FULLFUD] Resolved blast lighting failed", var5);
                  }
               }
            }
         }

         // AFTER_LEVEL has more consumers. Keep this frame's view for particle rendering
         // even when the lighting handler ran first. AFTER_SKY / clear() invalidate it.
      }
   }

   private static void renderShaderpackFlareOverlay() {
      if (!SHADERPACK_FLARES.isEmpty() && emissiveShader != null && isShaderPackActive()) {
         Minecraft minecraft = Minecraft.getInstance();
         if (minecraft != null && minecraft.level != null) {
            Camera camera = minecraft.gameRenderer.getMainCamera();
            ShaderInstance previousShader = RenderSystem.getShader();
            boolean depthWasEnabled = GL11.glIsEnabled(2929);
            boolean cullWasEnabled = GL11.glIsEnabled(2884);
            boolean blendWasEnabled = GL11.glIsEnabled(3042);
            boolean depthWasWritable = GL11.glGetBoolean(2930);
            BufferBuilder builder = ReusableVfxBuffer.prepare(OVERLAY_BUFFER);
            boolean changedState = false;

            try {
               builder.begin(Mode.QUADS, DefaultVertexFormat.POSITION_COLOR_TEX);
               int emitted = 0;

               for (VfxRenderPipeline.ShaderpackFlare flare : SHADERPACK_FLARES) {
                  if (!isFlareOccluded(minecraft, camera, flare.worldPosition())) {
                     appendGlareQuadNdc(builder, flare);
                     emitted++;
                  }
               }

               if (emitted != 0) {
                  minecraft.getMainRenderTarget().bindWrite(true);
                  changedState = true;
                  RenderSystem.enableBlend();
                  RenderSystem.blendFunc(SourceFactor.ONE, DestFactor.ONE);
                  RenderSystem.disableDepthTest();
                  RenderSystem.depthMask(false);
                  RenderSystem.disableCull();
                  RenderSystem.setShader(() -> emissiveShader);
                  if (emissiveShader.MODEL_VIEW_MATRIX != null) {
                     emissiveShader.MODEL_VIEW_MATRIX.set(IDENTITY_VIEW);
                  }

                  if (emissiveShader.PROJECTION_MATRIX != null) {
                     emissiveShader.PROJECTION_MATRIX.set(IDENTITY_VIEW);
                  }

                  setFloat(emissiveShader, "Time", elapsedSeconds());
                  setFloat(emissiveShader, "Mode", 1.0F);
                  setFloat(emissiveShader, "GlowStrength", FullfudClientConfig.CLIENT.vfxBloomEnabled.get() ? 1.0F : 0.35F);
                  setFloat(emissiveShader, "FogStart", 0.0F);
                  setFloat(emissiveShader, "FogEnd", 0.0F);
                  emissiveShader.apply();

                  try {
                     BufferUploader.draw(builder.end());
                     return;
                  } finally {
                     emissiveShader.clear();
                  }
               }
            } catch (Throwable var21) {
               if (!loggedFallbackFailure) {
                  loggedFallbackFailure = true;
                  ModLog.warn("[FULLFUD] Shader-pack flare overlay failed", var21);
               }

               return;
            } finally {
               SHADERPACK_FLARES.clear();
               ReusableVfxBuffer.finish(builder);
               if (changedState) {
                  RenderSystem.depthMask(depthWasWritable);
                  if (cullWasEnabled) {
                     RenderSystem.enableCull();
                  } else {
                     RenderSystem.disableCull();
                  }

                  RenderSystem.defaultBlendFunc();
                  if (blendWasEnabled) {
                     RenderSystem.enableBlend();
                  } else {
                     RenderSystem.disableBlend();
                  }

                  if (depthWasEnabled) {
                     RenderSystem.enableDepthTest();
                  } else {
                     RenderSystem.disableDepthTest();
                  }

                  if (previousShader != null) {
                     RenderSystem.setShader(() -> previousShader);
                  }
               }
            }
         } else {
            SHADERPACK_FLARES.clear();
         }
      } else {
         SHADERPACK_FLARES.clear();
      }
   }

   private static void appendGlareQuadNdc(BufferBuilder builder, VfxRenderPipeline.ShaderpackFlare flare) {
      float x = flare.x();
      float y = flare.y();
      float rx = flare.radiusX();
      float ry = flare.radiusY();
      builder.vertex(x - rx, y - ry, 0.0).color(1.0F, flare.green(), flare.blue(), flare.alpha()).uv(0.0F, 0.0F).endVertex();
      builder.vertex(x + rx, y - ry, 0.0).color(1.0F, flare.green(), flare.blue(), flare.alpha()).uv(1.0F, 0.0F).endVertex();
      builder.vertex(x + rx, y + ry, 0.0).color(1.0F, flare.green(), flare.blue(), flare.alpha()).uv(1.0F, 1.0F).endVertex();
      builder.vertex(x - rx, y + ry, 0.0).color(1.0F, flare.green(), flare.blue(), flare.alpha()).uv(0.0F, 1.0F).endVertex();
   }

   public static void renderNozzleFlareFallback(PoseStack entityPose, Vec3 localNozzle, Vec3 worldPosition, boolean booster, float glowStrength) {
      renderNozzleFlareFallback(entityPose, localNozzle, worldPosition, booster, glowStrength, 1.0F);
   }

   public static void renderNozzleFlareFallback(
      PoseStack entityPose, Vec3 localNozzle, Vec3 worldPosition, boolean booster, float glowStrength, float exhaustScale
   ) {
      if (emissiveShader != null && entityPose != null && localNozzle != null) {
         Minecraft minecraft = Minecraft.getInstance();
         if (minecraft != null && minecraft.level != null) {
            Camera camera = minecraft.gameRenderer.getMainCamera();
            if (camera != null) {
               Matrix4f pose = entityPose.last().pose();
               Vector3f nozzle = pose.transformPosition((float)localNozzle.x, (float)localNozzle.y, (float)localNozzle.z, new Vector3f());
               Vec3 nozzleView = new Vec3(nozzle.x, nozzle.y, nozzle.z);
               Vec3 toCamera = nozzleView.scale(-1.0);
               double dist = toCamera.length();
               float boosterBlend = booster ? 1.0F : 0.0F;
               float alpha = NozzleFlareProfile.alphaFor((float)dist, 1.0F, boosterBlend);
               if (!(alpha <= 0.004F)) {
                  float size = NozzleFlareProfile.sizeForDistance((float)dist, boosterBlend) * exhaustScale;
                  Vec3 flareCenter = toCamera.lengthSqr() > 1.0E-6
                     ? nozzleView.add(toCamera.normalize().scale(NozzleFlareProfile.cameraOffset(size)))
                     : nozzleView;
                  if (isShaderPackActive()) {
                     queueShaderpackFlare(
                        flareCenter,
                        RenderSystem.getProjectionMatrix(),
                        worldPosition,
                        size,
                        NozzleFlareProfile.greenFor(boosterBlend),
                        NozzleFlareProfile.blueFor(boosterBlend),
                        alpha
                     );
                  } else {
                     Vector3f right = new Vector3f(1.0F, 0.0F, 0.0F);
                     Vector3f up = new Vector3f(0.0F, 1.0F, 0.0F);
                     float green = NozzleFlareProfile.greenFor(boosterBlend);
                     float blue = NozzleFlareProfile.blueFor(boosterBlend);
                     BufferBuilder builder = ReusableVfxBuffer.prepare(FLARE_BUFFER);

                     try {
                        builder.begin(Mode.QUADS, DefaultVertexFormat.POSITION_COLOR_TEX);
                        appendGlareQuadWorld(builder, IDENTITY_VIEW, flareCenter, right, up, size, green, blue, alpha);
                        RenderSystem.enableBlend();
                        RenderSystem.blendFunc(SourceFactor.ONE, DestFactor.ONE);
                        RenderSystem.enableDepthTest();
                        RenderSystem.depthMask(false);
                        RenderSystem.disableCull();
                        RenderSystem.setShader(() -> emissiveShader);
                        if (emissiveShader.MODEL_VIEW_MATRIX != null) {
                           emissiveShader.MODEL_VIEW_MATRIX.set(IDENTITY_VIEW);
                        }

                        if (emissiveShader.PROJECTION_MATRIX != null) {
                           emissiveShader.PROJECTION_MATRIX.set(RenderSystem.getProjectionMatrix());
                        }

                        setFloat(emissiveShader, "Time", elapsedSeconds());
                        setFloat(emissiveShader, "Mode", 1.0F);
                        setFloat(emissiveShader, "GlowStrength", Mth.clamp(glowStrength, 0.0F, 1.0F));
                        setFloat(emissiveShader, "FogStart", RenderSystem.getShaderFogStart());
                        setFloat(emissiveShader, "FogEnd", RenderSystem.getShaderFogEnd());
                        BufferUploader.drawWithShader(builder.end());
                     } catch (Throwable var27) {
                        if (!loggedFallbackFailure) {
                           loggedFallbackFailure = true;
                           ModLog.warn("[FULLFUD] Procedural nozzle flare fallback failed", var27);
                        }
                     } finally {
                        ReusableVfxBuffer.finish(builder);
                        RenderSystem.depthMask(true);
                        RenderSystem.enableCull();
                        RenderSystem.defaultBlendFunc();
                     }
                  }
               }
            }
         }
      }
   }

   private static void appendGlareQuadWorld(
      BufferBuilder builder, Matrix4f pose, Vec3 centre, Vector3f right, Vector3f up, float size, float green, float blue, float alpha
   ) {
      appendGlareWorldVertex(builder, pose, centre, right, up, -1.0F, -1.0F, size, green, blue, alpha);
      appendGlareWorldVertex(builder, pose, centre, right, up, 1.0F, -1.0F, size, green, blue, alpha);
      appendGlareWorldVertex(builder, pose, centre, right, up, 1.0F, 1.0F, size, green, blue, alpha);
      appendGlareWorldVertex(builder, pose, centre, right, up, -1.0F, 1.0F, size, green, blue, alpha);
   }

   private static void appendGlareWorldVertex(
      BufferBuilder builder,
      Matrix4f pose,
      Vec3 centre,
      Vector3f right,
      Vector3f up,
      float cornerX,
      float cornerY,
      float size,
      float green,
      float blue,
      float alpha
   ) {
      float offsetX = cornerX * size;
      float offsetY = cornerY * size;
      builder.vertex(
            pose,
            (float)(centre.x + right.x * offsetX + up.x * offsetY),
            (float)(centre.y + right.y * offsetX + up.y * offsetY),
            (float)(centre.z + right.z * offsetX + up.z * offsetY)
         )
         .color(1.0F, green, blue, alpha)
         .uv(cornerX * 0.5F + 0.5F, cornerY * 0.5F + 0.5F)
         .endVertex();
   }

   private static float fractionAlong(VfxTrailManager.Sample sample, Vec3 from, Vec3 to) {
      double dx = to.x - from.x;
      double dy = to.y - from.y;
      double dz = to.z - from.z;
      double lengthSq = dx * dx + dy * dy + dz * dz;
      return lengthSq < 1.0E-8
         ? 0.0F
         : (float)(((sample.x - from.x) * dx + (sample.y - from.y) * dy + (sample.z - from.z) * dz) / lengthSq);
   }

   private static void appendEmissiveVertex(BufferBuilder builder, PoseStack poseStack, float x, float y, float z, float u, float v, float hot, float glow) {
      float green = 0.42F + 0.44F * hot;
      float blue = 0.12F + 0.54F * hot;
      builder.vertex(poseStack.last().pose(), x, y, z).color(1.0F, green, blue, Mth.clamp(glow, 0.0F, 1.0F)).uv(u, v).endVertex();
   }

   private static void appendVertex(
      BufferBuilder builder, PoseStack poseStack, float x, float y, float z, float u, float v, int red, int green, int blue, int alpha
   ) {
      builder.vertex(poseStack.last().pose(), x, y, z).color(red, green, blue, alpha).uv(u, v).endVertex();
   }

   private static void setCommonUniforms(ShaderInstance shader, PoseStack poseStack) {
      if (shader != null) {
         if (shader.MODEL_VIEW_MATRIX != null) {
            shader.MODEL_VIEW_MATRIX.set(IDENTITY_VIEW);
         }

         if (shader.PROJECTION_MATRIX != null) {
            shader.PROJECTION_MATRIX.set(RenderSystem.getProjectionMatrix());
         }

         if (shader.INVERSE_VIEW_ROTATION_MATRIX != null) {
            shader.INVERSE_VIEW_ROTATION_MATRIX.set(RenderSystem.getInverseViewRotationMatrix());
         }

         setFloat(shader, "Time", elapsedSeconds());
         setFloat(shader, "FogStart", RenderSystem.getShaderFogStart());
         setFloat(shader, "FogEnd", RenderSystem.getShaderFogEnd());
         float[] fog = RenderSystem.getShaderFogColor();
         if (fog != null && fog.length >= 4) {
            setVector4(shader, "FogColor", fog[0], fog[1], fog[2], fog[3]);
         }
      }
   }

   private static void setWorldLightUniforms(ShaderInstance shader, List<VfxLightingRegistry.Light> lights) {
      for (int i = 0; i < 8; i++) {
         String suffix = Integer.toString(i);
         if (i < lights.size()) {
            VfxLightingRegistry.Light light = lights.get(i);
            setVector3(shader, "LightPos" + suffix, (float)light.x, (float)light.y, (float)light.z);
            setVector3(shader, "LightColor" + suffix, light.red, light.green, light.blue);
            setFloat(shader, "LightRadius" + suffix, light.radius);
            setFloat(shader, "LightIntensity" + suffix, effectiveLightIntensity(light));
            setFloat(shader, "LightShadow" + suffix, light.shadowStrength);
         } else {
            setVector3(shader, "LightPos" + suffix, 0.0F, 0.0F, 0.0F);
            setVector3(shader, "LightColor" + suffix, 0.0F, 0.0F, 0.0F);
            setFloat(shader, "LightRadius" + suffix, 1.0F);
            setFloat(shader, "LightIntensity" + suffix, 0.0F);
            setFloat(shader, "LightShadow" + suffix, 0.0F);
         }
      }
   }

   private static void setCameraRelativeLightUniforms(ShaderInstance shader, List<VfxLightingRegistry.Light> lights, Vec3 camera, boolean shadowsEnabled) {
      for (int i = 0; i < 8; i++) {
         String suffix = Integer.toString(i);
         if (i < lights.size()) {
            VfxLightingRegistry.Light light = lights.get(i);
            setVector3(shader, "LightPos" + suffix, (float)(light.x - camera.x), (float)(light.y - camera.y), (float)(light.z - camera.z));
            setVector3(shader, "LightColor" + suffix, light.red, light.green, light.blue);
            setFloat(shader, "LightRadius" + suffix, light.radius);
            setFloat(shader, "LightIntensity" + suffix, effectiveLightIntensity(light));
            setFloat(shader, "LightShadow" + suffix, shadowsEnabled ? light.shadowStrength : 0.0F);
            setVector3(shader, "LightWorld" + suffix, light.worldSpace ? 1.0F : 0.0F, light.emitterRadius, WorldLightOcclusion.slot(light.worldShadowId));
         } else {
            setVector3(shader, "LightPos" + suffix, 0.0F, 0.0F, 0.0F);
            setVector3(shader, "LightColor" + suffix, 0.0F, 0.0F, 0.0F);
            setFloat(shader, "LightRadius" + suffix, 1.0F);
            setFloat(shader, "LightIntensity" + suffix, 0.0F);
            setFloat(shader, "LightShadow" + suffix, 0.0F);
            setVector3(shader, "LightWorld" + suffix, 0.0F, 0.0F, -1.0F);
         }
      }
   }

   private static void setMatrix(ShaderInstance shader, String name, Matrix4f matrix) {
      if (shader != null && matrix != null) {
         Uniform uniform = shader.getUniform(name);
         if (uniform != null) {
            uniform.set(matrix);
         }
      }
   }

   private static void setFloat2(ShaderInstance shader, String name, float x, float y) {
      if (shader != null) {
         Uniform uniform = shader.getUniform(name);
         if (uniform != null) {
            uniform.set(x, y);
         }
      }
   }

   private static void setVector3(ShaderInstance shader, String name, float x, float y, float z) {
      if (shader != null) {
         Uniform uniform = shader.getUniform(name);
         if (uniform != null) {
            uniform.set(x, y, z);
         }
      }
   }

   private static void setVector4(ShaderInstance shader, String name, float x, float y, float z, float w) {
      if (shader != null) {
         Uniform uniform = shader.getUniform(name);
         if (uniform != null) {
            uniform.set(x, y, z, w);
         }
      }
   }

   private static void setFloat(ShaderInstance shader, String name, float value) {
      if (shader != null) {
         Uniform uniform = shader.getUniform(name);
         if (uniform != null) {
            uniform.set(value);
         }
      }
   }

   private static void setInt(ShaderInstance shader, String name, int value) {
      if (shader != null) {
         Uniform uniform = shader.getUniform(name);
         if (uniform != null) {
            uniform.set(value);
         }
      }
   }

   private static float effectiveLightIntensity(VfxLightingRegistry.Light light) {
      return VfxLightingRegistry.effectiveLightIntensity(light);
   }

   private static float elapsedSeconds() {
      return (float)(System.nanoTime() - startNanos) * 1.0E-9F;
   }

   @FunctionalInterface
   private interface GeometryFiller {
      boolean fill(BufferBuilder var1);
   }

   private static final class LaunchFlash {
      private final Vec3 position;
      private int age;

      private LaunchFlash(Vec3 position) {
         this.position = position;
      }
   }

   private record ShaderpackFlare(float x, float y, float radiusX, float radiusY, float green, float blue, float alpha, Vec3 worldPosition) {
   }
}
