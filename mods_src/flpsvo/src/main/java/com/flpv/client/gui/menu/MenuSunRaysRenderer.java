package com.flpv.client.gui.menu;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.gui.GuiGraphics;

public final class MenuSunRaysRenderer {
   private static final long START_MS = System.currentTimeMillis();
   private static final MenuSunRaysRenderer.RayDefinition[] RAYS = new MenuSunRaysRenderer.RayDefinition[]{
      new MenuSunRaysRenderer.RayDefinition(-62.0F, 18.0F, 0.85F, 28.0F, 0.35F, 6.0F, 0.45F, 0.2F, -1318961),
      new MenuSunRaysRenderer.RayDefinition(-50.0F, 24.0F, 1.15F, 42.0F, 0.42F, 8.0F, 0.58F, 1.1F, -989997),
      new MenuSunRaysRenderer.RayDefinition(-38.0F, 70.0F, 1.4F, 55.0F, 0.28F, 11.0F, 0.36F, 2.4F, -529446),
      new MenuSunRaysRenderer.RayDefinition(-28.0F, 32.0F, 0.95F, 34.0F, 0.5F, 7.0F, 0.62F, 3.7F, -1187376),
      new MenuSunRaysRenderer.RayDefinition(-18.0F, 110.0F, 1.5F, 64.0F, 0.22F, 14.0F, 0.3F, 0.8F, -529446),
      new MenuSunRaysRenderer.RayDefinition(-8.0F, 48.0F, 1.2F, 48.0F, 0.4F, 9.0F, 0.52F, 4.2F, -858411),
      new MenuSunRaysRenderer.RayDefinition(3.0F, 85.0F, 1.35F, 58.0F, 0.32F, 12.0F, 0.38F, 1.9F, -5468),
      new MenuSunRaysRenderer.RayDefinition(14.0F, 22.0F, 0.75F, 30.0F, 0.48F, 6.0F, 0.68F, 5.1F, -1450291),
      new MenuSunRaysRenderer.RayDefinition(24.0F, 56.0F, 1.1F, 45.0F, 0.36F, 10.0F, 0.44F, 3.1F, -924204),
      new MenuSunRaysRenderer.RayDefinition(35.0F, 30.0F, 0.8F, 25.0F, 0.44F, 7.0F, 0.55F, 0.5F, -1516084)
   };

   private MenuSunRaysRenderer() {
   }

   public static void render(GuiGraphics var0, int var1, int var2, float var3) {
      float var4 = ((float)(System.currentTimeMillis() - START_MS) + var3 * 50.0F) / 1000.0F;
      float var5 = var1 * 0.76F + (float)Math.sin(var4 * 0.18F) * 22.0F;
      float var6 = var2 * 0.02F + (float)Math.sin(var4 * 0.14F + 1.2F) * 10.0F;
      float var7 = (float)Math.sin(var4 * 0.08F) * 5.0F;
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();

      for (MenuSunRaysRenderer.RayDefinition var11 : RAYS) {
         float var12 = (float)Math.sin(var4 * var11.swaySpeed + var11.phase) * var11.swayAmp;
         float var13 = 0.6F + 0.4F * (float)Math.sin(var4 * var11.breatheSpeed + var11.phase * 1.5F);
         float var14 = (float)Math.sin(var4 * 0.25F + var11.phase) * 18.0F;
         float var15 = 1.0F + 0.08F * (float)Math.sin(var4 * 0.35F + var11.phase * 0.7F);
         int var16 = (int)(var13 * var11.baseAlpha);
         if (var16 >= 4) {
            int var17 = var16 << 24 | var11.rgb & 16777215;
            byte var18 = 0;
            float var19 = var2 * var11.lengthFactor * var15;
            float var20 = var7 + var11.baseAngle + var12;
            drawRay(var0, var5 + var14, var6, var20, var19, var11.baseWidth, var17, var18);
         }
      }

      int var21 = (int)(42.0 + 20.0 * Math.sin(var4 * 0.65F));
      var0.fill((int)var5 - 48, (int)var6 - 24, (int)var5 + 48, (int)var6 + 48, var21 << 24 | 16247770);
      RenderSystem.disableBlend();
   }

   private static void drawRay(GuiGraphics var0, float var1, float var2, float var3, float var4, float var5, int var6, int var7) {
      PoseStack var8 = var0.pose();
      var8.pushPose();
      var8.translate(var1, var2, 0.0F);
      var8.mulPose(Axis.ZP.rotationDegrees(var3));
      var0.fillGradient((int)(-var5 / 2.0F), 0, (int)(var5 / 2.0F), (int)var4, var6, var7);
      var8.popPose();
   }

   private record RayDefinition(
      float baseAngle, float baseWidth, float lengthFactor, float baseAlpha, float swaySpeed, float swayAmp, float breatheSpeed, float phase, int rgb
   ) {
   }
}
