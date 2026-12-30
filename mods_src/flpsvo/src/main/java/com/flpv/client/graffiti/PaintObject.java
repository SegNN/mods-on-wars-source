package com.flpv.client.graffiti;

public final class PaintObject {
   public final String key;
   public final PaintSource source;
   public final PaintMesh mesh;
   public final PaintLayer layer;
   public double px;
   public double py;
   public double pz;
   public final double[] ax = new double[3];
   public final double[] ay = new double[3];
   public final double[] az = new double[3];
   public double sx = 1.0;
   public double sy = 1.0;
   public double sz = 1.0;
   public final boolean[] shown;
   public final double[] gm;
   public final boolean[] groupMoves;

   public PaintObject(String var1, PaintSource var2, PaintMesh var3, PaintLayer var4) {
      this.key = var1;
      this.source = var2;
      this.mesh = var3;
      this.layer = var4;
      this.shown = new boolean[var3.groupNames.length];
      this.gm = new double[var3.groupNames.length * 12];
      this.groupMoves = new boolean[var3.groupNames.length];

      for (int var5 = 0; var5 < var3.groupNames.length; var5++) {
         this.identity(var5);
      }

      this.update(0.0F);
   }

   void identity(int var1) {
      int var2 = var1 * 12;

      for (int var3 = 0; var3 < 12; var3++) {
         this.gm[var2 + var3] = 0.0;
      }

      this.gm[var2] = 1.0;
      this.gm[var2 + 4] = 1.0;
      this.gm[var2 + 8] = 1.0;
      this.groupMoves[var1] = false;
   }

   public boolean valid() {
      return this.source.valid();
   }

   public void update(float var1) {
      this.source.pose(this, var1);
   }

   public void toWorld(int var1, double var2, double var4, double var6, double[] var8) {
      double var9 = var2;
      double var11 = var4;
      double var13 = var6;
      if (this.groupMoves[var1]) {
         int var15 = var1 * 12;
         var9 = this.gm[var15] * var2 + this.gm[var15 + 3] * var4 + this.gm[var15 + 6] * var6 + this.gm[var15 + 9];
         var11 = this.gm[var15 + 1] * var2 + this.gm[var15 + 4] * var4 + this.gm[var15 + 7] * var6 + this.gm[var15 + 10];
         var13 = this.gm[var15 + 2] * var2 + this.gm[var15 + 5] * var4 + this.gm[var15 + 8] * var6 + this.gm[var15 + 11];
      }

      var9 *= this.sx;
      var11 *= this.sy;
      var13 *= this.sz;
      var8[0] = this.ax[0] * var9 + this.ay[0] * var11 + this.az[0] * var13 + this.px;
      var8[1] = this.ax[1] * var9 + this.ay[1] * var11 + this.az[1] * var13 + this.py;
      var8[2] = this.ax[2] * var9 + this.ay[2] * var11 + this.az[2] * var13 + this.pz;
   }

   public void dirToWorld(int var1, double var2, double var4, double var6, double[] var8) {
      double var9 = var2;
      double var11 = var4;
      double var13 = var6;
      if (this.groupMoves[var1]) {
         int var15 = var1 * 12;
         var9 = this.gm[var15] * var2 + this.gm[var15 + 3] * var4 + this.gm[var15 + 6] * var6;
         var11 = this.gm[var15 + 1] * var2 + this.gm[var15 + 4] * var4 + this.gm[var15 + 7] * var6;
         var13 = this.gm[var15 + 2] * var2 + this.gm[var15 + 5] * var4 + this.gm[var15 + 8] * var6;
      }

      var8[0] = this.ax[0] * var9 + this.ay[0] * var11 + this.az[0] * var13;
      var8[1] = this.ax[1] * var9 + this.ay[1] * var11 + this.az[1] * var13;
      var8[2] = this.ax[2] * var9 + this.ay[2] * var11 + this.az[2] * var13;
   }

   private void worldToObject(double var1, double var3, double var5, boolean var7, double[] var8) {
      if (var7) {
         var1 -= this.px;
         var3 -= this.py;
         var5 -= this.pz;
      }

      var8[0] = (var1 * this.ax[0] + var3 * this.ax[1] + var5 * this.ax[2]) / this.sx;
      var8[1] = (var1 * this.ay[0] + var3 * this.ay[1] + var5 * this.ay[2]) / this.sy;
      var8[2] = (var1 * this.az[0] + var3 * this.az[1] + var5 * this.az[2]) / this.sz;
   }

   private void objectToGroup(int var1, double var2, double var4, double var6, boolean var8, double[] var9) {
      if (!this.groupMoves[var1]) {
         var9[0] = var2;
         var9[1] = var4;
         var9[2] = var6;
      } else {
         int var10 = var1 * 12;
         if (var8) {
            var2 -= this.gm[var10 + 9];
            var4 -= this.gm[var10 + 10];
            var6 -= this.gm[var10 + 11];
         }

         double var11 = this.gm[var10] * this.gm[var10] + this.gm[var10 + 1] * this.gm[var10 + 1] + this.gm[var10 + 2] * this.gm[var10 + 2];
         double var13 = this.gm[var10 + 3] * this.gm[var10 + 3] + this.gm[var10 + 4] * this.gm[var10 + 4] + this.gm[var10 + 5] * this.gm[var10 + 5];
         double var15 = this.gm[var10 + 6] * this.gm[var10 + 6] + this.gm[var10 + 7] * this.gm[var10 + 7] + this.gm[var10 + 8] * this.gm[var10 + 8];
         var9[0] = (var2 * this.gm[var10] + var4 * this.gm[var10 + 1] + var6 * this.gm[var10 + 2]) / (var11 == 0.0 ? 1.0 : var11);
         var9[1] = (var2 * this.gm[var10 + 3] + var4 * this.gm[var10 + 4] + var6 * this.gm[var10 + 5]) / (var13 == 0.0 ? 1.0 : var13);
         var9[2] = (var2 * this.gm[var10 + 6] + var4 * this.gm[var10 + 7] + var6 * this.gm[var10 + 8]) / (var15 == 0.0 ? 1.0 : var15);
      }
   }

   public PaintObject.Hit pick(double[] var1, double[] var2, double var3) {
      double[] var5 = new double[3];
      double[] var6 = new double[3];
      double[] var7 = new double[3];
      double[] var8 = new double[3];
      this.worldToObject(var1[0], var1[1], var1[2], true, var5);
      this.worldToObject(var2[0], var2[1], var2[2], false, var6);
      double var9 = var3;
      int var11 = -1;
      int var12 = -1;
      float[] var13 = this.mesh.pos;

      for (int var14 = 0; var14 < this.shown.length; var14++) {
         if (this.shown[var14]) {
            this.objectToGroup(var14, var5[0], var5[1], var5[2], true, var7);
            this.objectToGroup(var14, var6[0], var6[1], var6[2], false, var8);
            double var15 = var7[0];
            double var17 = var7[1];
            double var19 = var7[2];
            double var21 = var8[0];
            double var23 = var8[1];
            double var25 = var8[2];

            for (int var27 = this.mesh.groupStart[var14]; var27 < this.mesh.groupStart[var14 + 1]; var27++) {
               if (this.mesh.triChart[var27] >= 0) {
                  int var28 = var27 * 9;
                  double var29 = var13[var28];
                  double var31 = var13[var28 + 1];
                  double var33 = var13[var28 + 2];
                  double var35 = var13[var28 + 3] - var29;
                  double var37 = var13[var28 + 4] - var31;
                  double var39 = var13[var28 + 5] - var33;
                  double var41 = var13[var28 + 6] - var29;
                  double var43 = var13[var28 + 7] - var31;
                  double var45 = var13[var28 + 8] - var33;
                  double var47 = var23 * var45 - var25 * var43;
                  double var49 = var25 * var41 - var21 * var45;
                  double var51 = var21 * var43 - var23 * var41;
                  double var53 = var35 * var47 + var37 * var49 + var39 * var51;
                  if (!(Math.abs(var53) < 1.0E-12)) {
                     double var55 = 1.0 / var53;
                     double var57 = var15 - var29;
                     double var59 = var17 - var31;
                     double var61 = var19 - var33;
                     double var63 = (var57 * var47 + var59 * var49 + var61 * var51) * var55;
                     if (!(var63 < 0.0) && !(var63 > 1.0)) {
                        double var65 = var59 * var39 - var61 * var37;
                        double var67 = var61 * var35 - var57 * var39;
                        double var69 = var57 * var37 - var59 * var35;
                        double var71 = (var21 * var65 + var23 * var67 + var25 * var69) * var55;
                        if (!(var71 < 0.0) && !(var63 + var71 > 1.0)) {
                           double var73 = (var41 * var65 + var43 * var67 + var45 * var69) * var55;
                           if (!(var73 <= 0.0) && !(var73 >= var9)) {
                              var9 = var73;
                              var11 = var27;
                              var12 = var14;
                           }
                        }
                     }
                  }
               }
            }
         }
      }

      return var11 < 0 ? null : new PaintObject.Hit(this, var12, var11, var9);
   }

   public void stamp(
      PaintLayer.Stroke var1,
      PaintObject.Hit var2,
      double[] var3,
      double[] var4,
      double[] var5,
      double[] var6,
      double[] var7,
      PaintLayer.Brush var8,
      boolean var9
   ) {
      double[] var10 = new double[]{var3[0] + var4[0] * var2.t(), var3[1] + var4[1] * var2.t(), var3[2] + var4[2] * var2.t()};
      double[] var11 = new double[3];
      double[] var12 = new double[3];
      double[] var13 = new double[3];
      double[] var14 = new double[3];
      double[] var15 = new double[3];
      this.worldToObject(var10[0], var10[1], var10[2], true, var11);
      this.worldToObject(var5[0], var5[1], var5[2], false, var12);
      this.worldToObject(var6[0], var6[1], var6[2], false, var13);
      this.worldToObject(var7[0], var7[1], var7[2], false, var14);
      int var16 = var2.group();
      float[] var17 = this.mesh.nrm;
      double var18 = var17[var2.tri() * 3];
      double var20 = var17[var2.tri() * 3 + 1];
      double var22 = var17[var2.tri() * 3 + 2];
      if (this.groupMoves[var16]) {
         int var24 = var16 * 12;
         var15[0] = this.gm[var24] * var18 + this.gm[var24 + 3] * var20 + this.gm[var24 + 6] * var22;
         var15[1] = this.gm[var24 + 1] * var18 + this.gm[var24 + 4] * var20 + this.gm[var24 + 7] * var22;
         var15[2] = this.gm[var24 + 2] * var18 + this.gm[var24 + 5] * var20 + this.gm[var24 + 8] * var22;
      } else {
         var15[0] = var18;
         var15[1] = var20;
         var15[2] = var22;
      }

      if (var9) {
         var11[0] = -var11[0];
         var12[0] = -var12[0];
         var13[0] = -var13[0];
         var14[0] = -var14[0];
         var15[0] = -var15[0];
      }

      int var31 = var15[0] * var12[0] + var15[1] * var12[1] + var15[2] * var12[2] > 0.0 ? 1 : -1;
      double[] var25 = new double[3];
      double[] var26 = new double[3];
      double[] var27 = new double[3];
      double[] var28 = new double[3];
      double[] var29 = new double[3];

      for (int var30 = 0; var30 < this.shown.length; var30++) {
         if (this.shown[var30] && this.mesh.groupCharts[var30].length != 0) {
            this.objectToGroup(var30, var11[0], var11[1], var11[2], true, var25);
            this.objectToGroup(var30, var12[0], var12[1], var12[2], false, var26);
            this.objectToGroup(var30, var13[0], var13[1], var13[2], false, var27);
            this.objectToGroup(var30, var14[0], var14[1], var14[2], false, var28);
            this.objectToGroup(var30, var15[0], var15[1], var15[2], false, var29);
            this.layer.stampGroup(var1, var30, f(var25), f(var29), var31, f(var26), f(var27), f(var28), var8);
         }
      }
   }

   private static float[] f(double[] var0) {
      return new float[]{(float)var0[0], (float)var0[1], (float)var0[2]};
   }

   public record Hit(PaintObject object, int group, int tri, double t) {
   }
}
