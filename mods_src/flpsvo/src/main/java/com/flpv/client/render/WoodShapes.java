package com.flpv.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;

final class WoodShapes {
   static final float RADIUS = 5.1F;
   private static final float[] CUTS = new float[]{-2.8F, 0.0F, 2.8F};
   private static final float KERF = 0.26F;
   private static final ResourceLocation BARK = new ResourceLocation("block/spruce_log");
   private static final ResourceLocation RINGS = new ResourceLocation("block/spruce_log_top");
   private static final ResourceLocation WOOD = new ResourceLocation("block/stripped_spruce_log");
   private static final WoodShapes.Outline ROUND = octagon();
   private static final List<WoodShapes.Outline> BOARDS = boardsOf(ROUND);

   private WoodShapes() {
   }

   private static WoodShapes.Outline octagon() {
      float[][] var0 = new float[8][];
      float var1 = 5.1F / Mth.cos((float) (Math.PI / 8));

      for (int var2 = 0; var2 < 8; var2++) {
         var0[var2] = new float[]{var1 * Mth.cos((var2 + 0.5F) * (float) Math.PI / 4.0F), var1 * Mth.sin((var2 + 0.5F) * (float) Math.PI / 4.0F)};
      }

      return new WoodShapes.Outline(var0, new boolean[8]);
   }

   private static List<WoodShapes.Outline> boardsOf(WoodShapes.Outline var0) {
      ArrayList var1 = new ArrayList();

      for (int var2 = 0; var2 <= CUTS.length; var2++) {
         WoodShapes.Outline var3 = var0;
         if (var2 > 0) {
            var3 = half(var0, CUTS[var2 - 1] + 0.26F, 1.0F);
         }

         if (var2 < CUTS.length) {
            var3 = half(var3, CUTS[var2] - 0.26F, -1.0F);
         }

         var1.add(var3);
      }

      return var1;
   }

   private static WoodShapes.Outline half(WoodShapes.Outline var0, float var1, float var2) {
      ArrayList var3 = new ArrayList();
      ArrayList var4 = new ArrayList();
      int var5 = var0.at.length;

      for (int var6 = 0; var6 < var5; var6++) {
         float[] var7 = var0.at[var6];
         float[] var8 = var0.at[(var6 + 1) % var5];
         boolean var9 = (var7[1] - var1) * var2 >= 0.0F;
         boolean var10 = (var8[1] - var1) * var2 >= 0.0F;
         if (var9) {
            var3.add(var7);
            var4.add(var0.sawn[var6]);
         }

         if (var9 != var10) {
            float var11 = (var1 - var7[1]) / (var8[1] - var7[1]);
            var3.add(new float[]{var7[0] + (var8[0] - var7[0]) * var11, var1});
            var4.add(var9 || var0.sawn[var6]);
            if (!var9) {
               var4.set(var4.size() - 1, var0.sawn[var6]);
            }
         }
      }

      boolean[] var12 = new boolean[var4.size()];

      for (int var13 = 0; var13 < var12.length; var13++) {
         var12[var13] = (Boolean)var4.get(var13);
      }

      return new WoodShapes.Outline(((List<float[]>)var3).toArray(new float[0][]), var12);
   }

   static void trunk(PoseStack var0, VertexConsumer var1, float var2, float var3, int var4, int var5) {
      if (var3 - var2 > 0.01F) {
         prism(ROUND, var0.last(), var1, var2, var3, var4, var5);
      }
   }

   static void boards(PoseStack var0, VertexConsumer var1, float var2, float var3, int var4, int var5) {
      if (var3 - var2 > 0.01F) {
         for (WoodShapes.Outline var7 : BOARDS) {
            prism(var7, var0.last(), var1, var2, var3, var4, var5);
         }
      }
   }

   private static void prism(WoodShapes.Outline var0, Pose var1, VertexConsumer var2, float var3, float var4, int var5, int var6) {
      Function var7 = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS);
      TextureAtlasSprite var8 = (TextureAtlasSprite)var7.apply(BARK);
      TextureAtlasSprite var9 = (TextureAtlasSprite)var7.apply(WOOD);
      TextureAtlasSprite var10 = (TextureAtlasSprite)var7.apply(RINGS);
      int var11 = var0.at.length;

      for (int var12 = 0; var12 < var11; var12++) {
         float[] var13 = var0.at[var12];
         float[] var14 = var0.at[(var12 + 1) % var11];
         float var15 = var14[0] - var13[0];
         float var16 = var14[1] - var13[1];
         float var17 = Mth.sqrt(var15 * var15 + var16 * var16);
         if (!(var17 < 0.01F)) {
            float var18 = var16 / var17;
            float var19 = -var15 / var17;
            TextureAtlasSprite var20 = var0.sawn[var12] ? var9 : var8;
            float var21 = var0.sawn[var12] ? 8.0F - var17 / 2.0F : var12 * 4 % 16;
            float var22 = var21 + Math.min(var17, 16.0F - var21);
            float var23 = var3;

            while (var23 < var4 - 0.01F) {
               float var24 = Math.min(var4, var23 + 16.0F);
               vertex(var1, var2, var23, var13, var20.getU(var21), var20.getV(0.0), 0.0F, var18, var19, var5, var6);
               vertex(var1, var2, var23, var14, var20.getU(var22), var20.getV(0.0), 0.0F, var18, var19, var5, var6);
               vertex(var1, var2, var24, var14, var20.getU(var22), var20.getV(var24 - var23), 0.0F, var18, var19, var5, var6);
               vertex(var1, var2, var24, var13, var20.getU(var21), var20.getV(var24 - var23), 0.0F, var18, var19, var5, var6);
               var23 = var24;
            }
         }
      }

      for (byte var25 = 1; var25 + 1 < var11; var25 += 2) {
         float[] var26 = var0.at[0];
         float[] var27 = var0.at[var25];
         float[] var28 = var0.at[var25 + 1];
         float[] var29 = var25 + 2 < var11 ? var0.at[var25 + 2] : var28;
         end(var1, var2, var4, new float[][]{var26, var27, var28, var29}, 1.0F, var10, var5, var6);
         end(var1, var2, var3, new float[][]{var26, var29, var28, var27}, -1.0F, var10, var5, var6);
      }
   }

   private static void end(Pose var0, VertexConsumer var1, float var2, float[][] var3, float var4, TextureAtlasSprite var5, int var6, int var7) {
      float var8 = 1.4509804F;

      for (float[] var12 : var3) {
         vertex(var0, var1, var2, var12, var5.getU(8.0 + var12[1] * var8), var5.getV(8.0 - var12[0] * var8), var4, 0.0F, 0.0F, var6, var7);
      }
   }

   private static void vertex(
      Pose var0, VertexConsumer var1, float var2, float[] var3, float var4, float var5, float var6, float var7, float var8, int var9, int var10
   ) {
      var1.vertex(var0.pose(), var2 / 16.0F, var3[0] / 16.0F, var3[1] / 16.0F)
         .color(255, 255, 255, 255)
         .uv(var4, var5)
         .overlayCoords(var10)
         .uv2(var9)
         .normal(var0.normal(), var6, var7, var8)
         .endVertex();
   }

   private record Outline(float[][] at, boolean[] sawn) {
   }
}
