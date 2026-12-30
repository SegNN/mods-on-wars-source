package com.flpv.client.draw;

import com.google.common.collect.MapMaker;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.cache.object.GeoVertex;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.util.RenderUtils;

public final class GeoFlat {
   private static final int STEP = 32;
   private static final Map<GeoBone, GeoFlat.Mesh> MESHES = new MapMaker().weakKeys().makeMap();
   private static final ClassValue<Boolean> USUAL = new ClassValue<Boolean>() {
      protected Boolean computeValue(Class<?> var1) {
         try {
            for (Method var5 : var1.getMethods()) {
               if ((var5.getName().equals("renderCube") || var5.getName().equals("createVerticesOfQuad")) && var5.getDeclaringClass() != GeoRenderer.class) {
                  return false;
               }
            }

            return true;
         } catch (Throwable var6) {
            return false;
         }
      }
   };

   private GeoFlat() {
   }

   public static void bone(
      GeoRenderer<?> var0, PoseStack var1, GeoBone var2, VertexConsumer var3, int var4, int var5, float var6, float var7, float var8, float var9
   ) {
      if (!var2.isHidden()) {
         List var10 = var2.getCubes();
         if (!var10.isEmpty()) {
            if (QuadWriter.on && USUAL.get(var0.getClass())) {
               GeoFlat.Mesh var17 = MESHES.get(var2);
               if (var17 == null || var17.cubes != var10.size()) {
                  MESHES.put(var2, var17 = new GeoFlat.Mesh(var10));
               }

               if (var17.quads != 0) {
                  Matrix4f var18 = var1.last().pose();
                  Matrix3f var13 = var1.last().normal();
                  if (QuadWriter.open(var3) == 0) {
                     asked(var17, var18, var13, var3, var4, var5, var6, var7, var8, var9);
                  } else {
                     try {
                        written(var17, var18, var13, QuadWriter.colour(var6, var7, var8, var9), var4, var5);
                     } finally {
                        QuadWriter.close();
                     }
                  }
               }
            } else {
               for (GeoCube var12 : (List<GeoCube>)var10) {
                  var1.pushPose();
                  var0.renderCube(var1, var12, var3, var4, var5, var6, var7, var8, var9);
                  var1.popPose();
               }
            }
         }
      }
   }

   private static void written(GeoFlat.Mesh var0, Matrix4f var1, Matrix3f var2, int var3, int var4, int var5) {
      float var6 = var1.m00();
      float var7 = var1.m01();
      float var8 = var1.m02();
      float var9 = var1.m10();
      float var10 = var1.m11();
      float var11 = var1.m12();
      float var12 = var1.m20();
      float var13 = var1.m21();
      float var14 = var1.m22();
      float var15 = var1.m30();
      float var16 = var1.m31();
      float var17 = var1.m32();
      boolean var18 = QuadWriter.kind == 2;
      float var19 = var2.m00();
      float var20 = var2.m01();
      float var21 = var2.m02();
      float var22 = var2.m10();
      float var23 = var2.m11();
      float var24 = var2.m12();
      float var25 = var2.m20();
      float var26 = var2.m21();
      float var27 = var2.m22();
      float var28 = 1.0F;
      boolean var29 = true;
      if (var18) {
         var19 = var10 * var14 - var11 * var13;
         var20 = var11 * var12 - var9 * var14;
         var21 = var9 * var13 - var10 * var12;
         var22 = var13 * var8 - var14 * var7;
         var23 = var14 * var6 - var12 * var8;
         var24 = var12 * var7 - var13 * var6;
         var25 = var7 * var11 - var8 * var10;
         var26 = var8 * var9 - var6 * var11;
         var27 = var6 * var10 - var7 * var9;
         float var30 = var19 * var19 + var20 * var20 + var21 * var21;
         float var31 = var22 * var22 + var23 * var23 + var24 * var24;
         float var32 = var25 * var25 + var26 * var26 + var27 * var27;
         float var33 = Math.max(var30, Math.max(var31, var32));
         var29 = var33 > 0.0F && Math.min(var30, Math.min(var31, var32)) > var33 * 0.999F;
         if (var29) {
            float var34 = (float)(1.0 / Math.sqrt(var30));
            var19 *= var34;
            var20 *= var34;
            var21 *= var34;
            var22 *= var34;
            var23 *= var34;
            var24 *= var34;
            var25 *= var34;
            var26 *= var34;
            var27 *= var34;
            var28 = (float)(1.0 / Math.sqrt(var6 * var6 + var7 * var7 + var8 * var8));
         }
      }

      int var49 = var18 ? 23 : 20;
      int var50 = QuadWriter.stride();
      float[] var51 = var0.v;
      int var52 = 0;

      for (byte var53 = 0; var52 < var0.quads; var53 += 32) {
         float var35 = var51[var53 + var49];
         float var36 = var51[var53 + var49 + 1];
         float var37 = var51[var53 + var49 + 2];
         float var38 = var19 * var35 + var22 * var36 + var25 * var37;
         float var39 = var20 * var35 + var23 * var36 + var26 * var37;
         float var40 = var21 * var35 + var24 * var36 + var27 * var37;
         int var41 = 0;
         if (var18) {
            var35 = var51[var53 + 26];
            var36 = var51[var53 + 27];
            var37 = var51[var53 + 28];
            float var42 = var6 * var35 + var9 * var36 + var12 * var37;
            float var43 = var7 * var35 + var10 * var36 + var13 * var37;
            float var44 = var8 * var35 + var11 * var36 + var14 * var37;
            float var45 = var28;
            if (!var29) {
               float var46 = var38 * var38 + var39 * var39 + var40 * var40;
               float var47 = var46 == 0.0F ? 1.0F : (float)(1.0 / Math.sqrt(var46));
               var38 *= var47;
               var39 *= var47;
               var40 *= var47;
               var46 = var42 * var42 + var43 * var43 + var44 * var44;
               var45 = var46 == 0.0F ? 1.0F : (float)(1.0 / Math.sqrt(var46));
            }

            var41 = QuadWriter.pack(var42 * var45, var43 * var45, var44 * var45) | ((int)(var51[var53 + 29] * 127.0F) & 0xFF) << 24;
         } else if (var0.flat[var52] != 0) {
            byte var60 = var0.flat[var52];
            if (var38 < 0.0F && (var60 & 1) != 0) {
               var38 = -var38;
            }

            if (var39 < 0.0F && (var60 & 2) != 0) {
               var39 = -var39;
            }

            if (var40 < 0.0F && (var60 & 4) != 0) {
               var40 = -var40;
            }
         }

         int var61 = var18 ? QuadWriter.pack(var38, var39, var40) : QuadWriter.packCut(var38, var39, var40);
         float var62 = var51[var53 + 30];
         float var63 = var51[var53 + 31];
         long var64 = QuadWriter.at;
         byte var66 = var53;

         for (int var48 = var53 + 12; var48 < var53 + 20; var64 += var50) {
            var35 = var51[var66];
            var36 = var51[var66 + 1];
            var37 = var51[var66 + 2];
            QuadWriter.corner(
               var64,
               var6 * var35 + var9 * var36 + var12 * var37 + var15,
               var7 * var35 + var10 * var36 + var13 * var37 + var16,
               var8 * var35 + var11 * var36 + var14 * var37 + var17,
               var3,
               var51[var48],
               var51[var48 + 1],
               var5,
               var4,
               var61,
               var62,
               var63,
               var41
            );
            var66 += 3;
            var48 += 2;
         }

         QuadWriter.next();
         var52++;
      }
   }

   private static void asked(
      GeoFlat.Mesh var0, Matrix4f var1, Matrix3f var2, VertexConsumer var3, int var4, int var5, float var6, float var7, float var8, float var9
   ) {
      float[] var10 = var0.v;
      int var11 = 0;

      for (byte var12 = 0; var11 < var0.quads; var12 += 32) {
         float var13 = var10[var12 + 20];
         float var14 = var10[var12 + 21];
         float var15 = var10[var12 + 22];
         float var16 = var2.m00() * var13 + var2.m10() * var14 + var2.m20() * var15;
         float var17 = var2.m01() * var13 + var2.m11() * var14 + var2.m21() * var15;
         float var18 = var2.m02() * var13 + var2.m12() * var14 + var2.m22() * var15;
         byte var19 = var0.flat[var11];
         if (var16 < 0.0F && (var19 & 1) != 0) {
            var16 = -var16;
         }

         if (var17 < 0.0F && (var19 & 2) != 0) {
            var17 = -var17;
         }

         if (var18 < 0.0F && (var19 & 4) != 0) {
            var18 = -var18;
         }

         byte var20 = var12;

         for (int var21 = var12 + 12; var21 < var12 + 20; var21 += 2) {
            var13 = var10[var20];
            var14 = var10[var20 + 1];
            var15 = var10[var20 + 2];
            var3.vertex(
               var1.m00() * var13 + var1.m10() * var14 + var1.m20() * var15 + var1.m30(),
               var1.m01() * var13 + var1.m11() * var14 + var1.m21() * var15 + var1.m31(),
               var1.m02() * var13 + var1.m12() * var14 + var1.m22() * var15 + var1.m32(),
               var6,
               var7,
               var8,
               var9,
               var10[var21],
               var10[var21 + 1],
               var5,
               var4,
               var16,
               var17,
               var18
            );
            var20 += 3;
         }

         var11++;
      }
   }

   private static final class Mesh {
      final int cubes;
      final int quads;
      final float[] v;
      final byte[] flat;

      Mesh(List<GeoCube> var1) {
         this.cubes = var1.size();
         int var2 = 0;

         for (GeoCube var4 : var1) {
            for (GeoQuad var8 : var4.quads()) {
               if (var8 != null) {
                  var2++;
               }
            }
         }

         float[] var32 = new float[var2 * 32];
         byte[] var33 = new byte[var2];
         float[] var34 = new float[4];
         int var35 = 0;

         for (GeoCube var37 : var1) {
            PoseStack var9 = new PoseStack();
            RenderUtils.translateToPivotPoint(var9, var37);
            RenderUtils.rotateMatrixAroundCube(var9, var37);
            RenderUtils.translateAwayFromPivotPoint(var9, var37);
            Matrix4f var10 = var9.last().pose();
            Matrix3f var11 = var9.last().normal();
            boolean var12 = var37.size().x == 0.0;
            boolean var13 = var37.size().y == 0.0;
            boolean var14 = var37.size().z == 0.0;

            for (GeoQuad var18 : var37.quads()) {
               if (var18 != null) {
                  GeoVertex[] var19 = var18.vertices();
                  int var20 = var35 * 32;

                  for (int var21 = 0; var21 < 4; var21++) {
                     Vector3f var22 = var10.transformPosition(new Vector3f(var19[var21].position()));
                     var32[var20 + var21 * 3] = var22.x;
                     var32[var20 + var21 * 3 + 1] = var22.y;
                     var32[var20 + var21 * 3 + 2] = var22.z;
                     var32[var20 + 12 + var21 * 2] = var19[var21].texU();
                     var32[var20 + 13 + var21 * 2] = var19[var21].texV();
                  }

                  float var38 = var32[var20 + 6] - var32[var20];
                  float var39 = var32[var20 + 7] - var32[var20 + 1];
                  float var23 = var32[var20 + 8] - var32[var20 + 2];
                  float var24 = var32[var20 + 9] - var32[var20 + 3];
                  float var25 = var32[var20 + 10] - var32[var20 + 4];
                  float var26 = var32[var20 + 11] - var32[var20 + 5];
                  float var27 = var39 * var26 - var23 * var25;
                  float var28 = var23 * var24 - var38 * var26;
                  float var29 = var38 * var25 - var39 * var24;
                  float var30 = (float)Math.sqrt(var27 * var27 + var28 * var28 + var29 * var29);
                  if (!(var30 < 1.0E-9F)) {
                     var32[var20 + 23] = var27 / var30;
                     var32[var20 + 24] = var28 / var30;
                     var32[var20 + 25] = var29 / var30;
                     Vector3f var31 = var11.transform(new Vector3f(var18.normal()));
                     var32[var20 + 20] = var31.x;
                     var32[var20 + 21] = var31.y;
                     var32[var20 + 22] = var31.z;
                     QuadWriter.tangent(
                        var32[var20],
                        var32[var20 + 1],
                        var32[var20 + 2],
                        var32[var20 + 12],
                        var32[var20 + 13],
                        var32[var20 + 3],
                        var32[var20 + 4],
                        var32[var20 + 5],
                        var32[var20 + 14],
                        var32[var20 + 15],
                        var32[var20 + 6],
                        var32[var20 + 7],
                        var32[var20 + 8],
                        var32[var20 + 16],
                        var32[var20 + 17],
                        var32[var20 + 23],
                        var32[var20 + 24],
                        var32[var20 + 25],
                        var34
                     );
                     System.arraycopy(var34, 0, var32, var20 + 26, 4);
                     var32[var20 + 30] = (var32[var20 + 12] + var32[var20 + 14] + var32[var20 + 16] + var32[var20 + 18]) * 0.25F;
                     var32[var20 + 31] = (var32[var20 + 13] + var32[var20 + 15] + var32[var20 + 17] + var32[var20 + 19]) * 0.25F;
                     var33[var35++] = (byte)((!var13 && !var14 ? 0 : 1) | (!var12 && !var14 ? 0 : 2) | (!var12 && !var13 ? 0 : 4));
                  }
               }
            }
         }

         this.quads = var35;
         this.v = var35 == var2 ? var32 : Arrays.copyOf(var32, var35 * 32);
         this.flat = var33;
      }
   }
}
