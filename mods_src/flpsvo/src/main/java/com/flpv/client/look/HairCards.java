package com.flpv.client.look;

import com.flpv.client.ui.FLPVPixelCanvas;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;
import org.joml.Vector3f;

final class HairCards {
   private static final HairCards OUT = new HairCards();
   private static final Matrix4f CARD = new Matrix4f();
   private static final Matrix4f VIEW = new Matrix4f();
   private static final Vector3f V = new Vector3f();
   private static final float RAD = (float) (Math.PI / 180.0);
   private BufferBuilder buf;

   private HairCards() {
   }

   static void head(
      FLPVPixelCanvas var0,
      float var1,
      float var2,
      float var3,
      float var4,
      ResourceLocation var5,
      boolean var6,
      float var7,
      float var8,
      float var9,
      float var10
   ) {
      if (!(var0.alpha < 0.02F)) {
         var0.graphics().flush();
         int var11 = Math.round(var0.originX + var1 * var0.k);
         int var12 = Math.round(var0.originY + var2 * var0.k);
         int var13 = Math.round(var0.originX + (var1 + var3) * var0.k);
         int var14 = Math.round(var0.originY + (var2 + var4) * var0.k);
         RenderSystem.enableScissor(
            Math.max(0, var11), Math.max(0, Minecraft.getInstance().getWindow().getHeight() - var14), Math.max(0, var13 - var11), Math.max(0, var14 - var12)
         );

         try {
            RenderSystem.enableDepthTest();
            RenderSystem.depthFunc(515);
            RenderSystem.depthMask(true);
            RenderSystem.clear(256, Minecraft.ON_OSX);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableCull();
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, var0.alpha);
            float var15 = var7 * var0.k;
            VIEW.rotationX(var10 * (float) (Math.PI / 180.0)).rotateY(var9 * (float) (Math.PI / 180.0)).rotateX((float) Math.PI).translate(0.0F, -var8, 0.0F);
            CARD.set(var0.pose().last().pose()).translate((var11 + var13) / 2.0F, (var12 + var14) / 2.0F, 60.0F).scale(var15, -var15, var15).mul(VIEW);
            OUT.begin(var5);
            float var16 = var6 ? 3.0F : 4.0F;
            box(0.0F, 0.0F, 8.0F, 8.0F, 8.0F, -4.0F, -8.0F, -4.0F, 0.0F);
            box(16.0F, 16.0F, 8.0F, 12.0F, 4.0F, -4.0F, 0.0F, -2.0F, 0.0F);
            box(40.0F, 16.0F, var16, 12.0F, 4.0F, -4.0F - var16, 0.0F, -2.0F, 0.0F);
            box(32.0F, 48.0F, var16, 12.0F, 4.0F, 4.0F, 0.0F, -2.0F, 0.0F);
            box(32.0F, 0.0F, 8.0F, 8.0F, 8.0F, -4.0F, -8.0F, -4.0F, 0.5F);
            box(16.0F, 32.0F, 8.0F, 12.0F, 4.0F, -4.0F, 0.0F, -2.0F, 0.25F);
            box(40.0F, 32.0F, var16, 12.0F, 4.0F, -4.0F - var16, 0.0F, -2.0F, 0.25F);
            box(48.0F, 48.0F, var16, 12.0F, 4.0F, 4.0F, 0.0F, -2.0F, 0.25F);
            box(0.0F, 16.0F, 4.0F, 12.0F, 4.0F, -3.9F, 12.0F, -2.0F, 0.0F);
            box(16.0F, 48.0F, 4.0F, 12.0F, 4.0F, -0.1F, 12.0F, -2.0F, 0.0F);
            box(0.0F, 32.0F, 4.0F, 12.0F, 4.0F, -3.9F, 12.0F, -2.0F, 0.25F);
            box(0.0F, 48.0F, 4.0F, 12.0F, 4.0F, -0.1F, 12.0F, -2.0F, 0.25F);
            OUT.end();
         } finally {
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            RenderSystem.clear(256, Minecraft.ON_OSX);
            RenderSystem.disableScissor();
         }
      }
   }

   private void begin(ResourceLocation var1) {
      RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
      RenderSystem.setShaderTexture(0, var1);
      this.buf = Tesselator.getInstance().getBuilder();
      this.buf.begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
   }

   private void end() {
      Tesselator.getInstance().end();
   }

   private static float light() {
      VIEW.transformDirection(V).normalize();
      float var0 = 0.162F * V.x + 0.808F * V.y - 0.566F * V.z;
      float var1 = -0.162F * V.x + 0.808F * V.y + 0.566F * V.z;
      return Math.min(1.0F, 0.45F + 0.75F * (Math.max(0.0F, var0) + Math.max(0.0F, var1)));
   }

   private static void box(float var0, float var1, float var2, float var3, float var4, float var5, float var6, float var7, float var8) {
      float var9 = var5 - var8;
      float var10 = var6 - var8;
      float var11 = var7 - var8;
      float var12 = var5 + var2 + var8;
      float var13 = var6 + var3 + var8;
      float var14 = var7 + var4 + var8;
      side(0.0F, 0.0F, -1.0F, var9, var10, var11, var12, var10, var11, var12, var13, var11, var9, var13, var11, var0 + var4, var1 + var4, var2, var3);
      side(
         0.0F, 0.0F, 1.0F, var12, var10, var14, var9, var10, var14, var9, var13, var14, var12, var13, var14, var0 + 2.0F * var4 + var2, var1 + var4, var2, var3
      );
      side(-1.0F, 0.0F, 0.0F, var9, var10, var14, var9, var10, var11, var9, var13, var11, var9, var13, var14, var0, var1 + var4, var4, var3);
      side(1.0F, 0.0F, 0.0F, var12, var10, var11, var12, var10, var14, var12, var13, var14, var12, var13, var11, var0 + var4 + var2, var1 + var4, var4, var3);
      side(0.0F, -1.0F, 0.0F, var9, var10, var14, var12, var10, var14, var12, var10, var11, var9, var10, var11, var0 + var4, var1, var2, var4);
      side(0.0F, 1.0F, 0.0F, var9, var13, var14, var12, var13, var14, var12, var13, var11, var9, var13, var11, var0 + var4 + var2, var1, var2, var4);
   }

   private static void side(
      float var0,
      float var1,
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
      float var12,
      float var13,
      float var14,
      float var15,
      float var16,
      float var17,
      float var18
   ) {
      V.set(var0, var1, var2);
      float var19 = light();
      float var20 = var15 / 64.0F;
      float var21 = var16 / 64.0F;
      float var22 = (var15 + var17) / 64.0F;
      float var23 = (var16 + var18) / 64.0F;
      OUT.buf.vertex(CARD, var3, var4, var5).uv(var20, var21).color(var19, var19, var19, 1.0F).endVertex();
      OUT.buf.vertex(CARD, var6, var7, var8).uv(var22, var21).color(var19, var19, var19, 1.0F).endVertex();
      OUT.buf.vertex(CARD, var9, var10, var11).uv(var22, var23).color(var19, var19, var19, 1.0F).endVertex();
      OUT.buf.vertex(CARD, var12, var13, var14).uv(var20, var23).color(var19, var19, var19, 1.0F).endVertex();
   }
}
