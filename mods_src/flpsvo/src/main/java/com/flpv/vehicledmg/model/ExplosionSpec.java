package com.flpv.vehicledmg.model;

public final class ExplosionSpec {
   public boolean enabled = true;
   public double power = 3.5;
   public boolean fire = false;
   public boolean breakBlocks = false;
   public double riderDamage = 0.0;
   public double chainDamageCap = 0.3;
   public double vehicleFactor = 0.6;

   public ExplosionSpec() {
   }

   public ExplosionSpec(double var1, double var3) {
      this.power = var1;
      this.riderDamage = var3;
   }

   public ExplosionSpec copy() {
      ExplosionSpec var1 = new ExplosionSpec(this.power, this.riderDamage);
      var1.enabled = this.enabled;
      var1.fire = this.fire;
      var1.breakBlocks = this.breakBlocks;
      var1.chainDamageCap = this.chainDamageCap;
      var1.vehicleFactor = this.vehicleFactor;
      return var1;
   }
}
