package com.flpv.client.kpk;

import com.flpv.client.face.Smoking;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.core.BlockPos;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class TabletRenderer implements AutoCloseable {
   private final TabletWorldRenderer model = new TabletWorldRenderer();
   private TextureTarget target;
   private float seconds = -1.0F;
   private float press;
   private float pressY;
   private boolean pressed;
   private TabletSurfaceView surface;

   public boolean pickupFinished() {
      return this.seconds >= 0.64F;
   }

   public float readingProgress() {
      return TabletViewPose.smooth((this.seconds - 0.37F) / 0.26999998F);
   }

   public float fullscreenProgress() {
      return TabletViewPose.smooth((this.seconds - 0.64F) / 0.23F);
   }

   TabletSurfaceView surfaceView() {
      return this.surface;
   }

   void press(boolean var1, double var2) {
      this.pressed = var1;
      if (var1) {
         this.press = Math.max(this.press, 0.35F);
         this.pressY = (float)(0.5 - var2 / 528.0) * 9.5F;
      }
   }

   public void render(GuiGraphics var1, TabletDesktop var2, int var3, int var4, float var5, float var6) {
      Minecraft var7 = Minecraft.getInstance();
      boolean var8 = this.seconds < 0.0F;
      if (var8) {
         this.seconds = 0.0F;
      } else if (var5 == 0.0F) {
         this.seconds += var6;
      }

      this.press = this.press + ((this.pressed ? 1 : 0) - this.press) * (1.0F - (float)Math.exp(-var6 * (this.pressed ? 38 : 15)));
      float var9 = TabletPose.light(this.seconds, 0.37F, var5);
      var1.flush();
      int var10 = var7.getWindow().getWidth();
      int var11 = var7.getWindow().getHeight();
      if (this.target == null) {
         this.target = new TextureTarget(var10, var11, true, Minecraft.ON_OSX);
         this.target.setClearColor(0.0F, 0.0F, 0.0F, 0.0F);
      } else if (this.target.width != var10 || this.target.height != var11) {
         this.target.resize(var10, var11, Minecraft.ON_OSX);
      }

      Matrix4f var12 = new Matrix4f(RenderSystem.getProjectionMatrix());
      VertexSorting var13 = RenderSystem.getVertexSorting();
      PoseStack var14 = RenderSystem.getModelViewStack();
      var14.pushPose();
      var14.setIdentity();
      RenderSystem.applyModelViewMatrix();

      try {
         float var15 = (float)var10 / var11;
         float var16 = TabletViewPose.readingDistance(var15);
         Matrix4f var17 = new Matrix4f().setPerspective((float)Math.toRadians(40.0), var15, 0.5F, 200.0F);
         TabletPose.Held var18 = TabletPose.near(this.seconds, var5, var16);
         RenderSystem.depthMask(true);
         this.target.clear(Minecraft.ON_OSX);
         this.target.bindWrite(true);
         RenderSystem.setProjectionMatrix(var17, VertexSorting.DISTANCE_TO_ORIGIN);
         RenderSystem.enableDepthTest();
         RenderSystem.depthMask(true);
         RenderSystem.enableCull();
         RenderSystem.disableBlend();
         RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
         Lighting.setupFor3DItems();
         BufferSource var19 = var7.renderBuffers().bufferSource();
         int var20 = var7.level != null && var7.player != null
            ? LevelRenderer.getLightColor(var7.level, BlockPos.containing(var7.player.getEyePosition()))
            : 15728880;
         PoseStack var21 = new PoseStack();
         var21.pushPose();
         var21.translate(var18.at().x, var18.at().y, var18.at().z);
         var21.mulPose(var18.turn());
         var21.scale(16.0F, 16.0F, 16.0F);
         var21.translate(-0.0F, -0.35625F, -0.02125F);
         if (var7.player != null) {
            this.model.dress(var7.player, true);
         }

         this.model.render(var21, TabletWorldRenderer.STILL, var19, null, null, var20);
         var21.popPose();
         if (var7.player != null && !var7.player.isInvisible()) {
            int var22 = LightTexture.pack(Math.max(LightTexture.block(var20), Math.round(8.0F * var9)), LightTexture.sky(var20));
            float var23 = ("slim".equals(var7.player.getModelName()) ? 1.5F : 2.0F) * 0.85F;
            float var24 = 0.05F * (float)Math.sin(this.seconds * 1.6F);
            arm(var21, var19, var22, var7.player, TabletPose.left(var18, var23), true, var24);
            arm(var21, var19, var22, var7.player, TabletPose.right(var18, this.seconds, var5, var23, this.press, this.pressY), false, -var24);
         }

         var19.endBatch();
         this.surface = new TabletSurfaceView(
            glass(var18),
            var17,
            var10,
            var11,
            this.seconds >= 0.64F && var5 == 0.0F ? null : new TabletSurfaceView(glass(TabletPose.near(0.64F, 0.0F, var16)), var17, var10, var11)
         );
         float var40 = var2.fullscreen() * this.readingProgress() * (1.0F - TabletViewPose.smooth(var5 * 3.0F));
         if (var40 > 0.0F) {
            this.surface = this.surface.expandToFullscreen(var40);
         }

         var2.prepareSurface(this.surface);
         var2.render(var6);
         this.target.bindWrite(true);
         RenderSystem.setProjectionMatrix(this.surface.projection(), VertexSorting.DISTANCE_TO_ORIGIN);
         RenderSystem.enableDepthTest();
         RenderSystem.depthMask(true);
         RenderSystem.disableCull();
         RenderSystem.disableBlend();
         RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
         RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
         RenderSystem.setShaderTexture(0, var2.texture());
         texturedQuad(this.surface.glass(), -7.825F, 0.9499998F, 7.825F, 10.45F, 0.355F, true);
         RenderSystem.enableBlend();
         RenderSystem.defaultBlendFunc();
         RenderSystem.colorMask(true, true, true, false);
         RenderSystem.depthMask(false);

         try {
            if (var8 || var9 > 0.0F) {
               var2.renderSurfaceOverlays(this.surface);
            }

            if (var9 < 1.0F) {
               dark(this.surface.glass(), var9, var18);
            }
         } finally {
            RenderSystem.colorMask(true, true, true, true);
            RenderSystem.depthMask(true);
         }
      } finally {
         var7.getMainRenderTarget().bindWrite(true);
         RenderSystem.setProjectionMatrix(var12, var13);
         var14.popPose();
         RenderSystem.applyModelViewMatrix();
         RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
         RenderSystem.enableBlend();
         RenderSystem.defaultBlendFunc();
         RenderSystem.disableDepthTest();
         RenderSystem.depthMask(false);
         RenderSystem.disableCull();
      }

      try {
         RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
         RenderSystem.setShaderTexture(0, this.target.getColorTextureId());
         texturedQuad(var1.pose().last().pose(), 0.0F, 0.0F, var3, var4, 0.0F, false);
      } finally {
         RenderSystem.depthMask(true);
         RenderSystem.enableDepthTest();
         RenderSystem.enableCull();
      }
   }

   private static Matrix4f glass(TabletPose.Held var0) {
      return new Matrix4f().translate(var0.at()).rotate(var0.turn()).translate(-0.0F, -5.7F, -0.34F);
   }

   private static void arm(PoseStack var0, MultiBufferSource var1, int var2, LocalPlayer var3, TabletPose.Arm var4, boolean var5, float var6) {
      Smoking.ownArm(var0, var1, var2, var3, var4.end().add(0.0F, var6, 0.0F), var4.along(), var4.palm(), var5, 0.85F);
   }

   private static void dark(Matrix4f var0, float var1, TabletPose.Held var2) {
      float var3 = -7.825F;
      float var4 = var3 + 15.65F;
      float var5 = 10.45F;
      float var6 = var5 - 9.5F;
      float var7 = 0.359F;
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
      RenderSystem.setShader(GameRenderer::getPositionColorShader);
      BufferBuilder var8 = Tesselator.getInstance().getBuilder();
      var8.begin(Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
      slant(var8, var0, var3, var3, var4, var4, var6, var5, var7, 0.036F, 0.04F, 0.047F, 1.0F - var1);
      Vector3f var9 = var2.turn().transform(new Vector3f(0.0F, 0.0F, 1.0F));
      float var10 = var3 + 15.65F * (0.3F + 1.5F * var9.x);
      float var11 = 0.11F * (1.0F - var1);

      for (int var12 = 0; var12 < 2; var12++) {
         float var13 = var10 + 3.1F * var12;
         float var14 = var12 == 0 ? 2.4F : 0.8F;
         float var15 = 3.2F;
         slant(
            var8,
            var0,
            clamp(var13, var3, var4),
            clamp(var13 + var15, var3, var4),
            clamp(var13 + var15 + var14, var3, var4),
            clamp(var13 + var14, var3, var4),
            var6,
            var5,
            var7 + 0.001F,
            0.8F,
            0.88F,
            1.0F,
            var11
         );
      }

      BufferUploader.drawWithShader(var8.end());
   }

   private static float clamp(float var0, float var1, float var2) {
      return Math.max(var1, Math.min(var2, var0));
   }

   private static void slant(
      BufferBuilder var0,
      Matrix4f var1,
      float var2,
      float var3,
      float var4,
      float var5,
      float var6,
      float var7,
      float var8,
      float var9,
      float var10,
      float var11,
      float var12
   ) {
      var0.vertex(var1, var2, var6, var8).color(var9, var10, var11, var12).endVertex();
      var0.vertex(var1, var5, var6, var8).color(var9, var10, var11, var12).endVertex();
      var0.vertex(var1, var4, var7, var8).color(var9, var10, var11, var12).endVertex();
      var0.vertex(var1, var3, var7, var8).color(var9, var10, var11, var12).endVertex();
   }

   private static void texturedQuad(Matrix4f var0, float var1, float var2, float var3, float var4, float var5, boolean var6) {
      BufferBuilder var7 = Tesselator.getInstance().getBuilder();
      var7.begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
      float var8 = var6 ? 0.0F : 1.0F;
      float var9 = var6 ? 1.0F : 0.0F;
      var7.vertex(var0, var1, var2, var5).uv(0.0F, var8).color(1.0F, 1.0F, 1.0F, 1.0F).endVertex();
      var7.vertex(var0, var3, var2, var5).uv(1.0F, var8).color(1.0F, 1.0F, 1.0F, 1.0F).endVertex();
      var7.vertex(var0, var3, var4, var5).uv(1.0F, var9).color(1.0F, 1.0F, 1.0F, 1.0F).endVertex();
      var7.vertex(var0, var1, var4, var5).uv(0.0F, var9).color(1.0F, 1.0F, 1.0F, 1.0F).endVertex();
      BufferUploader.drawWithShader(var7.end());
   }

   @Override
   public void close() {
      if (this.target != null) {
         this.target.destroyBuffers();
         this.target = null;
      }
   }
}
