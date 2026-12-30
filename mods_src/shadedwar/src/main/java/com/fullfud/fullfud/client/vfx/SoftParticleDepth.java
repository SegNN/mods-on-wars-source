package com.fullfud.fullfud.client.vfx;

import com.fullfud.fullfud.core.ModLog;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import org.lwjgl.opengl.GL11;

public final class SoftParticleDepth {
   public static final SoftParticleDepth PARTICLES = new SoftParticleDepth();
   public static final SoftParticleDepth SURFACES = new SoftParticleDepth();
   private TextureTarget target;
   private int sourceDepthTextureId = -1;
   private int sourceDepthFormat = -1;
   private boolean loggedFailure;

   private SoftParticleDepth() {
   }

   public int capture() {
      Minecraft minecraft = Minecraft.getInstance();
      RenderTarget source = minecraft.getMainRenderTarget();
      int depthTexture = source.getDepthTextureId();
      if (depthTexture <= 0) {
         return -1;
      } else {
         int depthFormat = SceneFrameCapture.depthFormat(depthTexture);
         if (this.target == null
            || this.target.width != source.width
            || this.target.height != source.height
            || this.sourceDepthTextureId != depthTexture
            || this.sourceDepthFormat != depthFormat) {
            this.release();

            try {
               this.target = SceneFrameCapture.create(source.width, source.height, depthFormat);
               this.sourceDepthTextureId = depthTexture;
               this.sourceDepthFormat = depthFormat;
            } catch (Throwable var13) {
               this.logOnce("Could not allocate the soft-particle depth copy", var13);
               return -1;
            }
         }

         int drawFramebuffer = GL11.glGetInteger(36006);
         int readFramebuffer = GL11.glGetInteger(36010);
         boolean scissorWasEnabled = GL11.glIsEnabled(3089);
         boolean depthWasWritable = GL11.glGetBoolean(2930);

         byte var9;
         try {
            GlStateManager._disableScissorTest();
            RenderSystem.depthMask(true);
            if (SceneFrameCapture.copyDepth(source, this.target)) {
               return this.target.getDepthTextureId();
            }

            this.logOnce("Soft-particle depth copy failed; particles keep hard depth edges", null);
            var9 = -1;
         } finally {
            GlStateManager._glBindFramebuffer(36008, readFramebuffer);
            GlStateManager._glBindFramebuffer(36009, drawFramebuffer);
            RenderSystem.depthMask(depthWasWritable);
            if (scissorWasEnabled) {
               GlStateManager._enableScissorTest();
            }
         }

         return var9;
      }
   }

   public void release() {
      if (this.target != null) {
         this.target.destroyBuffers();
         this.target = null;
      }

      this.sourceDepthTextureId = -1;
      this.sourceDepthFormat = -1;
   }

   private void logOnce(String message, Throwable throwable) {
      if (!this.loggedFailure) {
         this.loggedFailure = true;
         if (throwable != null) {
            ModLog.warn("[FULLFUD] " + message, throwable);
         } else {
            ModLog.warn("[FULLFUD] " + message);
         }
      }
   }
}
