package com.flpv.client.render;

import com.flpv.client.draw.QuadWriter;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.Arrays;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelManager;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

final class CargoMesh {
   private static final double[] FAR = new double[]{14.0, 32.0, 56.0, 1.0E9};
   private static final float[] AREA = new float[]{0.0F, 3.0F, 8.0F, 24.0F};
   private static final int STRIDE = 23;
   private final CargoMesh.Part[] parts;
   private BakedModel first;
   private float[] at;
   private int[] colour;
   private int[] glow;
   private final int[] upTo = new int[AREA.length];
   private static final float[] Q = new float[20];
   private static final float[] N = new float[12];

   CargoMesh(CargoMesh.Part... var1) {
      this.parts = var1;
   }

   private void build(BakedModel var1) {
      this.first = var1;
      ModelManager var2 = Minecraft.getInstance().getModelManager();
      RandomSource var3 = RandomSource.create(42L);
      ArrayList<CargoMesh.Quad> var4 = new ArrayList<>();

      for (CargoMesh.Part var8 : this.parts) {
         BakedModel var9 = var2.getModel(var8.id);

         for (int var10 = 0; var10 <= 6; var10++) {
            for (BakedQuad var12 : var9.getQuads(null, var10 == 6 ? null : Direction.from3DDataValue(var10), var3)) {
               int[] var13 = var12.getVertices();
               float[] var14 = new float[23];

               for (int var15 = 0; var15 < 4; var15++) {
                  var14[var15 * 5] = Float.intBitsToFloat(var13[var15 * 8]) + var8.x / 16.0F;
                  var14[var15 * 5 + 1] = Float.intBitsToFloat(var13[var15 * 8 + 1]) + var8.y / 16.0F;
                  var14[var15 * 5 + 2] = Float.intBitsToFloat(var13[var15 * 8 + 2]);
                  var14[var15 * 5 + 3] = Float.intBitsToFloat(var13[var15 * 8 + 4]);
                  var14[var15 * 5 + 4] = Float.intBitsToFloat(var13[var15 * 8 + 5]);
               }

               float var28 = var14[10] - var14[0];
               float var16 = var14[11] - var14[1];
               float var17 = var14[12] - var14[2];
               float var18 = var14[15] - var14[5];
               float var19 = var14[16] - var14[6];
               float var20 = var14[17] - var14[7];
               float var21 = var16 * var20 - var17 * var19;
               float var22 = var17 * var18 - var28 * var20;
               float var23 = var28 * var19 - var16 * var18;
               float var24 = (float)Math.sqrt(var21 * var21 + var22 * var22 + var23 * var23);
               if (!(var24 < 1.0E-9F)) {
                  var14[20] = var21 / var24;
                  var14[21] = var22 / var24;
                  var14[22] = var23 / var24;
                  var4.add(new CargoMesh.Quad(var14, var13[3], var13[6], var24 * 128.0F));
               }
            }
         }
      }

      var4.sort((var0, var1x) -> Float.compare(var1x.area, var0.area));
      this.at = new float[var4.size() * 23];
      this.colour = new int[var4.size()];
      this.glow = new int[var4.size()];

      for (int var25 = 0; var25 < var4.size(); var25++) {
         CargoMesh.Quad var26 = (CargoMesh.Quad)var4.get(var25);
         System.arraycopy(var26.v, 0, this.at, var25 * 23, 23);
         this.colour[var25] = var26.colour;
         this.glow[var25] = var26.glow;

         for (int var27 = 0; var27 < AREA.length; var27++) {
            if (var26.area >= AREA[var27]) {
               this.upTo[var27] = var25 + 1;
            }
         }
      }
   }

   void draw(PoseStack var1, VertexConsumer var2, int var3, boolean var4) {
      BakedModel var5 = Minecraft.getInstance().getModelManager().getModel(this.parts[0].id);
      if (var5 != this.first) {
         Arrays.fill(this.upTo, 0);
         this.build(var5);
      }

      Matrix4f var6 = var1.last().pose();
      Matrix3f var7 = var1.last().normal();
      double var8 = Math.sqrt(var6.m30() * var6.m30() + var6.m31() * var6.m31() + var6.m32() * var6.m32());
      int var10 = 0;

      while (var10 < FAR.length - 1 && var8 > FAR[var10]) {
         var10++;
      }

      if (var4) {
         var10 = Math.max(var10, 2);
      }

      boolean var11 = QuadWriter.open(var2) != 0;
      float[] var12 = this.at;
      float[] var13 = Q;
      float[] var14 = N;
      int var15 = 0;

      for (byte var16 = 0; var15 < this.upTo[var10]; var16 += 23) {
         float var17 = var12[var16 + 20];
         float var18 = var12[var16 + 21];
         float var19 = var12[var16 + 22];
         float var20 = var7.m00() * var17 + var7.m10() * var18 + var7.m20() * var19;
         float var21 = var7.m01() * var17 + var7.m11() * var18 + var7.m21() * var19;
         float var22 = var7.m02() * var17 + var7.m12() * var18 + var7.m22() * var19;
         float var23 = var12[var16];
         float var24 = var12[var16 + 1];
         float var25 = var12[var16 + 2];
         var13[0] = var6.m00() * var23 + var6.m10() * var24 + var6.m20() * var25 + var6.m30();
         var13[1] = var6.m01() * var23 + var6.m11() * var24 + var6.m21() * var25 + var6.m31();
         var13[2] = var6.m02() * var23 + var6.m12() * var24 + var6.m22() * var25 + var6.m32();
         if (var4 || !(var20 * var13[0] + var21 * var13[1] + var22 * var13[2] >= 0.0F)) {
            var13[3] = var12[var16 + 3];
            var13[4] = var12[var16 + 4];
            int var26 = 1;

            for (byte var27 = 5; var26 < 4; var27 += 5) {
               var23 = var12[var16 + var27];
               var24 = var12[var16 + var27 + 1];
               var25 = var12[var16 + var27 + 2];
               var13[var27] = var6.m00() * var23 + var6.m10() * var24 + var6.m20() * var25 + var6.m30();
               var13[var27 + 1] = var6.m01() * var23 + var6.m11() * var24 + var6.m21() * var25 + var6.m31();
               var13[var27 + 2] = var6.m02() * var23 + var6.m12() * var24 + var6.m22() * var25 + var6.m32();
               var13[var27 + 3] = var12[var16 + var27 + 3];
               var13[var27 + 4] = var12[var16 + var27 + 4];
               var26++;
            }

            var26 = this.glow[var15];
            int var37 = var26 == 0 ? var3 : Math.max(var3 & 65535, var26 & 65535) | Math.max(var3 >>> 16, var26 >>> 16) << 16;
            if (!var11) {
               int var38 = this.colour[var15];
               float var29 = (var38 & 0xFF) / 255.0F;
               float var30 = (var38 >> 8 & 0xFF) / 255.0F;
               float var31 = (var38 >> 16 & 0xFF) / 255.0F;

               for (byte var32 = 0; var32 < 20; var32 += 5) {
                  var2.vertex(
                     var13[var32],
                     var13[var32 + 1],
                     var13[var32 + 2],
                     var29,
                     var30,
                     var31,
                     1.0F,
                     var13[var32 + 3],
                     var13[var32 + 4],
                     OverlayTexture.NO_OVERLAY,
                     var37,
                     var20,
                     var21,
                     var22
                  );
               }
            } else {
               for (byte var28 = 0; var28 < 12; var28 += 3) {
                  var14[var28] = var20;
                  var14[var28 + 1] = var21;
                  var14[var28 + 2] = var22;
               }

               QuadWriter.quad(var13, var14, this.colour[var15], OverlayTexture.NO_OVERLAY, var37);
            }
         }

         var15++;
      }

      if (var11) {
         QuadWriter.close();
      }
   }

   record Part(ResourceLocation id, float x, float y) {
   }

   private record Quad(float[] v, int colour, int glow, float area) {
   }
}
