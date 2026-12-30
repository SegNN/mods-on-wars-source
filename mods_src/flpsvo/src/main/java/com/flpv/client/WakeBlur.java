package com.flpv.client;

import com.flpv.FLPV;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT},
   bus = Bus.MOD
)
public final class WakeBlur {
   private static ShaderInstance shader;
   private static RenderTarget half;
   private static RenderTarget a;
   private static RenderTarget b;
   private static boolean broken;

   private WakeBlur() {
   }

   @SubscribeEvent
   public static void registerShaders(RegisterShadersEvent var0) {
      try {
         var0.registerShader(
            new ShaderInstance(var0.getResourceProvider(), new ResourceLocation("flpv", "wake_blur"), DefaultVertexFormat.POSITION_TEX), var0x -> shader = var0x
         );
      } catch (Exception var2) {
         FLPV.LOGGER.error("[FLPV] the waking blur is off: its shader did not load", var2);
      }
   }

   static void draw(float var0) {
      RenderTarget var1 = Minecraft.getInstance().getMainRenderTarget();
      if (!broken && shader != null && !(var0 < 0.4F) && var1.width >= 16 && var1.height >= 16) {
         try {
            half = sized(half, var1.width / 2, var1.height / 2);
            a = sized(a, var1.width / 4, var1.height / 4);
            b = sized(b, var1.width / 4, var1.height / 4);
            blit(var1, half);
            blit(half, a);
            RenderSystem.disableDepthTest();
            RenderSystem.depthMask(false);
            RenderSystem.disableCull();
            pass(a, b, 1.0F / a.width, 0.0F, var0 / 4.0F, 1.0F);
            pass(b, a, 0.0F, 1.0F / a.height, var0 / 4.0F, 1.0F);
            RenderSystem.colorMask(true, true, true, false);
            pass(a, var1, 0.0F, 0.0F, 0.0F, Math.min(1.0F, var0 / 6.0F));
         } catch (Throwable var6) {
            broken = true;
            FLPV.LOGGER.error("[FLPV] the waking blur is off: it failed to draw", var6);
         } finally {
            RenderSystem.colorMask(true, true, true, true);
            RenderSystem.enableCull();
            RenderSystem.depthMask(true);
            RenderSystem.enableDepthTest();
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            var1.bindWrite(true);
         }
      }
   }

   static void free() {
      for (RenderTarget var3 : new RenderTarget[]{half, a, b}) {
         if (var3 != null) {
            var3.destroyBuffers();
         }
      }

      b = null;
      a = null;
      half = null;
   }

   private static RenderTarget sized(RenderTarget var0, int var1, int var2) {
      if (var0 == null) {
         var0 = new TextureTarget(var1, var2, false, Minecraft.ON_OSX);
      } else {
         if (((RenderTarget)var0).width == var1 && ((RenderTarget)var0).height == var2) {
            return (RenderTarget)var0;
         }

         var0.resize(var1, var2, Minecraft.ON_OSX);
      }

      var0.setFilterMode(9729);
      return (RenderTarget)var0;
   }

   private static void blit(RenderTarget var0, RenderTarget var1) {
      GlStateManager._glBindFramebuffer(36008, var0.frameBufferId);
      GlStateManager._glBindFramebuffer(36009, var1.frameBufferId);
      GlStateManager._glBlitFrameBuffer(0, 0, var0.width, var0.height, 0, 0, var1.width, var1.height, 16384, 9729);
   }

   private static void pass(RenderTarget var0, RenderTarget var1, float var2, float var3, float var4, float var5) {
      var1.bindWrite(true);
      shader.setSampler("SceneSampler", var0.getColorTextureId());
      shader.safeGetUniform("Step").set(var2, var3, var4, var5);
      RenderSystem.setShader(() -> shader);
      BufferBuilder var6 = Tesselator.getInstance().getBuilder();
      var6.begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
      var6.vertex(-1.0, -1.0, 0.0).uv(0.0F, 0.0F).endVertex();
      var6.vertex(1.0, -1.0, 0.0).uv(1.0F, 0.0F).endVertex();
      var6.vertex(1.0, 1.0, 0.0).uv(1.0F, 1.0F).endVertex();
      var6.vertex(-1.0, 1.0, 0.0).uv(0.0F, 1.0F).endVertex();
      BufferUploader.drawWithShader(var6.end());
   }
}
