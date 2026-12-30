package com.flpv.inbound.client.render;

import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import net.minecraft.client.renderer.ShaderInstance;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;

public final class ShaderDefaults {
   private ShaderDefaults() {
   }

   public static void bind(ShaderInstance var0) {
      boolean var1 = GL11.glIsEnabled(3042);
      int var2 = GL11.glGetInteger(32969);
      int var3 = GL11.glGetInteger(32968);
      int var4 = GL11.glGetInteger(32971);
      int var5 = GL11.glGetInteger(32970);
      var0.apply();
      if (var1) {
         RenderSystem.enableBlend();
      } else {
         RenderSystem.disableBlend();
      }

      RenderSystem.blendFuncSeparate(var2, var3, var4, var5);
   }

   public static void apply(ShaderInstance var0, Mode var1, Matrix4f var2, Matrix4f var3, Window var4) {
      for (int var5 = 0; var5 < 12; var5++) {
         var0.setSampler("Sampler" + var5, RenderSystem.getShaderTexture(var5));
      }

      if (var0.MODEL_VIEW_MATRIX != null) {
         var0.MODEL_VIEW_MATRIX.set(var2);
      }

      if (var0.PROJECTION_MATRIX != null) {
         var0.PROJECTION_MATRIX.set(var3);
      }

      if (var0.INVERSE_VIEW_ROTATION_MATRIX != null) {
         var0.INVERSE_VIEW_ROTATION_MATRIX.set(RenderSystem.getInverseViewRotationMatrix());
      }

      if (var0.TEXTURE_MATRIX != null) {
         var0.TEXTURE_MATRIX.set(RenderSystem.getTextureMatrix());
      }

      if (var0.SCREEN_SIZE != null) {
         var0.SCREEN_SIZE.set((float)var4.getWidth(), (float)var4.getHeight());
      }

      if (var0.COLOR_MODULATOR != null) {
         var0.COLOR_MODULATOR.set(RenderSystem.getShaderColor());
      }

      if (var0.GLINT_ALPHA != null) {
         var0.GLINT_ALPHA.set(RenderSystem.getShaderGlintAlpha());
      }

      if (var0.FOG_START != null) {
         var0.FOG_START.set(RenderSystem.getShaderFogStart());
      }

      if (var0.FOG_END != null) {
         var0.FOG_END.set(RenderSystem.getShaderFogEnd());
      }

      if (var0.FOG_COLOR != null) {
         var0.FOG_COLOR.set(RenderSystem.getShaderFogColor());
      }

      if (var0.FOG_SHAPE != null) {
         var0.FOG_SHAPE.set(RenderSystem.getShaderFogShape().getIndex());
      }

      if (var0.GAME_TIME != null) {
         var0.GAME_TIME.set(RenderSystem.getShaderGameTime());
      }

      if (var0.LINE_WIDTH != null && (var1 == Mode.LINES || var1 == Mode.LINE_STRIP)) {
         var0.LINE_WIDTH.set(RenderSystem.getShaderLineWidth());
      }

      RenderSystem.setupShaderLights(var0);
   }
}
