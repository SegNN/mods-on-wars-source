package com.flpv.client.view;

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
public final class FpLens {
   private static ShaderInstance shader;
   private static RenderTarget copy;
   private static boolean broken;

   private FpLens() {
   }

   @SubscribeEvent
   public static void registerShaders(RegisterShadersEvent var0) {
      try {
         var0.registerShader(
            new ShaderInstance(var0.getResourceProvider(), new ResourceLocation("flpv", "bodycam_lens"), DefaultVertexFormat.POSITION_TEX), var0x -> shader = var0x
         );
      } catch (Exception var2) {
         FLPV.LOGGER.error("[FLPV] the bodycam lens is off: its shader did not load", var2);
      }
   }

   public static void render() {
      Minecraft var0 = Minecraft.getInstance();
      if (!broken
         && shader != null
         && var0.player != null
         && var0.level != null
         && var0.options.getCameraType().isFirstPerson()
         && var0.getCameraEntity() == var0.player
         && !var0.player.isSpectator()
         && !var0.player.isPassenger()) {
         if (FpView.lens()) {
            RenderTarget var1 = var0.getMainRenderTarget();
            if (var1.width > 0 && var1.height > 0) {
               try {
                  if (copy == null) {
                     copy = new TextureTarget(var1.width, var1.height, false, Minecraft.ON_OSX);
                     copy.setFilterMode(9729);
                  } else if (copy.width != var1.width || copy.height != var1.height) {
                     copy.resize(var1.width, var1.height, Minecraft.ON_OSX);
                     copy.setFilterMode(9729);
                  }

                  GlStateManager._glBindFramebuffer(36008, var1.frameBufferId);
                  GlStateManager._glBindFramebuffer(36009, copy.frameBufferId);
                  GlStateManager._glBlitFrameBuffer(0, 0, var1.width, var1.height, 0, 0, var1.width, var1.height, 16384, 9728);
                  var1.bindWrite(true);
                  RenderSystem.disableDepthTest();
                  RenderSystem.depthMask(false);
                  RenderSystem.disableBlend();
                  RenderSystem.disableCull();
                  RenderSystem.colorMask(true, true, true, false);
                  shader.setSampler("SceneSampler", copy.getColorTextureId());
                  shader.safeGetUniform("Lens").set(FpView.distortion(), 0.0F, var1.width, var1.height);
                  RenderSystem.setShader(() -> shader);
                  BufferBuilder var2 = Tesselator.getInstance().getBuilder();
                  var2.begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
                  var2.vertex(-1.0, -1.0, 0.0).uv(0.0F, 0.0F).endVertex();
                  var2.vertex(1.0, -1.0, 0.0).uv(1.0F, 0.0F).endVertex();
                  var2.vertex(1.0, 1.0, 0.0).uv(1.0F, 1.0F).endVertex();
                  var2.vertex(-1.0, 1.0, 0.0).uv(0.0F, 1.0F).endVertex();
                  BufferUploader.drawWithShader(var2.end());
               } catch (Throwable var6) {
                  broken = true;
                  FLPV.LOGGER.error("[FLPV] the bodycam lens is off: it failed to draw", var6);
               } finally {
                  RenderSystem.colorMask(true, true, true, true);
                  RenderSystem.enableCull();
                  RenderSystem.depthMask(true);
                  RenderSystem.enableDepthTest();
                  RenderSystem.defaultBlendFunc();
                  var1.bindWrite(true);
               }
            }
         }
      }
   }
}
