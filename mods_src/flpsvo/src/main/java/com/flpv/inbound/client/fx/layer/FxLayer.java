package com.flpv.inbound.client.fx.layer;

import com.flpv.inbound.Inbound;
import com.flpv.inbound.client.far.FarBlasts;
import com.flpv.inbound.client.far.FarRenderer;
import com.flpv.inbound.client.far.FarView;
import com.flpv.inbound.client.far.Sight;
import com.flpv.inbound.client.far.SmokeVisibility;
import com.flpv.inbound.client.fx.Exhaust;
import com.flpv.inbound.client.fx.FireSmoke;
import com.flpv.inbound.client.fx.particle.FxPool;
import com.flpv.inbound.client.fx.smoke.SmokeFrame;
import com.flpv.inbound.client.fx.smoke.SmokeGrid;
import com.flpv.inbound.client.nuclear.ClientNuclear;
import com.flpv.inbound.client.nuclear.NukeHeat;
import com.flpv.inbound.client.nuclear.NukePall;
import com.flpv.inbound.client.nuclear.NukeWater;
import com.flpv.inbound.client.render.FarDraw;
import com.flpv.inbound.client.render.LodDepth;
import com.flpv.inbound.client.render.PlumeRenderer;
import com.mojang.blaze3d.platform.GlStateManager.DestFactor;
import com.mojang.blaze3d.platform.GlStateManager.SourceFactor;
import com.mojang.blaze3d.platform.GlStateManager.Viewport;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import java.io.IOException;
import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.lang.management.ThreadMXBean;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.util.Mth;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.CustomizeGuiOverlayEvent.DebugText;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import org.jetbrains.annotations.Nullable;
import org.joml.FrustumIntersection;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

public final class FxLayer {
   private static final Vector3f SKY_MAP = new Vector3f();
   private static final Vector3f SKY_FIX = new Vector3f();
   private static final FxQuads QUADS = new FxQuads();
   private static final FxLights LIGHTS = new FxLights();
   private static final SourceProbes PROBES = new SourceProbes();
   private static final FxFrame.Fog FOG = new FxFrame.Fog();
   private static final Vector4f HAZE = new Vector4f();
   private static final Matrix4f VIEW_PROJECTION = new Matrix4f();
   private static final Matrix4f VIEW = new Matrix4f();
   private static final FrustumIntersection FRUSTUM = new FrustumIntersection();
   @Nullable
   private static ShaderInstance shader;
   private static boolean warmed;
   private static boolean modelsWarm;
   private static long frameNanos;
   private static long frameMax;
   private static long cleanMax;
   private static long cleanCpu;
   private static int frames;
   private static int ticks;
   private static int collected;
   private static int lastQuads;
   private static double lastMean;
   private static double lastMax;
   private static double lastClean;
   private static double lastCleanCpu;
   private static int lastCollected;
   private static final ThreadMXBean THREADS = ManagementFactory.getThreadMXBean();
   private static final GarbageCollectorMXBean[] PAUSES = ManagementFactory.getGarbageCollectorMXBeans()
      .stream()
      .filter(var0 -> !var0.getName().contains("Cycles"))
      .toArray(GarbageCollectorMXBean[]::new);
   private static final GpuTimer GPU = new GpuTimer();
   private static final GpuTimer HEAT = new GpuTimer();
   private static int diagnosedDetonation = Integer.MIN_VALUE;
   private static long diagnosedAt;

   private FxLayer() {
   }

   public static void registerShaders(RegisterShadersEvent var0) {
      try {
         var0.registerShader(new ShaderInstance(var0.getResourceProvider(), Inbound.id("fx"), FxQuads.FORMAT), var0x -> {
            shader = var0x;
            warmed = false;
            modelsWarm = false;
         });
      } catch (IOException var13) {
         shader = null;
         Inbound.LOG.error("Effects layer shader failed to load: no smoke, fire, mushroom cloud or far rendering", var13);
      }

      try {
         var0.registerShader(
            new ShaderInstance(var0.getResourceProvider(), Inbound.id("fx_depth"), DefaultVertexFormat.POSITION), var0x -> SceneDepth.shader = var0x
         );
      } catch (IOException var12) {
         SceneDepth.shader = null;
         Inbound.LOG.error("Scene depth shader failed to load: smoke has no soft edges and is not hidden by Distant Horizons LODs", var12);
      }

      try {
         var0.registerShader(new ShaderInstance(var0.getResourceProvider(), Inbound.id("fx_probe"), SourceProbes.FORMAT), var0x -> SourceProbes.shader = var0x);
      } catch (IOException var11) {
         SourceProbes.shader = null;
         Inbound.LOG.error("Source probe shader failed to load: glare of hidden distant fire is not dimmed", var11);
      }

      try {
         var0.registerShader(
            new ShaderInstance(var0.getResourceProvider(), Inbound.id("fx_water"), DefaultVertexFormat.POSITION), var0x -> WaterDecal.shader = var0x
         );
      } catch (IOException var10) {
         WaterDecal.shader = null;
         Inbound.LOG.error("Water decal shader failed to load: no dark blast ring on water", var10);
      }

      try {
         var0.registerShader(
            new ShaderInstance(var0.getResourceProvider(), Inbound.id("fx_pall"), DefaultVertexFormat.POSITION), var0x -> PallPass.march = var0x
         );
         var0.registerShader(
            new ShaderInstance(var0.getResourceProvider(), Inbound.id("fx_pall_resolve"), DefaultVertexFormat.POSITION), var0x -> PallPass.resolve = var0x
         );
         var0.registerShader(
            new ShaderInstance(var0.getResourceProvider(), Inbound.id("fx_pall_composite"), DefaultVertexFormat.POSITION), var0x -> PallPass.composite = var0x
         );
      } catch (IOException var9) {
         PallPass.composite = null;
         PallPass.resolve = null;
         PallPass.march = null;
         Inbound.LOG.error("Nuclear dust pall shaders failed to load: no dust pall", var9);
      }

      try {
         var0.registerShader(
            new ShaderInstance(var0.getResourceProvider(), Inbound.id("fx_pall_foot"), DefaultVertexFormat.POSITION), var0x -> PallPass.footLighting = var0x
         );
      } catch (IOException var8) {
         PallPass.footLighting = null;
         Inbound.LOG.error("Stem foot lighting shader failed to load: using stem lighting at the foot", var8);
      }

      try {
         var0.registerShader(
            new ShaderInstance(var0.getResourceProvider(), Inbound.id("fx_mush_shadow"), DefaultVertexFormat.POSITION), var0x -> PallPass.shadow = var0x
         );
      } catch (IOException var7) {
         PallPass.shadow = null;
         Inbound.LOG.error("Mushroom shadow shader failed to load: no mushroom shadow on the ground", var7);
      }

      try {
         var0.registerShader(
            new ShaderInstance(var0.getResourceProvider(), Inbound.id("fx_heat"), DefaultVertexFormat.POSITION), var0x -> HeatPass.shader = var0x
         );
      } catch (IOException var6) {
         HeatPass.shader = null;
         Inbound.LOG.error("Heat pass shader failed to load: no light of blasts and fire on the world, no heat shimmer", var6);
      }

      try {
         var0.registerShader(
            new ShaderInstance(var0.getResourceProvider(), Inbound.id("fx_heat_shadow"), DefaultVertexFormat.POSITION), var0x -> HeatPass.shadowShader = var0x
         );
      } catch (IOException var5) {
         HeatPass.shadowShader = null;
         Inbound.LOG.error("Heat pass shadow shader failed to load: fire light on the world without shadows", var5);
      }

      try {
         var0.registerShader(
            new ShaderInstance(var0.getResourceProvider(), Inbound.id("fx_bloom_down"), DefaultVertexFormat.POSITION), var0x -> FxBloom.down = var0x
         );
         var0.registerShader(
            new ShaderInstance(var0.getResourceProvider(), Inbound.id("fx_bloom_up"), DefaultVertexFormat.POSITION), var0x -> FxBloom.up = var0x
         );
         var0.registerShader(
            new ShaderInstance(var0.getResourceProvider(), Inbound.id("fx_bloom_gather"), DefaultVertexFormat.POSITION), var0x -> FxBloom.gather = var0x
         );
         var0.registerShader(new ShaderInstance(var0.getResourceProvider(), Inbound.id("fx_bloom"), DefaultVertexFormat.POSITION), var0x -> FxBloom.out = var0x);
      } catch (IOException var4) {
         FxBloom.out = null;
         FxBloom.gather = null;
         FxBloom.up = null;
         FxBloom.down = null;
         Inbound.LOG.error("Effects bloom shaders failed to load: fire, flashes and rocket flames without bloom", var4);
      }

      try {
         var0.registerShader(
            new ShaderInstance(var0.getResourceProvider(), Inbound.id("fx_half_depth"), DefaultVertexFormat.POSITION), var0x -> HalfPass.depthShader = var0x
         );
         var0.registerShader(
            new ShaderInstance(var0.getResourceProvider(), Inbound.id("fx_half_composite"), DefaultVertexFormat.POSITION), var0x -> HalfPass.composite = var0x
         );
      } catch (IOException var3) {
         HalfPass.composite = null;
         HalfPass.depthShader = null;
         Inbound.LOG.error("Half-resolution smoke shaders failed to load: smoke at full resolution", var3);
      }

      try {
         var0.registerShader(
            new ShaderInstance(var0.getResourceProvider(), Inbound.id("fx_smoke_fill"), DefaultVertexFormat.POSITION), var0x -> SmokePass.fill = var0x
         );
      } catch (IOException var2) {
         SmokePass.fill = null;
         Inbound.LOG.error("Blast smoke grid shader failed to load: blast smoke is drawn as flat puffs", var2);
      }
   }

   public static void tick() {
      if (++ticks >= 20) {
         lastMean = frames > 0 ? frameNanos / 1000000.0 / frames : 0.0;
         lastMax = frameMax / 1000000.0;
         lastClean = cleanMax / 1000000.0;
         lastCleanCpu = cleanCpu / 1000000.0;
         lastCollected = collected;
         PallPass.second();
         GPU.second();
         HEAT.second();
         FxBloom.second();
         LayerTimes.second();
         cleanCpu = 0L;
         cleanMax = 0L;
         frameMax = 0L;
         frameNanos = 0L;
         collected = 0;
         ticks = 0;
         frames = 0;
      }
   }

   public static void warmWhileLoading() {
      if (!modelsWarm && !warmed && shader != null) {
         modelsWarm = true;
         long var0 = System.nanoTime();

         try {
            FarRenderer.warmup();
         } catch (RuntimeException var3) {
            Inbound.LOG.warn("Far models: no warm-up while loading", var3);
         }

         Inbound.LOG.info("Far models: warm-up {} ms", String.format(Locale.ROOT, "%.1f", (System.nanoTime() - var0) / 1000000.0));
      }
   }

   public static void render(RenderLevelStageEvent var0) {
      if (var0.getStage() == Stage.AFTER_ENTITIES) {
         captureFog();
      } else if (var0.getStage() == Stage.AFTER_LEVEL) {
         try {
            draw(var0);
         } finally {
            LodDepth.endFrame();
            PlumeRenderer.endFrame();
         }
      }
   }

   private static void captureFog() {
      FOG.start = RenderSystem.getShaderFogStart();
      FOG.end = RenderSystem.getShaderFogEnd();
      FOG.shape = RenderSystem.getShaderFogShape();
      System.arraycopy(RenderSystem.getShaderFogColor(), 0, FOG.color, 0, 4);
   }

   private static void draw(RenderLevelStageEvent var0) {
      Minecraft var1 = Minecraft.getInstance();
      ClientLevel var2 = var1.level;
      ShaderInstance var3 = shader;
      int var4 = FxAtlas.INSTANCE.id();
      if (var2 != null && var3 != null && var4 >= 0) {
         long var5 = System.nanoTime();
         long var7 = cpuNanos();
         long var9 = pauses();
         FarView var11 = FarRenderer.view(var0, var1, var2);
         HeatPass.Frame var12 = HeatPass.begin(var2, var11.exposure(), var11.pixel());
         double var13 = 3.912 / Sight.range(var2.getRainLevel(var11.partial()), var2.getThunderLevel(var11.partial()));
         FarBlasts.heat(var11.camera(), var11.partial(), var12, var13);
         NukeHeat.heat(var11.camera(), var11.partial(), var12);
         FireSmoke.heat(var11.camera(), var12, var13);
         Exhaust.heat(var11.camera(), SmokeGrid.seconds(var11.partial()), var12, var13);
         var12.eye(FarRenderer.flamesAtEye());
         FarView var15 = var11.exposed(Sight.exposure(var11.ambient(), var12.atEye()));
         var12.exposure = var15.exposure();
         boolean var16 = !warmed;
         if (var16 && !modelsWarm) {
            FarRenderer.warmup();
         }

         FRUSTUM.set(FarDraw.viewProjection(var0, var15.camera(), VIEW_PROJECTION));
         SmokeVisibility.begin(VIEW_PROJECTION);
         QUADS.begin(var15.left(), var15.up());
         QUADS.glowTexel(FxBloom.texel(var15.pixel(), var1.getMainRenderTarget().height));
         WaterDecal.begin(var2, var0.getCamera());
         NukeWater.decals(var15.partial());
         LIGHTS.begin();
         PROBES.begin();
         QUADS.nearestTexels(true);
         FxPool.INSTANCE.collect(new FxFrame(var15, FRUSTUM, FOG), QUADS, var15.partial());
         QUADS.nearestTexels(false);
         SmokeFrame.build(var15.camera(), var15.partial());
         FarRenderer.collect(var15, QUADS, LIGHTS, PROBES);
         FireSmoke.lights(var15, LIGHTS);
         Exhaust.lights(var15, LIGHTS);
         FarRenderer.heat(var12, var13);
         var12.done();
         FarDraw.view(var0, var15.camera(), VIEW);
         boolean var17 = HeatPass.needed(var12, VIEW, var0.getProjectionMatrix());
         HeatPass.solids(var12, var2, var15.camera());
         if (var16) {
            QUADS.seenBy(PROBES.add(var15.forward().x() * 16.0F, var15.forward().y() * 16.0F, var15.forward().z() * 16.0F, 1.0));
            QUADS.quad(16.0F);

            for (int var18 = 0; var18 < 4; var18++) {
               QUADS.vertex(var18 % 2, var18 / 2, -16.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 15728880, 0.0F);
            }

            QUADS.seenBy(0);
         }

         PallPass.Frame var36 = NukePall.frame(var2, var15.camera(), var15.partial(), FRUSTUM);
         var36 = SmokeFrame.frame(var2, var15.camera(), var15.partial(), var36);
         lastQuads = QUADS.size();
         if (QUADS.size() == 0 && var36 == null && !WaterDecal.active() && !var17) {
            PallPass.reset();
         } else {
            boolean var19 = LayerTimes.begin();
            int var20 = FarRenderer.renderModels();
            LayerTimes.mark(LayerTimes.Pass.MODELS);
            int var21 = SceneDepth.update(var0.getProjectionMatrix());
            LayerTimes.mark(LayerTimes.Pass.DEPTH);
            LightTexture var22 = var1.gameRenderer.lightTexture();
            FarDraw.begin(var0, var15.camera());
            int var23 = var19 ? -1 : GPU.begin();

            try {
               if (WaterDecal.active()) {
                  WaterDecal.draw(var0, var15, var21, FOG);
               }

               LayerTimes.mark(LayerTimes.Pass.WATER);
               boolean var24 = var36 != null
                  && var21 >= 0
                  && PallPass.draw(var36, var21, VIEW, var0.getProjectionMatrix(), var15.camera(), FOG.haze(var15.range(), HAZE));
               if (!var24) {
                  PallPass.reset();
               }

               diagnoseNuclear(var36, var21, var24);
               SmokeGrid.drawn(var36 == null || var36.smoke == null || var24 && SmokePass.filled());
               PallPass.Frame var25 = var24 ? var36 : PallPass.empty();
               LayerTimes.mark(LayerTimes.Pass.PALL);
               if (var17 && var21 >= 0) {
                  int var26 = HEAT.begin();
                  HeatPass.draw(var12, var21, VIEW, var0.getProjectionMatrix(), FOG.haze(var15.range(), HAZE), var15.pixel());
                  HEAT.end(var26);
               }

               LayerTimes.mark(LayerTimes.Pass.HEAT);
               int var39 = PROBES.update(var21, var25, var24, VIEW, var0.getProjectionMatrix(), var15.pixel());
               LayerTimes.mark(LayerTimes.Pass.PROBES);
               RenderSystem.setShader(() -> var3);
               RenderSystem.setShaderTexture(0, var4);
               RenderSystem.setShaderTexture(1, var21 >= 0 ? var21 : var4);
               RenderSystem.setShaderTexture(3, var20 > 0 ? var20 : var4);
               RenderSystem.setShaderTexture(4, var39 >= 0 ? var39 : var4);
               RenderSystem.setShaderTexture(6, var24 ? PallPass.frame() : var4);
               int var27 = var24 ? PallPass.fireMap(0) : -1;
               int var28 = var24 ? PallPass.fireMap(1) : -1;
               RenderSystem.setShaderTexture(7, var27 >= 0 ? var27 : var4);
               RenderSystem.setShaderTexture(8, var28 >= 0 ? var28 : var4);
               PallPass.bindFront(var3, var25, var24, var4);
               var22.turnOnLightLayer();
               var3.safeGetUniform("FxFogColor").set(FOG.color[0], FOG.color[1], FOG.color[2], FOG.color[3]);
               var3.safeGetUniform("FxScene").set(var21 >= 0 ? 1.0F : 0.0F);
               var3.safeGetUniform("FxProbes").set(var39 >= 0 ? 1.0F : 0.0F);
               FxAtlas.Sprite var29 = FxAtlas.glow();
               var3.safeGetUniform("FxGlow").set(var29.u0(), var29.v0(), var29.u1(), var29.v1());
               var3.safeGetUniform("FxBalls").set(LIGHTS.balls);
               sun(var3, var2, var15.partial());
               var3.safeGetUniform("FxAmbient").set(var15.skyLight());
               float var30 = Math.max(var15.skyLight(), 0.001F);
               var3.safeGetUniform("FxSkyTint")
                  .set(
                     (float)Math.pow(var15.sky().x() / var30, 2.2),
                     (float)Math.pow(var15.sky().y() / var30, 2.2),
                     (float)Math.pow(var15.sky().z() / var30, 2.2)
                  );
               Vector3f var31 = FarView.fix(var15.sky(), FarView.lightmap(var22, SKY_MAP), SKY_FIX);
               var3.safeGetUniform("FxSkyFix").set(var31.x(), var31.y(), var31.z());
               float[] var32 = FxAtlas.puff6Light();
               var3.safeGetUniform("FxSix").set(0.030303031F, 0.060606062F, 0.125F, 0.015151516F);
               var3.safeGetUniform("FxSixLight").set(var32[0], var32[1], var32[2]);
               var3.safeGetUniform("FxFireball").set(0.25F, 0.030303031F, 0.27272728F, 48.0F);
               var3.safeGetUniform("FxFireFlow").set(0.125F, 0.015151516F, 0.6363636F, 0.0625F);
               var3.safeGetUniform("FxBallLight").set(LIGHTS.light);
               var3.safeGetUniform("PallFire0").set(var27 >= 0 ? var25.fire0.params : PallPass.empty().fire0.params);
               var3.safeGetUniform("PallFire1").set(var28 >= 0 ? var25.fire1.params : PallPass.empty().fire1.params);
               RenderSystem.enableBlend();
               RenderSystem.blendFuncSeparate(SourceFactor.ONE, DestFactor.ONE_MINUS_SRC_ALPHA, SourceFactor.ONE, DestFactor.ONE_MINUS_SRC_ALPHA);
               RenderSystem.depthMask(false);
               RenderSystem.enableDepthTest();
               RenderSystem.disableCull();
               var3.safeGetUniform("FxGlowPass").set(0.0F, 1.0F);
               if (QUADS.prepare()) {
                  HalfPass.draw(QUADS, var3, var21, VIEW_PROJECTION, Viewport.width(), Viewport.height());
               }

               var3.safeGetUniform("FxGlowPass").set(0.0F, 1.0F);
               LayerTimes.mark(LayerTimes.Pass.QUADS);
               if (var19) {
                  LayerTimes.parts(QUADS, var3);
               }

               LayerTimes.mark(LayerTimes.Pass.PROBE);
               FxBloom.draw(QUADS, var3, VIEW_PROJECTION);
               LayerTimes.mark(LayerTimes.Pass.BLOOM);
               GPU.end(var23);
               LayerTimes.end();
            } finally {
               var22.turnOffLightLayer();
               SmokePass.unbind();
               FarDraw.end();
            }

            long var38 = System.nanoTime() - var5;
            if (var16) {
               warmed = true;
               Inbound.LOG.info("Effects layer: warm-up {} ms", String.format(Locale.ROOT, "%.1f", var38 / 1000000.0));
            } else {
               frameNanos += var38;
               frameMax = Math.max(frameMax, var38);
               frames++;
               if (pauses() != var9) {
                  collected++;
               } else if (var38 > cleanMax) {
                  cleanMax = var38;
                  cleanCpu = cpuNanos() - var7;
               }
            }
         }
      }
   }

   private static void diagnoseNuclear(PallPass.Frame var0, int var1, boolean var2) {
      List var3 = ClientNuclear.detonations();
      if (!var3.isEmpty()) {
         ClientNuclear.Active var4 = (ClientNuclear.Active)var3.get(var3.size() - 1);
         long var5 = System.nanoTime();
         if (var4.d.id() != diagnosedDetonation || var5 - diagnosedAt >= 10000000000L) {
            diagnosedDetonation = var4.d.id();
            diagnosedAt = var5;
            Inbound.LOG
               .info(
                  "Nuclear render #{}: age {} s, quads {}, scene texture {}, volume frame {}, mushrooms {}, volume submitted {}, quality {}",
                  new Object[]{
                     var4.d.id(),
                     String.format(Locale.ROOT, "%.1f", var4.seconds(0.0F)),
                     QUADS.size(),
                     var1,
                     var0 != null,
                     var0 == null ? 0 : var0.mushroomCount,
                     var2,
                     var0 == null ? "none" : var0.quality
                  }
               );
         }
      }
   }

   private static void sun(ShaderInstance var0, ClientLevel var1, float var2) {
      float var3 = var1.getTimeOfDay(var2) * (float) (Math.PI * 2);
      float var4 = -Mth.sin(var3);
      float var5 = Mth.cos(var3);
      float var6 = var5 >= 0.0F ? 0.75F : 0.5F;
      if (var5 < 0.0F) {
         var4 = -var4;
         var5 = -var5;
      }

      var6 *= Mth.clamp(var5 / 0.1F, 0.0F, 1.0F) * (1.0F - 0.8F * var1.getRainLevel(var2));
      var0.safeGetUniform("FxSun").set(var4, var5, 0.0F, var6);
   }

   public static String describeTiming() {
      return String.format(
         Locale.ROOT,
         "quads %d, %.3f ms (longest in the second %.3f; without GC %.3f, CPU %.3f; frames with GC %d), GPU %.3f ms (longest %.3f, %d frames; heat pass %.3f, longest %.3f, %d frames — %s; %s), depth: %s; %s",
         lastQuads,
         lastMean,
         lastMax,
         lastClean,
         Math.max(0.0, lastCleanCpu),
         lastCollected,
         GPU.lastMean,
         GPU.lastMax,
         GPU.lastFrames,
         HEAT.lastMean,
         HEAT.lastMax,
         HEAT.lastFrames,
         HeatPass.describe(),
         FxBloom.describe(),
         SceneDepth.describe(),
         LayerTimes.describe() + "; " + HalfPass.describe()
      );
   }

   public static void debugText(DebugText var0) {
      LayerTimes.debugLines(var0.getRight());
   }

   public static void reset() {
      cleanCpu = 0L;
      cleanMax = 0L;
      frameMax = 0L;
      frameNanos = 0L;
      lastQuads = 0;
      lastCollected = 0;
      collected = 0;
      ticks = 0;
      frames = 0;
      lastCleanCpu = 0.0;
      lastClean = 0.0;
      lastMax = 0.0;
      lastMean = 0.0;
      LayerTimes.reset();
   }

   private static long cpuNanos() {
      return THREADS.isCurrentThreadCpuTimeSupported() ? THREADS.getCurrentThreadCpuTime() : -1L;
   }

   private static long pauses() {
      long var0 = 0L;

      for (GarbageCollectorMXBean var5 : PAUSES) {
         var0 += Math.max(0L, var5.getCollectionCount());
      }

      return var0;
   }
}
