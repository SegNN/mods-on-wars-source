package com.flpv.inbound.client.fx.smoke;

public final class SmokeBounds {
   public static final double PUFF = 10.0;
   public double minX;
   public double minY;
   public double minZ;
   public double maxX;
   public double maxY;
   public double maxZ;

   public SmokeBounds() {
      this.clear();
   }

   public void clear() {
      this.minX = this.minY = this.minZ = Double.POSITIVE_INFINITY;
      this.maxX = this.maxY = this.maxZ = Double.NEGATIVE_INFINITY;
   }

   public void box(double var1, double var3, double var5, double var7, double var9, double var11) {
      this.minX = Math.min(this.minX, var1);
      this.minY = Math.min(this.minY, var3);
      this.minZ = Math.min(this.minZ, var5);
      this.maxX = Math.max(this.maxX, var7);
      this.maxY = Math.max(this.maxY, var9);
      this.maxZ = Math.max(this.maxZ, var11);
   }

   public void puff(double var1, double var3, double var5, double var7, double var9) {
      double var11 = 10.0 * Math.max(var7, var9);
      this.box(var1 - var11, var3 - var11, var5 - var11, var1 + var11, var3 + var11, var5 + var11);
   }

   public void move(double var1, double var3, double var5) {
      this.minX += var1;
      this.maxX += var1;
      this.minY += var3;
      this.maxY += var3;
      this.minZ += var5;
      this.maxZ += var5;
   }

   public boolean empty() {
      return this.minX > this.maxX;
   }

   public double distanceSquared(double var1, double var3, double var5) {
      double var7 = Math.max(0.0, Math.max(this.minX - var1, var1 - this.maxX));
      double var9 = Math.max(0.0, Math.max(this.minY - var3, var3 - this.maxY));
      double var11 = Math.max(0.0, Math.max(this.minZ - var5, var5 - this.maxZ));
      return var7 * var7 + var9 * var9 + var11 * var11;
   }

   public double priority(double var1, double var3, double var5) {
      double var7 = this.maxX - this.minX;
      double var9 = this.maxY - this.minY;
      double var11 = this.maxZ - this.minZ;
      double var13 = (this.minX + this.maxX) * 0.5 - var1;
      double var15 = (this.minY + this.maxY) * 0.5 - var3;
      double var17 = (this.minZ + this.maxZ) * 0.5 - var5;
      return (var7 * var7 + var9 * var9 + var11 * var11) / Math.max(1.0, var13 * var13 + var15 * var15 + var17 * var17);
   }
}
