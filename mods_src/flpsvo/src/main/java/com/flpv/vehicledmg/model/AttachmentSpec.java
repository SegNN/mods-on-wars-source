package com.flpv.vehicledmg.model;

public final class AttachmentSpec {
   public double health = 200.0;
   public double scale = 1.0;
   public double minDamage = 6.0;
   public double microFactor = 0.02;
   public double detachFraction = 1.0;
   public double functionLossFraction = 0.6;
   public double maxHitFraction = 0.0;

   public AttachmentSpec() {
   }

   public AttachmentSpec(double var1, double var3, double var5, double var7) {
      this.health = var1;
      this.scale = var3;
      this.minDamage = var5;
      this.functionLossFraction = var7;
   }

   public AttachmentSpec copy() {
      AttachmentSpec var1 = new AttachmentSpec(this.health, this.scale, this.minDamage, this.functionLossFraction);
      var1.microFactor = this.microFactor;
      var1.detachFraction = this.detachFraction;
      var1.maxHitFraction = this.maxHitFraction;
      return var1;
   }
}
