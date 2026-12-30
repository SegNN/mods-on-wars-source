package com.flpv.client.gunpose;

import com.flpv.client.atmo.FLPVShaderPack;
import com.flpv.client.face.SeatFollow;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;

public final class AimFace extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
   private static final ResourceLocation WHITE = new ResourceLocation("textures/misc/white.png");
   private static final float FAR = 22.0F;
   private static final Map<ResourceLocation, AimFace.Eyes> EYES = new LinkedHashMap<ResourceLocation, AimFace.Eyes>(64, 0.75F, true) {
      @Override
      protected boolean removeEldestEntry(Entry<ResourceLocation, AimFace.Eyes> var1) {
         return this.size() > 160;
      }
   };
   private static long readAt;

   public AimFace(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> var1) {
      super(var1);
   }

   public void render(
      PoseStack var1, MultiBufferSource var2, int var3, AbstractClientPlayer var4, float var5, float var6, float var7, float var8, float var9, float var10
   ) {
      if (!GunPoses.off && !var4.isInvisible()) {
         GunPoses.Man var11 = GunPoses.of(var4);
         float var12 = var11 == null ? 0.0F : var11.body.aiming();
         if (!(var12 < 0.03F) && !FLPVShaderPack.shadows() && !(GunPoses.distance(var4) > 22.0F)) {
            AimFace.Eyes var13 = eyes(var4.getSkinTextureLocation());
            if (var13 != null) {
               var1.pushPose();
               if (SeatFollow.to(var4, var1, ((PlayerModel)this.getParentModel()).head, 5)) {
                  VertexConsumer var14 = var2.getBuffer(RenderType.entityCutoutNoCull(WHITE));
                  boolean var15 = var11.body.now.shape.kind == 2;
                  float var16 = ease((var12 - 0.12F) / 0.75F);
                  float var17 = ease(var12);
                  lids(var1, var14, var3, var13, var13.left, var16 * 0.74F, var16 * 0.28F, var17, false);
                  lids(var1, var14, var3, var13, var13.right, var17 * (var15 ? 0.16F : 0.3F), var17 * 0.2F, var17 * 0.8F, true);
               }

               var1.popPose();
            }
         }
      }
   }

   private static float ease(float var0) {
      var0 = Math.max(0.0F, Math.min(1.0F, var0));
      return var0 * var0 * (3.0F - 2.0F * var0);
   }

   private static void lids(PoseStack var0, VertexConsumer var1, int var2, AimFace.Eyes var3, int var4, float var5, float var6, float var7, boolean var8) {
      float var9 = var4 - 4.0F;
      float var10 = var9 + 2.0F;
      float var11 = var3.row - 8.0F;
      float var12 = var3.tall;
      float var13 = 0.16F * var7;
      float var14 = var11 + var5 * var12;
      float var15 = var11 + var12 - var6 * var12;
      box(var0, var1, var2, var9 - 0.02F, var11, var10 + 0.02F, var14, 0.06F, shade(var3.skin, 0.9F));
      box(var0, var1, var2, var9 - 0.02F, var15, var10 + 0.02F, var11 + var12, 0.06F, shade(var3.skin, 0.97F));
      box(var0, var1, var2, var9, var14 - var13, var10, Math.min(var14 + var13 * 0.4F, var11 + var12), 0.08F, var3.lash);
      float var16 = var11 - 0.42F + 0.46F * var7 * (var8 ? 0.7F : 1.0F);
      box(var0, var1, var2, var9 - 0.05F, var16, var10 + 0.05F, var16 + 0.42F, 0.1F * var7 + 0.02F, var3.brow);
      if (!var8) {
         float var17 = var4 < 4 ? var9 - 0.32F : var10 + 0.04F;
         float var18 = 0.28F * var7;
         box(var0, var1, var2, var17, var11 + var12 * 0.45F, var17 + var18, var11 + var12 * 0.45F + 0.14F, 0.04F, shade(var3.skin, 0.72F));
         box(var0, var1, var2, var17, var11 + var12 * 0.85F, var17 + var18, var11 + var12 * 0.85F + 0.14F, 0.04F, shade(var3.skin, 0.72F));
         box(var0, var1, var2, var9 + 0.15F, var11 + var12 + 0.05F, var10 - 0.15F, var11 + var12 + 0.05F + 0.15F * var7, 0.05F, shade(var3.skin, 0.8F));
      }
   }

   private static int shade(int var0, float var1) {
      return (int)((var0 >> 16 & 0xFF) * var1) << 16 | (int)((var0 >> 8 & 0xFF) * var1) << 8 | (int)((var0 & 0xFF) * var1);
   }

   private static void box(PoseStack var0, VertexConsumer var1, int var2, float var3, float var4, float var5, float var6, float var7, int var8) {
      if (!(var6 - var4 < 0.01F) && !(var5 - var3 < 0.01F)) {
         float var9 = -4.0F - var7;
         float var10 = -3.98F;
         Matrix4f var11 = var0.last().pose();
         Matrix3f var12 = var0.last().normal();
         quad(var1, var11, var12, var2, var8, var3, var4, var9, var5, var4, var9, var5, var6, var9, var3, var6, var9, 0, 0, -1);
         quad(var1, var11, var12, var2, var8, var3, var6, var9, var5, var6, var9, var5, var6, var10, var3, var6, var10, 0, 1, 0);
         quad(var1, var11, var12, var2, var8, var3, var4, var10, var5, var4, var10, var5, var4, var9, var3, var4, var9, 0, -1, 0);
      }
   }

   private static void quad(
      VertexConsumer var0,
      Matrix4f var1,
      Matrix3f var2,
      int var3,
      int var4,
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
      int var17,
      int var18,
      int var19
   ) {
      put(var0, var1, var2, var3, var4, var5, var6, var7, var17, var18, var19);
      put(var0, var1, var2, var3, var4, var8, var9, var10, var17, var18, var19);
      put(var0, var1, var2, var3, var4, var11, var12, var13, var17, var18, var19);
      put(var0, var1, var2, var3, var4, var14, var15, var16, var17, var18, var19);
   }

   private static void put(
      VertexConsumer var0, Matrix4f var1, Matrix3f var2, int var3, int var4, float var5, float var6, float var7, int var8, int var9, int var10
   ) {
      var0.vertex(var1, var5 / 16.0F, var6 / 16.0F, var7 / 16.0F)
         .color(var4 >> 16 & 0xFF, var4 >> 8 & 0xFF, var4 & 0xFF, 255)
         .uv(0.5F, 0.5F)
         .overlayCoords(OverlayTexture.NO_OVERLAY)
         .uv2(var3)
         .normal(var2, var8, var9, var10)
         .endVertex();
   }

   private static AimFace.Eyes eyes(ResourceLocation var0) {
      if (var0 == null) {
         return null;
      } else {
         AimFace.Eyes var1 = EYES.get(var0);
         if (var1 != null) {
            return var1;
         } else {
            long var2 = System.nanoTime();
            if (var2 - readAt < 30000000L) {
               return null;
            } else {
               readAt = var2;

               try {
                  var1 = find(read(var0));
               } catch (Throwable var5) {
                  var1 = new AimFace.Eyes(1, 5, 4, 1, 11567200, 2759702, 4863016);
               }

               EYES.put(var0, var1);
               return var1;
            }
         }
      }
   }

   private static int[][] read(ResourceLocation var0) {
      AbstractTexture var1 = Minecraft.getInstance().getTextureManager().getTexture(var0);
      int var2 = GL11.glGetInteger(32873);
      RenderSystem.bindTexture(var1.getId());
      int var3 = GlStateManager._getTexLevelParameter(3553, 0, 4096);
      int var4 = GlStateManager._getTexLevelParameter(3553, 0, 4097);
      int[][] var5 = new int[8][8];

      try {
         NativeImage var6 = new NativeImage(var3, var4, false);

         try {
            var6.downloadTexture(0, false);
            int var7 = Math.max(1, var3 / 64);

            for (int var8 = 0; var8 < 8; var8++) {
               for (int var9 = 0; var9 < 8; var9++) {
                  int var10 = 0;
                  int var11 = 0;
                  int var12 = 0;

                  for (int var13 = 0; var13 < var7; var13++) {
                     for (int var14 = 0; var14 < var7; var14++) {
                        int var15 = var6.getPixelRGBA((8 + var9) * var7 + var14, (8 + var8) * var7 + var13);
                        var10 += var15 & 0xFF;
                        var11 += var15 >> 8 & 0xFF;
                        var12 += var15 >> 16 & 0xFF;
                     }
                  }

                  int var23 = var7 * var7;
                  var5[var8][var9] = var10 / var23 << 16 | var11 / var23 << 8 | var12 / var23;
               }
            }
         } catch (Throwable var21) {
            try {
               var6.close();
            } catch (Throwable var20) {
               var21.addSuppressed(var20);
            }

            throw var21;
         }

         var6.close();
      } finally {
         RenderSystem.bindTexture(var2);
      }

      return var5;
   }

   private static float light(int var0) {
      return 0.299F * (var0 >> 16 & 0xFF) + 0.587F * (var0 >> 8 & 0xFF) + 0.114F * (var0 & 0xFF);
   }

   private static float apart(int var0, int var1) {
      return Math.abs((var0 >> 16 & 0xFF) - (var1 >> 16 & 0xFF)) + Math.abs((var0 >> 8 & 0xFF) - (var1 >> 8 & 0xFF)) + Math.abs((var0 & 0xFF) - (var1 & 0xFF));
   }

   private static boolean white(int var0) {
      int var1 = var0 >> 16 & 0xFF;
      int var2 = var0 >> 8 & 0xFF;
      int var3 = var0 & 0xFF;
      int var4 = Math.max(var1, Math.max(var2, var3));
      int var5 = Math.min(var1, Math.min(var2, var3));
      return var4 > 140 && var4 - var5 < 45;
   }

   private static boolean skin(int var0) {
      int var1 = var0 >> 16 & 0xFF;
      int var2 = var0 >> 8 & 0xFF;
      int var3 = var0 & 0xFF;
      return var1 > 60 && var1 > var2 && var2 >= var3 && var1 - var3 > 22 && var1 - var3 < 130;
   }

   static AimFace.Eyes find(int[][] var0) {
      int var1 = 4;
      int var2 = 1;
      float var3 = -1.0F;

      for (int var4 = 2; var4 < 6; var4++) {
         for (int var5 = 0; var5 < 3; var5++) {
            int var6 = var0[var4][var5];
            int var7 = var0[var4][var5 + 1];
            int var8 = var0[var4][7 - var5];
            int var9 = var0[var4][6 - var5];
            int var10 = var0[Math.min(7, var4 + 1)][3];
            float var11 = apart(var6, var10)
               + apart(var7, var10)
               + apart(var8, var10)
               + apart(var9, var10)
               - 1.5F * (apart(var6, var8) + apart(var7, var9))
               + 0.8F * (apart(var6, var7) + apart(var8, var9));
            if (white(var6) || white(var7)) {
               var11 += 120.0F;
            }

            if (white(var6) && light(var7) < light(var6) - 40.0F || white(var7) && light(var6) < light(var7) - 40.0F) {
               var11 += 160.0F;
            }

            if (var4 == 4) {
               var11 += 60.0F;
            }

            if (var5 == 1) {
               var11 += 30.0F;
            }

            if (var11 > var3) {
               var3 = var11;
               var1 = var4;
               var2 = var5;
            }
         }
      }

      int var13 = 6 - var2;
      byte var14 = 1;
      if (var1 < 5
         && (white(var0[var1 + 1][var2]) || white(var0[var1 + 1][var2 + 1]))
         && apart(var0[var1][var2], var0[var1 + 1][var2]) + apart(var0[var1][var2 + 1], var0[var1 + 1][var2 + 1]) < 90.0F) {
         var14 = 2;
      }

      int var15 = Math.min(7, var1 + var14);
      int var16 = -1;
      int[][] var17 = new int[][]{{var15, var2}, {var15, var2 + 1}, {var15, var13}, {var1, 3}, {var1, 0}, {var1 - 1, 3}, {var1 - 1, var2}, {var15, 3}};

      for (int[] var12 : var17) {
         if (skin(var0[var12[0]][var12[1]])) {
            var16 = var0[var12[0]][var12[1]];
            break;
         }
      }

      if (var16 < 0) {
         var16 = var0[var15][var2];
      }

      int var19 = var0[Math.max(0, var1 - 1)][var2];
      int var21 = light(var19) < light(var16) * 0.82F ? var19 : shade(var16, 0.55F);
      return new AimFace.Eyes(var2, var13, var1, var14, var16, shade(var21, 0.55F), var21);
   }

   record Eyes(int right, int left, int row, int tall, int skin, int lash, int brow) {
   }
}
