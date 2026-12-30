package com.fullfud.fullfud.client.vfx;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

public final class SceneFrameCapture {
   private SceneFrameCapture() {
   }

   public static int depthFormat(int texture) {
      int previous = GL11.glGetInteger(32873);
      GlStateManager._bindTexture(texture);

      int var2;
      try {
         var2 = GL11.glGetTexLevelParameteri(3553, 0, 4099);
      } finally {
         GlStateManager._bindTexture(previous);
      }

      return var2;
   }

   public static TextureTarget create(int width, int height, int depthFormat) {
      TextureTarget target = new TextureTarget(width, height, true, false);

      try {
         int previous = GL11.glGetInteger(32873);
         GlStateManager._bindTexture(target.getDepthTextureId());

         try {
            boolean stencil = depthFormat == 35056 || depthFormat == 36013;
            int type = depthFormat == 36013 ? '趭' : (stencil ? '蓺' : 5126);
            GlStateManager._texImage2D(3553, 0, depthFormat, width, height, 0, stencil ? '蓹' : 6402, type, null);
         } finally {
            GlStateManager._bindTexture(previous);
         }

         target.bindWrite(false);
         target.checkStatus();
         target.setClearColor(0.0F, 0.0F, 0.0F, 0.0F);
         return target;
      } catch (Throwable var11) {
         target.destroyBuffers();
         throw var11;
      }
   }

   public static boolean copy(RenderTarget source, RenderTarget destination) {
      if (source.frameBufferId != destination.frameBufferId
         && source.width == destination.width
         && source.height == destination.height
         && source.getDepthTextureId() > 0
         && destination.getDepthTextureId() > 0
         && depthFormat(source.getDepthTextureId()) == depthFormat(destination.getDepthTextureId())) {
         destination.clear(false);
         GlStateManager._glBindFramebuffer(36008, source.frameBufferId);
         GlStateManager._glBindFramebuffer(36009, destination.frameBufferId);
         if (GL30.glCheckFramebufferStatus(36008) == 36053 && GL30.glCheckFramebufferStatus(36009) == 36053) {
            GL11.glReadBuffer(36064);
            GL11.glDrawBuffer(36064);
            GL11.glGetError();
            GlStateManager._glBlitFrameBuffer(0, 0, source.width, source.height, 0, 0, destination.width, destination.height, 16640, 9728);
            return GL11.glGetError() == 0;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public static boolean copyDepth(RenderTarget source, RenderTarget destination) {
      if (source.frameBufferId != destination.frameBufferId
         && source.width == destination.width
         && source.height == destination.height
         && source.getDepthTextureId() > 0
         && destination.getDepthTextureId() > 0
         && depthFormat(source.getDepthTextureId()) == depthFormat(destination.getDepthTextureId())) {
         GlStateManager._glBindFramebuffer(36008, source.frameBufferId);
         GlStateManager._glBindFramebuffer(36009, destination.frameBufferId);
         if (GL30.glCheckFramebufferStatus(36008) == 36053 && GL30.glCheckFramebufferStatus(36009) == 36053) {
            GL11.glGetError();
            GlStateManager._glBlitFrameBuffer(0, 0, source.width, source.height, 0, 0, destination.width, destination.height, 256, 9728);
            return GL11.glGetError() == 0;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }
}
