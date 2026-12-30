package com.flpv.inbound.client.fx.layer;

import java.util.Arrays;
import org.joml.Matrix4f;
import org.joml.Vector4f;

public final class FxLights {
   public static final int MAX = 4;
   final Matrix4f balls = new Matrix4f().zero();
   final Matrix4f light = new Matrix4f().zero();
   private final double[] weight = new double[4];
   private final Vector4f column = new Vector4f();

   void begin() {
      this.balls.zero();
      this.light.zero();
      Arrays.fill(this.weight, 0.0);
   }

   public void add(double var1, double var3, double var5, double var7, double var9, double var11, float var13, float var14, float var15) {
      if (!(var7 <= 0.0) && !(var9 <= 0.0) && !(var11 <= 0.0)) {
         double var16 = var9 / (1.0 + var9 / var11) * var7 * var7 / Math.max(var1 * var1 + var3 * var3 + var5 * var5, var7 * var7);
         int var18 = 0;

         for (int var19 = 1; var19 < 4; var19++) {
            if (this.weight[var19] < this.weight[var18]) {
               var18 = var19;
            }
         }

         if (!(var16 <= this.weight[var18])) {
            this.weight[var18] = var16;
            this.balls.setColumn(var18, this.column.set((float)var1, (float)var3, (float)var5, (float)var7));
            this.light.setColumn(var18, this.column.set((float)(var9 * var13), (float)(var9 * var14), (float)(var9 * var15), (float)var11));
         }
      }
   }

   float radius(int var1) {
      return this.balls.getColumn(var1, this.column).w;
   }
}
