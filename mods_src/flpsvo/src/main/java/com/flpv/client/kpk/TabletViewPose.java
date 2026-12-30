package com.flpv.client.kpk;

public final class TabletViewPose {
   public static final float GLASS_FILL = 0.8F;

   private TabletViewPose() {
   }

   public static float smooth(float var0) {
      float var1 = Math.max(0.0F, Math.min(1.0F, var0));
      return var1 * var1 * var1 * (var1 * (var1 * 6.0F - 15.0F) + 10.0F);
   }

   public static float readingDistance(float var0) {
      float var1 = (float)Math.tan(Math.toRadians(20.0));
      return Math.max(9.5F / (2.0F * var1 * 0.8F), 15.65F / (2.0F * var1 * var0 * 0.8F));
   }
}
