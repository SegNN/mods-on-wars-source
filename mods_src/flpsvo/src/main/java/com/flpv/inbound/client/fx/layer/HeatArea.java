package com.flpv.inbound.client.fx.layer;

import java.util.Locale;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector4f;

final class HeatArea {
   static final int MAX = 14;
   static final double HALF_STEP = 0.00196078431372549;
   static final double OPEN_MIN = 1.0E-4;
   static final int SHIFT_REACH = 32;
   final float[] rects = new float[56];
   int count;
   int lit;
   boolean whole;
   private final Vector4f v = new Vector4f();
   private final Vector4f c = new Vector4f();
   private final boolean[] litFlags = new boolean[14];

   static double visible(double var0, double var2, double var4, double var6) {
      double var8 = Math.pow(1.0E-4, 0.45454545454545453);
      return Math.min(step(Math.max(var0 * var6, var8)), Math.min(step(Math.max(var2 * var6, var8)), step(Math.max(var4 * var6, var8))));
   }

   private static double step(double var0) {
      return Math.pow(var0 + 0.00196078431372549, 2.2) - Math.pow(var0, 2.2);
   }

   HeatArea of(HeatPass.Frame var1, Matrix4fc var2, Matrix4fc var3, double var4, double var6) {
      this.count = this.lit = 0;
      this.whole = false;

      for (int var8 = 0; var8 < 4; var8++) {
         var1.lights.getColumn(var8, this.c);
         if (!(this.c.w <= 0.0F)) {
            var1.lightColor.getColumn(var8, this.v);
            double var9 = Math.max(this.v.x, Math.max(this.v.y, this.v.z)) * var4;
            if (var9 > var6) {
               this.sphere(this.c.x, this.c.y, this.c.z, this.c.w * Math.sqrt(var9 / var6), var2, var3);
            }
         }
      }

      for (int var31 = 0; var31 < 4; var31++) {
         var1.jets.getColumn(var31, this.c);
         if (!(this.c.w <= 0.0F)) {
            double var34 = this.c.x;
            double var11 = this.c.y;
            double var13 = this.c.z;
            double var15 = this.c.w;
            var1.jetAxis.getColumn(var31, this.c);
            double var17 = this.c.x;
            double var19 = this.c.y;
            double var21 = this.c.z;
            double var23 = this.c.w;
            var1.jetSize.getColumn(var31, this.c);
            double var25 = this.c.x;
            double var27 = brightest(var1.jetCore, var31) * var15
               + brightest(var1.jetFlame, var31) * var23
               + brightest(var1.jetTail, var31) * Math.max(0.0, var25 - var23);
            var27 *= var4;
            if (!(var27 <= 0.0)) {
               double var29 = 0.5 * var25;
               this.sphere(var34 + var17 * var29, var11 + var19 * var29, var13 + var21 * var29, var29 + Math.sqrt(var27 / var6), var2, var3);
            }
         }
      }

      this.lit = this.count;

      for (int var32 = 0; var32 < 4; var32++) {
         var1.hot.getColumn(var32, this.c);
         if (!(this.c.w <= 0.0F)) {
            double var35 = this.c.x;
            double var36 = this.c.y;
            double var37 = this.c.z;
            double var38 = this.c.w;
            var1.axis.getColumn(var32, this.c);
            double var39 = this.c.x;
            double var40 = this.c.y;
            double var41 = this.c.z;
            double var42 = this.c.w;
            double var43 = var1.shape.getColumn(var32, this.v).x;
            double var45 = 0.5 * var43;
            this.sphere(var35 + var39 * var45, var36 + var40 * var45, var37 + var41 * var45, var45 + var38 + Math.max(0.0, var42) * var43, var2, var3);
         }
      }

      for (int var33 = 0; var33 < 2; var33++) {
         var1.front.getColumn(var33, this.c);
         if (!(this.c.w <= 0.0F)) {
            if (var1.nuke(var33)) {
               this.full();
               break;
            }

            this.sphere(this.c.x, this.c.y, this.c.z, this.c.w * 1.01 + 1.0, var2, var3);
         }
      }

      if (!this.whole) {
         this.merge();
      }

      return this;
   }

   private static double brightest(Matrix4f var0, int var1) {
      return Math.max(0.0F, Math.max(var0.get(var1, 0), Math.max(var0.get(var1, 1), var0.get(var1, 2))));
   }

   void sphere(double var1, double var3, double var5, double var7, Matrix4fc var9, Matrix4fc var10) {
      if (!this.whole && var7 > 0.0) {
         var9.transform(this.v.set((float)var1, (float)var3, (float)var5, 1.0F));
         double var11 = this.v.x;
         double var13 = this.v.y;
         double var15 = this.v.z;
         if (var11 * var11 + var13 * var13 + var15 * var15 <= (var7 + 1.0) * (var7 + 1.0)) {
            this.full();
         } else if (!(var15 - var7 >= 0.0) && sides(var11, var13, var15, var7, var10)) {
            float var17 = Float.MAX_VALUE;
            float var18 = Float.MAX_VALUE;
            float var19 = -Float.MAX_VALUE;
            float var20 = -Float.MAX_VALUE;

            for (int var21 = 0; var21 < 8; var21++) {
               var10.transform(
                  this.v
                     .set(
                        (float)(var11 + ((var21 & 1) == 0 ? -var7 : var7)),
                        (float)(var13 + ((var21 & 2) == 0 ? -var7 : var7)),
                        (float)(var15 + ((var21 & 4) == 0 ? -var7 : var7)),
                        1.0F
                     )
               );
               if (!(this.v.w > 1.0E-6F)) {
                  this.full();
                  return;
               }

               float var22 = this.v.x / this.v.w;
               float var23 = this.v.y / this.v.w;
               var17 = Math.min(var17, var22);
               var18 = Math.min(var18, var23);
               var19 = Math.max(var19, var22);
               var20 = Math.max(var20, var23);
            }

            var17 = Math.max(var17, -1.0F);
            var18 = Math.max(var18, -1.0F);
            var19 = Math.min(var19, 1.0F);
            var20 = Math.min(var20, 1.0F);
            if (var17 < var19 && var18 < var20) {
               int var28 = 4 * this.count++;
               this.rects[var28] = var17;
               this.rects[var28 + 1] = var18;
               this.rects[var28 + 2] = var19;
               this.rects[var28 + 3] = var20;
            }
         }
      }
   }

   private static boolean sides(double var0, double var2, double var4, double var6, Matrix4fc var8) {
      for (int var9 = 0; var9 < 4; var9++) {
         boolean var10 = var9 >= 2;
         double var11 = (var9 & 1) == 0 ? 1.0 : -1.0;
         double var13 = var8.m03() + var11 * (!var10 ? var8.m00() : var8.m01());
         double var15 = var8.m13() + var11 * (!var10 ? var8.m10() : var8.m11());
         double var17 = var8.m23() + var11 * (!var10 ? var8.m20() : var8.m21());
         double var19 = var8.m33() + var11 * (!var10 ? var8.m30() : var8.m31());
         double var21 = Math.sqrt(var13 * var13 + var15 * var15 + var17 * var17);
         if (var21 > 0.0 && (var13 * var0 + var15 * var2 + var17 * var4 + var19) / var21 < -var6) {
            return false;
         }
      }

      return true;
   }

   private void full() {
      this.whole = true;
      this.count = this.lit = 1;
      this.rects[0] = this.rects[1] = -1.0F;
      this.rects[2] = this.rects[3] = 1.0F;
   }

   private void merge() {
      boolean[] var1 = this.litFlags;

      for (int var2 = 0; var2 < this.count; var2++) {
         var1[var2] = var2 < this.lit;
      }

      boolean var11 = true;

      while (var11) {
         var11 = false;

         for (int var3 = 0; var3 < this.count && !var11; var3++) {
            for (int var4 = var3 + 1; var4 < this.count && !var11; var4++) {
               int var5 = 4 * var3;
               int var6 = 4 * var4;
               float var7 = Math.min(this.rects[var5], this.rects[var6]);
               float var8 = Math.min(this.rects[var5 + 1], this.rects[var6 + 1]);
               float var9 = Math.max(this.rects[var5 + 2], this.rects[var6 + 2]);
               float var10 = Math.max(this.rects[var5 + 3], this.rects[var6 + 3]);
               if (!((var9 - var7) * (var10 - var8) > this.area(var5) + this.area(var6))) {
                  this.rects[var5] = var7;
                  this.rects[var5 + 1] = var8;
                  this.rects[var5 + 2] = var9;
                  this.rects[var5 + 3] = var10;
                  var1[var3] |= var1[var4];
                  this.count--;
                  System.arraycopy(this.rects, 4 * this.count, this.rects, var6, 4);
                  var1[var4] = var1[this.count];
                  var11 = true;
               }
            }
         }
      }

      this.lit = 0;

      for (int var12 = 0; var12 < this.count; var12++) {
         if (var1[var12]) {
            if (var12 != this.lit) {
               for (int var13 = 0; var13 < 4; var13++) {
                  float var14 = this.rects[4 * this.lit + var13];
                  this.rects[4 * this.lit + var13] = this.rects[4 * var12 + var13];
                  this.rects[4 * var12 + var13] = var14;
               }

               var1[var12] = var1[this.lit];
               var1[this.lit] = true;
            }

            this.lit++;
         }
      }
   }

   private float area(int var1) {
      return (this.rects[var1 + 2] - this.rects[var1]) * (this.rects[var1 + 3] - this.rects[var1 + 1]);
   }

   String describe() {
      double var1 = 0.0;

      for (int var3 = 0; var3 < this.count; var3++) {
         var1 += this.area(4 * var3) / 4.0F;
      }

      return String.format(Locale.ROOT, "%d rects (%d lit) %.1f%%", this.count, this.lit, 100.0 * var1);
   }

   void pixels(int var1, int var2, int var3, int var4, int[] var5) {
      int var6 = 4 * var1;
      var5[0] = Math.max(0, (int)Math.floor((this.rects[var6] + 1.0F) * 0.5 * var2) - 1 - var4);
      var5[1] = Math.max(0, (int)Math.floor((this.rects[var6 + 1] + 1.0F) * 0.5 * var3) - 1 - var4);
      var5[2] = Math.min(var2, (int)Math.ceil((this.rects[var6 + 2] + 1.0F) * 0.5 * var2) + 1 + var4);
      var5[3] = Math.min(var3, (int)Math.ceil((this.rects[var6 + 3] + 1.0F) * 0.5 * var3) + 1 + var4);
   }
}
