package com.flpv.inbound.client.fx.layer;

import com.flpv.inbound.Inbound;
import com.flpv.inbound.client.fx.smoke.SmokeGrid;
import com.flpv.inbound.client.render.ShaderDefaults;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.GlStateManager.DestFactor;
import com.mojang.blaze3d.platform.GlStateManager.SourceFactor;
import com.mojang.blaze3d.shaders.ProgramManager;
import com.mojang.blaze3d.shaders.Uniform;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import java.nio.FloatBuffer;
import java.util.Arrays;
import net.minecraft.client.renderer.ShaderInstance;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL32;
import org.lwjgl.system.MemoryUtil;

public final class SmokePass {
   static final int UNIT = 14;
   @Nullable
   static ShaderInstance fill;
   private static int grid = -1;
   private static int blobs = -1;
   private static int clearFbo = -1;
   private static int sliceFbo = -1;
   private static int vao = -1;
   private static int vbo = -1;
   private static boolean failed;
   @Nullable
   private static FloatBuffer blobBuffer;
   @Nullable
   private static FloatBuffer vertexBuffer;
   private static boolean filled;
   private static final int[] VIEWPORT = new int[4];
   private static final Matrix4f CORNER = new Matrix4f();
   private static final Matrix4f BOX_LO = new Matrix4f();
   private static final Matrix4f BOX_HI = new Matrix4f();
   private static final Matrix4f BOX_LO_FAR = new Matrix4f();
   private static final Matrix4f BOX_HI_FAR = new Matrix4f();

   private SmokePass() {
   }

   public static boolean available() {
      return fill != null && !failed;
   }

   public static boolean filled() {
      return filled;
   }

   static void begin() {
      filled = false;
   }

   static boolean fill(SmokeGrid.Frame var0) {
      filled = false;
      ShaderInstance var1 = fill;
      if (var1 != null && !failed && !var0.empty() && ensure()) {
         byte var2 = 64;
         int var3 = 8 * var2;
         blobBuffer.clear();
         blobBuffer.put(var0.blobs, 0, 16384).flip();
         GlStateManager._bindTexture(blobs);
         GlStateManager._pixelStore(3314, 0);
         GlStateManager._pixelStore(3315, 0);
         GlStateManager._pixelStore(3316, 0);
         GL11.glTexSubImage2D(3553, 0, 0, 0, 1024, 4, 6408, 5126, blobBuffer);
         int var4 = var0.layerStart[var3];
         if (vertexBuffer == null || vertexBuffer.capacity() < var4 * 3) {
            if (vertexBuffer != null) {
               MemoryUtil.memFree(vertexBuffer);
            }

            vertexBuffer = MemoryUtil.memAllocFloat(Math.max(var4 * 3, 12288));
         }

         vertexBuffer.clear();
         vertexBuffer.put(var0.vertices, 0, var4 * 3).flip();
         int var5 = GlStateManager._getInteger(36006);
         GL11.glGetIntegerv(2978, VIEWPORT);
         GlStateManager._glBindFramebuffer(36160, clearFbo);
         RenderSystem.viewport(0, 0, 2 * var2, var2);
         RenderSystem.colorMask(true, true, true, true);
         GL11.glClearColor(0.0F, 0.0F, 0.0F, 0.0F);
         GL11.glClear(16384);
         RenderSystem.disableDepthTest();
         RenderSystem.depthMask(false);
         var1.setSampler("Sampler0", blobs);
         var1.safeGetUniform("SmokeCorner").set(cornerMatrix(var0));
         ShaderDefaults.bind(var1);
         RenderSystem.enableBlend();
         RenderSystem.blendFuncSeparate(SourceFactor.ONE, DestFactor.ONE, SourceFactor.ONE, DestFactor.ONE);
         RenderSystem.blendEquation(32774);
         int var6 = Uniform.glGetUniformLocation(var1.getId(), "SmokeSlice");
         GlStateManager._glBindFramebuffer(36160, sliceFbo);
         BufferUploader.invalidate();
         GL30.glBindVertexArray(vao);
         GlStateManager._glBindBuffer(34962, vbo);
         GL15.glBufferData(34962, vertexBuffer, 35040);
         GL20.glVertexAttribPointer(0, 3, 5126, false, 12, 0L);
         GL20.glEnableVertexAttribArray(0);
         boolean var7 = false;

         for (int var8 = 0; var8 < var3; var8++) {
            int var9 = var0.layerStart[var8];
            int var10 = var0.layerStart[var8 + 1] - var9;
            if (var10 != 0) {
               GL30.glFramebufferTextureLayer(36160, 36064, grid, 0, var8);
               if (var8 >= 4 * var2 && !var7) {
                  var1.safeGetUniform("SmokeCorner").set(cornerMatrix(var0, 4));
                  var1.getUniform("SmokeCorner").upload();
                  var7 = true;
               }

               GL20.glUniform4f(var6, var8 / var2 % 4, var8 % var2, 0.0F, 0.0F);
               GL11.glDrawArrays(4, var9, var10);
            }
         }

         GL30.glBindVertexArray(0);
         GlStateManager._glBindBuffer(34962, 0);
         BufferUploader.invalidate();
         var1.clear();
         RenderSystem.disableBlend();
         GlStateManager._glBindFramebuffer(36160, var5);
         RenderSystem.viewport(VIEWPORT[0], VIEWPORT[1], VIEWPORT[2], VIEWPORT[3]);
         filled = true;
         return true;
      } else {
         return false;
      }
   }

   static Matrix4f cornerMatrix(SmokeGrid.Frame var0) {
      return cornerMatrix(var0, 0);
   }

   private static Matrix4f cornerMatrix(SmokeGrid.Frame var0, int var1) {
      CORNER.zero();

      for (int var2 = 0; var2 < 4; var2++) {
         int var3 = 4 * (var1 + var2);
         CORNER.setColumn(var2, new Vector4f(var0.corner[var3], var0.corner[var3 + 1], var0.corner[var3 + 2], var0.corner[var3 + 3]));
      }

      return CORNER;
   }

   static void bind(ShaderInstance var0, @Nullable SmokeGrid.Frame var1) {
      boolean var2 = filled && var1 != null && !var1.empty();
      var0.safeGetUniform("SmokeActive").set(var2 ? 1.0F : 0.0F);
      var0.safeGetUniform("SmokeCascade").set(var2 ? cornerMatrix(var1) : CORNER.zero());
      var0.safeGetUniform("SmokeCascadeFar").set(var2 ? cornerMatrix(var1, 4) : CORNER.zero());
      BOX_LO.zero();
      BOX_HI.zero();
      BOX_LO_FAR.zero();
      BOX_HI_FAR.zero();
      if (var2) {
         var0.safeGetUniform("SmokeMin").set(var1.min[0], var1.min[1], var1.min[2]);
         var0.safeGetUniform("SmokeMax").set(var1.max[0], var1.max[1], var1.max[2]);

         for (int var3 = 0; var3 < 8; var3++) {
            if (SmokeGrid.occupied(var1, var3)) {
               Matrix4f var4 = var3 < 4 ? BOX_LO : BOX_LO_FAR;
               Matrix4f var5 = var3 < 4 ? BOX_HI : BOX_HI_FAR;
               var4.setColumn(var3 % 4, new Vector4f(var1.boxLo[3 * var3], var1.boxLo[3 * var3 + 1], var1.boxLo[3 * var3 + 2], 1.0F));
               var5.setColumn(var3 % 4, new Vector4f(var1.boxHi[3 * var3], var1.boxHi[3 * var3 + 1], var1.boxHi[3 * var3 + 2], 0.0F));
            }
         }
      } else {
         var0.safeGetUniform("SmokeMin").set(0.0F, 0.0F, 0.0F);
         var0.safeGetUniform("SmokeMax").set(0.0F, 0.0F, 0.0F);
      }

      var0.safeGetUniform("SmokeLo").set(BOX_LO);
      var0.safeGetUniform("SmokeHi").set(BOX_HI);
      var0.safeGetUniform("SmokeLoFar").set(BOX_LO_FAR);
      var0.safeGetUniform("SmokeHiFar").set(BOX_HI_FAR);
      int var6 = GlStateManager._getActiveTexture();
      GlStateManager._activeTexture(33998);
      GL11.glBindTexture(32879, var2 ? grid : 0);
      GlStateManager._activeTexture(var6);
      int var7 = GL11.glGetInteger(35725);
      ProgramManager.glUseProgram(var0.getId());
      Uniform.uploadInteger(Uniform.glGetUniformLocation(var0.getId(), "SmokeGrid"), 14);
      ProgramManager.glUseProgram(var7);
   }

   static void unbind() {
      int var0 = GlStateManager._getActiveTexture();
      GlStateManager._activeTexture(33998);
      GL11.glBindTexture(32879, 0);
      GlStateManager._activeTexture(var0);
   }

   private static boolean ensure() {
      if (grid >= 0) {
         return true;
      } else if (failed) {
         return false;
      } else {
         byte var0 = 64;
         int var1 = GlStateManager._getInteger(36006);
         grid = GL11.glGenTextures();
         GL11.glBindTexture(32879, grid);
         GL11.glTexParameteri(32879, 10241, 9729);
         GL11.glTexParameteri(32879, 10240, 9729);
         GL11.glTexParameteri(32879, 10242, 33071);
         GL11.glTexParameteri(32879, 10243, 33071);
         GL11.glTexParameteri(32879, 32882, 33071);
         GL12.glTexImage3D(32879, 0, 34842, 2 * var0, var0, 8 * var0, 0, 6408, 5126, (FloatBuffer)null);
         GL11.glBindTexture(32879, 0);
         blobs = GlStateManager._genTexture();
         GlStateManager._bindTexture(blobs);
         GlStateManager._texParameter(3553, 10241, 9728);
         GlStateManager._texParameter(3553, 10240, 9728);
         GL11.glTexImage2D(3553, 0, 34836, 1024, 4, 0, 6408, 5126, (FloatBuffer)null);
         blobBuffer = MemoryUtil.memAllocFloat(16384);
         clearFbo = GlStateManager.glGenFramebuffers();
         GlStateManager._glBindFramebuffer(36160, clearFbo);
         GL32.glFramebufferTexture(36160, 36064, grid, 0);
         boolean var2 = GlStateManager.glCheckFramebufferStatus(36160) == 36053;
         sliceFbo = GlStateManager.glGenFramebuffers();
         GlStateManager._glBindFramebuffer(36160, sliceFbo);
         GL30.glFramebufferTextureLayer(36160, 36064, grid, 0, 0);
         var2 &= GlStateManager.glCheckFramebufferStatus(36160) == 36053;
         GlStateManager._glBindFramebuffer(36160, var1);
         vao = GL30.glGenVertexArrays();
         vbo = GL15.glGenBuffers();
         if (!var2) {
            failed = true;
            Inbound.LOG.error("Blast smoke grid: render targets not created, blast smoke has no volume");
            return false;
         } else {
            Inbound.LOG
               .info(
                  "Blast smoke grid: {} cascades of {}³ cells ({} m), {} MB",
                  new Object[]{8, Integer.valueOf(var0), Arrays.toString(SmokeGrid.CELL), 2 * var0 * var0 * var0 * 8 * 8 / 1048576}
               );
            return true;
         }
      }
   }
}
