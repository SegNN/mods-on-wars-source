package com.flpv.vehicledmg.model;

public enum MaterialType {
   STEEL(1.0, 1.0, 1.0, true),
   COMPOSITE(1.35, 1.9, 1.2, true),
   ALUMINIUM(0.55, 0.6, 0.55, true),
   SHEET_METAL(0.35, 0.3, 0.3, false),
   GLASS(0.04, 0.03, 0.05, false),
   ARMORED_GLASS(0.45, 0.5, 0.55, false),
   RUBBER(0.05, 0.05, 0.1, false),
   PLASTIC(0.06, 0.05, 0.08, false);

   private final double kinetic;
   private final double shaped;
   private final double blast;
   private final boolean ricochets;

   private MaterialType(double var3, double var5, double var7, boolean var9) {
      this.kinetic = var3;
      this.shaped = var5;
      this.blast = var7;
      this.ricochets = var9;
   }

   public double kinetic() {
      return this.kinetic;
   }

   public double shaped() {
      return this.shaped;
   }

   public double blast() {
      return this.blast;
   }

   public boolean ricochets() {
      return this.ricochets;
   }

   public boolean isGlass() {
      return this == GLASS || this == ARMORED_GLASS;
   }
}
