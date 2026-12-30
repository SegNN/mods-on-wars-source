package com.flpv.vehicledmg.model;

public final class ZoneSpec {
   public MaterialType material = MaterialType.STEEL;
   public double thicknessMm = 1.0;
   public double hullFactor = 1.0;
   public double chip = 0.0;
   public double strength = 0.0;
   public double brokenFactor = 0.0;

   public ZoneSpec() {
   }

   public ZoneSpec(MaterialType var1, double var2, double var4, double var6, double var8, double var10) {
      this.material = var1;
      this.thicknessMm = var2;
      this.hullFactor = var4;
      this.chip = var6;
      this.strength = var8;
      this.brokenFactor = var10;
   }

   public ZoneSpec copy() {
      return new ZoneSpec(this.material, this.thicknessMm, this.hullFactor, this.chip, this.strength, this.brokenFactor);
   }

   public double currentThickness(double var1) {
      return this.strength > 0.0 && var1 >= this.strength ? this.thicknessMm * this.brokenFactor : this.thicknessMm;
   }

   public boolean isBroken(double var1) {
      return this.strength > 0.0 && var1 >= this.strength;
   }
}
