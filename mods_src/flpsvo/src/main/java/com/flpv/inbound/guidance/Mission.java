package com.flpv.inbound.guidance;

import net.minecraft.nbt.CompoundTag;

public final class Mission {
   public static final double PATH_MARGIN = 1.5;
   public static final int RESERVE_TICKS = 600;
   public static final int LOST_RESERVE_TICKS = 200;
   private double range;
   private boolean lostCapped;

   private Mission(double var1, boolean var3) {
      this.range = var1;
      this.lostCapped = var3;
   }

   public static Mission of(double var0) {
      return new Mission(var0, false);
   }

   public static Mission plan(double var0, double var2) {
      return new Mission(var0 * 1.5 + 600.0 * var2, false);
   }

   public Mission extend(double var1) {
      this.range += var1;
      return this;
   }

   public double range() {
      return this.range;
   }

   public boolean exhausted() {
      return this.range <= 0.0;
   }

   public void spend(double var1) {
      this.range -= var1;
   }

   public void chase(double var1) {
      if (var1 > 0.0) {
         this.range += var1 * 1.5;
      }
   }

   public void retarget(double var1) {
      this.chase(var1);
      this.lostCapped = false;
   }

   public boolean lose(double var1, double var3) {
      if (this.lostCapped) {
         return false;
      } else {
         this.lostCapped = true;
         this.range = Math.min(this.range, var1 * 1.5 + 200.0 * var3);
         return true;
      }
   }

   public CompoundTag save() {
      CompoundTag var1 = new CompoundTag();
      var1.putDouble("range", this.range);
      var1.putBoolean("lost_capped", this.lostCapped);
      return var1;
   }

   public static Mission load(CompoundTag var0) {
      return new Mission(var0.getDouble("range"), var0.getBoolean("lost_capped"));
   }

   public static Mission fromLifetime(double var0, double var2, boolean var4, double var5) {
      return new Mission((var0 + var2) * var5, var4);
   }
}
