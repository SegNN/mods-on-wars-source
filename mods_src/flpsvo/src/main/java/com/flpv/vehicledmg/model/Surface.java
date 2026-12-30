package com.flpv.vehicledmg.model;

import java.util.Locale;

public final class Surface {
   public final ZoneType zone;
   public final MaterialType material;
   public final double thicknessMm;
   public final double hullFactor;
   public final double chip;
   public final double cosIncidence;
   public final boolean passThrough;
   public final int index;
   public final String label;

   public Surface(ZoneType var1, MaterialType var2, double var3, double var5, double var7, double var9, boolean var11, int var12, String var13) {
      this.zone = var1;
      this.material = var2;
      this.thicknessMm = var3;
      this.hullFactor = var5;
      this.chip = var7;
      this.cosIncidence = var9;
      this.passThrough = var11;
      this.index = var12;
      this.label = var13;
   }

   public static Surface of(ZoneType var0, ZoneSpec var1, double var2, double var4, int var6, String var7) {
      double var8 = var1.currentThickness(var2);
      return new Surface(var0, var1.material, var8, var1.hullFactor, var1.chip, var4, var8 <= 0.0, var6, var7);
   }

   @Override
   public String toString() {
      return this.zone
         + "/"
         + this.material
         + " "
         + this.thicknessMm
         + "mm cos="
         + String.format(Locale.ROOT, "%.2f", this.cosIncidence)
         + (this.passThrough ? " (hole)" : "");
   }
}
