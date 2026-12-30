package com.flpv.inbound.client.fx.layer;

import com.flpv.inbound.Inbound;
import com.flpv.inbound.client.fx.smoke.SmokeGrid;
import com.flpv.inbound.client.nuclear.MushroomField;
import com.flpv.inbound.client.nuclear.NukeBallSurface;
import com.flpv.inbound.client.render.ShaderDefaults;
import com.flpv.inbound.compat.FlashbackReplay;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.GlStateManager.DestFactor;
import com.mojang.blaze3d.platform.GlStateManager.SourceFactor;
import com.mojang.blaze3d.shaders.Uniform;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.BufferBuilder.RenderedBuffer;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.util.Arrays;
import java.util.Locale;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL33;
import org.lwjgl.opengl.GLCapabilities;
import org.lwjgl.system.MemoryUtil;

public final class PallPass {
   public static final int WIDTH = 128;
   public static final int ROWS = 6;
   private static final int NOISE_UNIT = 12;
   private static final float REPROJECT_MAX = 1200.0F;
   private static final double JUMP = 30.0;
   static final PallPass.Step[] LADDER = new PallPass.Step[]{
      new PallPass.Step(1, 64),
      new PallPass.Step(1, 48),
      new PallPass.Step(1, 36),
      new PallPass.Step(1, 28),
      new PallPass.Step(2, 48),
      new PallPass.Step(2, 36),
      new PallPass.Step(2, 28),
      new PallPass.Step(2, 22),
      new PallPass.Step(3, 26),
      new PallPass.Step(3, 20),
      new PallPass.Step(4, 24),
      new PallPass.Step(4, 20)
   };
   private static final int REALTIME_HIGH_START = 4;
   @Nullable
   static ShaderInstance march;
   @Nullable
   static ShaderInstance resolve;
   @Nullable
   static ShaderInstance composite;
   @Nullable
   static ShaderInstance shadow;
   @Nullable
   static ShaderInstance footLighting;
   static final int FOOT_LIGHT_AZ = 64;
   static final int FOOT_LIGHT_R = 16;
   static final int FOOT_LIGHT_H = 32;
   private static final PallPass.Frame EMPTY = new PallPass.Frame();
   private static final PallPass.Detail DETAIL = new PallPass.Detail();
   private static boolean failed;
   private static int fullW;
   private static int fullH;
   private static int lowW;
   private static int lowH;
   private static int factor;
   private static final int[] TEXTURES = new int[]{-1, -1, -1};
   private static final int[] FBOS = new int[]{-1, -1, -1};
   private static int latest;
   private static int table = -1;
   private static int noise = -1;
   private static int blue = -1;
   private static int mushrooms = -1;
   private static int shadowMap = -1;
   private static int shadowFbo = -1;
   private static int footMap = -1;
   private static int footFbo = -1;
   private static int frameCopy = -1;
   private static int copyW;
   private static int copyH;
   private static final int[] FIRE = new int[]{-1, -1};
   private static final int[] FIRE_SIDE = new int[2];
   private static final int[] FIRE_VERSION = new int[2];
   private static final int[] FIRE_NOW = new int[]{-1, -1};
   private static final Object[] FIRE_SOURCE = new Object[2];
   private static final int[] GROUND = new int[]{-1, -1};
   private static final int[] GROUND_SIDE = new int[2];
   private static final int[] GROUND_VERSION = new int[2];
   private static final int[] GROUND_NOW = new int[]{-1, -1};
   private static final Object[] GROUND_SOURCE = new Object[2];
   @Nullable
   private static FloatBuffer groundBuffer;
   private static final Vector4f NO_GROUND = new Vector4f();
   @Nullable
   private static FloatBuffer fireBuffer;
   private static final Matrix4f NO_FIRE = new Matrix4f().zero();
   @Nullable
   private static CompletableFuture<byte[][]> textures;
   private static FloatBuffer tableBuffer;
   private static FloatBuffer mushroomBuffer;
   private static boolean history;
   private static final Matrix4f VIEW_PROJECTION = new Matrix4f();
   private static final Matrix4f INVERSE = new Matrix4f();
   private static final Matrix4f PREVIOUS = new Matrix4f();
   private static final Vector3f FORWARD = new Vector3f();
   private static final Vector3f PREVIOUS_FORWARD = new Vector3f();
   private static int previousDepthMode;
   @Nullable
   private static Vec3 previousEye;
   private static long frame;
   private static final int[] VIEWPORT = new int[4];
   private static final int RING = 4;
   private static final int[] QUERIES = new int[8];
   private static final int[] ISSUED = new int[4];
   private static int ring;
   private static int timer;
   private static final boolean SCENARIO = System.getProperty("inbound.scenario") != null;
   private static double gpuSum;
   private static double gpuMax;
   private static double lastGpuMean;
   private static double lastGpuMax;
   private static int gpuFrames;
   private static int drawn;
   private static int lastDrawn;

   private PallPass() {
   }

   public static PallPass.Frame empty() {
      return EMPTY;
   }

   public static boolean available() {
      return !failed && march != null && resolve != null && composite != null;
   }

   public static void prepare() {
      if (textures == null) {
         textures = CompletableFuture.supplyAsync(() -> new byte[][]{VolumeNoise.generate(64, 39441L), BlueNoise.generate(64, 45541L)});
      }
   }

   static int table() {
      return table;
   }

   static int mushroomMap() {
      return mushrooms;
   }

   static int fireMap(int var0) {
      return FIRE_NOW[var0];
   }

   static int groundMap(int var0) {
      return GROUND_NOW[var0];
   }

   static Vector4f groundParams(PallPass.Frame var0, int var1) {
      return GROUND_NOW[var1] < 0 ? NO_GROUND : (var1 == 0 ? var0.ground0.params : var0.ground1.params);
   }

   static void bindFront(ShaderInstance var0, PallPass.Frame var1, boolean var2, int var3) {
      PallPass.Frame var4 = var2 ? var1 : empty();
      int var5 = var2 ? GROUND_NOW[0] : -1;
      int var6 = var2 ? GROUND_NOW[1] : -1;
      RenderSystem.setShaderTexture(5, var2 ? table : var3);
      RenderSystem.setShaderTexture(9, var5 >= 0 ? var5 : var3);
      RenderSystem.setShaderTexture(10, var6 >= 0 ? var6 : var3);
      RenderSystem.setShaderTexture(11, var2 ? mushrooms : var3);
      var0.safeGetUniform("PallAir").set(var4.air.x, var4.air.y, var4.air.z, var4.air.w);
      var0.safeGetUniform("PallSlot0").set(var4.slot0);
      var0.safeGetUniform("PallSlot1").set(var4.slot1);
      var0.safeGetUniform("PallMin").set(var4.min.x, var4.min.y, var4.min.z);
      var0.safeGetUniform("PallMax").set(var4.max.x, var4.max.y, var4.max.z);
      var0.safeGetUniform("PallAmbient").set(var4.ambient.x, var4.ambient.y, var4.ambient.z, var4.ambient.w);
      Vector4f var7 = groundParams(var4, 0);
      Vector4f var8 = groundParams(var4, 1);
      var0.safeGetUniform("PallGround0").set(var7.x, var7.y, var7.z, var7.w);
      var0.safeGetUniform("PallGround1").set(var8.x, var8.y, var8.z, var8.w);
      var0.safeGetUniform("PallWater0").set(var4.water0.x, var4.water0.y, var4.water0.z, var4.water0.w);
      var0.safeGetUniform("PallWater1").set(var4.water1.x, var4.water1.y, var4.water1.z, var4.water1.w);
      var0.safeGetUniform("PallWall0").set(var4.wall0);
      var0.safeGetUniform("PallWall1").set(var4.wall1);
      var0.safeGetUniform("PallWilson0").set(var4.wilson0.x, var4.wilson0.y, var4.wilson0.z, var4.wilson0.w);
      var0.safeGetUniform("PallWilson1").set(var4.wilson1.x, var4.wilson1.y, var4.wilson1.z, var4.wilson1.w);
      OpenAir.bind(var0, var2);
      SmokePass.bind(var0, var2 ? var1.smoke : null);
   }

   static int frame() {
      return TEXTURES[1 + latest];
   }

   static boolean draw(PallPass.Frame var0, int var1, Matrix4f var2, Matrix4f var3, Vec3 var4, Vector4f var5) {
      ShaderInstance var6 = march;
      ShaderInstance var7 = resolve;
      ShaderInstance var8 = composite;
      ShaderInstance var9 = shadow;
      ShaderInstance var10 = footLighting;
      if (var6 != null && var7 != null && var8 != null && var0.quality != PallPass.Quality.OFF && upload()) {
         Minecraft var11 = Minecraft.getInstance();
         int var12 = var11.getMainRenderTarget().width;
         int var13 = var11.getMainRenderTarget().height;
         DETAIL.ceiling(var0.quality.step());
         if (DETAIL.pin(SCENARIO || FlashbackReplay.exporting())) {
            PallPass.Step var14 = LADDER[Math.max(0, DETAIL.level)];
            if (DETAIL.pinned) {
               Inbound.LOG
                  .info(
                     "Nuclear dust pall: {}, detail pinned at the setting 1/{} × {} steps",
                     new Object[]{SCENARIO ? "client scenario" : "Flashback video export", var14.factor, var14.steps}
                  );
            } else {
               Inbound.LOG
                  .info("Nuclear dust pall: Flashback video export over, detail follows the GPU budget again from 1/{} × {} steps", var14.factor, var14.steps);
            }
         }

         if (timer()) {
            poll(System.nanoTime());
         }

         PallPass.Step var37 = LADDER[DETAIL.level];
         if (!ensure(var12, var13, var37.factor)) {
            return false;
         } else {
            boolean var15 = var11.level != null && OpenAir.update(var11.level, var4);
            tableBuffer.clear();
            tableBuffer.put(var0.table).flip();
            GlStateManager._bindTexture(table);
            GlStateManager._pixelStore(3314, 0);
            GlStateManager._pixelStore(3315, 0);
            GlStateManager._pixelStore(3316, 0);
            GL11.glTexSubImage2D(3553, 0, 0, 0, 128, 6, 6408, 5126, tableBuffer);
            boolean var16 = var9 != null && shadowMap >= 0 && var0.sun.w > 0.0F && var0.mushroomCount > 0;
            if (!var16) {
               for (int var17 = 0; var17 < 4; var17++) {
                  int var18 = (var17 * 256 + 17) * 4;
                  Arrays.fill(var0.mushrooms, var18, var18 + 4, 0.0F);
               }
            }

            mushroomBuffer.clear();
            mushroomBuffer.put(var0.mushrooms, 0, 4096).flip();
            GlStateManager._bindTexture(mushrooms);
            GL11.glTexSubImage2D(3553, 0, 0, 0, 256, 4, 6408, 5126, mushroomBuffer);
            FIRE_NOW[0] = fire(0, var0.fire0);
            FIRE_NOW[1] = fire(1, var0.fire1);
            int var38 = FIRE_NOW[0] >= 0 ? FIRE_NOW[0] : table;
            int var39 = FIRE_NOW[1] >= 0 ? FIRE_NOW[1] : table;
            Matrix4f var19 = FIRE_NOW[0] >= 0 ? var0.fire0.params : NO_FIRE;
            Matrix4f var20 = FIRE_NOW[1] >= 0 ? var0.fire1.params : NO_FIRE;
            GROUND_NOW[0] = ground(0, var0.ground0);
            GROUND_NOW[1] = ground(1, var0.ground1);
            int var21 = GROUND_NOW[0];
            int var22 = GROUND_NOW[1];
            Vector4f var23 = groundParams(var0, 0);
            Vector4f var24 = groundParams(var0, 1);
            if (var21 < 0) {
               var21 = table;
            }

            if (var22 < 0) {
               var22 = table;
            }

            VIEW_PROJECTION.set(var3).mul(var2);
            VIEW_PROJECTION.invert(INVERSE);
            var2.positiveZ(FORWARD).negate();
            if (previousEye == null || previousEye.distanceToSqr(var4) > 900.0) {
               history = false;
            }

            int var25 = SceneDepth.sourceMode();
            float var26 = FORWARD.distanceSquared(PREVIOUS_FORWARD);
            float var27 = history && previousDepthMode == var25 ? 1.0F - Mth.clamp((var26 - 1.9E-5F) / 6.66E-4F, 0.0F, 1.0F) : 0.0F;
            float var28 = (float)(previousEye == null ? 0.0 : var4.x - previousEye.x);
            float var29 = (float)(previousEye == null ? 0.0 : var4.y - previousEye.y);
            float var30 = (float)(previousEye == null ? 0.0 : var4.z - previousEye.z);
            frame++;
            int var31 = begin();
            int var32 = GlStateManager._getInteger(36006);
            GL11.glGetIntegerv(2978, VIEWPORT);
            RenderSystem.disableDepthTest();
            RenderSystem.depthMask(false);
            RenderSystem.disableBlend();
            RenderSystem.colorMask(true, true, true, true);
            SmokePass.begin();
            if (var0.smoke != null) {
               SmokePass.fill(var0.smoke);
            }

            if (var16) {
               GlStateManager._glBindFramebuffer(36160, shadowFbo);
               RenderSystem.viewport(0, 0, 128, 128 * var0.mushroomCount);
               RenderSystem.setShaderTexture(0, mushrooms);
               var9.safeGetUniform("PallSun").set(var0.sun.x, var0.sun.y, var0.sun.z, var0.sun.w);
               quad(var9, false);
            }

            boolean var33 = false;
            if (var10 != null && footMap >= 0) {
               for (int var34 = 0; var34 < var0.mushroomCount; var34++) {
                  int var35 = var34 * 256 * 4;
                  if (var0.mushrooms[var35 + 76 + 2] > 0.0F && var0.mushrooms[var35 + 44 + 3] > 0.0F) {
                     var33 = true;
                  }
               }
            }

            for (int var40 = 0; var40 < 2; var40++) {
               if (var40 != 0 || var33) {
                  var6 = var40 == 0 ? var10 : march;
                  if (var40 == 0) {
                     GlStateManager._glBindFramebuffer(36160, footFbo);
                     RenderSystem.viewport(0, 0, 65, 512 * var0.mushroomCount);
                  } else {
                     GlStateManager._glBindFramebuffer(36160, FBOS[0]);
                     RenderSystem.viewport(0, 0, lowW, lowH);
                  }

                  RenderSystem.setShaderTexture(9, var40 == 1 && var33 ? footMap : table);
                  var6.safeGetUniform("PallFootReady").set(var33 ? 1 : 0);
                  RenderSystem.setShaderTexture(0, var1);
                  RenderSystem.setShaderTexture(1, table);
                  RenderSystem.setShaderTexture(2, blue);
                  RenderSystem.setShaderTexture(3, var38);
                  RenderSystem.setShaderTexture(4, var39);
                  RenderSystem.setShaderTexture(5, var21);
                  RenderSystem.setShaderTexture(6, var22);
                  RenderSystem.setShaderTexture(7, mushrooms);
                  RenderSystem.setShaderTexture(8, var16 ? shadowMap : table);
                  var6.safeGetUniform("InvViewProj").set(INVERSE);
                  var6.safeGetUniform("PallForward").set(FORWARD.x, FORWARD.y, FORWARD.z);
                  var6.safeGetUniform("PallAir").set(var0.air.x, var0.air.y, var0.air.z, var0.air.w);
                  var6.safeGetUniform("PallSlot0").set(var0.slot0);
                  var6.safeGetUniform("PallSlot1").set(var0.slot1);
                  var6.safeGetUniform("PallMin").set(var0.min.x, var0.min.y, var0.min.z);
                  var6.safeGetUniform("PallMax").set(var0.max.x, var0.max.y, var0.max.z);
                  var6.safeGetUniform("PallSun").set(var0.sun.x, var0.sun.y, var0.sun.z, var0.sun.w);
                  var6.safeGetUniform("PallSunLight").set(var0.sunLight.x, var0.sunLight.y, var0.sunLight.z);
                  var6.safeGetUniform("PallSkyLight").set(var0.skyLight.x, var0.skyLight.y, var0.skyLight.z);
                  var6.safeGetUniform("PallFireLight").set(var0.fireLight.x, var0.fireLight.y, var0.fireLight.z);
                  var6.safeGetUniform("PallBase").set(var0.base);
                  var6.safeGetUniform("PallGlow0").set(var0.glow0.x, var0.glow0.y, var0.glow0.z, var0.glow0.w);
                  var6.safeGetUniform("PallGlow1").set(var0.glow1.x, var0.glow1.y, var0.glow1.z, var0.glow1.w);
                  var6.safeGetUniform("PallHot0").set(var0.hot0.x, var0.hot0.y, var0.hot0.z, var0.hot0.w);
                  var6.safeGetUniform("PallHot1").set(var0.hot1.x, var0.hot1.y, var0.hot1.z, var0.hot1.w);
                  var6.safeGetUniform("PallGlowOnSmoke").set(var0.glowOnSmoke);
                  var6.safeGetUniform("PallFrame").set((float)(frame % 4096L), var37.steps, factor, var0.eyeDust.x);
                  var6.safeGetUniform("PallEyeTau").set(var0.eyeDust.y, var0.eyeDust.z);
                  var6.safeGetUniform("PallFire0").set(var19);
                  var6.safeGetUniform("PallFire1").set(var20);
                  var6.safeGetUniform("PallFireMin").set(var0.fireMin.x, var0.fireMin.y, var0.fireMin.z);
                  var6.safeGetUniform("PallFireMax").set(var0.fireMax.x, var0.fireMax.y, var0.fireMax.z);
                  var6.safeGetUniform("PallWhirlPos").set(var0.whirlPos);
                  var6.safeGetUniform("PallWhirlShape").set(var0.whirlShape);
                  var6.safeGetUniform("PallWhirlLean").set(var0.whirlLean);
                  var6.safeGetUniform("PallGround0").set(var23.x, var23.y, var23.z, var23.w);
                  var6.safeGetUniform("PallGround1").set(var24.x, var24.y, var24.z, var24.w);
                  var6.safeGetUniform("PallWater0").set(var0.water0.x, var0.water0.y, var0.water0.z, var0.water0.w);
                  var6.safeGetUniform("PallWater1").set(var0.water1.x, var0.water1.y, var0.water1.z, var0.water1.w);
                  var6.safeGetUniform("PallWall0").set(var0.wall0);
                  var6.safeGetUniform("PallWall1").set(var0.wall1);
                  var6.safeGetUniform("PallWilson0").set(var0.wilson0.x, var0.wilson0.y, var0.wilson0.z, var0.wilson0.w);
                  var6.safeGetUniform("PallWilson1").set(var0.wilson1.x, var0.wilson1.y, var0.wilson1.z, var0.wilson1.w);
                  var6.safeGetUniform("PallFloorFrom").set(var0.floorFrom);
                  var6.safeGetUniform("PallExposure").set(var0.exposure);
                  var6.safeGetUniform("SmokeNoise").set(var0.smokeNoise.x, var0.smokeNoise.y, var0.smokeNoise.z, var0.smokeNoise.w);
                  var6.safeGetUniform("SmokeWind").set(var0.smokeWind.x, var0.smokeWind.y, var0.smokeWind.z, var0.smokeWind.w);
                  var6.safeGetUniform("SmokeBalls").set(var0.smokeBalls);
                  var6.safeGetUniform("SmokeBallLight").set(var0.smokeBallLight);
                  OpenAir.bind(var6, var15);
                  SmokePass.bind(var6, var0.smoke);
                  quad(var6, true);
               }
            }

            int var41 = 1 + (1 - latest);
            GlStateManager._glBindFramebuffer(36160, FBOS[var41]);
            RenderSystem.setShaderTexture(0, TEXTURES[0]);
            RenderSystem.setShaderTexture(1, TEXTURES[1 + latest]);
            RenderSystem.setShaderTexture(2, var1);
            RenderSystem.setShaderTexture(3, mushrooms);
            var7.safeGetUniform("InvViewProj").set(INVERSE);
            var7.safeGetUniform("PrevViewProj").set(PREVIOUS);
            var7.safeGetUniform("PallForward").set(FORWARD.x, FORWARD.y, FORWARD.z);
            var7.safeGetUniform("PallReproject").set(var28, var29, var30, var27);
            var7.safeGetUniform("PallFrame").set(0.0F, 0.0F, factor, 1200.0F);
            SmokePass.bind(var7, var0.smoke);
            quad(var7, false);
            latest = var41 - 1;
            GlStateManager._glBindFramebuffer(36160, var32);
            RenderSystem.viewport(VIEWPORT[0], VIEWPORT[1], VIEWPORT[2], VIEWPORT[3]);
            boolean var42 = var0.ballsLit && copyFrame();
            RenderSystem.enableBlend();
            RenderSystem.blendFuncSeparate(SourceFactor.ONE, DestFactor.SRC_ALPHA, SourceFactor.ZERO, DestFactor.ONE);
            RenderSystem.setShaderTexture(0, TEXTURES[1 + latest]);
            RenderSystem.setShaderTexture(1, var1);
            RenderSystem.setShaderTexture(2, table);
            RenderSystem.setShaderTexture(3, var38);
            RenderSystem.setShaderTexture(4, var39);
            RenderSystem.setShaderTexture(5, var21);
            RenderSystem.setShaderTexture(6, var22);
            RenderSystem.setShaderTexture(7, mushrooms);
            RenderSystem.setShaderTexture(8, var16 ? shadowMap : table);
            RenderSystem.setShaderTexture(9, var42 ? frameCopy : table);
            var8.safeGetUniform("InvViewProj").set(INVERSE);
            var8.safeGetUniform("PallForward").set(FORWARD.x, FORWARD.y, FORWARD.z);
            var8.safeGetUniform("PallSlot0").set(var0.slot0);
            var8.safeGetUniform("PallSlot1").set(var0.slot1);
            var8.safeGetUniform("PallSun").set(var0.sun.x, var0.sun.y, var0.sun.z, var0.sun.w);
            var8.safeGetUniform("PallSunLight").set(var0.sunLight.x, var0.sunLight.y, var0.sunLight.z);
            var8.safeGetUniform("PallSkyLight").set(var0.skyLight.x, var0.skyLight.y, var0.skyLight.z);
            var8.safeGetUniform("PallFrame").set(0.0F, 0.0F, factor, 0.0F);
            var8.safeGetUniform("PallFire0").set(var19);
            var8.safeGetUniform("PallFire1").set(var20);
            var8.safeGetUniform("PallGround0").set(var23.x, var23.y, var23.z, var23.w);
            var8.safeGetUniform("PallGround1").set(var24.x, var24.y, var24.z, var24.w);
            var8.safeGetUniform("PallWater0").set(var0.water0.x, var0.water0.y, var0.water0.z, var0.water0.w);
            var8.safeGetUniform("PallWater1").set(var0.water1.x, var0.water1.y, var0.water1.z, var0.water1.w);
            var8.safeGetUniform("PallWall0").set(var0.wall0);
            var8.safeGetUniform("PallWall1").set(var0.wall1);
            var8.safeGetUniform("PallFloorFrom").set(var0.floorFrom);
            var8.safeGetUniform("Haze").set(var5.x, var5.y, var5.z, var5.w);
            var8.safeGetUniform("PallBalls").set(var42 ? var0.balls : NO_FIRE);
            var8.safeGetUniform("PallBallLight").set(var0.ballLight);
            var8.safeGetUniform("PallOpenSky").set(var0.openSky.x, var0.openSky.y, var0.openSky.z);
            var8.safeGetUniform("PallFaceShade").set(var0.faceShade.x, var0.faceShade.y, var0.faceShade.z, var0.faceShade.w);
            OpenAir.bind(var8, var15);
            SmokePass.bind(var8, var0.smoke);
            quad(var8, true);
            RenderSystem.enableDepthTest();
            end(var31);
            PREVIOUS.set(VIEW_PROJECTION);
            PREVIOUS_FORWARD.set(FORWARD);
            previousDepthMode = var25;
            previousEye = var4;
            history = true;
            drawn++;
            return true;
         }
      } else {
         return false;
      }
   }

   private static void quad(ShaderInstance var0, boolean var1) {
      BufferBuilder var2 = Tesselator.getInstance().getBuilder();
      var2.begin(Mode.QUADS, DefaultVertexFormat.POSITION);
      var2.vertex(-1.0, -1.0, 0.0).endVertex();
      var2.vertex(1.0, -1.0, 0.0).endVertex();
      var2.vertex(1.0, 1.0, 0.0).endVertex();
      var2.vertex(-1.0, 1.0, 0.0).endVertex();
      RenderedBuffer var3 = var2.end();
      if (var3 != null) {
         ShaderDefaults.apply(var0, Mode.QUADS, RenderSystem.getModelViewMatrix(), RenderSystem.getProjectionMatrix(), Minecraft.getInstance().getWindow());
         ShaderDefaults.bind(var0);
         int var4 = GlStateManager._getActiveTexture();
         if (var1) {
            GlStateManager._activeTexture(33996);
            GL11.glBindTexture(32879, noise);
            GlStateManager._activeTexture(var4);
            Uniform.uploadInteger(Uniform.glGetUniformLocation(var0.getId(), "PallNoise"), 12);
            NukeBallSurface.bind(var0);
         }

         BufferUploader.draw(var3);
         var0.clear();
         if (var1) {
            GlStateManager._activeTexture(33996);
            GL11.glBindTexture(32879, 0);
            GlStateManager._activeTexture(var4);
            NukeBallSurface.unbind();
         }
      }
   }

   private static int fire(int var0, PallPass.Fire var1) {
      if (!var1.on()) {
         return -1;
      } else {
         float[] var2 = var1.map;
         if (FIRE[var0] < 0) {
            FIRE[var0] = GlStateManager._genTexture();
            GlStateManager._bindTexture(FIRE[var0]);
            GlStateManager._texParameter(3553, 10241, 9987);
            GlStateManager._texParameter(3553, 10240, 9729);
            GlStateManager._texParameter(3553, 10242, 33069);
            GlStateManager._texParameter(3553, 10243, 33069);
            FIRE_SIDE[var0] = 0;
         }

         if (var1.source == FIRE_SOURCE[var0] && var1.version == FIRE_VERSION[var0] && var1.side == FIRE_SIDE[var0]) {
            return FIRE[var0];
         } else {
            int var3 = var1.side * var1.side * 4;
            if (var2 != null && var2.length >= var3) {
               if (fireBuffer == null || fireBuffer.capacity() < var3) {
                  if (fireBuffer != null) {
                     MemoryUtil.memFree(fireBuffer);
                  }

                  fireBuffer = MemoryUtil.memAllocFloat(var3);
               }

               FloatBuffer var4 = fireBuffer;
               var4.clear();
               var4.put(var2, 0, var3).flip();
               GlStateManager._bindTexture(FIRE[var0]);
               GlStateManager._pixelStore(3314, 0);
               GlStateManager._pixelStore(3315, 0);
               GlStateManager._pixelStore(3316, 0);
               GL11.glTexImage2D(3553, 0, 34842, var1.side, var1.side, 0, 6408, 5126, var4);
               GL30.glGenerateMipmap(3553);
               FIRE_SOURCE[var0] = var1.source;
               FIRE_VERSION[var0] = var1.version;
               FIRE_SIDE[var0] = var1.side;
               return FIRE[var0];
            } else {
               return -1;
            }
         }
      }
   }

   private static int ground(int var0, PallPass.Ground var1) {
      if (!var1.on()) {
         return -1;
      } else {
         float[] var2 = var1.map;
         int var3 = var1.side * var1.side * 2;
         if (var2 != null && var2.length >= var3) {
            if (GROUND[var0] < 0) {
               GROUND[var0] = GlStateManager._genTexture();
               GlStateManager._bindTexture(GROUND[var0]);
               GlStateManager._texParameter(3553, 10241, 9729);
               GlStateManager._texParameter(3553, 10240, 9729);
               GlStateManager._texParameter(3553, 10242, 33071);
               GlStateManager._texParameter(3553, 10243, 33071);
               GROUND_SIDE[var0] = 0;
            }

            if (var1.source == GROUND_SOURCE[var0] && var1.version == GROUND_VERSION[var0] && var1.side == GROUND_SIDE[var0]) {
               return GROUND[var0];
            } else {
               if (groundBuffer == null || groundBuffer.capacity() < var3) {
                  if (groundBuffer != null) {
                     MemoryUtil.memFree(groundBuffer);
                  }

                  groundBuffer = MemoryUtil.memAllocFloat(var3);
               }

               FloatBuffer var4 = groundBuffer;
               var4.clear();
               var4.put(var2, 0, var3).flip();
               GlStateManager._bindTexture(GROUND[var0]);
               GlStateManager._pixelStore(3314, 0);
               GlStateManager._pixelStore(3315, 0);
               GlStateManager._pixelStore(3316, 0);
               GL11.glTexImage2D(3553, 0, 33327, var1.side, var1.side, 0, 33319, 5126, var4);
               GROUND_SOURCE[var0] = var1.source;
               GROUND_VERSION[var0] = var1.version;
               GROUND_SIDE[var0] = var1.side;
               return GROUND[var0];
            }
         } else {
            return -1;
         }
      }
   }

   private static boolean upload() {
      if (noise >= 0) {
         return true;
      } else {
         CompletableFuture var0 = textures;
         if (var0 == null) {
            prepare();
            return false;
         } else if (!var0.isDone()) {
            return false;
         } else if (!var0.isCompletedExceptionally()) {
            byte[][] var12 = (byte[][])var0.getNow((byte[][])null);
            if (var12 == null) {
               return false;
            } else {
               GlStateManager._pixelStore(3314, 0);
               GlStateManager._pixelStore(3315, 0);
               GlStateManager._pixelStore(3316, 0);
               GlStateManager._pixelStore(3317, 1);
               GL11.glPixelStorei(32878, 0);
               GL11.glPixelStorei(32877, 0);
               ByteBuffer var2 = MemoryUtil.memAlloc(Math.max(var12[0].length, var12[1].length));

               try {
                  byte var3 = 64;
                  noise = GlStateManager._genTexture();
                  int var4 = GlStateManager._getActiveTexture();
                  GlStateManager._activeTexture(33996);
                  GL11.glBindTexture(32879, noise);
                  GL11.glTexParameteri(32879, 10241, 9729);
                  GL11.glTexParameteri(32879, 10240, 9729);
                  GL11.glTexParameteri(32879, 10242, 10497);
                  GL11.glTexParameteri(32879, 10243, 10497);
                  GL11.glTexParameteri(32879, 32882, 10497);
                  var2.clear();
                  var2.put(var12[0]).flip();
                  GL12.glTexImage3D(32879, 0, 32849, var3, var3, var3, 0, 6407, 5121, var2);
                  GL11.glBindTexture(32879, 0);
                  GlStateManager._activeTexture(var4);
                  byte var5 = 64;
                  blue = GlStateManager._genTexture();
                  GlStateManager._bindTexture(blue);
                  GlStateManager._texParameter(3553, 10241, 9728);
                  GlStateManager._texParameter(3553, 10240, 9728);
                  GlStateManager._texParameter(3553, 10242, 10497);
                  GlStateManager._texParameter(3553, 10243, 10497);
                  var2.clear();
                  var2.put(var12[1]).flip();
                  GL11.glTexImage2D(3553, 0, 33321, var5, var5, 0, 6403, 5121, var2);
                  table = GlStateManager._genTexture();
                  GlStateManager._bindTexture(table);
                  GlStateManager._texParameter(3553, 10241, 9729);
                  GlStateManager._texParameter(3553, 10240, 9729);
                  GlStateManager._texParameter(3553, 10242, 33071);
                  GlStateManager._texParameter(3553, 10243, 33071);
                  GL11.glTexImage2D(3553, 0, 34842, 128, 6, 0, 6408, 5126, (FloatBuffer)null);
                  tableBuffer = MemoryUtil.memAllocFloat(3072);
                  mushrooms = GlStateManager._genTexture();
                  GlStateManager._bindTexture(mushrooms);
                  GlStateManager._texParameter(3553, 10241, 9729);
                  GlStateManager._texParameter(3553, 10240, 9729);
                  GlStateManager._texParameter(3553, 10242, 33071);
                  GlStateManager._texParameter(3553, 10243, 33071);
                  float[] var6 = new float[5120];
                  MushroomField.blackBodyRow(var6);
                  mushroomBuffer = MemoryUtil.memAllocFloat(var6.length);
                  mushroomBuffer.put(var6).flip();
                  GL11.glTexImage2D(3553, 0, 34836, 256, 5, 0, 6408, 5126, mushroomBuffer);
                  shadowMap();
                  footMap();
               } finally {
                  MemoryUtil.memFree(var2);
                  GlStateManager._pixelStore(3317, 4);
               }

               return true;
            }
         } else {
            if (!failed) {
               failed = true;
               Object var1 = null;

               try {
                  var0.join();
               } catch (CompletionException | CancellationException var11) {
                  var1 = var11.getCause() != null ? var11.getCause() : var11;
               }

               Inbound.LOG.error("Nuclear dust pall: noise textures failed, no dust pall", (Throwable)var1);
            }

            return false;
         }
      }
   }

   private static void shadowMap() {
      int var0 = GlStateManager._getInteger(36006);
      shadowMap = GlStateManager._genTexture();
      GlStateManager._bindTexture(shadowMap);
      GlStateManager._texParameter(3553, 10241, 9729);
      GlStateManager._texParameter(3553, 10240, 9729);
      GlStateManager._texParameter(3553, 10242, 33071);
      GlStateManager._texParameter(3553, 10243, 33071);
      GlStateManager._texImage2D(3553, 0, 34842, 128, 512, 0, 6408, 5126, (IntBuffer)null);
      shadowFbo = GlStateManager.glGenFramebuffers();
      GlStateManager._glBindFramebuffer(36160, shadowFbo);
      GlStateManager._glFramebufferTexture2D(36160, 36064, 3553, shadowMap, 0);
      boolean var1 = GlStateManager.glCheckFramebufferStatus(36160) == 36053;
      GlStateManager._glBindFramebuffer(36160, var0);
      if (!var1) {
         Inbound.LOG.error("Mushroom shadow map not created: no mushroom shadow on the ground");
         GlStateManager._glDeleteFramebuffers(shadowFbo);
         GlStateManager._deleteTexture(shadowMap);
         shadowFbo = -1;
         shadowMap = -1;
      }
   }

   private static void footMap() {
      int var0 = GlStateManager._getInteger(36006);
      footMap = GlStateManager._genTexture();
      GlStateManager._bindTexture(footMap);
      GlStateManager._texParameter(3553, 10241, 9729);
      GlStateManager._texParameter(3553, 10240, 9729);
      GlStateManager._texParameter(3553, 10242, 33071);
      GlStateManager._texParameter(3553, 10243, 33071);
      GlStateManager._texImage2D(3553, 0, 34836, 65, 2048, 0, 6408, 5126, (IntBuffer)null);
      footFbo = GlStateManager.glGenFramebuffers();
      GlStateManager._glBindFramebuffer(36160, footFbo);
      GlStateManager._glFramebufferTexture2D(36160, 36064, 3553, footMap, 0);
      boolean var1 = GlStateManager.glCheckFramebufferStatus(36160) == 36053;
      GlStateManager._glBindFramebuffer(36160, var0);
      if (!var1) {
         Inbound.LOG.error("Stem foot lighting table not created: using stem lighting at the foot");
         GlStateManager._glDeleteFramebuffers(footFbo);
         GlStateManager._deleteTexture(footMap);
         footFbo = -1;
         footMap = -1;
      }
   }

   private static boolean copyFrame() {
      int var0 = VIEWPORT[0] + VIEWPORT[2];
      int var1 = VIEWPORT[1] + VIEWPORT[3];
      if (var0 > 0 && var1 > 0) {
         if (frameCopy < 0) {
            frameCopy = GlStateManager._genTexture();
            GlStateManager._bindTexture(frameCopy);
            GlStateManager._texParameter(3553, 10241, 9728);
            GlStateManager._texParameter(3553, 10240, 9728);
            GlStateManager._texParameter(3553, 10242, 33071);
            GlStateManager._texParameter(3553, 10243, 33071);
         }

         GlStateManager._bindTexture(frameCopy);
         if (var0 != copyW || var1 != copyH) {
            GlStateManager._texImage2D(3553, 0, 32856, var0, var1, 0, 6408, 5121, (IntBuffer)null);
            copyW = var0;
            copyH = var1;
         }

         GL11.glCopyTexSubImage2D(3553, 0, 0, 0, 0, 0, var0, var1);
         return true;
      } else {
         return false;
      }
   }

   private static boolean ensure(int var0, int var1, int var2) {
      if (TEXTURES[0] >= 0 && var0 == fullW && var1 == fullH && var2 == factor) {
         return true;
      } else {
         fullW = var0;
         fullH = var1;
         factor = var2;
         lowW = Math.max(1, (var0 + var2 - 1) / var2);
         lowH = Math.max(1, (var1 + var2 - 1) / var2);
         history = false;
         DETAIL.restart();
         int var3 = GlStateManager._getInteger(36006);
         boolean var4 = true;

         for (int var5 = 0; var5 < TEXTURES.length; var5++) {
            if (TEXTURES[var5] < 0) {
               TEXTURES[var5] = GlStateManager._genTexture();
            }

            if (FBOS[var5] < 0) {
               FBOS[var5] = GlStateManager.glGenFramebuffers();
            }

            GlStateManager._bindTexture(TEXTURES[var5]);
            GlStateManager._texParameter(3553, 10241, 9729);
            GlStateManager._texParameter(3553, 10240, 9729);
            GlStateManager._texParameter(3553, 10242, 33071);
            GlStateManager._texParameter(3553, 10243, 33071);
            GlStateManager._texImage2D(3553, 0, 34842, lowW, lowH, 0, 6408, 5126, (IntBuffer)null);
            GlStateManager._glBindFramebuffer(36160, FBOS[var5]);
            GlStateManager._glFramebufferTexture2D(36160, 36064, 3553, TEXTURES[var5], 0);
            var4 &= GlStateManager.glCheckFramebufferStatus(36160) == 36053;
         }

         GlStateManager._glBindFramebuffer(36160, var3);
         if (!var4) {
            Inbound.LOG.error("Nuclear dust pall: render targets {}×{} not created, no dust pall", lowW, lowH);
            fullH = 0;
            fullW = 0;
            return false;
         } else {
            return true;
         }
      }
   }

   private static boolean timer() {
      if (timer == 0) {
         GLCapabilities var0 = GL.getCapabilities();
         boolean var1 = (var0.OpenGL33 || var0.GL_ARB_timer_query) && GL15.glGetQueryi(36392, 34916) > 0;
         if (!var1) {
            Inbound.LOG.info("Nuclear dust pall: no GPU timer queries, detail stays as set");
         } else {
            for (int var2 = 0; var2 < QUERIES.length; var2++) {
               QUERIES[var2] = GL15.glGenQueries();
            }

            Arrays.fill(ISSUED, -1);
         }

         timer = var1 ? 1 : -1;
      }

      return timer > 0;
   }

   private static void poll(long var0) {
      for (int var2 = 0; var2 < 4; var2++) {
         int var3 = (ring + var2) % 4;
         if (ISSUED[var3] >= 0 && GL15.glGetQueryObjecti(QUERIES[2 * var3 + 1], 34919) != 0) {
            long var4 = GL33.glGetQueryObjecti64(QUERIES[2 * var3], 34918);
            long var6 = GL33.glGetQueryObjecti64(QUERIES[2 * var3 + 1], 34918);
            double var8 = Math.max(0L, var6 - var4) / 1000000.0;
            gpuSum += var8;
            gpuMax = Math.max(gpuMax, var8);
            gpuFrames++;
            int var10 = DETAIL.level;
            if (DETAIL.sample(var8, ISSUED[var3], var0)) {
               PallPass.Step var11 = LADDER[var10];
               PallPass.Step var12 = LADDER[DETAIL.level];
               Inbound.LOG
                  .debug(
                     String.format(
                        Locale.ROOT,
                        "Nuclear dust pall: %.2f ms on the GPU (budget %.1f), detail 1/%d × %d steps → 1/%d × %d",
                        DETAIL.lastMean,
                        8.0,
                        var11.factor,
                        var11.steps,
                        var12.factor,
                        var12.steps
                     )
                  );
            }

            ISSUED[var3] = -1;
         }
      }
   }

   private static int begin() {
      if (timer() && ISSUED[ring] < 0) {
         GL33.glQueryCounter(QUERIES[2 * ring], 36392);
         return ring;
      } else {
         return -1;
      }
   }

   private static void end(int var0) {
      if (var0 >= 0) {
         GL33.glQueryCounter(QUERIES[2 * var0 + 1], 36392);
         ISSUED[var0] = DETAIL.generation;
         ring = (var0 + 1) % 4;
      }
   }

   static void second() {
      lastGpuMean = gpuFrames > 0 ? gpuSum / gpuFrames : 0.0;
      lastGpuMax = gpuMax;
      lastDrawn = drawn;
      gpuMax = 0.0;
      gpuSum = 0.0;
      drawn = 0;
      gpuFrames = 0;
   }

   public static String describe() {
      if (lastDrawn == 0) {
         return failed ? "failed" : "off";
      } else {
         PallPass.Step var0 = LADDER[Math.max(0, DETAIL.level)];
         PallPass.Step var1 = LADDER[Math.max(0, DETAIL.ceiling)];
         String var2 = timer < 0 ? "gpu n/a" : String.format(Locale.ROOT, "gpu %.2f ms (longest %.2f, budget %.1f)", lastGpuMean, lastGpuMax, 8.0);
         return String.format(
            Locale.ROOT,
            "%d frames, %d×%d, detail 1/%d × %d steps (step %d of %d, setting 1/%d × %d, %s, %d changes), %s",
            lastDrawn,
            lowW,
            lowH,
            var0.factor,
            var0.steps,
            DETAIL.level,
            LADDER.length - 1,
            var1.factor,
            var1.steps,
            DETAIL.pinned ? "pinned" : "by GPU budget",
            DETAIL.changes,
            var2
         );
      }
   }

   public static void reset() {
      if (previousEye != null) {
         DETAIL.restart();
      }

      history = false;
      previousEye = null;
      FIRE_SOURCE[0] = FIRE_SOURCE[1] = null;
      FIRE_NOW[0] = FIRE_NOW[1] = -1;
      GROUND_SOURCE[0] = GROUND_SOURCE[1] = null;
      GROUND_NOW[0] = GROUND_NOW[1] = -1;
   }

   static final class Detail {
      static final double BUDGET_MS = 8.0;
      static final double UP_SHARE = 0.7;
      static final long WINDOW_NS = 500000000L;
      static final long HOLD_NS = 3000000000L;
      static final int MIN_SAMPLES = 4;
      static final int CALM_WINDOWS = 2;
      int level = -1;
      int ceiling = -1;
      int generation;
      int changes;
      double lastMean;
      boolean pinned;
      private double sum;
      private int samples;
      private int calm;
      private long windowStart;
      private long holdUntil;
      private long raisedAt = Long.MIN_VALUE;
      private boolean skip;

      void ceiling(int var1) {
         if (var1 != this.ceiling) {
            this.ceiling = var1;
            this.set(var1 == PallPass.Quality.HIGH.step() && !this.pinned ? 4 : var1);
         }
      }

      boolean pin(boolean var1) {
         if (var1 == this.pinned) {
            return false;
         } else {
            this.pinned = var1;
            this.calm = 0;
            if (this.ceiling >= 0) {
               this.set(this.ceiling == PallPass.Quality.HIGH.step() && !var1 ? 4 : this.ceiling);
            }

            return true;
         }
      }

      void restart() {
         this.calm = 0;
         if (this.ceiling >= 0) {
            this.set(this.level);
         }
      }

      boolean sample(double var1, int var3, long var4) {
         if (var3 != this.generation || this.ceiling < 0 || this.pinned) {
            return false;
         } else if (this.skip) {
            this.skip = false;
            return false;
         } else {
            if (this.samples == 0) {
               this.windowStart = var4;
            }

            this.sum += var1;
            this.samples++;
            if (this.samples >= 4 && var4 - this.windowStart >= 500000000L) {
               double var6 = this.sum / this.samples;
               this.lastMean = var6;
               this.sum = 0.0;
               this.samples = 0;
               int var8 = PallPass.LADDER.length - 1;
               if (var6 > 8.0 && this.level < var8) {
                  int var9 = this.level + 1;

                  while (var9 < var8 && var6 * PallPass.LADDER[var9].cost() / PallPass.LADDER[this.level].cost() > 8.0) {
                     var9++;
                  }

                  this.holdUntil = var4 + (this.raisedAt != Long.MIN_VALUE && var4 - this.raisedAt < 6000000000L ? 12000000000L : 3000000000L);
                  this.calm = 0;
                  this.set(var9);
                  this.changes++;
                  return true;
               } else {
                  if (this.level > this.ceiling
                     && var4 >= this.holdUntil
                     && var6 * PallPass.LADDER[this.level - 1].cost() / PallPass.LADDER[this.level].cost() <= 5.6) {
                     if (++this.calm >= 2) {
                        this.calm = 0;
                        this.holdUntil = var4 + 3000000000L;
                        this.raisedAt = var4;
                        this.set(this.level - 1);
                        this.changes++;
                        return true;
                     }
                  } else {
                     this.calm = 0;
                  }

                  return false;
               }
            } else {
               return false;
            }
         }
      }

      private void set(int var1) {
         this.level = Math.max(this.ceiling, Math.min(PallPass.LADDER.length - 1, var1));
         this.generation++;
         this.skip = true;
         this.sum = 0.0;
         this.samples = 0;
      }
   }

   public static final class Fire {
      public final Matrix4f params = new Matrix4f().zero();
      @Nullable
      public float[] map;
      public int side;
      @Nullable
      public Object source;
      public int version;

      public void clear() {
         this.params.zero();
         this.map = null;
         this.source = null;
         this.side = this.version = 0;
      }

      boolean on() {
         return this.map != null && this.side > 0 && this.params.m00() > 0.0F;
      }
   }

   public static final class Frame {
      public final Matrix4f slot0 = new Matrix4f().zero();
      public final Matrix4f slot1 = new Matrix4f().zero();
      public final float[] table = new float[3072];
      public final Vector3f min = new Vector3f();
      public final Vector3f max = new Vector3f();
      public final Vector4f sun = new Vector4f();
      public final Vector3f sunLight = new Vector3f();
      public final Vector3f skyLight = new Vector3f();
      public final Vector3f fireLight = new Vector3f();
      public float base = 1.0F;
      public final Vector4f glow0 = new Vector4f();
      public final Vector4f glow1 = new Vector4f();
      public final Vector4f hot0 = new Vector4f();
      public final Vector4f hot1 = new Vector4f();
      public float glowOnSmoke;
      public final Vector4f ambient = new Vector4f();
      public final Vector3f eyeDust = new Vector3f();
      public PallPass.Quality quality = PallPass.Quality.MEDIUM;
      public final PallPass.Fire fire0 = new PallPass.Fire();
      public final PallPass.Fire fire1 = new PallPass.Fire();
      public final Vector3f fireMin = new Vector3f();
      public final Vector3f fireMax = new Vector3f();
      public final Matrix4f whirlPos = new Matrix4f().zero();
      public final Matrix4f whirlShape = new Matrix4f().zero();
      public final Matrix4f whirlLean = new Matrix4f().zero();
      public final PallPass.Ground ground0 = new PallPass.Ground();
      public final PallPass.Ground ground1 = new PallPass.Ground();
      public final Vector4f air = new Vector4f();
      public final Vector4f water0 = new Vector4f();
      public final Vector4f water1 = new Vector4f();
      public final Matrix4f wall0 = new Matrix4f().zero();
      public final Matrix4f wall1 = new Matrix4f().zero();
      public final Vector4f wilson0 = new Vector4f();
      public final Vector4f wilson1 = new Vector4f();
      public float floorFrom;
      public final float[] mushrooms = new float[5120];
      public int mushroomCount;
      public float exposure = 1.0F;
      public final Matrix4f balls = new Matrix4f().zero();
      public final Matrix4f ballLight = new Matrix4f().zero();
      public boolean ballsLit;
      public final Vector3f openSky = new Vector3f(1.0F);
      public final Vector4f faceShade = new Vector4f(1.0F, 0.5F, 0.8F, 0.6F);
      @Nullable
      public SmokeGrid.Frame smoke;
      public final Vector4f smokeNoise = new Vector4f();
      public final Vector4f smokeWind = new Vector4f(0.0F, 0.0F, 0.0F, 2.0F);
      public final Matrix4f smokeBalls = new Matrix4f().zero();
      public final Matrix4f smokeBallLight = new Matrix4f().zero();
   }

   public static final class Ground {
      public final Vector4f params = new Vector4f();
      @Nullable
      public float[] map;
      public int side;
      @Nullable
      public Object source;
      public int version;

      public void clear() {
         this.params.zero();
         this.map = null;
         this.source = null;
         this.side = this.version = 0;
      }

      boolean on() {
         return this.map != null && this.side > 0 && this.params.x > 0.0F;
      }
   }

   public static enum Quality {
      OFF(0, 0),
      LOW(4, 20),
      MEDIUM(2, 28),
      HIGH(1, 64);

      final int factor;
      final int steps;

      private Quality(int var3, int var4) {
         this.factor = var3;
         this.steps = var4;
      }

      int step() {
         for (int var1 = 0; var1 < PallPass.LADDER.length; var1++) {
            if (PallPass.LADDER[var1].factor == this.factor && PallPass.LADDER[var1].steps == this.steps) {
               return var1;
            }
         }

         return -1;
      }
   }

   record Step(int factor, int steps) {
      double cost() {
         return (double)this.steps / (this.factor * this.factor);
      }
   }
}
