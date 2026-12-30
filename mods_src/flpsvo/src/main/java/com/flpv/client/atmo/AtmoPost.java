package com.flpv.client.atmo;

import com.flpv.optics.client.OpticClient;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.logging.LogUtils;
import java.io.IOException;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.EffectInstance;
import net.minecraft.client.renderer.PostPass;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;
import org.slf4j.Logger;

final class AtmoPost {
   private static final Logger LOGGER = LogUtils.getLogger();
   private static PostPass atmosphere;
   private static PostPass enhanceFromMain;
   private static PostPass enhanceFromSwap;
   private static PostPass hand;
   private static PostPass shaderCopy;
   private static PostPass lightsPass;
   private static boolean lightsBroken;
   private static final Matrix4f LIGHTS_ORTHO = new Matrix4f();
   private static TextureTarget swap;
   private static TextureTarget depthKeep;
   private static boolean broken;
   private static boolean hardwareBlit = true;
   private static boolean depthKeepBroken;
   private static boolean depthBlitWarned;
   private static boolean formatsLogged;

   private AtmoPost() {
   }

   static boolean broken() {
      return broken;
   }

   static void release() {
      close(atmosphere);
      close(enhanceFromMain);
      close(enhanceFromSwap);
      close(hand);
      close(shaderCopy);
      close(lightsPass);
      lightsPass = null;
      lightsBroken = false;
      if (swap != null) {
         swap.destroyBuffers();
      }

      if (depthKeep != null) {
         depthKeep.destroyBuffers();
      }

      atmosphere = null;
      enhanceFromMain = null;
      enhanceFromSwap = null;
      hand = null;
      shaderCopy = null;
      swap = null;
      depthKeep = null;
      depthKeepBroken = false;
      broken = false;
   }

   private static void close(PostPass var0) {
      if (var0 != null) {
         var0.close();
      }
   }

   private static boolean ready(Minecraft var0, RenderTarget var1) {
      try {
         ensure(var0, var1);
         return true;
      } catch (RuntimeException | IOException var3) {
         LOGGER.error("The shaders of the mod could not be built; the world is drawn without them", var3);
         release();
         broken = true;
         return false;
      }
   }

   static boolean world(Minecraft var0, float var1, AtmoPost.Look var2, int var3) {
      if (!broken && (var2 != null || var3 >= 0)) {
         RenderTarget var4 = var0.getMainRenderTarget();
         if (!ready(var0, var4)) {
            return false;
         } else {
            GpuTimer.begin();
            saveDepth(var4);
            if (depthKeepBroken && var2 != null) {
               var3 = -1;
            }

            RenderSystem.disableBlend();
            RenderSystem.disableDepthTest();
            RenderSystem.resetTextureMatrix();
            if (var2 != null) {
               EffectInstance var5 = atmosphere.getEffect();
               var5.safeGetUniform("Time").set((float)(var2.seconds() % 4000.0));
               var5.safeGetUniform("Storm").set(var2.storm());
               var5.safeGetUniform("Day").set(var2.day());
               var5.safeGetUniform("Night").set(var2.night());
               var5.safeGetUniform("NightDim").set(FLPVShaders.nightDim());
               var5.safeGetUniform("LampLift").set(FLPVShaders.lampLift());
               var5.safeGetUniform("Indoor").set(var2.indoor());
               var5.safeGetUniform("IndoorFloor").set(FLPVShaders.indoorFloor());
               var5.safeGetUniform("SunPos").set(var2.sunX(), var2.sunY());
               var5.safeGetUniform("SunVisible").set(var2.sunVisible());
               float var6 = Math.max(1.0F, OpticClient.zoom());
               var5.safeGetUniform("NearFar").set(var2.near() / var6, var2.far() / var6);
               var5.safeGetUniform("Pack").set(var2.pack());
               atmosphere.process(var1);
               if (var3 >= 0) {
                  enhanceUniforms(enhanceFromSwap, var3, var2.far());
                  enhanceFromSwap.process(var1);
               } else {
                  copyBack(var4);
               }
            } else {
               enhanceUniforms(enhanceFromMain, var3, var0.gameRenderer.getDepthFar());
               enhanceFromMain.process(var1);
               copyBack(var4);
            }

            restoreDepth(var4);
            var4.bindWrite(true);
            GpuTimer.end();
            return true;
         }
      } else {
         return false;
      }
   }

   static void lights(Minecraft var0, float var1, float[] var2, int var3, float var4, float var5, float var6, boolean var7) {
      if (!broken && !lightsBroken && var3 > 0) {
         RenderTarget var8 = var0.getMainRenderTarget();
         if (ready(var0, var8)) {
            try {
               if (lightsPass == null) {
                  lightsPass = new PostPass(var0.getResourceManager(), "flpv:lights", var8, swap);
                  lightsPass.addAuxAsset("DepthSampler", AtmoPost::worldDepthTexture, var8.width, var8.height);
               }
            } catch (RuntimeException | IOException var10) {
               LOGGER.error("The light of fire could not be built; it is off until the resources reload", var10);
               lightsBroken = true;
               close(lightsPass);
               lightsPass = null;
               return;
            }

            lightsPass.setOrthoMatrix(LIGHTS_ORTHO.setOrtho(0.0F, var8.width, 0.0F, var8.height, 0.1F, 1000.0F));
            if (!var7) {
               saveDepth(var8);
            }

            RenderSystem.disableBlend();
            RenderSystem.disableDepthTest();
            RenderSystem.resetTextureMatrix();
            EffectInstance var9 = lightsPass.getEffect();
            var9.safeGetUniform("NearFar").set(0.05F, var6);
            var9.safeGetUniform("ProjScale").set(var4, var5);
            var9.safeGetUniform("LightN").set((float)var3);
            var9.safeGetUniform("LightData").set(var2);
            lightsPass.process(var1);
            copyBack(var8);
            if (!hardwareBlit) {
               restoreDepth(var8);
            }

            var8.bindWrite(true);
         }
      }
   }

   private static void enhanceUniforms(PostPass var0, int var1, float var2) {
      EffectInstance var3 = var0.getEffect();
      var3.safeGetUniform("Quality").set((float)var1);
      var3.safeGetUniform("Time").set((float)(Util.getMillis() / 1000.0 % 4000.0));
      var3.safeGetUniform("NearFar").set(0.05F, var2);
   }

   static void applyHand(Minecraft var0, float var1, AtmoPost.HandLook var2) {
      if (!broken) {
         RenderTarget var3 = var0.getMainRenderTarget();
         if (ready(var0, var3)) {
            EffectInstance var4 = hand.getEffect();
            var4.safeGetUniform("Storm").set(var2.storm());
            var4.safeGetUniform("Day").set(var2.day());
            var4.safeGetUniform("Night").set(var2.night());
            var4.safeGetUniform("NightDim").set(FLPVShaders.nightDim());
            RenderSystem.disableBlend();
            RenderSystem.disableDepthTest();
            RenderSystem.resetTextureMatrix();
            hand.process(var1);
            copyBack(var3);
            var3.bindWrite(true);
         }
      }
   }

   private static void copyBack(RenderTarget var0) {
      if (hardwareBlit) {
         try {
            blit(swap, var0, 16384);
            return;
         } catch (RuntimeException var2) {
            LOGGER.warn("The hardware copy of the picture was refused, the shader copy is used instead: {}", var2.toString());
            hardwareBlit = false;
         }
      }

      shaderCopy.process(0.0F);
   }

   private static void saveDepth(RenderTarget var0) {
      if (!depthKeepBroken) {
         try {
            blit(var0, depthKeep, 256);
         } catch (RuntimeException var2) {
            depthKeepBroken = true;
         }
      }
   }

   private static void restoreDepth(RenderTarget var0) {
      if (!depthKeepBroken) {
         try {
            blit(depthKeep, var0, 256);
         } catch (RuntimeException var2) {
            depthKeepBroken = true;
         }
      }
   }

   private static void blit(RenderTarget var0, RenderTarget var1, int var2) {
      GlStateManager._glBindFramebuffer(36008, var0.frameBufferId);
      GlStateManager._glBindFramebuffer(36009, var1.frameBufferId);

      while (GL11.glGetError() != 0) {
      }

      GL30.glBlitFramebuffer(0, 0, var0.width, var0.height, 0, 0, var1.width, var1.height, var2, 9728);
      int var3 = GL11.glGetError();
      GlStateManager._glBindFramebuffer(36160, 0);
      if (var3 != 0 && (var2 & 256) != 0) {
         if (!depthBlitWarned) {
            depthBlitWarned = true;
            LOGGER.warn(
               "The depth of the picture could not be copied (GL error 0x{}, main stencil {}, kept stencil {})",
               new Object[]{Integer.toHexString(var3), var0.isStencilEnabled(), var1.isStencilEnabled()}
            );
         }

         throw new IllegalStateException("depth blit refused: 0x" + Integer.toHexString(var3));
      }
   }

   private static int worldDepthTexture() {
      return !depthKeepBroken && depthKeep != null ? depthKeep.getDepthTextureId() : Minecraft.getInstance().getMainRenderTarget().getDepthTextureId();
   }

   private static int depthFormat(RenderTarget var0) {
      try {
         int var1 = GL11.glGetInteger(32873);
         GlStateManager._bindTexture(var0.getDepthTextureId());
         int var2 = GL11.glGetTexLevelParameteri(3553, 0, 4099);
         GlStateManager._bindTexture(var1);
         return var2;
      } catch (RuntimeException var3) {
         return 0;
      }
   }

   private static void ensure(Minecraft var0, RenderTarget var1) throws IOException {
      if (swap == null) {
         swap = new TextureTarget(var1.width, var1.height, false, Minecraft.ON_OSX);
         swap.setClearColor(0.0F, 0.0F, 0.0F, 0.0F);
      } else if (swap.width != var1.width || swap.height != var1.height) {
         swap.resize(var1.width, var1.height, Minecraft.ON_OSX);
      }

      if (depthKeep == null) {
         depthKeep = new TextureTarget(var1.width, var1.height, true, Minecraft.ON_OSX);
      } else if (depthKeep.width != var1.width || depthKeep.height != var1.height) {
         depthKeep.resize(var1.width, var1.height, Minecraft.ON_OSX);
      }

      if (!formatsLogged) {
         formatsLogged = true;
         LOGGER.info(
            "Depth formats of the picture: main 0x{} (stencil {}), kept 0x{} (stencil {})",
            new Object[]{
               Integer.toHexString(depthFormat(var1)), var1.isStencilEnabled(), Integer.toHexString(depthFormat(depthKeep)), depthKeep.isStencilEnabled()
            }
         );
      }

      if (var1.isStencilEnabled() && !depthKeep.isStencilEnabled() && !Boolean.getBoolean("flpv.noStencilMatch")) {
         depthKeep.enableStencil();
      }

      if (atmosphere == null) {
         atmosphere = new PostPass(var0.getResourceManager(), "flpv:atmosphere", var1, swap);
         atmosphere.addAuxAsset("DepthSampler", AtmoPost::worldDepthTexture, var1.width, var1.height);
         enhanceFromMain = new PostPass(var0.getResourceManager(), "flpv:enhance", var1, swap);
         enhanceFromMain.addAuxAsset("DepthSampler", AtmoPost::worldDepthTexture, var1.width, var1.height);
         enhanceFromSwap = new PostPass(var0.getResourceManager(), "flpv:enhance", swap, var1);
         enhanceFromSwap.addAuxAsset("DepthSampler", AtmoPost::worldDepthTexture, var1.width, var1.height);
         hand = new PostPass(var0.getResourceManager(), "flpv:atmosphere_hand", var1, swap);
         hand.addAuxAsset("DepthSampler", var1::getDepthTextureId, var1.width, var1.height);
         shaderCopy = new PostPass(var0.getResourceManager(), "blit", swap, var1);
      }

      Matrix4f var2 = new Matrix4f().setOrtho(0.0F, var1.width, 0.0F, var1.height, 0.1F, 1000.0F);
      atmosphere.setOrthoMatrix(var2);
      enhanceFromMain.setOrthoMatrix(var2);
      enhanceFromSwap.setOrthoMatrix(var2);
      hand.setOrthoMatrix(var2);
      shaderCopy.setOrthoMatrix(var2);
   }

   record HandLook(float storm, float day, float night) {
   }

   record Look(float storm, float day, float night, float sunX, float sunY, float sunVisible, float near, float far, double seconds, float pack, float indoor) {
   }
}
