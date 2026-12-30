package com.flpv.inbound.client.fx.layer;

import com.flpv.inbound.Inbound;
import com.google.common.collect.ImmutableMap;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import com.mojang.blaze3d.vertex.BufferBuilder.RenderedBuffer;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.nio.IntBuffer;
import java.util.Arrays;
import net.minecraft.client.renderer.ShaderInstance;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;

public final class SourceProbes {
   static final int WIDTH = 256;
   static final int MAX = 32767;
   static final VertexFormat FORMAT = new VertexFormat(
      ImmutableMap.<String, VertexFormatElement>builder()
         .put("Position", DefaultVertexFormat.ELEMENT_POSITION)
         .put("UV0", DefaultVertexFormat.ELEMENT_UV0)
         .put("Normal", DefaultVertexFormat.ELEMENT_NORMAL)
         .put("Padding", DefaultVertexFormat.ELEMENT_PADDING)
         .build()
   );
   @Nullable
   static ShaderInstance shader;
   private static final int[] VIEWPORT = new int[4];
   private int fbo = -1;
   private int texture = -1;
   private int rows;
   private float[] sources = new float[256];
   private int n;

   void begin() {
      this.n = 0;
   }

   public int add(double var1, double var3, double var5, double var7) {
      if (this.n >= 32767) {
         return 0;
      } else {
         if (4 * (this.n + 1) > this.sources.length) {
            this.sources = Arrays.copyOf(this.sources, this.sources.length * 2);
         }

         int var9 = 4 * this.n;
         this.sources[var9] = (float)var1;
         this.sources[var9 + 1] = (float)var3;
         this.sources[var9 + 2] = (float)var5;
         this.sources[var9 + 3] = (float)var7;
         return ++this.n;
      }
   }

   int update(int var1, PallPass.Frame var2, boolean var3, Matrix4f var4, Matrix4f var5, double var6) {
      ShaderInstance var8 = shader;
      if (this.n != 0 && var8 != null && var1 >= 0 && this.ensure((this.n + 256 - 1) / 256)) {
         int var9 = GlStateManager._getInteger(36006);
         GL11.glGetIntegerv(2978, VIEWPORT);
         GlStateManager._glBindFramebuffer(36160, this.fbo);
         RenderSystem.viewport(0, 0, 256, this.rows);
         RenderSystem.disableDepthTest();
         RenderSystem.depthMask(false);
         RenderSystem.disableBlend();
         RenderSystem.setShader(() -> var8);
         RenderSystem.setShaderTexture(0, var1);
         PallPass.bindFront(var8, var2, var3, var1);
         var8.safeGetUniform("SourceView").set(var4);
         var8.safeGetUniform("SourceProj").set(var5);
         var8.safeGetUniform("ProbeSize").set(256.0F, this.rows);
         var8.safeGetUniform("Pixel").set((float)var6);
         BufferBuilder var10 = Tesselator.getInstance().getBuilder();
         var10.begin(Mode.QUADS, FORMAT);

         for (int var11 = 0; var11 < this.n; var11++) {
            float var12 = this.sources[4 * var11];
            float var13 = this.sources[4 * var11 + 1];
            float var14 = this.sources[4 * var11 + 2];
            float var15 = this.sources[4 * var11 + 3];
            var10.vertex(var12, var13, var14).uv(var15, var11).normal(-1.0F, -1.0F, 0.0F).endVertex();
            var10.vertex(var12, var13, var14).uv(var15, var11).normal(1.0F, -1.0F, 0.0F).endVertex();
            var10.vertex(var12, var13, var14).uv(var15, var11).normal(1.0F, 1.0F, 0.0F).endVertex();
            var10.vertex(var12, var13, var14).uv(var15, var11).normal(-1.0F, 1.0F, 0.0F).endVertex();
         }

         RenderedBuffer var16 = var10.end();
         if (var16 != null) {
            BufferUploader.drawWithShader(var16);
         }

         GlStateManager._glBindFramebuffer(36160, var9);
         RenderSystem.viewport(VIEWPORT[0], VIEWPORT[1], VIEWPORT[2], VIEWPORT[3]);
         RenderSystem.enableDepthTest();
         return this.texture;
      } else {
         return -1;
      }
   }

   private boolean ensure(int var1) {
      if (this.fbo >= 0 && var1 <= this.rows) {
         return true;
      } else {
         if (this.texture < 0) {
            this.texture = GlStateManager._genTexture();
         }

         if (this.fbo < 0) {
            this.fbo = GlStateManager.glGenFramebuffers();
         }

         this.rows = Math.max(var1, 2 * this.rows);
         GlStateManager._bindTexture(this.texture);
         GlStateManager._texParameter(3553, 10241, 9728);
         GlStateManager._texParameter(3553, 10240, 9728);
         GlStateManager._texImage2D(3553, 0, 33321, 256, this.rows, 0, 6403, 5121, (IntBuffer)null);
         int var2 = GlStateManager._getInteger(36006);
         GlStateManager._glBindFramebuffer(36160, this.fbo);
         GlStateManager._glFramebufferTexture2D(36160, 36064, 3553, this.texture, 0);
         boolean var3 = GlStateManager.glCheckFramebufferStatus(36160) == 36053;
         GlStateManager._glBindFramebuffer(36160, var2);
         if (!var3) {
            Inbound.LOG.error("Effects layer: source probe texture {}×{} not created, glare of hidden fire is not dimmed", 256, this.rows);
            this.rows = 0;
            return false;
         } else {
            return true;
         }
      }
   }
}
