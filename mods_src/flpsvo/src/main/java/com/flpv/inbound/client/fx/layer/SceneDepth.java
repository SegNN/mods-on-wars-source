package com.flpv.inbound.client.fx.layer;

import com.flpv.inbound.Inbound;
import com.flpv.inbound.client.render.LodDepth;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.BufferBuilder.RenderedBuffer;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryUtil;

public final class SceneDepth {
   @Nullable
   static ShaderInstance shader;
   private static int fbo = -1;
   private static int texture = -1;
   private static int width;
   private static int height;
   private static final LodDepth.View LOD = new LodDepth.View();
   private static final Matrix4f INVERSE = new Matrix4f();
   private static final int[] VIEWPORT = new int[4];
   private static int last;
   private static final boolean DIAG = Boolean.getBoolean("inbound.nukeDiag");
   private static final float[] DIAG_ROWS = new float[]{0.1F, 0.3F, 0.45F, 0.55F, 0.65F, 0.75F, 0.9F};
   private static long nextDiag;
   private static final int WINDOW = -1;

   private SceneDepth() {
   }

   static int sourceMode() {
      return last;
   }

   static int update(Matrix4f var0) {
      ShaderInstance var1 = shader;
      RenderTarget var2 = Minecraft.getInstance().getMainRenderTarget();
      int var3 = var2.getDepthTextureId();
      last = 0;
      if (var1 == null || var3 <= 0) {
         return -1;
      } else if (!ensure(var2.width, var2.height)) {
         return -1;
      } else {
         int var4 = GlStateManager._getInteger(36006);
         GL11.glGetIntegerv(2978, VIEWPORT);
         boolean var5 = LodDepth.current(LOD);
         GlStateManager._glBindFramebuffer(36160, fbo);
         RenderSystem.viewport(0, 0, width, height);
         RenderSystem.disableDepthTest();
         RenderSystem.depthMask(false);
         RenderSystem.disableBlend();
         RenderSystem.setShader(() -> var1);
         RenderSystem.setShaderTexture(0, var3);
         RenderSystem.setShaderTexture(1, var5 ? LOD.texture : var3);
         var1.safeGetUniform("InvProj").set(var0.invert(INVERSE));
         var1.safeGetUniform("LodInvProj").set(var5 ? LOD.inverseProjection : INVERSE);
         var1.safeGetUniform("LodDepth").set(var5 ? 1.0F : 0.0F, LOD.negativeOneToOne ? 1.0F : 0.0F, LOD.empty, var5 && LOD.pinsWorldDepth ? 1.0F : 0.0F);
         var1.safeGetUniform("LodWorld").set(var5 ? LOD.world : -1.0F);
         BufferBuilder var6 = Tesselator.getInstance().getBuilder();
         var6.begin(Mode.QUADS, DefaultVertexFormat.POSITION);
         var6.vertex(-1.0, -1.0, 0.0).endVertex();
         var6.vertex(1.0, -1.0, 0.0).endVertex();
         var6.vertex(1.0, 1.0, 0.0).endVertex();
         var6.vertex(-1.0, 1.0, 0.0).endVertex();
         RenderedBuffer var7 = var6.end();
         if (var7 != null) {
            BufferUploader.drawWithShader(var7);
         }

         GlStateManager._glBindFramebuffer(36160, var4);
         RenderSystem.viewport(VIEWPORT[0], VIEWPORT[1], VIEWPORT[2], VIEWPORT[3]);
         RenderSystem.enableDepthTest();
         last = var5 ? 2 : 1;
         if (DIAG) {
            diag(var3, var2.width, var2.height, var4, var2.frameBufferId);
         }

         return texture;
      }
   }

   private static void diag(int var0, int var1, int var2, int var3, int var4) {
      long var5 = System.currentTimeMillis();
      if (var5 >= nextDiag) {
         nextDiag = var5 + 1000L;
         int[] var7 = attachment(var3);
         int[] var8 = attachment(var4);
         Inbound.LOG
            .info(
               String.format(
                  Locale.ROOT,
                  "Effects layer depth source: main target depth texture %d, drawn framebuffer %d depth %s %d, main framebuffer %d depth %s %d",
                  var0,
                  var3,
                  kind(var7[0]),
                  var7[1],
                  var4,
                  kind(var8[0]),
                  var8[1]
               )
            );
         if (var7[0] == 5890 && var7[1] != var0) {
            float[] var9 = read(var7[1], 6402);
            int var10 = GL11.glGetTexLevelParameteri(3553, 0, 4096);
            int var11 = GL11.glGetTexLevelParameteri(3553, 0, 4097);
            StringBuilder var12 = new StringBuilder(String.format(Locale.ROOT, "Effects layer drawn depth column %dx%d", var10, var11));

            for (float var16 : DIAG_ROWS) {
               int var17 = Math.round((1.0F - var16) * (var11 - 1));
               float var18 = var9 != null && var10 > 0 ? var9[var17 * var10 + var10 / 2] : Float.NaN;
               var12.append(String.format(Locale.ROOT, "; %.2f: %.6f→%.1f", var16, var18, along(INVERSE, 1.0F - 2.0F * var16, var18 * 2.0F - 1.0F)));
            }

            Inbound.LOG.info(var12.toString());
         }

         float[] var26 = read(texture, 6403);
         float[] var27 = read(var0, 6402);
         float[] var28 = last == 2 ? read(LOD.texture, 6402) : null;
         int var29 = last == 2 ? GL11.glGetTexLevelParameteri(3553, 0, 4096) : 0;
         int var30 = last == 2 ? GL11.glGetTexLevelParameteri(3553, 0, 4097) : 0;
         StringBuilder var31 = new StringBuilder(
            String.format(
               Locale.ROOT,
               "Effects layer depth column: frame %dx%d, layer %dx%d, LOD %dx%d, inverse projection z row %.6f %.6f, w row %.6f %.6f",
               var1,
               var2,
               width,
               height,
               var29,
               var30,
               INVERSE.m22(),
               INVERSE.m32(),
               INVERSE.m23(),
               INVERSE.m33()
            )
         );

         for (float var35 : DIAG_ROWS) {
            float var19 = 1.0F - 2.0F * var35;
            int var20 = width / 2;
            int var21 = Math.round((1.0F - var35) * (height - 1));
            float var22 = var27 != null ? var27[var21 * width + var20] : Float.NaN;
            var31.append(String.format(Locale.ROOT, "; %.2f: world %.6f→%.1f", var35, var22, along(INVERSE, var19, var22 * 2.0F - 1.0F)));
            if (var28 != null && var29 > 0) {
               int var23 = var29 / 2;
               int var24 = Math.round((1.0F - var35) * (var30 - 1));
               float var25 = var28[var24 * var29 + var23];
               var31.append(
                  String.format(Locale.ROOT, " lod %.6f→%.1f", var25, along(LOD.inverseProjection, var19, LOD.negativeOneToOne ? var25 * 2.0F - 1.0F : var25))
               );
            }

            var31.append(String.format(Locale.ROOT, " scene %.1f", var26 != null ? var26[var21 * width + var20] : Float.NaN));
         }

         Inbound.LOG.info(var31.toString());
      }
   }

   private static int[] attachment(int var0) {
      if (var0 == 0) {
         return new int[]{-1, 0};
      } else {
         int var1 = GlStateManager._getInteger(36006);
         GlStateManager._glBindFramebuffer(36160, var0);
         int var2 = GL30.glGetFramebufferAttachmentParameteri(36160, 36096, 36048);
         int var3 = var2 == 0 ? 0 : GL30.glGetFramebufferAttachmentParameteri(36160, 36096, 36049);
         GlStateManager._glBindFramebuffer(36160, var1);
         return new int[]{var2, var3};
      }
   }

   private static String kind(int var0) {
      return switch (var0) {
         case -1 -> "window";
         case 0 -> "none";
         case 5890 -> "texture";
         case 36161 -> "renderbuffer";
         default -> "0x" + Integer.toHexString(var0);
      };
   }

   @Nullable
   private static float[] read(int var0, int var1) {
      if (var0 <= 0) {
         return null;
      } else {
         GlStateManager._bindTexture(var0);
         int var2 = GL11.glGetTexLevelParameteri(3553, 0, 4096);
         int var3 = GL11.glGetTexLevelParameteri(3553, 0, 4097);
         if (var2 > 0 && var3 > 0) {
            FloatBuffer var4 = MemoryUtil.memAllocFloat(var2 * var3);

            float[] var5;
            try {
               texImage(var1, var4);
               float[] var6 = new float[var2 * var3];
               var4.get(var6);
               var5 = var6;
            } finally {
               MemoryUtil.memFree(var4);
            }

            return var5;
         } else {
            return null;
         }
      }
   }

   private static void texImage(int var0, FloatBuffer var1) {
      int var2 = GL11.glGetInteger(35053);
      if (var2 != 0) {
         GL15.glBindBuffer(35051, 0);
      }

      try {
         GlStateManager._pixelStore(3333, 4);
         GL11.glGetTexImage(3553, 0, var0, 5126, var1);
      } finally {
         if (var2 != 0) {
            GL15.glBindBuffer(35051, var2);
         }
      }
   }

   private static float along(Matrix4f var0, float var1, float var2) {
      Vector4f var3 = var0.transform(new Vector4f(0.0F, var1, var2, 1.0F));
      return -var3.z / var3.w;
   }

   static String describe() {
      return switch (last) {
         case 1 -> "world";
         case 2 -> "world and LOD (" + LOD.describe() + lodShare() + ")";
         default -> "none";
      };
   }

   private static String lodShare() {
      if (texture >= 0 && width > 0) {
         int var0 = width * height;
         FloatBuffer var1 = MemoryUtil.memAllocFloat(var0);

         String var11;
         try {
            GlStateManager._bindTexture(texture);
            texImage(6403, var1);
            float var3 = Minecraft.getInstance().options.getEffectiveRenderDistance() * 16;
            int var4 = 0;
            float var5 = Float.MAX_VALUE;

            for (int var6 = 0; var6 < var0; var6++) {
               float var7 = var1.get(var6);
               if (var7 > var3 && var7 < 1.0E8F) {
                  var4++;
                  var5 = Math.min(var5, var7);
               }
            }

            if (var4 == 0) {
               return ", no LOD beyond the render distance";
            }

            var11 = String.format(Locale.ROOT, ", LOD beyond the render distance in %.1f%% of the frame, nearest %.0f blocks", 100.0 * var4 / var0, var5);
         } finally {
            MemoryUtil.memFree(var1);
         }

         return var11;
      } else {
         return "";
      }
   }

   private static boolean ensure(int var0, int var1) {
      if (fbo >= 0 && var0 == width && var1 == height) {
         return true;
      } else {
         if (texture < 0) {
            texture = GlStateManager._genTexture();
         }

         if (fbo < 0) {
            fbo = GlStateManager.glGenFramebuffers();
         }

         width = var0;
         height = var1;
         GlStateManager._bindTexture(texture);
         GlStateManager._texParameter(3553, 10241, 9728);
         GlStateManager._texParameter(3553, 10240, 9728);
         GlStateManager._texParameter(3553, 10242, 33071);
         GlStateManager._texParameter(3553, 10243, 33071);
         GlStateManager._texImage2D(3553, 0, 33326, var0, var1, 0, 6403, 5126, (IntBuffer)null);
         int var2 = GlStateManager._getInteger(36006);
         GlStateManager._glBindFramebuffer(36160, fbo);
         GlStateManager._glFramebufferTexture2D(36160, 36064, 3553, texture, 0);
         boolean var3 = GlStateManager.glCheckFramebufferStatus(36160) == 36053;
         GlStateManager._glBindFramebuffer(36160, var2);
         if (!var3) {
            Inbound.LOG.error("Effects layer: depth texture {}×{} not created, no soft edges", var0, var1);
            height = 0;
            width = 0;
            return false;
         } else {
            return true;
         }
      }
   }
}
