package com.flpv.client.kpk;

public final class TabletCursor {
   public static final int SPRITE_SIZE = 48;
   public static final int HOTSPOT_X = 8;
   public static final int HOTSPOT_Y = 2;
   private static final int MIN_X = 0;
   private static final int MIN_Y = 0;
   private static final int MAX_X = 799;
   private static final int MAX_Y = 527;
   private double x = 400.0;
   private double y = 264.0;

   public double x() {
      return this.x;
   }

   public double y() {
      return this.y;
   }

   public void move(double var1, double var3) {
      if (Double.isFinite(var1) && Double.isFinite(var3)) {
         this.x = Math.max(0.0, Math.min(799.0, this.x + var1));
         this.y = Math.max(0.0, Math.min(527.0, this.y + var3));
      }
   }
}
