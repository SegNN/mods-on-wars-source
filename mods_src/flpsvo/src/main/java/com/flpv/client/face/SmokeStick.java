package com.flpv.client.face;

import com.flpv.face.SmokeKind;
import com.flpv.item.FLPVItems;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.client.model.data.ModelData;
import org.joml.Vector3f;

final class SmokeStick {
   private static final ResourceLocation CIGARETTE = new ResourceLocation("flpv", "textures/entity/cigarette.png");
   private static final ResourceLocation JOINT = new ResourceLocation("flpv", "textures/entity/joint.png");
   private static final ResourceLocation CIGAR = new ResourceLocation("flpv", "textures/entity/cigar.png");
   private static final ResourceLocation BOWL = new ResourceLocation("flpv", "textures/entity/pipe_ember.png");
   private static final ResourceLocation EMBER = new ResourceLocation("flpv", "textures/entity/cigarette_ember.png");
   private static final int SIDES = 8;
   private static final float[] SIN = new float[9];
   private static final float[] COS = new float[9];
   private static final SmokeStick.Size PAPER;
   private static final SmokeStick.Size LEAF;
   private static final ResourceLocation WHITE;

   private static SmokeStick.Size size(SmokeKind var0) {
      return var0 == SmokeKind.CIGAR ? LEAF : PAPER;
   }

   static float grip(SmokeKind var0) {
      return var0.vape() ? -5.2F : (var0 == SmokeKind.CIGAR ? -2.5F : -1.35F);
   }

   static float scale(SmokeKind var0) {
      return var0.vape() ? 0.64F : (var0.pipe ? 0.75F : (var0 == SmokeKind.CIGAR ? 0.78F : (var0 == SmokeKind.JOINT ? 0.72F : 0.66F)));
   }

   static float near(SmokeKind var0) {
      return var0.vape() ? 0.86F : scale(var0);
   }

   static Vector3f ember(SmokeKind var0, float var1) {
      return var0.pipe ? new Vector3f(0.0F, var0.bowlY + 0.15F, -var0.bowlZ) : new Vector3f(0.0F, 0.0F, emberZ(var0, var1));
   }

   private SmokeStick() {
   }

   static float emberZ(SmokeKind var0, float var1) {
      SmokeStick.Size var2 = size(var0);
      return -var2.filter - var2.paper * Math.max(0.02F, var1) - var2.charred - var2.hot * 0.6F;
   }

   private static float radius(SmokeKind var0, float var1) {
      if (var0 == SmokeKind.CIGAR) {
         return var1 > 0.44F ? 0.3F : 0.43F + 0.07F * Mth.sin((float) Math.PI * Mth.clamp((0.45F - var1) / 6.7F, 0.0F, 1.0F));
      } else {
         return var0 == SmokeKind.JOINT ? 0.21F + 0.155F * Mth.clamp((0.35F - var1) / 5.2F, 0.0F, 1.0F) : 0.27F;
      }
   }

   private static float bow(boolean var0, float var1) {
      return var0 ? 0.1F * Mth.sin(var1 * 0.62F) + 0.03F * Mth.sin(var1 * 1.9F) : 0.0F;
   }

   static void draw(PoseStack var0, MultiBufferSource var1, int var2, SmokeKind var3, boolean var4, float var5, float var6, float var7) {
      if (!var3.pipe && !var3.vape()) {
         var0.pushPose();
         var0.scale(scale(var3), scale(var3), scale(var3));
         stick(var0, var1, var2, var3, var4, var5, var6, var7);
         var0.popPose();
      } else {
         pipe(var0, var1, var2, var3, var4, var5, var6);
      }
   }

   private static void stick(PoseStack var0, MultiBufferSource var1, int var2, SmokeKind var3, boolean var4, float var5, float var6, float var7) {
      SmokeStick.Size var8 = size(var3);
      float var9 = var8.lips;
      float var10 = var8.filter;
      float var11 = var8.paper;
      float var12 = var8.charred;
      float var13 = var8.hot;
      float var14 = var8.ash;
      boolean var15 = var3 == SmokeKind.JOINT;
      float var16 = var4 ? Math.max(0.02F, var5) : 1.0F;
      float var17 = -var10 - var11 * var16;
      VertexConsumer var18 = var1.getBuffer(RenderType.entityCutoutNoCull(var15 ? JOINT : (var3 == SmokeKind.CIGAR ? CIGAR : CIGARETTE)));
      Pose var19 = var0.last();
      cap(var19, var18, var15, var9, radius(var3, var9), 32.0F, 0.0F, 1.0F, var2, 1.0F, 1.0F, 1.0F);
      float var20 = var3 == SmokeKind.CIGAR ? var9 - 0.45F : var9;
      if (var20 < var9) {
         tube(var19, var18, var15, var9, var20, radius(var3, var9), radius(var3, var20), 0.0F, 0.0F, 32.0F, 3.0F, var2, 1.0F, 1.0F, 1.0F);
      }

      tube(
         var19, var18, var15, var20, -var10, radius(var3, var20), radius(var3, -var10), 0.0F, var20 < var9 ? 3.0F : 0.0F, 32.0F, 16.0F, var2, 1.0F, 1.0F, 1.0F
      );
      int var21 = var15 ? 5 : (var3 == SmokeKind.CIGAR ? 3 : 1);

      for (int var22 = 0; var22 < var21; var22++) {
         float var23 = var16 * var22 / var21;
         float var24 = var16 * (var22 + 1) / var21;
         float var25 = -var10 - var11 * var23;
         float var26 = -var10 - var11 * var24;
         tube(
            var19,
            var18,
            var15,
            var25,
            var26,
            radius(var3, var25),
            radius(var3, var26),
            0.0F,
            16.0F + 40.0F * var23,
            32.0F,
            16.0F + 40.0F * var24,
            var2,
            1.0F,
            1.0F,
            1.0F
         );
      }

      float var31 = radius(var3, var17);
      if (!var4) {
         if (var15) {
            tube(var19, var18, true, var17, var17 - 0.3F, var31, var31 * 0.42F, 0.0F, 40.0F, 32.0F, 46.0F, var2, 1.0F, 1.0F, 1.0F);
            tube(var19, var18, true, var17 - 0.3F, var17 - 0.85F, var31 * 0.42F, var31 * 0.62F, 0.0F, 46.0F, 32.0F, 54.0F, var2, 1.0F, 1.0F, 1.0F);
         } else {
            cap(var19, var18, false, var17, var31, 32.0F, 16.0F, -1.0F, var2, 1.0F, 1.0F, 1.0F);
         }
      } else {
         float var32 = var17 - var12;
         float var33 = var32 - var13;
         float var34 = var33 - var14 * var7;
         tube(var19, var18, var15, var17, var32, var31 * 1.03F, var31 * 0.99F, 0.0F, 56.0F, 32.0F, 60.0F, var2, 1.0F, 1.0F, 1.0F);
         tube(var19, var18, var15, var32, var33, var31 * 0.99F, var31 * 0.86F, 0.0F, 60.0F, 32.0F, 64.0F, var2, 1.0F, 1.0F, 1.0F);
         if (var7 > 0.04F) {
            tube(var19, var18, var15, var33, var34, var31 * 0.86F, var31 * 0.74F, 48.0F, 16.0F, 64.0F, 16.0F + 28.0F * var7, var2, 1.0F, 1.0F, 1.0F);
            cap(var19, var18, var15, var34, var31 * 0.74F, 48.0F, 0.0F, -1.0F, var2, 1.0F, 1.0F, 1.0F);
         } else {
            cap(var19, var18, var15, var33, var31 * 0.86F, 32.0F, 32.0F, -1.0F, var2, 1.0F, 1.0F, 1.0F);
         }

         float var35 = 0.42F + 0.58F * var6;
         float var27 = Math.min(1.0F, 0.72F * var35 + 0.28F * var6);
         float var28 = var35 * (0.55F + 0.45F * var6);
         float var29 = var35 * (0.35F + 0.65F * var6);
         VertexConsumer var30 = var1.getBuffer(RenderType.eyes(EMBER));
         tube(var19, var30, var15, var17, var32, var31 * 1.05F, var31 * 1.01F, 0.0F, 56.0F, 32.0F, 60.0F, 15728880, var27, var28, var29);
         tube(var19, var30, var15, var32, var33, var31 * 1.01F, var31 * 0.88F, 0.0F, 60.0F, 32.0F, 64.0F, 15728880, var27, var28, var29);
         if (var7 <= 0.04F) {
            cap(var19, var30, var15, var33 - 0.01F, var31 * 0.88F, 32.0F, 32.0F, -1.0F, 15728880, var27, var28, var29);
         }
      }
   }

   private static void pipe(PoseStack var0, MultiBufferSource var1, int var2, SmokeKind var3, boolean var4, float var5, float var6) {
      Minecraft var7 = Minecraft.getInstance();
      float var8 = scale(var3);
      var0.pushPose();
      var0.scale(var8, var8, var8);
      var0.pushPose();
      var0.translate(-0.5F, -0.5F, -0.5F);
      BakedModel var9 = var7.getItemRenderer().getItemModelShaper().getItemModel((Item)FLPVItems.SMOKES.get(var3.ordinal() - SmokeKind.CIGAR.ordinal()).get());
      if (var9 != null) {
         var7.getBlockRenderer()
            .getModelRenderer()
            .renderModel(
               var0.last(),
               var1.getBuffer(Sheets.cutoutBlockSheet()),
               Blocks.SPRUCE_PLANKS.defaultBlockState(),
               var9,
               1.0F,
               1.0F,
               1.0F,
               var2,
               OverlayTexture.NO_OVERLAY,
               ModelData.EMPTY,
               null
            );
      }

      var0.popPose();
      if (var3.vape()) {
         if (var4) {
            lamp(var0.last(), var1.getBuffer(RenderType.eyes(WHITE)), 0.22F + 0.78F * var6);
         }
      } else if (var4) {
         float var10 = (0.36F + 0.64F * var6) * (0.45F + 0.55F * Math.min(1.0F, var5 * 4.0F));
         float var11 = Math.min(1.0F, var10 * 1.15F);
         float var12 = var10 * (0.6F + 0.4F * var6);
         float var13 = var10 * (0.4F + 0.6F * var6);
         var0.translate(0.0F, var3.bowlY / 16.0F, -var3.bowlZ / 16.0F);
         var0.mulPose(Axis.XP.rotationDegrees(-90.0F - var3.bowlTilt));
         Pose var14 = var0.last();
         VertexConsumer var15 = var1.getBuffer(RenderType.eyes(BOWL));

         for (byte var16 = 0; var16 < 8; var16 += 2) {
            for (int var20 : new int[]{-1, var16 + 2, var16 + 1, var16}) {
               float var21 = var20 < 0 ? 0.0F : SIN[var20 % 8];
               float var22 = var20 < 0 ? 0.0F : COS[var20 % 8];
               vertex(
                  var14,
                  var15,
                  var21 * var3.bowlR * 1.08F,
                  var22 * var3.bowlR * 1.08F,
                  0.14F,
                  0.5F + var21 * 0.48F,
                  0.5F + var22 * 0.48F,
                  0.0F,
                  0.0F,
                  1.0F,
                  15728880,
                  var11,
                  var12,
                  var13
               );
            }
         }

         for (int var23 = 0; var23 < 8; var23++) {
            for (int var24 = 0; var24 < 4; var24++) {
               int var25 = var24 != 0 && var24 != 3 ? var23 + 1 : var23;
               float var26 = var24 < 2 ? 0.75F : 0.0F;
               float var27 = var3.bowlR * 1.0F;
               vertex(
                  var14,
                  var15,
                  SIN[var25] * var27,
                  COS[var25] * var27,
                  var24 < 2 ? 0.05F : 0.42F,
                  0.4F + 0.15F * (var25 - var23),
                  var24 < 2 ? 0.55F : 0.4F,
                  0.0F,
                  0.0F,
                  1.0F,
                  15728880,
                  var11 * var26,
                  var12 * var26,
                  var13 * var26
               );
            }
         }
      }

      var0.popPose();
   }

   private static void lamp(Pose var0, VertexConsumer var1, float var2) {
      for (int var3 = 0; var3 < 4; var3++) {
         vertex(
            var0,
            var1,
            var3 != 0 && var3 != 3 ? 0.16F : -0.16F,
            0.79F,
            var3 < 2 ? -4.6F : -5.0F,
            0.5F,
            0.5F,
            0.0F,
            1.0F,
            0.0F,
            15728880,
            0.42F * var2,
            0.78F * var2,
            0.86F * var2
         );
      }
   }

   private static void tube(
      Pose var0,
      VertexConsumer var1,
      boolean var2,
      float var3,
      float var4,
      float var5,
      float var6,
      float var7,
      float var8,
      float var9,
      float var10,
      int var11,
      float var12,
      float var13,
      float var14
   ) {
      float var15 = bow(var2, var3);
      float var16 = bow(var2, var4);

      for (int var17 = 0; var17 < 8; var17++) {
         float var18 = (var7 + (var9 - var7) * var17 / 8.0F) / 64.0F;
         float var19 = (var7 + (var9 - var7) * (var17 + 1) / 8.0F) / 64.0F;
         vertex(var0, var1, var15 + SIN[var17] * var5, COS[var17] * var5, var3, var18, var8 / 64.0F, SIN[var17], COS[var17], 0.0F, var11, var12, var13, var14);
         vertex(
            var0,
            var1,
            var15 + SIN[var17 + 1] * var5,
            COS[var17 + 1] * var5,
            var3,
            var19,
            var8 / 64.0F,
            SIN[var17 + 1],
            COS[var17 + 1],
            0.0F,
            var11,
            var12,
            var13,
            var14
         );
         vertex(
            var0,
            var1,
            var16 + SIN[var17 + 1] * var6,
            COS[var17 + 1] * var6,
            var4,
            var19,
            var10 / 64.0F,
            SIN[var17 + 1],
            COS[var17 + 1],
            0.0F,
            var11,
            var12,
            var13,
            var14
         );
         vertex(var0, var1, var16 + SIN[var17] * var6, COS[var17] * var6, var4, var18, var10 / 64.0F, SIN[var17], COS[var17], 0.0F, var11, var12, var13, var14);
      }
   }

   private static void cap(
      Pose var0, VertexConsumer var1, boolean var2, float var3, float var4, float var5, float var6, float var7, int var8, float var9, float var10, float var11
   ) {
      float var12 = bow(var2, var3);

      for (byte var13 = 0; var13 < 8; var13 += 2) {
         corner(var0, var1, var12, var3, var4, -1, var5, var6, var7, var8, var9, var10, var11);
         corner(var0, var1, var12, var3, var4, var13, var5, var6, var7, var8, var9, var10, var11);
         corner(var0, var1, var12, var3, var4, var13 + 1, var5, var6, var7, var8, var9, var10, var11);
         corner(var0, var1, var12, var3, var4, var13 + 2, var5, var6, var7, var8, var9, var10, var11);
      }
   }

   private static void corner(
      Pose var0,
      VertexConsumer var1,
      float var2,
      float var3,
      float var4,
      int var5,
      float var6,
      float var7,
      float var8,
      int var9,
      float var10,
      float var11,
      float var12
   ) {
      float var13 = var5 < 0 ? 0.0F : SIN[var5 % 8];
      float var14 = var5 < 0 ? 0.0F : COS[var5 % 8];
      vertex(
         var0,
         var1,
         var2 + var13 * var4,
         var14 * var4,
         var3,
         (var6 + 8.0F + var13 * 7.4F) / 64.0F,
         (var7 + 8.0F + var14 * 7.4F) / 64.0F,
         0.0F,
         0.0F,
         var8,
         var9,
         var10,
         var11,
         var12
      );
   }

   private static void vertex(
      Pose var0,
      VertexConsumer var1,
      float var2,
      float var3,
      float var4,
      float var5,
      float var6,
      float var7,
      float var8,
      float var9,
      int var10,
      float var11,
      float var12,
      float var13
   ) {
      var1.vertex(var0.pose(), var2 / 16.0F, var3 / 16.0F, var4 / 16.0F)
         .color(var11, var12, var13, 1.0F)
         .uv(var5, var6)
         .overlayCoords(OverlayTexture.NO_OVERLAY)
         .uv2(var10)
         .normal(var0.normal(), var7, var8, var9)
         .endVertex();
   }

   static {
      for (int var0 = 0; var0 <= 8; var0++) {
         SIN[var0] = Mth.sin((float) (Math.PI * 2) * (var0 + 0.5F) / 8.0F);
         COS[var0] = Mth.cos((float) (Math.PI * 2) * (var0 + 0.5F) / 8.0F);
      }

      PAPER = new SmokeStick.Size(0.35F, 1.15F, 3.7F, 0.16F, 0.34F, 0.75F);
      LEAF = new SmokeStick.Size(0.45F, 1.75F, 4.5F, 0.18F, 0.42F, 1.3F);
      WHITE = new ResourceLocation("flpv", "textures/misc/weed_white.png");
   }

   private record Size(float lips, float filter, float paper, float charred, float hot, float ash) {
   }
}
