package com.fullfud.fullfud.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

public final class FpvFrameHistory implements AutoCloseable {
   private static final long CAPTURE_INTERVAL = 33333333L;
   private static final long MIN_HISTORY_AGE = 25000000L;
   private static final long MAX_HISTORY_AGE = 200000000L;
   private final int[] textures = new int[2];
   private final int[] framebuffers = new int[2];
   private final long[] capturedAt = new long[2];
   private final boolean[] valid = new boolean[2];
   private int width;
   private int height;
   private int next;
   private long lastCapture;
   private boolean initialized;

   public boolean capture(int liveFramebuffer, int liveWidth, int liveHeight, int feedWidth, int feedHeight, long nowNanos) {
      RenderSystem.assertOnRenderThreadOrInit();
      if (liveFramebuffer > 0 && liveWidth > 0 && liveHeight > 0 && feedWidth > 0 && feedHeight > 0) {
         if (this.width == feedWidth && this.height == feedHeight && this.initialized && nowNanos - this.lastCapture < 33333333L) {
            return true;
         } else {
            int oldRead = GL11.glGetInteger(36010);
            int oldDraw = GL11.glGetInteger(36006);
            int oldTexture = GL11.glGetInteger(32873);
            boolean scissor = GL11.glIsEnabled(3089);

            boolean var13;
            try {
               this.ensureTargets(feedWidth, feedHeight);
               int slot = this.next;
               GL11.glDisable(3089);
               GlStateManager._glBindFramebuffer(36008, liveFramebuffer);
               GlStateManager._glBindFramebuffer(36009, this.framebuffers[slot]);
               if (GL30.glCheckFramebufferStatus(36008) != 36053 || GL30.glCheckFramebufferStatus(36009) != 36053) {
                  this.invalidate();
                  return false;
               }

               GL11.glGetError();
               GlStateManager._glBlitFrameBuffer(0, 0, liveWidth, liveHeight, 0, 0, this.width, this.height, 16384, 9729);
               if (GL11.glGetError() == 0) {
                  this.valid[slot] = true;
                  this.capturedAt[slot] = nowNanos;
                  this.next = 1 - slot;
                  this.lastCapture = nowNanos;
                  this.initialized = true;
                  return true;
               }

               this.invalidate();
               var13 = false;
            } finally {
               GlStateManager._bindTexture(oldTexture);
               GlStateManager._glBindFramebuffer(36008, oldRead);
               GlStateManager._glBindFramebuffer(36009, oldDraw);
               if (scissor) {
                  GL11.glEnable(3089);
               }
            }

            return var13;
         }
      } else {
         this.invalidate();
         return false;
      }
   }

   public int previousTexture(long nowNanos) {
      int chosen = this.eligibleSlot(nowNanos);
      return chosen < 0 ? 0 : this.textures[chosen];
   }

   public long capturedAtOf(int texture) {
      for (int i = 0; i < 2; i++) {
         if (texture != 0 && this.textures[i] == texture && this.valid[i]) {
            return this.capturedAt[i];
         }
      }

      return -1L;
   }

   private int eligibleSlot(long nowNanos) {
      int chosen = -1;

      for (int i = 0; i < 2; i++) {
         long age = nowNanos - this.capturedAt[i];
         if (this.valid[i] && age >= 25000000L && age <= 200000000L && (chosen < 0 || this.capturedAt[i] > this.capturedAt[chosen])) {
            chosen = i;
         }
      }

      return chosen;
   }

   public void invalidate() {
      this.valid[0] = this.valid[1] = false;
      this.initialized = false;
      this.next = 0;
   }

   private void ensureTargets(int feedWidth, int feedHeight) {
      if (this.width != feedWidth || this.height != feedHeight || this.textures[0] == 0) {
         this.close();

         try {
            for (int i = 0; i < 2; i++) {
               this.textures[i] = GL11.glGenTextures();
               GlStateManager._bindTexture(this.textures[i]);
               GL11.glTexParameteri(3553, 10241, 9729);
               GL11.glTexParameteri(3553, 10240, 9729);
               GL11.glTexParameteri(3553, 10242, 33071);
               GL11.glTexParameteri(3553, 10243, 33071);
               GlStateManager._texImage2D(3553, 0, 32856, feedWidth, feedHeight, 0, 6408, 5121, null);
               this.framebuffers[i] = GL30.glGenFramebuffers();
               GlStateManager._glBindFramebuffer(36160, this.framebuffers[i]);
               GL30.glFramebufferTexture2D(36160, 36064, 3553, this.textures[i], 0);
               if (GL30.glCheckFramebufferStatus(36160) != 36053) {
                  throw new IllegalStateException("Incomplete FPV history framebuffer");
               }
            }

            this.width = feedWidth;
            this.height = feedHeight;
         } catch (Throwable var4) {
            this.close();
            throw var4;
         }
      }
   }

   @Override
   public void close() {
      RenderSystem.assertOnRenderThreadOrInit();

      for (int i = 0; i < 2; i++) {
         if (this.textures[i] != 0) {
            GlStateManager._deleteTexture(this.textures[i]);
         }

         if (this.framebuffers[i] != 0) {
            GL30.glDeleteFramebuffers(this.framebuffers[i]);
         }

         this.textures[i] = this.framebuffers[i] = 0;
      }

      this.width = this.height = 0;
      this.invalidate();
   }
}
