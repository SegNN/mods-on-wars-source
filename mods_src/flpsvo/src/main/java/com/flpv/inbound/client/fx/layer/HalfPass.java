package com.flpv.inbound.client.fx.layer;

import com.flpv.inbound.Inbound;
import com.flpv.inbound.client.render.ShaderDefaults;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.GlStateManager.DestFactor;
import com.mojang.blaze3d.platform.GlStateManager.SourceFactor;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.BufferBuilder.RenderedBuffer;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.util.Arrays;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4fc;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryUtil;

final class HalfPass {
   static final double WIDE = 24.0;
   static final int TILE = 64;
   @Nullable
   static ShaderInstance depthShader;
   @Nullable
   static ShaderInstance composite;
   private static int accum = -1;
   private static int accumFbo = -1;
   private static int depth = -1;
   private static int depthFbo = -1;
   private static int width;
   private static int height;
   private static int ring;
   private static final int[] cuts = new int[]{-1, -1, -1};
   private static final int[] cutW = new int[3];
   private static final int[] cutH = new int[3];
   private static FloatBuffer cutData = MemoryUtil.memAllocFloat(1);
   private static final int[] rects = new int[]{-1, -1, -1};
   private static final int[] rectRows = new int[3];
   private static FloatBuffer rectData = MemoryUtil.memAllocFloat(4);
   static final int RECT_ROW = 1024;
   private static boolean failed;
   private static final HalfPass.Plan PLAN = new HalfPass.Plan();
   private static boolean[] soft = new boolean[0];
   private static int[] tiles = new int[0];
   private static final int[] VIEWPORT = new int[4];
   private static int lastLow;
   private static int lastFull;
   private static int lastFlushes;
   private static int lastScene = -1;
   private static boolean planned;

   private HalfPass() {
   }

   private static boolean usable(int var0, int var1, int var2) {
      return !failed && depthShader != null && composite != null && var0 >= 0 && var1 >= 4 && var2 >= 4;
   }

   private static boolean begin(int var0, int var1, int var2) {
      if (!usable(var0, var1, var2)) {
         return false;
      } else {
         int var3 = (var1 + 1) / 2;
         int var4 = (var2 + 1) / 2;
         int var5 = GlStateManager._getInteger(36006);
         if (var3 != width || var4 != height || accum < 0) {
            if (accum < 0) {
               accum = GlStateManager._genTexture();
               depth = GlStateManager._genTexture();
               accumFbo = GlStateManager.glGenFramebuffers();
               depthFbo = GlStateManager.glGenFramebuffers();

               for (int var6 = 0; var6 < cuts.length; var6++) {
                  cuts[var6] = GlStateManager._genTexture();
               }

               for (int var7 = 0; var7 < rects.length; var7++) {
                  rects[var7] = GlStateManager._genTexture();
               }
            }

            texture(accum, 34842, 6408, var3, var4);
            texture(depth, 33326, 6403, var3, var4);
            boolean var8 = attach(accumFbo, accum) && attach(depthFbo, depth);
            GlStateManager._glBindFramebuffer(36009, var5);
            if (!var8) {
               Inbound.LOG.error("Effects layer: half-resolution smoke target {}×{} not created, smoke at full resolution", var3, var4);
               failed = true;
               return false;
            }

            width = var3;
            height = var4;
         }

         GL11.glGetIntegerv(2978, VIEWPORT);
         GlStateManager._glBindFramebuffer(36009, depthFbo);
         GlStateManager._viewport(0, 0, width, height);
         RenderSystem.disableBlend();
         int var9 = RenderSystem.getShaderTexture(1);
         RenderSystem.setShaderTexture(1, var0);
         fullScreen(depthShader);
         RenderSystem.setShaderTexture(1, var9);
         GlStateManager._glBindFramebuffer(36009, accumFbo);
         GlStateManager._colorMask(true, true, true, true);
         GlStateManager._clearColor(0.0F, 0.0F, 0.0F, 1.0F);
         GlStateManager._clear(16384, Minecraft.ON_OSX);
         GlStateManager._glBindFramebuffer(36009, var5);
         GlStateManager._viewport(VIEWPORT[0], VIEWPORT[1], VIEWPORT[2], VIEWPORT[3]);
         return true;
      }
   }

   private static void texture(int var0, int var1, int var2, int var3, int var4) {
      GlStateManager._bindTexture(var0);
      GlStateManager._texParameter(3553, 10241, 9728);
      GlStateManager._texParameter(3553, 10240, 9728);
      GlStateManager._texParameter(3553, 10242, 33071);
      GlStateManager._texParameter(3553, 10243, 33071);
      GlStateManager._texImage2D(3553, 0, var1, var3, var4, 0, var2, 5126, (IntBuffer)null);
   }

   private static boolean attach(int var0, int var1) {
      GlStateManager._glBindFramebuffer(36009, var0);
      GlStateManager._glFramebufferTexture2D(36009, 36064, 3553, var1, 0);
      return GL30.glCheckFramebufferStatus(36009) == 36053;
   }

   private static void fullScreen(ShaderInstance var0) {
      BufferBuilder var1 = Tesselator.getInstance().getBuilder();
      var1.begin(Mode.QUADS, DefaultVertexFormat.POSITION);
      var1.vertex(-1.0, -1.0, 0.0).endVertex();
      var1.vertex(1.0, -1.0, 0.0).endVertex();
      var1.vertex(1.0, 1.0, 0.0).endVertex();
      var1.vertex(-1.0, 1.0, 0.0).endVertex();
      RenderedBuffer var2 = var1.end();
      if (var2 != null) {
         ShaderDefaults.apply(var0, Mode.QUADS, RenderSystem.getModelViewMatrix(), RenderSystem.getProjectionMatrix(), Minecraft.getInstance().getWindow());
         ShaderDefaults.bind(var0);
         BufferUploader.draw(var2);
         var0.clear();
      }
   }

   static void draw(FxQuads var0, ShaderInstance var1, int var2, Matrix4fc var3, int var4, int var5) {
      int var6 = var0.size();
      lastFlushes = 0;
      lastFull = 0;
      lastLow = 0;
      planned = false;
      if (var6 != 0) {
         HalfPass.Plan var7 = PLAN;
         if (usable(var2, var4, var5)) {
            if (soft.length < var6) {
               soft = new boolean[Math.max(var6, 2 * soft.length)];
               tiles = new int[4 * soft.length];
            }

            var7.begin((var4 + 64 - 1) / 64, (var5 + 64 - 1) / 64);
            var0.screen(var3, var4, var5, 64, 24.0, soft, tiles);
            var7.classify(soft, tiles, var6);
         }

         if (usable(var2, var4, var5) && var7.any && begin(var2, var4, var5)) {
            int var8 = GlStateManager._getInteger(36006);
            GL11.glGetIntegerv(2978, VIEWPORT);
            uploadCut(var7);
            uploadRects(var7, var6, var4, var5);
            planned = true;
            lastScene = var2;

            try {
               int var9 = rectRows(var6);
               GlStateManager._glBindFramebuffer(36009, var8);
               GlStateManager._viewport(VIEWPORT[0], VIEWPORT[1], VIEWPORT[2], VIEWPORT[3]);
               layerBlend();
               int var10 = var7.late;
               var0.drawRange(var1, 0, var10, -1, 1, cuts[ring], 64, rects[ring], 0);
               if (var7.any) {
                  GlStateManager._glBindFramebuffer(36009, accumFbo);
                  GlStateManager._viewport(0, 0, width, height);
                  RenderSystem.enableBlend();
                  RenderSystem.blendFuncSeparate(SourceFactor.ONE, DestFactor.ONE_MINUS_SRC_ALPHA, SourceFactor.ZERO, DestFactor.ONE_MINUS_SRC_ALPHA);
                  var0.drawRange(var1, 0, var10, depth, 2, cuts[ring], 64, rects[ring], var9);
                  flush(var8, var2);
                  lastFlushes = 1;
               }

               GlStateManager._glBindFramebuffer(36009, var8);
               GlStateManager._viewport(VIEWPORT[0], VIEWPORT[1], VIEWPORT[2], VIEWPORT[3]);
               layerBlend();
               var0.drawRange(var1, var10, var6, -1, 0, -1, 64);

               for (int var11 = 0; var11 < var6; var11++) {
                  if ((var7.where[var11] & 19) != 0) {
                     lastFull++;
                  }

                  if ((var7.where[var11] & 12) != 0) {
                     lastLow++;
                  }
               }
            } finally {
               GlStateManager._glBindFramebuffer(36009, var8);
               GlStateManager._viewport(VIEWPORT[0], VIEWPORT[1], VIEWPORT[2], VIEWPORT[3]);
               layerBlend();
            }
         } else {
            var0.drawRange(var1, 0, var6, -1, 0, -1, 64);
            lastFull = var6;
         }
      }
   }

   private static void layerBlend() {
      RenderSystem.enableBlend();
      RenderSystem.blendFuncSeparate(SourceFactor.ONE, DestFactor.ONE_MINUS_SRC_ALPHA, SourceFactor.ONE, DestFactor.ONE_MINUS_SRC_ALPHA);
   }

   private static void uploadCut(HalfPass.Plan var0) {
      ring = (ring + 1) % cuts.length;
      int var1 = var0.tilesX * var0.tilesY;
      if (cutData.capacity() < var1) {
         MemoryUtil.memFree(cutData);
         cutData = MemoryUtil.memAllocFloat(var1);
      }

      FloatBuffer var2 = cutData;
      var2.clear();
      var2.put(var0.cut, 0, var1).flip();
      if (cutW[ring] != var0.tilesX || cutH[ring] != var0.tilesY) {
         texture(cuts[ring], 33326, 6403, var0.tilesX, var0.tilesY);
         cutW[ring] = var0.tilesX;
         cutH[ring] = var0.tilesY;
      }

      GlStateManager._bindTexture(cuts[ring]);
      GlStateManager._glBindBuffer(35052, 0);
      GlStateManager._pixelStore(3314, 0);
      GlStateManager._pixelStore(3316, 0);
      GlStateManager._pixelStore(3315, 0);
      GlStateManager._pixelStore(3317, 4);
      GL11.glTexSubImage2D(3553, 0, 0, 0, var0.tilesX, var0.tilesY, 6403, 5126, var2);
   }

   private static int rectRows(int var0) {
      return (var0 + 1024 - 1) / 1024;
   }

   private static void uploadRects(HalfPass.Plan var0, int var1, int var2, int var3) {
      int var4 = rectRows(var1);
      int var5 = 8 * var4 * 1024;
      if (rectData.capacity() < var5) {
         MemoryUtil.memFree(rectData);
         rectData = MemoryUtil.memAllocFloat(var5);
      }

      FloatBuffer var6 = rectData;
      var6.clear();

      for (int var7 = 0; var7 < 2; var7++) {
         int var8 = var7 == 0 ? 1 : 4;
         int[] var9 = var7 == 0 ? var0.behind : var0.ahead;

         for (int var10 = 0; var10 < var1; var10++) {
            int var11 = var0.where[var10];
            if ((var11 & var8) != 0) {
               var6.put(-2.0F).put(-2.0F).put(2.0F).put(2.0F);
            } else if (var11 == 10) {
               var6.put(2.0F * var9[4 * var10] * 64.0F / var2 - 1.0F)
                  .put(2.0F * var9[4 * var10 + 1] * 64.0F / var3 - 1.0F)
                  .put(2.0F * Math.min((var9[4 * var10 + 2] + 1) * 64, var2) / var2 - 1.0F)
                  .put(2.0F * Math.min((var9[4 * var10 + 3] + 1) * 64, var3) / var3 - 1.0F);
            } else {
               var6.put(2.0F).put(2.0F).put(-2.0F).put(-2.0F);
            }
         }

         while (var6.position() < 4 * (var7 + 1) * var4 * 1024) {
            var6.put(0.0F);
         }
      }

      var6.flip();
      if (rectRows[ring] < 2 * var4) {
         int var12 = Math.max(2 * var4, 2 * rectRows[ring]);
         GlStateManager._bindTexture(rects[ring]);
         GlStateManager._texParameter(3553, 10241, 9728);
         GlStateManager._texParameter(3553, 10240, 9728);
         GlStateManager._texImage2D(3553, 0, 34836, 1024, var12, 0, 6408, 5126, (IntBuffer)null);
         rectRows[ring] = var12;
      }

      GlStateManager._bindTexture(rects[ring]);
      GL11.glTexSubImage2D(3553, 0, 0, 0, 1024, 2 * var4, 6408, 5126, var6);
   }

   private static void flush(int var0, int var1) {
      ShaderInstance var2 = composite;
      HalfPass.Plan var3 = PLAN;
      int var4 = VIEWPORT[2];
      int var5 = VIEWPORT[3];
      GlStateManager._glBindFramebuffer(36009, var0);
      GlStateManager._viewport(VIEWPORT[0], VIEWPORT[1], VIEWPORT[2], VIEWPORT[3]);
      RenderSystem.enableBlend();
      RenderSystem.blendFuncSeparate(SourceFactor.ONE, DestFactor.SRC_ALPHA, SourceFactor.ZERO, DestFactor.ONE);
      BufferBuilder var6 = Tesselator.getInstance().getBuilder();
      var6.begin(Mode.QUADS, DefaultVertexFormat.POSITION);

      for (int var7 = 0; var7 < var3.tilesY; var7++) {
         int var8 = 0;

         while (var8 < var3.tilesX) {
            if (!var3.laid(var7 * var3.tilesX + var8)) {
               var8++;
            } else {
               int var9 = var8;

               while (var8 < var3.tilesX && var3.laid(var7 * var3.tilesX + var8)) {
                  var8++;
               }

               float var10 = 2.0F * var9 * 64.0F / var4 - 1.0F;
               float var11 = 2.0F * Math.min(var8 * 64, var4) / var4 - 1.0F;
               float var12 = 2.0F * var7 * 64.0F / var5 - 1.0F;
               float var13 = 2.0F * Math.min((var7 + 1) * 64, var5) / var5 - 1.0F;
               var6.vertex(var10, var12, 0.0).endVertex();
               var6.vertex(var11, var12, 0.0).endVertex();
               var6.vertex(var11, var13, 0.0).endVertex();
               var6.vertex(var10, var13, 0.0).endVertex();
            }
         }
      }

      RenderedBuffer var14 = var6.end();
      if (var14 != null) {
         if (var2 == null) {
            var14.release();
         } else {
            int var15 = RenderSystem.getShaderTexture(0);
            int var16 = RenderSystem.getShaderTexture(1);
            int var17 = RenderSystem.getShaderTexture(2);
            int var18 = RenderSystem.getShaderTexture(3);
            RenderSystem.setShaderTexture(0, accum);
            RenderSystem.setShaderTexture(1, depth);
            RenderSystem.setShaderTexture(2, var1);
            RenderSystem.setShaderTexture(3, cuts[ring]);
            var2.safeGetUniform("HalfTile").set(64.0F);
            ShaderDefaults.apply(var2, Mode.QUADS, RenderSystem.getModelViewMatrix(), RenderSystem.getProjectionMatrix(), Minecraft.getInstance().getWindow());
            RenderSystem.disableDepthTest();
            ShaderDefaults.bind(var2);
            BufferUploader.draw(var14);
            var2.clear();
            RenderSystem.enableDepthTest();
            RenderSystem.setShaderTexture(0, var15);
            RenderSystem.setShaderTexture(1, var16);
            RenderSystem.setShaderTexture(2, var17);
            RenderSystem.setShaderTexture(3, var18);
         }
      }
   }

   static boolean drawParts(FxQuads var0, ShaderInstance var1, LayerTimes.PartClock var2) {
      if (!planned) {
         return false;
      } else {
         int var3 = var0.size();
         int var4 = rectRows(var3);
         int var5 = GlStateManager._getInteger(36006);
         int[][] var6 = var0.partRuns();
         var2.start();

         try {
            for (int var7 = 0; var7 < var6.length; var7++) {
               int[] var8 = var6[var7];
               int var9 = 0;
               boolean var10 = false;

               for (byte var11 = 0; var11 < var8.length; var11 += 2) {
                  var9 += var8[var11 + 1];

                  for (int var12 = var8[var11]; var12 < var8[var11] + var8[var11 + 1] && !var10; var12++) {
                     var10 = (PLAN.where[var12] & 12) != 0;
                  }
               }

               int[] var16 = clip(var8, 0, PLAN.late);
               int[] var17 = clip(var8, PLAN.late, var3);
               var2.begin(var7);
               GlStateManager._glBindFramebuffer(36009, var5);
               GlStateManager._viewport(VIEWPORT[0], VIEWPORT[1], VIEWPORT[2], VIEWPORT[3]);
               layerBlend();
               var0.passBegin(var1, -1, 1, cuts[ring], 64, rects[ring], 0);
               FxQuads.multiDraw(var16);
               var0.passEnd(var1, rects[ring], 64);
               var0.passBegin(var1, -1, 0, -1, 64, -1, 0);
               FxQuads.multiDraw(var17);
               var0.passEnd(var1, -1, 64);
               var2.half(var7);
               GlStateManager._glBindFramebuffer(36009, accumFbo);
               GlStateManager._viewport(0, 0, width, height);
               GlStateManager._clearColor(0.0F, 0.0F, 0.0F, 1.0F);
               GlStateManager._clear(16384, Minecraft.ON_OSX);
               RenderSystem.enableBlend();
               RenderSystem.blendFuncSeparate(SourceFactor.ONE, DestFactor.ONE_MINUS_SRC_ALPHA, SourceFactor.ZERO, DestFactor.ONE_MINUS_SRC_ALPHA);
               var0.passBegin(var1, depth, 2, cuts[ring], 64, rects[ring], var4);
               FxQuads.multiDraw(var16);
               var0.passEnd(var1, rects[ring], 64);
               var2.halfDone(var7);
               if (var10) {
                  flush(var5, lastScene);
               }

               var2.end(var7, var9, var8.length / 2);
            }
         } finally {
            GlStateManager._glBindFramebuffer(36009, var5);
            GlStateManager._viewport(VIEWPORT[0], VIEWPORT[1], VIEWPORT[2], VIEWPORT[3]);
            layerBlend();
         }

         return true;
      }
   }

   private static int[] clip(int[] var0, int var1, int var2) {
      int[] var3 = new int[var0.length];
      int var4 = 0;

      for (byte var5 = 0; var5 < var0.length; var5 += 2) {
         int var6 = Math.max(var0[var5], var1);
         int var7 = Math.min(var0[var5] + var0[var5 + 1], var2);
         if (var7 > var6) {
            var3[var4++] = var6;
            var3[var4++] = var7 - var6;
         }
      }

      return Arrays.copyOf(var3, var4);
   }

   static String describe() {
      return String.format(
         Locale.ROOT, "half-resolution smoke %d quads, full %d (a quad over both kinds of tiles counts in each), lays %d", lastLow, lastFull, lastFlushes
      );
   }

   static final class Plan {
      static final int FRAME = 1;
      static final int FRAME_BEHIND = 2;
      static final int TARGET = 4;
      static final int TARGET_FRONT = 8;
      static final int LATE = 16;
      int tilesX;
      int tilesY;
      int late;
      float[] cut = new float[0];
      long[] pending = new long[0];
      boolean any;
      int[] where = new int[0];
      int[] behind = new int[0];
      int[] ahead = new int[0];

      void begin(int var1, int var2) {
         this.tilesX = var1;
         this.tilesY = var2;
         int var3 = var1 * var2;
         int var4 = (var3 + 63) / 64;
         if (this.cut.length < var3) {
            this.cut = new float[var3];
         }

         if (this.pending.length < var4) {
            this.pending = new long[var4];
         }

         Arrays.fill(this.cut, 0, var3, -1.0F);
         Arrays.fill(this.pending, 0L);
         this.any = false;
      }

      void classify(boolean[] var1, int[] var2, int var3) {
         if (this.where.length < var3) {
            this.where = new int[Math.max(var3, 2 * this.where.length)];
            this.behind = new int[4 * this.where.length];
            this.ahead = new int[4 * this.where.length];
         }

         this.late = 0;

         for (int var4 = 0; var4 < var3; var4++) {
            if (var1[var4]) {
               this.late = var4 + 1;
            }
         }

         for (int var18 = this.late; var18 < var3; var18++) {
            this.where[var18] = 16;
         }

         for (int var19 = 0; var19 < this.late; var19++) {
            if (!var1[var19]) {
               for (int var5 = var2[4 * var19 + 1]; var5 <= var2[4 * var19 + 3]; var5++) {
                  for (int var6 = var2[4 * var19]; var6 <= var2[4 * var19 + 2]; var6++) {
                     this.cut[var5 * this.tilesX + var6] = var19;
                  }
               }
            }
         }

         for (int var20 = 0; var20 < this.late; var20++) {
            if (var1[var20] && var2[4 * var20] <= var2[4 * var20 + 2]) {
               boolean var21 = false;
               boolean var22 = false;
               int var7 = Integer.MAX_VALUE;
               int var8 = Integer.MAX_VALUE;
               int var9 = -1;
               int var10 = -1;
               int var11 = Integer.MAX_VALUE;
               int var12 = Integer.MAX_VALUE;
               int var13 = -1;
               int var14 = -1;

               for (int var15 = var2[4 * var20 + 1]; var15 <= var2[4 * var20 + 3]; var15++) {
                  for (int var16 = var2[4 * var20]; var16 <= var2[4 * var20 + 2]; var16++) {
                     int var17 = var15 * this.tilesX + var16;
                     if (var20 <= this.cut[var17]) {
                        var21 = true;
                        var7 = Math.min(var7, var16);
                        var8 = Math.min(var8, var15);
                        var9 = Math.max(var9, var16);
                        var10 = Math.max(var10, var15);
                     } else {
                        var22 = true;
                        var11 = Math.min(var11, var16);
                        var12 = Math.min(var12, var15);
                        var13 = Math.max(var13, var16);
                        var14 = Math.max(var14, var15);
                        this.pending[var17 >>> 6] = this.pending[var17 >>> 6] | 1L << (var17 & 63);
                     }
                  }
               }

               this.any |= var22;
               this.where[var20] = !var22 ? 1 : (!var21 ? 4 : 10);
               this.behind[4 * var20] = var7;
               this.behind[4 * var20 + 1] = var8;
               this.behind[4 * var20 + 2] = var9;
               this.behind[4 * var20 + 3] = var10;
               this.ahead[4 * var20] = var11;
               this.ahead[4 * var20 + 1] = var12;
               this.ahead[4 * var20 + 2] = var13;
               this.ahead[4 * var20 + 3] = var14;
            } else {
               this.where[var20] = 1;
            }
         }
      }

      boolean laid(int var1) {
         return (this.pending[var1 >>> 6] & 1L << (var1 & 63)) != 0L;
      }
   }
}
