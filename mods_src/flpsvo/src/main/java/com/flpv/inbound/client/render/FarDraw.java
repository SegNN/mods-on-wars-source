package com.flpv.inbound.client.render;

import com.mojang.blaze3d.platform.GlStateManager.DestFactor;
import com.mojang.blaze3d.platform.GlStateManager.SourceFactor;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.BufferBuilder.RenderedBuffer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;

public final class FarDraw {
   private static final Matrix4f VIEW_PROJECTION = new Matrix4f();
   private static final Vector3f OFFSET = new Vector3f();

   private FarDraw() {
   }

   public static Vec3 eye(RenderLevelStageEvent var0) {
      Vector3f var1 = eyeOffset(var0.getProjectionMatrix(), ScreenProjection.worldView(), OFFSET);
      return var0.getCamera().getPosition().add(var1.x(), var1.y(), var1.z());
   }

   static Vector3f eyeOffset(Matrix4fc var0, Matrix4fc var1, Vector3f var2) {
      VIEW_PROJECTION.set(var0).mul(var1).perspectiveOrigin(var2);
      return var2.isFinite() ? var2 : var2.zero();
   }

   public static void begin(RenderLevelStageEvent var0, Vec3 var1) {
      PoseStack var2 = RenderSystem.getModelViewStack();
      var2.pushPose();
      var2.setIdentity();
      fromEye(var2.last().pose().mul(ScreenProjection.worldView()), var0, var1);
      RenderSystem.applyModelViewMatrix();
   }

   public static Matrix4f view(RenderLevelStageEvent var0, Vec3 var1, Matrix4f var2) {
      fromEye(var2.set(ScreenProjection.worldView()), var0, var1);
      return var2;
   }

   public static Matrix4f viewProjection(RenderLevelStageEvent var0, Vec3 var1, Matrix4f var2) {
      fromEye(var2.set(var0.getProjectionMatrix()).mul(ScreenProjection.worldView()), var0, var1);
      return var2;
   }

   private static void fromEye(Matrix4f var0, RenderLevelStageEvent var1, Vec3 var2) {
      Vec3 var3 = var1.getCamera().getPosition();
      var0.translate((float)(var2.x - var3.x), (float)(var2.y - var3.y), (float)(var2.z - var3.z));
   }

   public static void end() {
      RenderSystem.getModelViewStack().popPose();
      RenderSystem.applyModelViewMatrix();
      RenderSystem.depthMask(true);
      RenderSystem.enableDepthTest();
      RenderSystem.enableCull();
      RenderSystem.defaultBlendFunc();
      RenderSystem.disableBlend();
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
   }

   public static double fold(double var0, double var2) {
      return var0 > var2 ? var2 / var0 : 1.0;
   }

   public static void setup(ResourceLocation var0, boolean var1) {
      RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
      RenderSystem.setShaderTexture(0, var0);
      blend(var1);
   }

   public static void blend(boolean var0) {
      RenderSystem.enableBlend();
      if (var0) {
         RenderSystem.blendFunc(SourceFactor.SRC_ALPHA, DestFactor.ONE);
      } else {
         RenderSystem.defaultBlendFunc();
      }

      RenderSystem.depthMask(false);
      RenderSystem.enableDepthTest();
      RenderSystem.disableCull();
   }

   public static void billboard(
      BufferBuilder var0,
      Vector3f var1,
      Vector3f var2,
      float var3,
      float var4,
      float var5,
      float var6,
      float var7,
      float var8,
      float var9,
      float var10,
      float var11,
      float var12,
      float var13,
      float var14,
      float var15
   ) {
      float var16 = Mth.cos(var7) * var6;
      float var17 = Mth.sin(var7) * var6;
      float var18 = var1.x() * var16 + var2.x() * var17;
      float var19 = var1.y() * var16 + var2.y() * var17;
      float var20 = var1.z() * var16 + var2.z() * var17;
      float var21 = -var1.x() * var17 + var2.x() * var16;
      float var22 = -var1.y() * var17 + var2.y() * var16;
      float var23 = -var1.z() * var17 + var2.z() * var16;
      var0.vertex(var3 - var18 - var21, var4 - var19 - var22, var5 - var20 - var23).uv(var10, var11).color(var12, var13, var14, var15).endVertex();
      var0.vertex(var3 - var18 + var21, var4 - var19 + var22, var5 - var20 + var23).uv(var10, var9).color(var12, var13, var14, var15).endVertex();
      var0.vertex(var3 + var18 + var21, var4 + var19 + var22, var5 + var20 + var23).uv(var8, var9).color(var12, var13, var14, var15).endVertex();
      var0.vertex(var3 + var18 - var21, var4 + var19 - var22, var5 + var20 - var23).uv(var8, var11).color(var12, var13, var14, var15).endVertex();
   }

   public static void draw(BufferBuilder var0) {
      RenderedBuffer var1 = var0.end();
      if (var1 != null) {
         BufferUploader.drawWithShader(var1);
      }
   }
}
