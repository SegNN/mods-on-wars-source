package com.flpv.vehicledmg.model;

public final class FaceResolver {
   public static final double VERTICAL_BIAS = 1.15;

   private FaceResolver() {
   }

   public static FaceResolver.Face resolve(
      double var0, double var2, double var4, double var6, double var8, double var10, double var12, double var14, double var16
   ) {
      double var18 = var12 > 1.0E-6 ? (var0 - var6) / var12 : 0.0;
      double var20 = var14 > 1.0E-6 ? (var2 - var8) / var14 * 1.15 : 0.0;
      double var22 = var16 > 1.0E-6 ? (var4 - var10) / var16 : 0.0;
      double var24 = Math.abs(var18);
      double var26 = Math.abs(var20);
      double var28 = Math.abs(var22);
      if (var28 >= var24 && var28 >= var26) {
         return var22 >= 0.0 ? new FaceResolver.Face(ZoneType.ARMOR_FRONT, 0.0, 0.0, 1.0) : new FaceResolver.Face(ZoneType.ARMOR_REAR, 0.0, 0.0, -1.0);
      } else if (var24 >= var26) {
         return var18 >= 0.0 ? new FaceResolver.Face(ZoneType.ARMOR_SIDE, 1.0, 0.0, 0.0) : new FaceResolver.Face(ZoneType.ARMOR_SIDE, -1.0, 0.0, 0.0);
      } else {
         return var20 >= 0.0 ? new FaceResolver.Face(ZoneType.ARMOR_ROOF, 0.0, 1.0, 0.0) : new FaceResolver.Face(ZoneType.ARMOR_BELLY, 0.0, -1.0, 0.0);
      }
   }

   public static double cosIncidence(FaceResolver.Face var0, double var1, double var3, double var5) {
      double var7 = Math.sqrt(var1 * var1 + var3 * var3 + var5 * var5);
      if (var7 < 1.0E-9) {
         return 1.0;
      } else {
         double var9 = (var1 * var0.nx + var3 * var0.ny + var5 * var0.nz) / var7;
         return Math.min(1.0, Math.abs(var9));
      }
   }

   public static final class Face {
      public final ZoneType zone;
      public final double nx;
      public final double ny;
      public final double nz;

      Face(ZoneType var1, double var2, double var4, double var6) {
         this.zone = var1;
         this.nx = var2;
         this.ny = var4;
         this.nz = var6;
      }
   }
}
