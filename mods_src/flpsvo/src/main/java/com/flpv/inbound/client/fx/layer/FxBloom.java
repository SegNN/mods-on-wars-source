package com.flpv.inbound.client.fx.layer;

import com.flpv.inbound.Inbound;
import com.flpv.inbound.InboundConfig;
import com.flpv.inbound.client.render.ShaderDefaults;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.GlStateManager.DestFactor;
import com.mojang.blaze3d.platform.GlStateManager.SourceFactor;
import com.mojang.blaze3d.shaders.AbstractUniform;
import com.mojang.blaze3d.shaders.Uniform;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import java.nio.IntBuffer;
import java.util.Arrays;
import java.util.Locale;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

public final class FxBloom {
   public static final double SHARE = 0.12;
   public static final int LEVELS = 7;
   static final int FIRST = 2;
   static final int REFERENCE = 1080;
   static final double FA = 2.51;
   static final double FB = 0.03;
   static final double FC = 2.43;
   static final double FD = 0.59;
   static final double FE = 0.14;
   public static final double WHITE = filmInverse(1.0);
   static final int SKIP = 1;
   static final int EMITTER = 2;
   static final int SPOT = 130;
   static final int STEPS = 125;
   static final int MAG_ZERO = 16384;
   static final int MAG_STEP = 1024;
   static final double SPOT_HALF = 3.0;
   static final double SMALL = 3.0;
   static final int SPOTS = 8;
   static final double SPOT_COVER = spotCover();
   @Nullable
   static ShaderInstance down;
   @Nullable
   static ShaderInstance up;
   @Nullable
   static ShaderInstance gather;
   @Nullable
   static ShaderInstance out;
   private static int fbo = -1;
   private static int cover = -1;
   private static int gathered = -1;
   private static int gatheredFbo = -1;
   private static int frameW;
   private static int frameH;
   private static int frameG = -1;
   private static boolean failed;
   private static final int MAX = 12;
   private static final int[] LEVEL = new int[13];
   private static final int[] LEVEL_FBO = new int[13];
   private static final int[] LEVEL_W = new int[13];
   private static final int[] LEVEL_H = new int[13];
   private static final int[] VIEWPORT = new int[4];
   private static final float[] ZERO = new float[4];
   private static final GpuTimer GPU = new GpuTimer();
   private static final GpuTimer PASS = new GpuTimer();
   private static final GpuTimer PYRAMID = new GpuTimer();
   private static final GpuTimer OUT = new GpuTimer();
   private static int lastFirst;
   private static int lastLast;
   private static final Vector4f CORNER = new Vector4f();
   static final int GATHER = 7;
   private static int triangle = -1;

   static int magnitude(double var0) {
      if (!(var0 > 0.0)) {
         return 0;
      } else {
         double var2 = 16384.0 + 1024.0 * Math.log(var0) / Math.log(2.0);
         return var2 < 0.5 ? 0 : (int)Math.min(32767L, Math.round(var2));
      }
   }

   static double magnitudeOf(int var0) {
      return var0 <= 0 ? 0.0 : Math.pow(2.0, (var0 - 16384) / 1024.0);
   }

   private FxBloom() {
   }

   public static double film(double var0) {
      var0 = Math.max(0.0, var0);
      return Math.min(1.0, var0 * (2.51 * var0 + 0.03) / (var0 * (2.43 * var0 + 0.59) + 0.14));
   }

   public static double filmInverse(double var0) {
      double var2 = Math.max(0.0, Math.min(1.0, var0));
      double var4 = 2.51 - 2.43 * var2;
      double var6 = 0.03 - 0.59 * var2;
      double var8 = -0.14 * var2;
      return (-var6 + Math.sqrt(var6 * var6 - 4.0 * var4 * var8)) / (2.0 * var4);
   }

   public static int code(double var0) {
      double var2 = Math.max(1.0, Math.min(WHITE, var0));
      return (int)Math.round(125.0 * Math.log(var2) / Math.log(WHITE));
   }

   public static double gain(int var0) {
      return Math.pow(WHITE, Mth.clamp(var0, 0, 125) / 125.0);
   }

   public static double curve(double var0) {
      return -Math.expm1(-Math.max(0.0, var0));
   }

   static int first(int var0) {
      return 2 + (int)Math.max(0L, Math.round(Math.log(var0 / 1080.0) / Math.log(2.0)));
   }

   static InboundConfig.Client.Bloom quality() {
      try {
         return (InboundConfig.Client.Bloom)InboundConfig.CLIENT.bloom.get();
      } catch (IllegalStateException | NullPointerException var1) {
         return InboundConfig.Client.Bloom.FAST;
      }
   }

   static int glowLevel(int var0, InboundConfig.Client.Bloom var1) {
      return first(var0) - (var1 == InboundConfig.Client.Bloom.FULL ? 1 : 0);
   }

   static double texel(double var0, int var2) {
      InboundConfig.Client.Bloom var3 = quality();
      return var3 != InboundConfig.Client.Bloom.OFF && ready() ? var0 * (1 << glowLevel(var2, var3)) : 0.0;
   }

   static boolean ready() {
      return !failed && down != null && up != null && gather != null && out != null;
   }

   private static double spotCover() {
      short var0 = 1024;
      double var1 = 0.0;
      double var3 = 1.0158730158730158;

      for (int var5 = 0; var5 < var0; var5++) {
         for (int var6 = 0; var6 < var0; var6++) {
            double var7 = ((var6 + 0.5) / var0 * 2.0 - 1.0) * var3;
            double var9 = ((var5 + 0.5) / var0 * 2.0 - 1.0) * var3;
            var1 += glowAlpha(Math.sqrt(var7 * var7 + var9 * var9));
         }
      }

      return var1 / ((double)var0 * var0);
   }

   static double glowAlpha(double var0) {
      double var2 = Math.max(0.0, Math.min(1.0, (1.0 - var0) / 0.25));
      return Math.exp(-(var0 / 0.42) * (var0 / 0.42)) * var2 * var2 * (3.0 - 2.0 * var2) / 0.997147;
   }

   static int spots(float[] var0, double var1, double[] var3) {
      double var4 = 0.0;
      double var6 = 0.0;
      double var8 = 0.0;

      for (int var10 = 0; var10 < 4; var10++) {
         var4 += var0[3 * var10] / 4.0F;
         var6 += var0[3 * var10 + 1] / 4.0F;
         var8 += var0[3 * var10 + 2] / 4.0F;
      }

      double var57 = Math.sqrt(var4 * var4 + var6 * var6 + var8 * var8);
      if (!(var57 < 1.0E-4) && !(var1 <= 0.0)) {
         double var12 = var4 / var57;
         double var14 = var6 / var57;
         double var16 = var8 / var57;
         double var18 = var0[6] - var0[0];
         double var20 = var0[7] - var0[1];
         double var22 = var0[8] - var0[2];
         double var24 = var0[9] - var0[3];
         double var26 = var0[10] - var0[4];
         double var28 = var0[11] - var0[5];
         double var30 = 0.5 * (var20 * var28 - var22 * var26);
         double var32 = 0.5 * (var22 * var24 - var18 * var28);
         double var34 = 0.5 * (var18 * var26 - var20 * var24);
         double var36 = Math.abs(var30 * var12 + var32 * var14 + var34 * var16) / (var57 * var57);
         double var38 = 0.0;
         double var40 = 0.0;
         double var42 = 0.0;
         double var44 = 0.0;

         for (int var46 = 0; var46 < 4; var46++) {
            double var47 = var0[3 * var46] - var4;
            double var49 = var0[3 * var46 + 1] - var6;
            double var51 = var0[3 * var46 + 2] - var8;
            double var53 = var47 * var12 + var49 * var14 + var51 * var16;
            var47 -= var53 * var12;
            var49 -= var53 * var14;
            var51 -= var53 * var16;
            double var55 = Math.sqrt(var47 * var47 + var49 * var49 + var51 * var51) / var57;
            if (var55 > var38) {
               var38 = var55;
               var40 = var47;
               var42 = var49;
               var44 = var51;
            }
         }

         double var58 = var38 > 0.0 ? var36 / (2.0 * var38) : 0.0;
         if (var58 >= 3.0 * var1) {
            return 0;
         } else {
            int var48 = (int)Mth.clamp(Math.ceil(2.0 * var38 / (3.0 * var1)), 1.0, 8.0);
            double var61 = Math.sqrt(var40 * var40 + var42 * var42 + var44 * var44);

            for (int var63 = 0; var63 < var48; var63++) {
               double var52 = var48 != 1 && !(var61 <= 0.0) ? ((var63 + 0.5) / var48 * 2.0 - 1.0) * var38 * var57 / var61 : 0.0;
               var3[3 * var63] = var4 + var52 * var40;
               var3[3 * var63 + 1] = var6 + var52 * var42;
               var3[3 * var63 + 2] = var8 + var52 * var44;
            }

            var3[3 * var48] = var36;
            return var48;
         }
      } else {
         return 0;
      }
   }

   static int last(int var0, int var1) {
      int var2 = first(var1);
      int var3 = var2;

      while (var3 < var2 + 7 - 1 && size(Math.min(var0, var1), var3 + 1) >= 2) {
         var3++;
      }

      return var3;
   }

   static int size(int var0, int var1) {
      for (int var2 = 0; var2 < var1; var2++) {
         var0 = (var0 + 1) / 2;
      }

      return Math.max(1, var0);
   }

   static FxBloom.Image down(FxBloom.Image var0) {
      FxBloom.Image var1 = FxBloom.Image.of((var0.w + 1) / 2, (var0.h + 1) / 2);

      for (int var2 = 0; var2 < var1.h; var2++) {
         for (int var3 = 0; var3 < var1.w; var3++) {
            double var4 = 2 * var3 + 1;
            double var6 = 2 * var2 + 1;
            double var8 = var0.sample(var4, var6);
            double var10 = var0.sample(var4 - 2.0, var6 + 2.0)
               + var0.sample(var4 + 2.0, var6 + 2.0)
               + var0.sample(var4 - 2.0, var6 - 2.0)
               + var0.sample(var4 + 2.0, var6 - 2.0);
            double var12 = var0.sample(var4, var6 + 2.0) + var0.sample(var4 - 2.0, var6) + var0.sample(var4 + 2.0, var6) + var0.sample(var4, var6 - 2.0);
            double var14 = var0.sample(var4 - 1.0, var6 + 1.0)
               + var0.sample(var4 + 1.0, var6 + 1.0)
               + var0.sample(var4 - 1.0, var6 - 1.0)
               + var0.sample(var4 + 1.0, var6 - 1.0);
            var1.v[var2 * var1.w + var3] = (float)(var8 * 0.125 + var10 * 0.03125 + var12 * 0.0625 + var14 * 0.125);
         }
      }

      return var1;
   }

   static FxBloom.Image tent(FxBloom.Image var0, int var1, int var2) {
      FxBloom.Image var3 = FxBloom.Image.of(var1, var2);

      for (int var4 = 0; var4 < var2; var4++) {
         for (int var5 = 0; var5 < var1; var5++) {
            double var6 = (var5 + 0.5) / 2.0;
            double var8 = (var4 + 0.5) / 2.0;
            double var10 = var0.sample(var6 - 1.0, var8 - 1.0)
               + var0.sample(var6 + 1.0, var8 - 1.0)
               + var0.sample(var6 - 1.0, var8 + 1.0)
               + var0.sample(var6 + 1.0, var8 + 1.0);
            double var12 = var0.sample(var6, var8 - 1.0) + var0.sample(var6 - 1.0, var8) + var0.sample(var6 + 1.0, var8) + var0.sample(var6, var8 + 1.0);
            var3.v[var4 * var1 + var5] = (float)((var10 + 2.0 * var12 + 4.0F * var0.sample(var6, var8)) / 16.0);
         }
      }

      return var3;
   }

   static FxBloom.Image light(FxBloom.Image var0, int var1, int var2, int var3) {
      float[] var4 = new float[1];
      outputUniforms((var1x, var2x) -> {
         if (var1x.equals("BloomStep")) {
            var4[0] = var2x[2];
         }
      }, size(var1, 1), size(var2, 1), var3, size(var1, var3), size(var2, var3), 0, 0);
      FxBloom.Image var5 = FxBloom.Image.of(var1, var2);

      for (int var6 = 0; var6 < var5.v.length; var6++) {
         var5.v[var6] = var0.v[var6] * var4[0];
      }

      return var5;
   }

   static double bspline(FxBloom.Image var0, double var1, double var3) {
      double var5 = var1 - 0.5;
      double var7 = var3 - 0.5;
      int var9 = (int)Math.floor(var5);
      int var10 = (int)Math.floor(var7);
      double[] var11 = basis(var5 - var9);
      double[] var12 = basis(var7 - var10);
      double var13 = 0.0;

      for (int var15 = 0; var15 < 4; var15++) {
         for (int var16 = 0; var16 < 4; var16++) {
            var13 += var11[var16] * var12[var15] * var0.at(var9 - 1 + var16, var10 - 1 + var15);
         }
      }

      return var13;
   }

   static double[] basis(double var0) {
      double var2 = var0 * var0;
      double var4 = var2 * var0;
      return new double[]{
         (-var4 + 3.0 * var2 - 3.0 * var0 + 1.0) / 6.0, (3.0 * var4 - 6.0 * var2 + 4.0) / 6.0, (-3.0 * var4 + 3.0 * var2 + 3.0 * var0 + 1.0) / 6.0, var4 / 6.0
      };
   }

   static FxBloom.Image halo(FxBloom.Image var0, int var1, int var2, int var3) {
      int var4 = first(var2);
      int var5 = last(var1, var2);
      int var6 = var5 - var4 + 1;
      float[] var7 = new float[1];
      gatherUniforms((var1x, var2x) -> var7[0] = var2x[0], var6);
      FxBloom.Image[] var8 = new FxBloom.Image[var5 + 1];
      var8[var3] = var0;

      for (int var9 = var3 + 1; var9 <= var5; var9++) {
         var8[var9] = down(var8[var9 - 1]);
      }

      FxBloom.Image var18 = var8[var4];
      FxBloom.Image var10 = FxBloom.Image.of(var18.w, var18.h);

      for (int var11 = 0; var11 < var18.h; var11++) {
         for (int var12 = 0; var12 < var18.w; var12++) {
            double var13 = 0.0;

            for (int var15 = var4; var15 <= var5; var15++) {
               double var16 = 1 << var15 - var4;
               var13 += bspline(var8[var15], (var12 + 0.5) / var16, (var11 + 0.5) / var16);
            }

            var10.v[var11 * var18.w + var12] = (float)(var13 / var7[0]);
         }
      }

      FxBloom.Image var19 = var10;

      for (int var20 = var4 - 1; var20 >= 1; var20--) {
         var19 = tent(var19, size(var1, var20), size(var2, var20));
      }

      FxBloom.Image var21 = FxBloom.Image.of(var1, var2);

      for (int var22 = 0; var22 < var2; var22++) {
         for (int var14 = 0; var14 < var1; var14++) {
            var21.v[var22 * var1 + var14] = var19.sample((var14 + 0.5) / 2.0, (var22 + 0.5) / 2.0);
         }
      }

      return var21;
   }

   static void gatherUniforms(FxBloom.Uniforms var0, int var1) {
      var0.set("BloomCount", var1);
   }

   static void outputUniforms(FxBloom.Uniforms var0, int var1, int var2, int var3, int var4, int var5, int var6, int var7) {
      var0.set("BloomStep", 1.0F / var1, 1.0F / var2, 0.12F, 0.0F);
      var0.set("BloomFrom", var6, var7);
      var0.set("BloomCover", 1.0F / ((1 << var3) * var4), 1.0F / ((1 << var3) * var5));
   }

   private static FxBloom.Uniforms of(ShaderInstance var0) {
      return (var1, var2) -> {
         AbstractUniform var3 = var0.safeGetUniform(var1);
         switch (var2.length) {
            case 1:
               var3.set(var2[0]);
               break;
            case 2:
               var3.set(var2[0], var2[1]);
               break;
            case 3:
               var3.set(var2[0], var2[1], var2[2]);
               break;
            default:
               var3.set(var2[0], var2[1], var2[2], var2[3]);
         }
      };
   }

   static void draw(FxQuads var0, ShaderInstance var1, Matrix4f var2) {
      InboundConfig.Client.Bloom var3 = quality();
      if (var3 != InboundConfig.Client.Bloom.OFF && var0.glows() && ready()) {
         int var4 = GlStateManager._getInteger(36006);
         GL11.glGetIntegerv(2978, VIEWPORT);
         int var5 = VIEWPORT[0] + VIEWPORT[2];
         int var6 = VIEWPORT[1] + VIEWPORT[3];
         int var7 = glowLevel(var6, var3);
         if (var5 > 0 && var6 > 0 && target(var5, var6, var7) && inFrame(var0.glowBox(), var2)) {
            int var8 = GPU.begin();
            int var9 = PASS.begin();
            GlStateManager._glBindFramebuffer(36009, fbo);
            GlStateManager._viewport(0, 0, LEVEL_W[var7], LEVEL_H[var7]);
            GL30.glClearBufferfv(6144, 0, ZERO);
            GL30.glClearBufferfv(6144, 1, ZERO);
            var1.safeGetUniform("FxGlowPass").set(1.0F, (float)var5 / LEVEL_W[var7]);
            boolean var10 = var0.drawGlow(var1);
            var1.safeGetUniform("FxGlowPass").set(0.0F, 1.0F);
            PASS.end(var9);
            if (var10) {
               halo(var4, var5, var6, var7);
            }

            GlStateManager._glBindFramebuffer(36009, var4);
            GlStateManager._viewport(VIEWPORT[0], VIEWPORT[1], VIEWPORT[2], VIEWPORT[3]);
            RenderSystem.enableBlend();
            RenderSystem.blendFuncSeparate(SourceFactor.ONE, DestFactor.ONE_MINUS_SRC_ALPHA, SourceFactor.ONE, DestFactor.ONE_MINUS_SRC_ALPHA);
            RenderSystem.enableDepthTest();
            GPU.end(var8);
         }
      }
   }

   static boolean inFrame(float[] var0, Matrix4f var1) {
      double var2 = 1.0;
      double var4 = 1.0;
      double var6 = -1.0;
      double var8 = -1.0;

      for (int var10 = 0; var10 < 8; var10++) {
         var1.transform(CORNER.set(var0[(var10 & 1) == 0 ? 0 : 3], var0[(var10 & 2) == 0 ? 1 : 4], var0[(var10 & 4) == 0 ? 2 : 5], 1.0F));
         if (CORNER.w < 0.001F) {
            return true;
         }

         var2 = Math.min(var2, (double)(CORNER.x / CORNER.w));
         var4 = Math.min(var4, (double)(CORNER.y / CORNER.w));
         var6 = Math.max(var6, (double)(CORNER.x / CORNER.w));
         var8 = Math.max(var8, (double)(CORNER.y / CORNER.w));
      }

      return var6 > -1.0 && var2 < 1.0 && var8 > -1.0 && var4 < 1.0;
   }

   private static void halo(int var0, int var1, int var2, int var3) {
      int var4 = first(var2);
      int var5 = last(var1, var2);
      int var6 = var5 - var4 + 1;
      lastFirst = var4;
      lastLast = var5;
      int var7 = PYRAMID.begin();
      RenderSystem.disableDepthTest();
      RenderSystem.depthMask(false);
      RenderSystem.disableBlend();
      triangle();
      begin(down, LEVEL[var3]);

      for (int var8 = var3 + 1; var8 <= var5; var8++) {
         pass(down, var8, LEVEL[var8 - 1], LEVEL_W[var8 - 1], LEVEL_H[var8 - 1]);
      }

      ShaderInstance var11 = gather;

      for (int var9 = 0; var9 < 7; var9++) {
         var11.setSampler("Sampler" + var9, LEVEL[var4 + Math.min(var9, var6 - 1)]);
      }

      gatherUniforms(of(var11), var6);
      ShaderDefaults.bind(var11);
      GlStateManager._glBindFramebuffer(36009, gatheredFbo);
      GlStateManager._viewport(0, 0, LEVEL_W[var4], LEVEL_H[var4]);
      GL11.glDrawArrays(4, 0, 3);
      begin(up, gathered);

      for (int var12 = var4 - 1; var12 >= 1; var12--) {
         int var10 = var12 == var4 - 1 ? gathered : LEVEL[var12 + 1];
         pass(up, var12, var10, LEVEL_W[var12 + 1], LEVEL_H[var12 + 1]);
      }

      PYRAMID.end(var7);
      int var13 = OUT.begin();
      GlStateManager._glBindFramebuffer(36009, var0);
      GlStateManager._viewport(VIEWPORT[0], VIEWPORT[1], VIEWPORT[2], VIEWPORT[3]);
      RenderSystem.enableBlend();
      RenderSystem.blendFuncSeparate(SourceFactor.ONE, DestFactor.ONE_MINUS_SRC_COLOR, SourceFactor.ZERO, DestFactor.ONE);
      ShaderInstance var14 = out;
      var14.setSampler("Sampler1", cover);
      outputUniforms(of(var14), LEVEL_W[1], LEVEL_H[1], var3, LEVEL_W[var3], LEVEL_H[var3], VIEWPORT[0], VIEWPORT[1]);
      begin(var14, LEVEL[1]);
      GL11.glDrawArrays(4, 0, 3);
      var14.clear();
      GlStateManager._glBindVertexArray(0);
      BufferUploader.invalidate();
      OUT.end(var13);
   }

   private static void begin(ShaderInstance var0, int var1) {
      var0.setSampler("Sampler0", var1);
      ShaderDefaults.bind(var0);
   }

   private static void pass(ShaderInstance var0, int var1, int var2, int var3, int var4) {
      GlStateManager._glBindFramebuffer(36009, LEVEL_FBO[var1]);
      GlStateManager._viewport(0, 0, LEVEL_W[var1], LEVEL_H[var1]);
      Uniform var5 = var0.getUniform("BloomStep");
      if (var5 != null) {
         var5.set(1.0F / var3, 1.0F / var4, 0.0F, 0.0F);
         var5.upload();
      }

      GlStateManager._activeTexture(33984);
      GlStateManager._bindTexture(var2);
      GL11.glDrawArrays(4, 0, 3);
   }

   private static void triangle() {
      if (triangle >= 0) {
         GlStateManager._glBindVertexArray(triangle);
      } else {
         triangle = GlStateManager._glGenVertexArrays();
         GlStateManager._glBindVertexArray(triangle);
         int var0 = GlStateManager._glGenBuffers();
         GlStateManager._glBindBuffer(34962, var0);
         GL15.glBufferData(34962, new float[]{-1.0F, -1.0F, 0.0F, 3.0F, -1.0F, 0.0F, -1.0F, 3.0F, 0.0F}, 35044);
         GlStateManager._enableVertexAttribArray(0);
         GlStateManager._vertexAttribPointer(0, 3, 5126, false, 12, 0L);
      }
   }

   private static boolean target(int var0, int var1, int var2) {
      if (fbo >= 0 && frameW == var0 && frameH == var1 && frameG == var2) {
         return true;
      } else {
         int var3 = GlStateManager._getInteger(36006);
         boolean var4 = true;

         for (int var5 = 1; var5 <= 12; var5++) {
            LEVEL_W[var5] = size(var0, var5);
            LEVEL_H[var5] = size(var1, var5);
            LEVEL[var5] = texture(LEVEL[var5], LEVEL_W[var5], LEVEL_H[var5], 35898);
            if (LEVEL_FBO[var5] < 0) {
               LEVEL_FBO[var5] = GlStateManager.glGenFramebuffers();
            }

            GlStateManager._glBindFramebuffer(36009, LEVEL_FBO[var5]);
            GlStateManager._glFramebufferTexture2D(36009, 36064, 3553, LEVEL[var5], 0);
            var4 &= GL30.glCheckFramebufferStatus(36009) == 36053;
         }

         int var8 = first(var1);
         gathered = texture(gathered, LEVEL_W[var8], LEVEL_H[var8], 35898);
         if (gatheredFbo < 0) {
            gatheredFbo = GlStateManager.glGenFramebuffers();
         }

         GlStateManager._glBindFramebuffer(36009, gatheredFbo);
         GlStateManager._glFramebufferTexture2D(36009, 36064, 3553, gathered, 0);
         var4 &= GL30.glCheckFramebufferStatus(36009) == 36053;
         cover = texture(cover, LEVEL_W[var2], LEVEL_H[var2], 33321);
         if (fbo < 0) {
            fbo = GlStateManager.glGenFramebuffers();
         }

         GlStateManager._glBindFramebuffer(36009, fbo);
         GlStateManager._glFramebufferTexture2D(36009, 36064, 3553, LEVEL[var2], 0);
         GlStateManager._glFramebufferTexture2D(36009, 36065, 3553, cover, 0);
         GL20.glDrawBuffers(new int[]{36064, 36065});
         var4 &= GL30.glCheckFramebufferStatus(36009) == 36053;
         GlStateManager._glBindFramebuffer(36009, var3);
         frameW = var0;
         frameH = var1;
         frameG = var2;
         if (!var4) {
            Inbound.LOG.error("Effects bloom: targets for {}×{} not created, no bloom", var0, var1);
            failed = true;
         }

         return var4;
      }
   }

   private static int texture(int var0, int var1, int var2, int var3) {
      if (var0 < 0) {
         var0 = GlStateManager._genTexture();
         GlStateManager._bindTexture(var0);
         GlStateManager._texParameter(3553, 10241, 9729);
         GlStateManager._texParameter(3553, 10240, 9729);
         GlStateManager._texParameter(3553, 10242, 33071);
         GlStateManager._texParameter(3553, 10243, 33071);
      }

      GlStateManager._bindTexture(var0);
      GlStateManager._texImage2D(3553, 0, var3, var1, var2, 0, 6407, 5126, (IntBuffer)null);
      return var0;
   }

   static void second() {
      GPU.second();
      PASS.second();
      PYRAMID.second();
      OUT.second();
   }

   static String describe() {
      return String.format(
         Locale.ROOT,
         "bloom %s %.3f ms (longest %.3f, %d frames; glow pass %.3f, pyramid %.3f, out %.3f; %dx%d, glow level %d, levels %d-%d)",
         quality(),
         GPU.lastMean,
         GPU.lastMax,
         GPU.lastFrames,
         PASS.lastMean,
         PYRAMID.lastMean,
         OUT.lastMean,
         frameW,
         frameH,
         frameG,
         lastFirst,
         lastLast
      );
   }

   static {
      Arrays.fill(LEVEL, -1);
      Arrays.fill(LEVEL_FBO, -1);
   }

   record Image(float[] v, int w, int h) {
      static FxBloom.Image of(int var0, int var1) {
         return new FxBloom.Image(new float[var0 * var1], var0, var1);
      }

      float at(int var1, int var2) {
         return this.v[Math.max(0, Math.min(this.h - 1, var2)) * this.w + Math.max(0, Math.min(this.w - 1, var1))];
      }

      float sample(double var1, double var3) {
         double var5 = var1 - 0.5;
         double var7 = var3 - 0.5;
         int var9 = (int)Math.floor(var5);
         int var10 = (int)Math.floor(var7);
         double var11 = var5 - var9;
         double var13 = var7 - var10;
         return (float)(
            (this.at(var9, var10) * (1.0 - var11) + this.at(var9 + 1, var10) * var11) * (1.0 - var13)
               + (this.at(var9, var10 + 1) * (1.0 - var11) + this.at(var9 + 1, var10 + 1) * var11) * var13
         );
      }

      double sum() {
         double var1 = 0.0;

         for (float var6 : this.v) {
            var1 += var6;
         }

         return var1;
      }
   }

   interface Uniforms {
      void set(String var1, float... var2);
   }
}
