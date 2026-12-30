package com.flpv.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public final class FLPVShockwaveRenderer {
   private static final List<FLPVShockwaveRenderer.Shockwave> ACTIVE_SHOCKWAVES = new ArrayList<>();

   private FLPVShockwaveRenderer() {
   }

   public static void addShockwave(double var0, double var2, double var4, float var6) {
      ACTIVE_SHOCKWAVES.add(new FLPVShockwaveRenderer.Shockwave(var0, var2, var4, var6, 24));
   }

   public static void clientTick() {
      if (!ACTIVE_SHOCKWAVES.isEmpty()) {
         Iterator var0 = ACTIVE_SHOCKWAVES.iterator();

         while (var0.hasNext()) {
            FLPVShockwaveRenderer.Shockwave var1 = (FLPVShockwaveRenderer.Shockwave)var0.next();
            var1.age++;
            if (var1.age >= var1.maxAge) {
               var0.remove();
            }
         }
      }
   }

   public static void render(PoseStack var0, Camera var1, float var2) {
      if (!ACTIVE_SHOCKWAVES.isEmpty()) {
         Vec3 var3 = var1.getPosition();
         double var4 = var3.x;
         double var6 = var3.y;
         double var8 = var3.z;
         Tesselator var10 = Tesselator.getInstance();
         BufferBuilder var11 = var10.getBuilder();
         RenderSystem.enableBlend();
         RenderSystem.defaultBlendFunc();
         RenderSystem.disableCull();
         RenderSystem.enableDepthTest();
         RenderSystem.depthMask(false);
         RenderSystem.setShader(GameRenderer::getPositionColorShader);

         for (FLPVShockwaveRenderer.Shockwave var13 : ACTIVE_SHOCKWAVES) {
            float var14 = (var13.age + var2) / var13.maxAge;
            if (!(var14 < 0.0F) && !(var14 >= 1.0F)) {
               float var15 = (float)Math.pow(var14, 0.42);
               float var16 = var13.maxRadius * var15;
               float var17;
               if (var14 < 0.12F) {
                  var17 = var14 / 0.12F;
               } else {
                  var17 = 1.0F - var14;
               }

               if (!(var17 <= 0.005F)) {
                  var0.pushPose();
                  var0.translate(var13.x - var4, var13.y - var6, var13.z - var8);
                  var11.begin(Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
                  byte var18 = 20;
                  byte var19 = 28;
                  Matrix4f var20 = var0.last().pose();

                  for (int var21 = 0; var21 < var18; var21++) {
                     float var22 = (float)(Math.PI * var21 / var18);
                     float var23 = (float)(Math.PI * (var21 + 1) / var18);
                     float var24 = Mth.sin(var22);
                     float var25 = Mth.cos(var22);
                     float var26 = Mth.sin(var23);
                     float var27 = Mth.cos(var23);

                     for (int var28 = 0; var28 < var19; var28++) {
                        float var29 = (float)((Math.PI * 2) * var28 / var19);
                        float var30 = (float)((Math.PI * 2) * (var28 + 1) / var19);
                        float var31 = Mth.sin(var29);
                        float var32 = Mth.cos(var29);
                        float var33 = Mth.sin(var30);
                        float var34 = Mth.cos(var30);
                        float var35 = var16 * var24 * var32;
                        float var36 = var16 * var25;
                        float var37 = var16 * var24 * var31;
                        float var38 = var16 * var24 * var34;
                        float var39 = var16 * var25;
                        float var40 = var16 * var24 * var33;
                        float var41 = var16 * var26 * var34;
                        float var42 = var16 * var27;
                        float var43 = var16 * var26 * var33;
                        float var44 = var16 * var26 * var32;
                        float var45 = var16 * var27;
                        float var46 = var16 * var26 * var31;
                        double var47 = var13.x + (var35 + var41) * 0.5 - var4;
                        double var49 = var13.y + (var36 + var42) * 0.5 - var6;
                        double var51 = var13.z + (var37 + var43) * 0.5 - var8;
                        double var53 = Math.sqrt(var47 * var47 + var49 * var49 + var51 * var51);
                        if (var53 < 0.001) {
                           var53 = 1.0;
                        }

                        var47 /= var53;
                        var49 /= var53;
                        var51 /= var53;
                        double var55 = (var35 + var41) * 0.5 / var16;
                        double var57 = (var36 + var42) * 0.5 / var16;
                        double var59 = (var37 + var43) * 0.5 / var16;
                        double var61 = Math.abs(var55 * var47 + var57 * var49 + var59 * var51);
                        float var63 = (float)Math.pow(1.0 - var61, 1.6);
                        float var64 = (0.08F + var63 * 0.45F) * var17 * 0.75F;
                        var64 = Mth.clamp(var64, 0.0F, 0.65F);
                        float var65 = 0.95F;
                        float var66 = 0.96F;
                        float var67 = 1.0F;
                        var11.vertex(var20, var35, var36, var37).color(var65, var66, var67, var64).endVertex();
                        var11.vertex(var20, var38, var39, var40).color(var65, var66, var67, var64).endVertex();
                        var11.vertex(var20, var41, var42, var43).color(var65, var66, var67, var64).endVertex();
                        var11.vertex(var20, var44, var45, var46).color(var65, var66, var67, var64).endVertex();
                     }
                  }

                  var10.end();
                  var0.popPose();
               }
            }
         }

         RenderSystem.depthMask(true);
         RenderSystem.enableCull();
         RenderSystem.disableBlend();
      }
   }

   private static final class Shockwave {
      final double x;
      final double y;
      final double z;
      final float maxRadius;
      final int maxAge;
      int age;

      Shockwave(double var1, double var3, double var5, float var7, int var8) {
         this.x = var1;
         this.y = var3;
         this.z = var5;
         this.maxRadius = var7;
         this.maxAge = var8;
         this.age = 0;
      }
   }
}
