package com.flpv.kit.client;

import com.flpv.FLPV;
import com.flpv.client.draw.QuadWriter;
import com.google.common.collect.MapMaker;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.List;
import java.util.Map;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

public final class BentDraw {
   public static boolean on = !"false".equals(System.getProperty("flpv.bentDraw"));
   private static final Map<Object, BentDraw.Mesh> MESHES = new MapMaker().weakKeys().makeMap();
   private static final double[] G = new double[84];
   private static final float[] M = new float[84];
   private static final float[] N = new float[36];
   private static final double[] R = new double[36];
   private static final float[] CORNERS = new float[20];
   private static final float[] NORMALS = new float[12];

   private BentDraw() {
   }

   public static boolean draw(
      PoseStack var0,
      VertexConsumer var1,
      List<?> var2,
      Object var3,
      double var4,
      double var6,
      double var8,
      double var10,
      int var12,
      int var13,
      float var14,
      float var15,
      float var16,
      float var17
   ) {
      if (on && !var2.isEmpty()) {
         BentDraw.Mesh var18;
         try {
            var18 = MESHES.get(var2);
            if (var18 == null) {
               MESHES.put(var2, var18 = new BentDraw.Mesh(var2));
            }

            matrices(var3);
         } catch (Throwable var39) {
            on = false;
            FLPV.LOGGER.warn("[Bent] the limbs are left to IVF: {}", var39.toString());
            return false;
         }

         Matrix4f var19 = var0.last().pose();
         Matrix3f var20 = var0.last().normal();

         for (int var21 = 0; var21 < 7; var21++) {
            for (int var22 = 0; var22 < 4; var22++) {
               int var23 = var21 * 12 + var22 * 3;
               float var24 = (float)(G[var23] / 16.0);
               float var25 = (float)(G[var23 + 1] / 16.0);
               float var26 = (float)(G[var23 + 2] / 16.0);
               M[var23] = var19.m00() * var24 + var19.m10() * var25 + var19.m20() * var26 + (var22 == 3 ? var19.m30() : 0.0F);
               M[var23 + 1] = var19.m01() * var24 + var19.m11() * var25 + var19.m21() * var26 + (var22 == 3 ? var19.m31() : 0.0F);
               M[var23 + 2] = var19.m02() * var24 + var19.m12() * var25 + var19.m22() * var26 + (var22 == 3 ? var19.m32() : 0.0F);
            }
         }

         for (int var40 = 0; var40 < 4; var40++) {
            for (int var42 = 0; var42 < 3; var42++) {
               int var44 = var40 * 9 + var42 * 3;
               float var46 = (float)R[var44];
               float var48 = (float)R[var44 + 1];
               float var50 = (float)R[var44 + 2];
               N[var44] = var20.m00() * var46 + var20.m10() * var48 + var20.m20() * var50;
               N[var44 + 1] = var20.m01() * var46 + var20.m11() * var48 + var20.m21() * var50;
               N[var44 + 2] = var20.m02() * var46 + var20.m12() * var48 + var20.m22() * var50;
            }
         }

         float var41 = (float)var4;
         float var43 = (float)var6;
         float var45 = (float)(var8 * var10);
         float var47 = (float)var10;
         float[] var49 = var18.v;
         if (var18.count % 4 == 0 && QuadWriter.open(var1) != 0) {
            try {
               direct(var18, var41, var43, var45, var47, QuadWriter.colour(var14, var15, var16, var17), var12, var13);
            } finally {
               QuadWriter.close();
            }

            return true;
         } else {
            int var51 = 0;

            for (byte var27 = 0; var51 < var18.count; var27 += 8) {
               float var28 = (var49[var27] - var41) * var45;
               float var29 = var49[var27 + 1];
               float var30 = (var49[var27 + 2] - var43) * var47;
               float var31 = var49[var27 + 5];
               float var32 = var49[var27 + 6];
               float var33 = var49[var27 + 7];
               int var34 = var18.at[var51] * 12;
               int var35 = var18.piece[var51] * 9;
               var1.vertex(
                  M[var34] * var28 + M[var34 + 3] * var29 + M[var34 + 6] * var30 + M[var34 + 9],
                  M[var34 + 1] * var28 + M[var34 + 4] * var29 + M[var34 + 7] * var30 + M[var34 + 10],
                  M[var34 + 2] * var28 + M[var34 + 5] * var29 + M[var34 + 8] * var30 + M[var34 + 11],
                  var14,
                  var15,
                  var16,
                  var17,
                  var49[var27 + 3],
                  var49[var27 + 4],
                  var13,
                  var12,
                  N[var35] * var31 + N[var35 + 3] * var32 + N[var35 + 6] * var33,
                  N[var35 + 1] * var31 + N[var35 + 4] * var32 + N[var35 + 7] * var33,
                  N[var35 + 2] * var31 + N[var35 + 5] * var32 + N[var35 + 8] * var33
               );
               var51++;
            }

            return true;
         }
      } else {
         return false;
      }
   }

   private static void direct(BentDraw.Mesh var0, float var1, float var2, float var3, float var4, int var5, int var6, int var7) {
      float[] var8 = var0.v;
      float[] var9 = CORNERS;
      float[] var10 = NORMALS;
      int var11 = 0;
      byte var12 = 0;

      while (var11 < var0.count) {
         byte var13 = 0;

         for (byte var14 = 0; var13 < 20; var12 += 8) {
            float var15 = (var8[var12] - var1) * var3;
            float var16 = var8[var12 + 1];
            float var17 = (var8[var12 + 2] - var2) * var4;
            float var18 = var8[var12 + 5];
            float var19 = var8[var12 + 6];
            float var20 = var8[var12 + 7];
            int var21 = var0.at[var11] * 12;
            int var22 = var0.piece[var11] * 9;
            var9[var13] = M[var21] * var15 + M[var21 + 3] * var16 + M[var21 + 6] * var17 + M[var21 + 9];
            var9[var13 + 1] = M[var21 + 1] * var15 + M[var21 + 4] * var16 + M[var21 + 7] * var17 + M[var21 + 10];
            var9[var13 + 2] = M[var21 + 2] * var15 + M[var21 + 5] * var16 + M[var21 + 8] * var17 + M[var21 + 11];
            var9[var13 + 3] = var8[var12 + 3];
            var9[var13 + 4] = var8[var12 + 4];
            var10[var14] = N[var22] * var18 + N[var22 + 3] * var19 + N[var22 + 6] * var20;
            var10[var14 + 1] = N[var22 + 1] * var18 + N[var22 + 4] * var19 + N[var22 + 7] * var20;
            var10[var14 + 2] = N[var22 + 2] * var18 + N[var22 + 5] * var19 + N[var22 + 8] * var20;
            var13 += 5;
            var14 += 3;
            var11++;
         }

         QuadWriter.quad(var9, var10, var5, var7, var6);
      }
   }

   private static void matrices(Object var0) throws Throwable {
      Object[] var1 = (Object[])BentDraw.Ivf.ORIGIN.invokeExact((Object)var0);
      Object[] var2 = (Object[])BentDraw.Ivf.TURN.invokeExact((Object)var0);
      double[] var3 = (double[])BentDraw.Ivf.FROM.invokeExact((Object)var0);
      double[] var4 = (double[])BentDraw.Ivf.SCALE.invokeExact((Object)var0);
      int var5 = var1.length;

      for (int var6 = 0; var6 < var5; var6++) {
         Object var7 = var2[var6];
         Object var8 = var1[var6];
         double var9 = (double)BentDraw.Ivf.QX.invokeExact((Object)var7);
         double var11 = (double)BentDraw.Ivf.QY.invokeExact((Object)var7);
         double var13 = (double)BentDraw.Ivf.QZ.invokeExact((Object)var7);
         double var15 = (double)BentDraw.Ivf.QW.invokeExact((Object)var7);
         int var17 = var6 * 9;
         int var18 = var6 * 12;
         R[var17] = 1.0 - 2.0 * (var11 * var11 + var13 * var13);
         R[var17 + 1] = 2.0 * (var9 * var11 + var13 * var15);
         R[var17 + 2] = 2.0 * (var9 * var13 - var11 * var15);
         R[var17 + 3] = 2.0 * (var9 * var11 - var13 * var15);
         R[var17 + 4] = 1.0 - 2.0 * (var9 * var9 + var13 * var13);
         R[var17 + 5] = 2.0 * (var11 * var13 + var9 * var15);
         R[var17 + 6] = 2.0 * (var9 * var13 + var11 * var15);
         R[var17 + 7] = 2.0 * (var11 * var13 - var9 * var15);
         R[var17 + 8] = 1.0 - 2.0 * (var9 * var9 + var11 * var11);
         double var19 = var4[var6];
         double var21 = var3[var6] * var19;

         for (int var23 = 0; var23 < 3; var23++) {
            G[var18 + var23] = R[var17 + var23];
            G[var18 + 3 + var23] = R[var17 + 3 + var23] * var19;
            G[var18 + 6 + var23] = R[var17 + 6 + var23];
         }

         G[var18 + 9] = (double)BentDraw.Ivf.X.invokeExact((Object)var8) - R[var17 + 3] * var21;
         G[var18 + 10] = (double)BentDraw.Ivf.Y.invokeExact((Object)var8) - R[var17 + 4] * var21;
         G[var18 + 11] = (double)BentDraw.Ivf.Z.invokeExact((Object)var8) - R[var17 + 5] * var21;
      }

      for (int var26 = 0; var26 + 1 < var5; var26++) {
         int var27 = var26 * 9;
         int var28 = var27 + 9;
         int var29 = (4 + var26) * 12;
         double var10 = R[var27 + 3] + R[var28 + 3];
         double var12 = R[var27 + 4] + R[var28 + 4];
         double var14 = R[var27 + 5] + R[var28 + 5];
         double var16 = Math.sqrt(var10 * var10 + var12 * var12 + var14 * var14);
         double var30 = 0.0;
         if (var16 > 0.001) {
            var10 /= var16;
            var12 /= var16;
            var14 /= var16;
            double var20 = var10 * R[var27 + 3] + var12 * R[var27 + 4] + var14 * R[var27 + 5];
            var30 = Math.max(var20, Math.sqrt(Math.max(0.0, 1.0 - var20 * var20)));
         }

         for (byte var31 = 0; var31 < 9; var31 += 6) {
            double var33 = var30 == 0.0 ? 0.0 : -(R[var27 + var31] * var10 + R[var27 + var31 + 1] * var12 + R[var27 + var31 + 2] * var14) / var30;
            double var34 = var30 == 0.0 ? 0.0 : -(R[var28 + var31] * var10 + R[var28 + var31 + 1] * var12 + R[var28 + var31 + 2] * var14) / var30;

            for (int var25 = 0; var25 < 3; var25++) {
               G[var29 + var31 + var25] = (R[var27 + var31 + var25] + R[var27 + 3 + var25] * var33 + R[var28 + var31 + var25] + R[var28 + 3 + var25] * var34)
                  * 0.5;
            }
         }

         Object var32 = var1[var26 + 1];
         G[var29 + 3] = G[var29 + 4] = G[var29 + 5] = 0.0;
         G[var29 + 9] = (double)BentDraw.Ivf.X.invokeExact((Object)var32);
         G[var29 + 10] = (double)BentDraw.Ivf.Y.invokeExact((Object)var32);
         G[var29 + 11] = (double)BentDraw.Ivf.Z.invokeExact((Object)var32);
      }
   }

   private static final class Ivf {
      static final MethodHandle POSITION;
      static final MethodHandle NORMAL;
      static final MethodHandle U;
      static final MethodHandle V;
      static final MethodHandle PIECE;
      static final MethodHandle JOINT;
      static final MethodHandle X;
      static final MethodHandle Y;
      static final MethodHandle Z;
      static final MethodHandle QX;
      static final MethodHandle QY;
      static final MethodHandle QZ;
      static final MethodHandle QW;
      static final MethodHandle ORIGIN;
      static final MethodHandle TURN;
      static final MethodHandle FROM;
      static final MethodHandle SCALE;

      private static MethodHandle of(Class<?> var0, String var1, Class<?> var2) throws ReflectiveOperationException {
         return MethodHandles.lookup().unreflect(var0.getMethod(var1)).asType(MethodType.methodType(var2, Object.class));
      }

      static {
         try {
            Class var0 = Class.forName("ivf.humvee.BentLimb$Vertex");
            Class var1 = Class.forName("ivf.humvee.BentLimb$Frames");
            Class var2 = Class.forName("ivf.physics.math.Vec3");
            Class var3 = Class.forName("ivf.physics.math.Quat");
            POSITION = of(var0, "position", Object.class);
            NORMAL = of(var0, "normal", Object.class);
            U = of(var0, "u", double.class);
            V = of(var0, "v", double.class);
            PIECE = of(var0, "piece", int.class);
            JOINT = of(var0, "joint", int.class);
            X = of(var2, "x", double.class);
            Y = of(var2, "y", double.class);
            Z = of(var2, "z", double.class);
            QX = of(var3, "x", double.class);
            QY = of(var3, "y", double.class);
            QZ = of(var3, "z", double.class);
            QW = of(var3, "w", double.class);
            ORIGIN = of(var1, "origin", Object[].class);
            TURN = of(var1, "turn", Object[].class);
            FROM = of(var1, "from", double[].class);
            SCALE = of(var1, "scale", double[].class);
         } catch (ReflectiveOperationException var4) {
            throw new IllegalStateException(var4);
         }
      }
   }

   private static final class Mesh {
      final int count;
      final float[] v;
      final byte[] at;
      final byte[] piece;

      Mesh(List<?> var1) throws Throwable {
         this.count = var1.size();
         this.v = new float[this.count * 8];
         this.at = new byte[this.count];
         this.piece = new byte[this.count];
         int var2 = 0;
         int var3 = 0;

         for (Object var5 : var1) {
            Object var6 = (Object)BentDraw.Ivf.POSITION.invokeExact((Object)var5);
            Object var7 = (Object)BentDraw.Ivf.NORMAL.invokeExact((Object)var5);
            this.v[var2++] = (float)(double)BentDraw.Ivf.X.invokeExact((Object)var6);
            this.v[var2++] = (float)(double)BentDraw.Ivf.Y.invokeExact((Object)var6);
            this.v[var2++] = (float)(double)BentDraw.Ivf.Z.invokeExact((Object)var6);
            this.v[var2++] = (float)(double)BentDraw.Ivf.U.invokeExact((Object)var5);
            this.v[var2++] = (float)(double)BentDraw.Ivf.V.invokeExact((Object)var5);
            this.v[var2++] = (float)(double)BentDraw.Ivf.X.invokeExact((Object)var7);
            this.v[var2++] = (float)(double)BentDraw.Ivf.Y.invokeExact((Object)var7);
            this.v[var2++] = (float)(double)BentDraw.Ivf.Z.invokeExact((Object)var7);
            int var8 = (int)BentDraw.Ivf.JOINT.invokeExact((Object)var5);
            this.piece[var3] = (byte)(int)BentDraw.Ivf.PIECE.invokeExact((Object)var5);
            this.at[var3] = var8 < 0 ? this.piece[var3] : (byte)(4 + var8);
            var3++;
         }
      }
   }
}
